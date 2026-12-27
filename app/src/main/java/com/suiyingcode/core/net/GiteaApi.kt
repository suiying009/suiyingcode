package com.suiyingcode.core.net

import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * 自建 Gitea 实例的 REST API 统一入口，目前只用于检查更新（读取 releases）。
 *
 * 公开仓库的 releases 接口无需认证，因此这里不附带任何 token；只接受 [GITEA_HOST]
 * 的地址，避免被调用方误用于任意主机。网络请求仍挂 [AppProxy.okHttpAuthenticator]，
 * 保证配置了系统 HTTP 代理的用户也能正常检查更新。
 */
@Singleton
class GiteaApi @Inject constructor() {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .proxyAuthenticator(AppProxy.okHttpAuthenticator)
            .build()
    }

    /** GET 并返回响应体文本；非 2xx 抛 [IOException]。 */
    suspend fun getJson(url: String): String = withContext(Dispatchers.IO) {
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull()
        require(host == GITEA_HOST) { "GiteaApi only accepts $GITEA_HOST URLs" }
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "suiyingcode-android")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string() ?: throw IOException("Empty body")
        }
    }

    companion object {
        const val GITEA_HOST = "gitea.com"
    }
}
