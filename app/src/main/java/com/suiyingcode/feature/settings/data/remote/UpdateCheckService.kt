package com.suiyingcode.feature.settings.data.remote

import android.content.Context
import android.os.Build
import com.suiyingcode.R
import com.suiyingcode.core.net.GitHostCredentialLookup
import com.suiyingcode.core.util.FileLogger
import com.suiyingcode.core.util.compareVersions
import com.suiyingcode.feature.settings.data.repository.UpdateChannel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Release 里的一个更新包资产。 */
data class UpdateAsset(
    val name: String,
    val url: String,
    val size: Long,
    /**
     * Release 接口提供的 `digest` 字段（形如 `sha256:...`）。较早的 release 或部分平台
     * （如 GitLab）可能没有该字段，缺失时不阻断下载，只跳过摘要校验（签名校验才是安全锚，见 [ApkVerifier]）。
     */
    val sha256: String?
)

/** 单个版本的更新日志与更新包。 */
data class VersionUpdate(
    val tag: String,
    val changelog: String,
    val asset: UpdateAsset? = null
)

/** 拉取到的更新信息：最新版本号 + 从当前版本到最新的更新日志。 */
data class UpdateInfo(
    val latestTag: String,
    val changelog: String,
    val updates: List<VersionUpdate>
) {
    /** 最新版本的更新包（应用内下载用）；该 Release 没挂 APK 资产时为 null。 */
    val latestAsset: UpdateAsset? get() = updates.firstOrNull()?.asset
}

/** 检查更新结果。 */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class NewVersion(val info: UpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * 检查更新：读取用户在 App 里配置的所有 Git 凭据，逐平台查询仓库 [REPO_NAME] 的 Release，
 * 合并去重后取高于当前版本的 Release 生成更新日志。
 *
 * 平台识别与解析在 [UpdateReleaseSources]（覆盖 Gitea / Gitee / GitHub / GitLab / GitCode）；
 * 单个平台失败不影响其它平台，只有全部失败才返回错误。未配置任何匹配平台的凭据时
 * 回退到内置 Gitea 仓库，保证全新安装仍可检查更新。
 *
 * 稳定版通道过滤预发布（RC），最新版通道包含预发布；只统计严格高于当前版本的 release，
 * 更新日志按版本从高到低拼接（版本号 + 正文，轻量清理 markdown 标题/粗体）。结果不落盘。
 */
@Singleton
class UpdateCheckService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val credentialLookup: GitHostCredentialLookup,
    private val sources: UpdateReleaseSources
) {
    suspend fun checkForUpdate(currentVersion: String, channel: UpdateChannel): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val releases = fetchReleases()
                    ?: return@runCatching UpdateCheckResult.Error(context.getString(R.string.about_network_error))

                val updates = releases
                    .filter { if (channel == UpdateChannel.STABLE) !it.prerelease else true }
                    .filter { compareVersions(it.version, currentVersion) > 0 }
                    .sortedWith { a, b -> compareVersions(b.version, a.version) }

                if (updates.isEmpty()) {
                    UpdateCheckResult.UpToDate
                } else {
                    val versionUpdates = updates.map { toVersionUpdate(it) }
                    UpdateCheckResult.NewVersion(
                        UpdateInfo(
                            latestTag = versionUpdates.first().tag,
                            changelog = versionUpdates.joinToString("\n\n") { "${it.tag}\n${it.changelog}" },
                            updates = versionUpdates
                        )
                    )
                }
            }.getOrElse { e ->
                UpdateCheckResult.Error(e.message ?: context.getString(R.string.about_network_error))
            }
        }

    /** 拉取并合并所有已配置平台的 Release；全部失败返回 null。 */
    private suspend fun fetchReleases(): List<ReleaseInfo>? {
        val credentials = credentialLookup.credentials()
            .filter { sources.sourceFor(it.host) != null }
            .sortedBy { sources.preferenceOf(it.host) }
        if (credentials.isEmpty()) {
            val source = sources.sourceFor(DEFAULT_HOST) ?: return null
            return runCatching { source.fetchReleases(DEFAULT_OWNER, REPO_NAME, null) }.getOrNull()
        }

        val perPlatform = mutableListOf<List<ReleaseInfo>>()
        var anySuccess = false
        for (credential in credentials) {
            val source = sources.sourceFor(credential.host) ?: continue
            val releases = runCatching {
                source.fetchReleases(credential.username, REPO_NAME, credential.token)
            }.onFailure { e ->
                FileLogger.w(TAG, "查询 ${credential.host} 的 Release 失败: ${e.message}")
            }.getOrNull()
            if (releases != null) {
                perPlatform += releases
                anySuccess = true
            }
        }
        return if (anySuccess) mergeReleases(perPlatform) else null
    }

    private fun toVersionUpdate(release: ReleaseInfo): VersionUpdate {
        val notes = release.notes.trim()
        return VersionUpdate(
            tag = release.rawTag,
            changelog = if (notes.isEmpty()) {
                context.getString(R.string.about_no_changelog)
            } else {
                cleanMarkdown(notes)
            },
            asset = selectUpdateAsset(release.assets, release.rawTag, preferredAbiToken(Build.SUPPORTED_ABIS.toList()))
        )
    }

    /** 轻量清理 markdown：去掉行首标题符与粗体标记，并删除自动生成的标题/链接行，保留纯文本便于直接阅读。 */
    private fun cleanMarkdown(text: String): String = text
        .lines()
        .map { it.trimEnd().replace("**", "") }
        .map { it.replace(Regex("^#{1,6}\\s+"), "") }
        .filterNot { line ->
            val t = line.trim()
            t.startsWith("What's Changed") ||
                t.startsWith("What's New") ||
                t.startsWith("Full Changelog:")
        }
        .joinToString("\n")

    private companion object {
        const val TAG = "UpdateCheckService"
        const val REPO_NAME = "suiyingcode"
        const val DEFAULT_HOST = "gitea.com"
        const val DEFAULT_OWNER = "suiying1120"
    }
}

/**
 * 设备主 ABI 对应的资产名架构段：按 [supportedAbis] 的优先顺序取第一个支持的架构
 * （`arm64-v8a` → `arm64`，`x86_64` → `x86_64`）。都不支持时返回 null，调用方退回 universal 包。
 */
internal fun preferredAbiToken(supportedAbis: List<String>): String? =
    supportedAbis.firstNotNullOfOrNull { abi ->
        when (abi.lowercase()) {
            "arm64-v8a" -> "arm64"
            "x86_64" -> "x86_64"
            else -> null
        }
    }

/** 更新包资产前缀：新品牌优先，旧前缀仅用于兼容历史 Release。 */
private val APP_ASSET_PREFIXES = listOf("suiyingcode-", "aicode-")

/**
 * 从 Release 资产里挑出更新包。
 *
 * 资产命名约定为 `suiyingcode-<架构>-<标签>.apk`（如 `suiyingcode-universal-v1.7.0.apk`），
 * 同时兼容旧前缀 `aicode-`，方便从历史 Release 平滑过渡。
 * 同一 Release 里还混着 `mapping.txt.gz`，所以只认 `.apk` 结尾；精确名没命中时依次退让为
 * 「含架构段」→ `universal`，都不命中返回 null（该版本没有可用安装包，只能去浏览器下载）。
 * 一律按 API 返回的资产名匹配，不自己拼下载 URL。
 */
internal fun selectUpdateAsset(assets: List<UpdateAsset>, rawTag: String, abiToken: String?): UpdateAsset? {
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
    // 整个前缀阶段依次尝试：精确名 → 含架构段 → universal；新品牌前缀整体优先于旧前缀。
    for (prefix in APP_ASSET_PREFIXES) {
        if (abiToken != null) {
            apks.firstOrNull { it.name.equals("$prefix$abiToken-$rawTag.apk", ignoreCase = true) }?.let { return it }
            apks.firstOrNull { it.name.startsWith("$prefix$abiToken-", ignoreCase = true) }?.let { return it }
        }
        apks.firstOrNull { it.name.startsWith("${prefix}universal-", ignoreCase = true) }?.let { return it }
    }
    return null
}
