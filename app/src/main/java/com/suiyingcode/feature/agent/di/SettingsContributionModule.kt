package com.suiyingcode.feature.agent.di

import com.suiyingcode.feature.agent.presentation.sessionmgmt.SessionManagementContributionImpl
import com.suiyingcode.feature.settings.plugin.SessionManagementContribution
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** 将设置页依赖的会话管理页面端口绑定到 agent 侧实现。 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsContributionModule {

    @Binds
    abstract fun bindSessionManagementContribution(impl: SessionManagementContributionImpl): SessionManagementContribution
}
