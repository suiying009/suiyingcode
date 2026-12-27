package com.suiyingcode.feature.settings.di

import com.suiyingcode.feature.agent.domain.preferences.AgentNotificationPreferences
import com.suiyingcode.feature.settings.data.repository.AgentSoundSettingsRepository
import com.suiyingcode.feature.settings.data.repository.ApprovalNotificationSettingsRepository
import com.suiyingcode.feature.settings.data.repository.LiveNotificationSettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** 把 agent 提示音、实时通知与审批通知三个开关按 agent 侧端口暴露。 */
@Singleton
class PreferenceAgentNotificationPreferences @Inject constructor(
    private val sound: AgentSoundSettingsRepository,
    live: LiveNotificationSettingsRepository,
    approval: ApprovalNotificationSettingsRepository
) : AgentNotificationPreferences {

    override val liveNotificationEnabled: Flow<Boolean> = live.enabledFlow

    override val approvalNotificationEnabled: Flow<Boolean> = approval.enabledFlow

    override val soundEnabled: Flow<Boolean> = sound.enabledFlow

    override suspend fun isSoundEnabled(): Boolean = sound.isEnabled()
}
