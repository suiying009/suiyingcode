package com.suiyingcode.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.suiyingcode.core.theme.Motion

/**
 * 全局统一的精致紧凑型开关组件：
 * - 紧凑尺寸（42.dp × 24.dp），告别 Material 3 默认 Switch 的笨重厚重感；
 * - 纯白微阴影圆形滑块 + 丝滑平移动画；
 * - 浅色模式为品牌蓝 / 柔和浅灰轨道；深色模式为亮蓝 / 暗灰蓝轨道。
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    // 轨道颜色：关闭态为通透玻璃槽，开启态为主色玻璃
    val trackShape = RoundedCornerShape(12.dp)
    val targetTrackColor = when {
        checked -> MaterialTheme.colorScheme.primary
        isLight -> Color(0xFFDCE4EE).copy(alpha = 0.72f)
        else -> Color(0xFF334155).copy(alpha = 0.78f)
    }
    val animatedTrackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = tween(Motion.DURATION_MEDIUM_MS),
        label = "switchTrackColor"
    )
    val trackBrush = Brush.verticalGradient(
        listOf(
            animatedTrackColor.copy(alpha = (animatedTrackColor.alpha * 0.86f).coerceAtLeast(0.01f)),
            animatedTrackColor
        )
    )
    val trackRim = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isLight) 0.75f else 0.22f),
            Color.White.copy(alpha = 0.04f)
        )
    )

    // 滑块颜色：白色玻璃珠，顶部受光、底部微暗
    val thumbTop = if (isLight) Color.White else Color(0xFFF8FAFC)
    val thumbBottom = if (isLight) Color(0xFFE9F0F8) else Color(0xFFDCE5F0)

    // 滑块位移（轨道宽 42dp，内边距 2dp，滑块 20dp，位移范围 2dp -> 20dp）
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = Motion.settled(),
        label = "switchThumbOffset"
    )

    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null,
            onValueChange = onCheckedChange
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .then(toggleModifier)
            .size(width = 42.dp, height = 24.dp)
            .clip(trackShape)
            .background(trackBrush)
            .border(0.8.dp, trackRim, trackShape),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(elevation = 2.dp, shape = CircleShape, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.14f))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(thumbTop, thumbBottom)))
                .border(0.8.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    }
}
