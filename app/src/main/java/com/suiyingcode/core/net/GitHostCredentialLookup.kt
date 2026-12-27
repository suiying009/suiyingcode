package com.suiyingcode.core.net

/** 用户在 App 里配置的一条 Git 托管凭据：主机 + 账号 + 令牌。 */
data class GitHostCredential(
    val host: String,
    val username: String,
    val token: String
)

/**
 * 供网络层读取用户已配置的全部 Git 凭据（由 credentials 实现并绑定）。
 *
 * 更新检查需要按已配置凭据的 host 逐平台查询 Release，但 core 不能依赖 feature，
 * 因此按端口暴露；凭据本身仍留在 credentials 模块。
 */
interface GitHostCredentialLookup {
    suspend fun credentials(): List<GitHostCredential>
}
