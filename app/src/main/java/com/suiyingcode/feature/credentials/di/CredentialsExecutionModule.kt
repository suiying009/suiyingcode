package com.suiyingcode.feature.credentials.di

import com.suiyingcode.core.net.GitHostCredential
import com.suiyingcode.core.net.GitHostCredentialLookup
import com.suiyingcode.core.net.GitHubTokenLookup
import com.suiyingcode.feature.credentials.data.CredentialInjectSettingsRepository
import com.suiyingcode.feature.credentials.domain.repository.CredentialRepository
import com.suiyingcode.feature.execution.domain.SshCredentialSource
import com.suiyingcode.feature.execution.domain.SshGitCredential
import com.suiyingcode.feature.workspace.domain.CredentialInjectSettings
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** 把 App 保存的全部 Git 凭据按 execution 自有模型提供给远程注入。 */
@Singleton
class RepositorySshCredentialSource @Inject constructor(
    private val repository: CredentialRepository
) : SshCredentialSource {

    override suspend fun gitCredentials(): List<SshGitCredential> =
        repository.getAll().first().map {
            SshGitCredential(host = it.host, username = it.username, token = it.token)
        }
}

/** 把 GitHub 凭据里的 token 按 core 端口暴露给 GitHubApi；宿主凭据本身不离开 credentials。 */
@Singleton
class RepositoryGitHubTokenLookup @Inject constructor(
    private val repository: CredentialRepository
) : GitHubTokenLookup {

    override suspend fun tokenFor(host: String): String? =
        repository.findForHost(host)?.token?.takeIf { it.isNotBlank() }
}

/** 把 App 保存的全部 Git 凭据按 core 端口暴露给网络层（更新检查按已配置平台查询 Release）。 */
@Singleton
class RepositoryGitHostCredentialLookup @Inject constructor(
    private val repository: CredentialRepository
) : GitHostCredentialLookup {

    override suspend fun credentials(): List<GitHostCredential> =
        repository.getAll().first().map {
            GitHostCredential(host = it.host, username = it.username, token = it.token)
        }
}

/** 把「自动注入凭证」的服务器开关按 workspace 端口暴露。 */
@Singleton
class RepositoryCredentialInjectSettings @Inject constructor(
    private val repository: CredentialInjectSettingsRepository
) : CredentialInjectSettings {

    override fun serverKey(host: String, port: Int): String = repository.serverKey(host, port)

    override fun isAutoInjectEnabled(serverKey: String): Boolean = repository.isAutoInjectEnabled(serverKey)
}

@Module
@InstallIn(SingletonComponent::class)
object CredentialsExecutionModule {

    @Provides
    @Singleton
    fun provideSshCredentialSource(impl: RepositorySshCredentialSource): SshCredentialSource = impl

    @Provides
    @Singleton
    fun provideGitHubTokenLookup(impl: RepositoryGitHubTokenLookup): GitHubTokenLookup = impl

    @Provides
    @Singleton
    fun provideGitHostCredentialLookup(impl: RepositoryGitHostCredentialLookup): GitHostCredentialLookup = impl

    @Provides
    @Singleton
    fun provideCredentialInjectSettings(impl: RepositoryCredentialInjectSettings): CredentialInjectSettings = impl
}
