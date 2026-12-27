package com.suiyingcode.feature.plugin.di

import com.suiyingcode.feature.agent.domain.session.ChatDisplayPort
import com.suiyingcode.feature.plugin.runtime.ChatMessageDisplayService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PluginChatDisplayModule {

    @Binds
    abstract fun bindChatDisplayPort(impl: ChatMessageDisplayService): ChatDisplayPort
}
