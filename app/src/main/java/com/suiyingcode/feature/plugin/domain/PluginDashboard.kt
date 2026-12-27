package com.suiyingcode.feature.plugin.domain

import com.suiyingcode.core.plugin.pluginContributionName
import com.suiyingcode.feature.agent.domain.dashboard.DashboardRefreshReason

/** 已解析的自定义面板声明；卡片由 [runtime] 进程的 [handler] 渲染与回调。 */
data class PluginDashboard(
    val pluginId: String,
    val localId: String,
    val handler: String,
    val refreshOn: Set<DashboardRefreshReason>,
    val runtime: PluginRuntime,
    val pluginVersion: String
) {
    val key: String get() = pluginContributionName(pluginId, localId)
}
