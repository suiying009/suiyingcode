package com.suiyingcode

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.ui.graphics.Color
import com.suiyingcode.core.theme.liquidGlass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.suiyingcode.core.ui.EndDrawerState
import com.suiyingcode.core.ui.drawerWidth
import com.suiyingcode.feature.plugin.presentation.drawer.ProjectToolsDrawer
import com.suiyingcode.feature.plugin.presentation.drawer.ProjectToolsViewModel
import com.suiyingcode.core.ui.settingsPageBackground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 右侧「项目工具」抽屉的整页内容。 */
@Composable
internal fun ProjectToolsDrawerSheet(
    projectToolsViewModel: ProjectToolsViewModel,
    listState: LazyListState,
    navController: NavHostController,
    rightDrawerState: EndDrawerState,
    scope: CoroutineScope,
    onToolDetailOpened: () -> Unit
) {
    ModalDrawerSheet(
        drawerShape = RectangleShape,
        // 液体玻璃抽屉：透明底 + 根层 Haze 捕获，打开时实时模糊背后的页面内容
        drawerContainerColor = Color.Transparent,
        drawerTonalElevation = 0.dp,
        modifier = Modifier
            .width(drawerWidth())
            .liquidGlass(
                shape = RectangleShape,
                thickness = com.suiyingcode.core.theme.GlassThickness.REGULAR,
                haze = true
            )
    ) {
        val tools by projectToolsViewModel.projectTools.collectAsStateWithLifecycle()
        val activeTools by projectToolsViewModel.activePluginTools.collectAsStateWithLifecycle()
        val toolsMap = remember(activeTools) { activeTools.associateBy { it.key } }

        ProjectToolsDrawer(
            workspacePath = projectToolsViewModel.currentWorkspacePath,
            tools = tools,
            pluginToolsMap = toolsMap,
            listState = listState,
            onOpenToolDetail = { tool, item ->
                onToolDetailOpened()
                scope.launch { rightDrawerState.close() }
                projectToolsViewModel.selectTool(tool)
                navController.navigate("plugin_tool_detail/${tool.key}")
            },
            onOpenAllTools = {
                scope.launch { rightDrawerState.close() }
                navController.navigate("plugin_all_tools")
            }
        )
    }
}
