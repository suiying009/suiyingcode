package com.suiyingcode.feature.agent.di

import com.suiyingcode.feature.agent.presentation.run.AgentRunBusySource
import com.suiyingcode.feature.starprompt.domain.AgentBusySource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 把 agent 运行态忙闲按 starprompt 的端口暴露。 */
@Module
@InstallIn(SingletonComponent::class)
abstract class StarPromptPortsModule {

    @Binds
    abstract fun bindAgentBusySource(impl: AgentRunBusySource): AgentBusySource
}
