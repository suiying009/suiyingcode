package com.suiyingcode.feature.settings.data.remote

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.suiyingcode.core.net.AppProxy
import com.suiyingcode.core.util.compareVersions
import com.suiyingcode.core.util.parseVersionTag
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** 统一后的单条 Release（跨平台），字段语义同原 Gitea 解析结果。 */
internal data class ReleaseInfo(
    val version: String,
    val rawTag: String,
    val notes: String,
    val prerelease: Boolean,
    val assets: List<UpdateAsset>
)

/** 一个代码托管平台的 Release 查询适配器。 */
internal interface UpdateReleaseSource {
    /** 平台主机名（小写），用于匹配已配置凭据的 host。 */
    val host: String

    /**
     * 拉取 owner/repo 的全部 Release 并解析成统一模型；网络或解析失败抛异常。
     * @param owner 仓库所属账号（取自已配置凭据的 username）
     * @param token 该平台的访问令牌（可为空，公开仓库多数接口免认证）
     */
    suspend fun fetchReleases(owner: String, repo: String, token: String?): List<ReleaseInfo>
}

/** 更新检查用的 HTTP 客户端：挂 [AppProxy.okHttpAuthenticator]，配置代理的用户也能查更新。 */
@Singleton
class UpdateReleaseHttpClient @Inject constructor() {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .proxyAuthenticator(AppProxy.okHttpAuthenticator)
            .build()
    }

    /** GET 并返回响应体文本；非 2xx 抛 [IOException]。 */
    suspend fun getJson(url: String, headers: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "suiyingcode-android")
                .get()
            headers.forEach { (name, value) -> builder.header(name, value) }
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                response.body?.string() ?: throw IOException("Empty body")
            }
        }
}

/**
 * 通用 Release 适配器：Gitea / Gitee / GitHub / GitCode 的 releases 列表接口结构一致
 * （tag_name / body / prerelease / assets[].name|browser_download_url|size|digest），
 * 仅 API 地址、分页参数与认证方式不同，故由调用方注入这三项。
 */
internal class StandardReleaseSource(
    private val http: UpdateReleaseHttpClient,
    override val host: String,
    private val apiUrl: (owner: String, repo: String, token: String?) -> String,
    private val headers: (token: String?) -> Map<String, String>,
    private val parse: (String) -> List<ReleaseInfo>
) : UpdateReleaseSource {
    override suspend fun fetchReleases(owner: String, repo: String, token: String?): List<ReleaseInfo> =
        parse(http.getJson(apiUrl(owner, repo, token), headers(token)))
}

/** GitLab 的 Release 结构与上面几家不同：description 为日志、assets.links[] 承载附件。 */
internal class GitLabReleaseSource(
    private val http: UpdateReleaseHttpClient
) : UpdateReleaseSource {
    override val host = "gitlab.com"

    override suspend fun fetchReleases(owner: String, repo: String, token: String?): List<ReleaseInfo> {
        val encodedPath = URLEncoder.encode("$owner/$repo", "UTF-8").replace("+", "%20")
        val headers = if (token.isNullOrBlank()) emptyMap() else mapOf("Authorization" to "Bearer $token")
        return parseGitLabReleases(
            http.getJson("https://gitlab.com/api/v4/projects/$encodedPath/releases?per_page=50", headers)
        )
    }
}

/** 按已配置主机取对应的平台适配器，并给出资产来源的优先顺序。 */
@Singleton
class UpdateReleaseSources @Inject constructor(
    http: UpdateReleaseHttpClient
) {
    private val sources: List<UpdateReleaseSource> = listOf(
        StandardReleaseSource(
            http = http,
            host = "gitea.com",
            apiUrl = { owner, repo, _ -> "https://gitea.com/api/v1/repos/$owner/$repo/releases?limit=50" },
            headers = { token -> if (token.isNullOrBlank()) emptyMap() else mapOf("Authorization" to "token $token") },
            parse = ::parseStandardReleases
        ),
        StandardReleaseSource(
            http = http,
            host = "gitee.com",
            apiUrl = { owner, repo, token ->
                val base = "https://gitee.com/api/v5/repos/$owner/$repo/releases?per_page=50"
                if (token.isNullOrBlank()) base else "$base&access_token=${urlEncode(token)}"
            },
            headers = { token -> if (token.isNullOrBlank()) emptyMap() else mapOf("Authorization" to "token $token") },
            parse = ::parseStandardReleases
        ),
        StandardReleaseSource(
            http = http,
            host = "github.com",
            apiUrl = { owner, repo, _ -> "https://api.github.com/repos/$owner/$repo/releases?per_page=50" },
            headers = { token ->
                if (token.isNullOrBlank()) emptyMap()
                else mapOf(
                    "Authorization" to "Bearer $token",
                    "X-GitHub-Api-Version" to "2022-11-28"
                )
            },
            parse = ::parseStandardReleases
        ),
        StandardReleaseSource(
            http = http,
            host = "gitcode.com",
            apiUrl = { owner, repo, token ->
                val base = "https://api.gitcode.com/api/v5/repos/$owner/$repo/releases?per_page=50"
                if (token.isNullOrBlank()) base else "$base&access_token=${urlEncode(token)}"
            },
            headers = { token -> if (token.isNullOrBlank()) emptyMap() else mapOf("Authorization" to "Bearer $token") },
            parse = ::parseStandardReleases
        ),
        GitLabReleaseSource(http)
    )

    /** 同版本多平台共存时，优先取这些平台的资产用于下载（国内可达 + 保持原默认源）。 */
    private val hostPreference = listOf("gitea.com", "gitee.com", "gitcode.com", "gitlab.com", "github.com")

    internal fun sourceFor(host: String): UpdateReleaseSource? =
        sources.firstOrNull { it.host == host.trim().lowercase() }

    /** 越小越优先；未知主机排最后。 */
    internal fun preferenceOf(host: String): Int =
        hostPreference.indexOf(host.trim().lowercase()).takeIf { it >= 0 } ?: Int.MAX_VALUE
}

private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

/**
 * 解析 Gitea / Gitee / GitHub / GitCode 通用的 releases 列表 JSON。
 * 缺 tag_name 或版本号无法解析的条目跳过，不影响其它 Release。
 */
internal fun parseStandardReleases(json: String): List<ReleaseInfo> {
    val array = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull() ?: return emptyList()
    return array.mapNotNull { el ->
        val obj = runCatching { el.asJsonObject }.getOrNull() ?: return@mapNotNull null
        val tag = obj.get("tag_name")?.asString ?: return@mapNotNull null
        val version = parseVersionTag(tag) ?: return@mapNotNull null
        ReleaseInfo(
            version = version,
            rawTag = tag,
            notes = obj.get("body")?.asString.orEmpty(),
            prerelease = obj.get("prerelease")?.asBoolean ?: false,
            assets = parseStandardAssets(obj.get("assets")?.takeIf { it.isJsonArray }?.asJsonArray)
        )
    }
}

/** 解析标准 assets[]（name / browser_download_url / size / digest），digest 只认 sha256。 */
internal fun parseStandardAssets(array: JsonArray?): List<UpdateAsset> =
    array?.mapNotNull { el ->
        val asset = runCatching { el.asJsonObject }.getOrNull() ?: return@mapNotNull null
        val name = asset.get("name")?.asString ?: return@mapNotNull null
        val url = asset.get("browser_download_url")?.asString ?: return@mapNotNull null
        UpdateAsset(
            name = name,
            url = url,
            size = asset.get("size")?.asLong ?: 0L,
            sha256 = asset.get("digest")?.asString
                ?.takeIf { it.startsWith(SHA256_PREFIX, ignoreCase = true) }
                ?.substring(SHA256_PREFIX.length)
                ?.takeIf { it.isNotBlank() }
        )
    } ?: emptyList()

/** 解析 GitLab releases 列表 JSON：description 为日志、assets.links[] 为附件。 */
internal fun parseGitLabReleases(json: String): List<ReleaseInfo> {
    val array = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull() ?: return emptyList()
    return array.mapNotNull { el ->
        val obj = runCatching { el.asJsonObject }.getOrNull() ?: return@mapNotNull null
        val tag = obj.get("tag_name")?.asString ?: return@mapNotNull null
        val version = parseVersionTag(tag) ?: return@mapNotNull null
        val links = obj.get("assets")?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get("links")?.takeIf { it.isJsonArray }?.asJsonArray
        ReleaseInfo(
            version = version,
            rawTag = tag,
            notes = obj.get("description")?.asString.orEmpty(),
            prerelease = obj.get("upcoming_release")?.asBoolean ?: false,
            assets = parseGitLabLinks(links)
        )
    }
}

/** 解析 GitLab assets.links[]：优先 direct_asset_url（干净下载地址），回退 url；无 size/digest。 */
internal fun parseGitLabLinks(links: JsonArray?): List<UpdateAsset> =
    links?.mapNotNull { el ->
        val link = runCatching { el.asJsonObject }.getOrNull() ?: return@mapNotNull null
        val name = link.get("name")?.asString ?: return@mapNotNull null
        val url = link.get("direct_asset_url")?.asString
            ?: link.get("url")?.asString
            ?: return@mapNotNull null
        UpdateAsset(name = name, url = url, size = 0L, sha256 = null)
    } ?: emptyList()

/**
 * 合并多个平台返回的 Release：按 tag 去重，同 tag 合并资产（同名资产保留信息更完整的，
 * 即带 size / digest 的那条，原有顺序不变以保持平台优先顺序），结果按版本从高到低排序。
 */
internal fun mergeReleases(perPlatform: List<List<ReleaseInfo>>): List<ReleaseInfo> {
    val byTag = LinkedHashMap<String, ReleaseInfo>()
    for (list in perPlatform) {
        for (release in list) {
            val existing = byTag[release.rawTag]
            byTag[release.rawTag] = if (existing == null) {
                release
            } else {
                existing.copy(
                    notes = existing.notes.ifBlank { release.notes },
                    assets = mergeAssets(existing.assets, release.assets)
                )
            }
        }
    }
    return byTag.values.sortedWith { a, b -> compareVersions(b.version, a.version) }
}

private fun mergeAssets(first: List<UpdateAsset>, second: List<UpdateAsset>): List<UpdateAsset> {
    val byName = LinkedHashMap<String, UpdateAsset>()
    (first + second).forEach { asset ->
        val current = byName[asset.name]
        byName[asset.name] = if (current == null || assetQuality(asset) > assetQuality(current)) asset else current
    }
    return byName.values.toList()
}

/** 资产完整度：带 size + 带 sha256 更可信，同 tag 跨平台撞名时择优保留。 */
private fun assetQuality(asset: UpdateAsset): Int =
    (if (asset.size > 0) 1 else 0) + (if (asset.sha256 != null) 2 else 0)

private const val SHA256_PREFIX = "sha256:"
