package com.suiyingcode.feature.agent.di

import com.suiyingcode.feature.agent.data.provider.ImageGenerationClient
import com.suiyingcode.feature.agent.data.provider.ProviderInstanceFactory
import com.suiyingcode.feature.agent.domain.provider.ImageGenerationPort
import com.suiyingcode.feature.agent.domain.provider.ProviderFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 把 data 层的 provider 装配实现按 agent 的端口暴露。 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ProviderModule {

    @Binds
    abstract fun bindProviderFactory(impl: ProviderInstanceFactory): ProviderFactory

    @Binds
    abstract fun bindImageGenerationPort(impl: ImageGenerationClient): ImageGenerationPort
}
