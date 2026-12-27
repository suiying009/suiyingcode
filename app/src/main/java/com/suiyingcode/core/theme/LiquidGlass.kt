package com.suiyingcode.core.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * 全局液体玻璃材质系统。
 *
 * 视觉构成（参考 Apple Liquid Glass 的光学层次）：
 * 1. **背景折射**：Android 12+ 通过 Haze 捕获并实时模糊底层内容，低版本自动降级为半透明罩层；
 * 2. **镜面光泽**：上缘柔和白色弧光 + 左上角斜向高光，模拟光在弧面玻璃上的反射；
 * 3. **折射描边**：外圈亮暗渐变描边 + 内圈极细高光，制造玻璃「厚度」而非平面边框；
 * 4. **低阴影**：悬浮物仅保留极轻的投影，层次靠折射与高光表达。
 */

/** 由根布局提供、供页面内悬浮玻璃组件共享的 Haze 捕获状态。 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** 玻璃厚度档位：决定背景模糊半径、底色浓度与高光强度。 */
enum class GlassThickness(
    val blurRadius: Dp,
    val tintAlpha: Float,
    val fallbackAlpha: Float,
    val glossAlpha: Float
) {
    /** 极薄：仅用于分组卡片、列表行等平铺表面，性能开销最低。 */
    ULTRA_THIN(10.dp, 0.06f, 0.72f, 0.10f),
    /** 薄：输入框、搜索胶囊、分段控件。 */
    THIN(16.dp, 0.10f, 0.66f, 0.16f),
    /** 常规：底栏、悬浮输入舱、抽屉等覆盖在内容之上的主玻璃。 */
    REGULAR(24.dp, 0.14f, 0.58f, 0.22f),
    /** 厚：弹层、模态面板，需要更强的内容隔离。 */
    THICK(32.dp, 0.20f, 0.50f, 0.26f)
}

/** 根层包装：创建 HazeState，并把子树标记为可被玻璃组件折射的背景源。 */
@Composable
fun LiquidGlassRoot(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hazeState = rememberHazeStateSafe()
    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            content()
        }
    }
}

@Composable
private fun rememberHazeStateSafe(): HazeState {
    val blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return remember(blurEnabled) { HazeState(initialBlurEnabled = blurEnabled) }
}

/**
 * 柔和环境光晕：为液体玻璃提供可折射的光色底层。
 * 使用低饱和径向柔光而非大面积线性渐变，保持界面清透、不喧宾夺主。
 * 用户设置了自定义背景图时可通过 [intensity] 降低强度。
 */
@Composable
fun LiquidGlassAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val scheme = MaterialTheme.colorScheme
    val isLight = scheme.background.luminance() > 0.5f
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        val glow = intensity.coerceIn(0f, 1f)
        val base = if (isLight) 0.30f else 0.36f

        // 左上：主色冷光
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.primary.copy(alpha = base * glow),
                    scheme.primary.copy(alpha = base * glow * 0.28f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.10f, size.height * 0.04f),
                radius = size.minDimension * 0.90f
            )
        )
        // 右下：辅色柔光
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.secondary.copy(alpha = base * 0.88f * glow),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.96f, size.height * 0.86f),
                radius = size.minDimension * 1.0f
            )
        )
        // 中上偏右：极淡高光雾，增加「液面」纵深
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.tertiary.copy(alpha = base * 0.34f * glow),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.80f, size.height * 0.20f),
                radius = size.minDimension * 0.66f
            )
        )
        // 左下：主色余晖，避免底部死白/死黑
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.primary.copy(alpha = base * 0.42f * glow),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.06f, size.height * 0.78f),
                radius = size.minDimension * 0.75f
            )
        )
    }
}

/**
 * 为任意 Modifier 施加液体玻璃材质。
 *
 * @param haze 是否启用真实背景模糊；平铺在页面背景上的卡片不必开启以节省性能，
 *             覆盖在列表/消息之上的悬浮物应设为 true。
 * @param tint 自定义玻璃底色；不传则按当前主题明暗与 [thickness] 自动推导。
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(Radius.lg),
    thickness: GlassThickness = GlassThickness.REGULAR,
    hazeState: HazeState? = LocalHazeState.current,
    tint: Color? = null,
    haze: Boolean = false,
    rim: Boolean = true,
    gloss: Boolean = true,
    shadowElevation: Dp = 0.dp
): Modifier {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val resolvedTint = tint ?: glassTint(isLight, thickness, surface)
    val resolvedFallback = tint ?: fallbackTint(isLight, thickness, surface)
    val canHaze = haze && hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val shadowColor = if (isLight) Color(0xFF0F172A).copy(alpha = 0.10f)
    else Color(0xFF020617).copy(alpha = 0.42f)

    val drawGloss = gloss
    val drawRim = rim
    val glossStrength = thickness.glossAlpha

    return this
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor
                )
            } else Modifier
        )
        .clip(shape)
        .then(
            if (canHaze) {
                Modifier.hazeEffect(checkNotNull(hazeState)) {
                    blurRadius = thickness.blurRadius
                    backgroundColor = resolvedTint
                    tints = listOf(
                        HazeTint(
                            if (isLight) Color.White.copy(alpha = thickness.tintAlpha * 0.55f)
                            else surface.copy(alpha = thickness.tintAlpha)
                        )
                    )
                    fallbackTint = HazeTint(resolvedFallback)
                }
            } else {
                Modifier.background(resolvedFallback)
            }
        )
        .drawWithContent {
            drawContent()
            if (drawGloss) {
                drawGlassGloss(shape, isLight, glossStrength)
            }
            if (drawRim) {
                drawGlassRim(shape, isLight)
            }
        }
}

/** 液体玻璃容器：替代平铺卡片与悬浮面板的 Surface。 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.lg),
    thickness: GlassThickness = GlassThickness.ULTRA_THIN,
    tint: Color? = null,
    haze: Boolean = false,
    rim: Boolean = true,
    gloss: Boolean = true,
    shadowElevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.liquidGlass(
            shape = shape,
            thickness = thickness,
            tint = tint,
            haze = haze,
            rim = rim,
            gloss = gloss,
            shadowElevation = shadowElevation
        ),
        content = content
    )
}

private fun glassTint(isLight: Boolean, thickness: GlassThickness, surface: Color): Color =
    if (isLight) {
        Color.White.copy(alpha = 0.52f - thickness.tintAlpha * 0.55f)
            .compositeOver(surface.copy(alpha = 0.22f))
    } else {
        surface.copy(alpha = 0.42f - thickness.tintAlpha * 0.35f)
    }

private fun fallbackTint(isLight: Boolean, thickness: GlassThickness, surface: Color): Color =
    if (isLight) {
        Color.White.copy(alpha = thickness.fallbackAlpha)
            .compositeOver(surface.copy(alpha = 0.30f))
    } else {
        surface.copy(alpha = thickness.fallbackAlpha)
    }

private fun DrawScope.drawGlassGloss(
    shape: Shape,
    isLight: Boolean,
    strength: Float
) {
    val highlight = if (isLight) Color.White else Color.White
    val topAlpha = if (isLight) strength else strength * 0.48f

    // 上缘弧面高光：从顶部向下快速衰减，制造凸面玻璃的受光感
    fillShape(
        shape = shape,
        brush = Brush.verticalGradient(
            colors = listOf(
                highlight.copy(alpha = topAlpha),
                highlight.copy(alpha = topAlpha * 0.32f),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.52f
        )
    )

    // 左上角斜向镜面反光带（极淡，避免大渐变感）
    fillShape(
        shape = shape,
        brush = Brush.linearGradient(
            colors = listOf(
                highlight.copy(alpha = topAlpha * 0.52f),
                highlight.copy(alpha = topAlpha * 0.10f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.75f, size.height * 0.85f)
        )
    )
}

private fun DrawScope.drawGlassRim(shape: Shape, isLight: Boolean) {
    val onePx = 1.2.dp.toPx()
    val outerBrush = if (isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f),
                Color.White.copy(alpha = 0.34f),
                Color(0xFF64748B).copy(alpha = 0.14f),
                Color(0xFF0F172A).copy(alpha = 0.10f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.04f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    }
    strokeShape(shape, outerBrush, onePx)

    // 内圈顶边细高光：玻璃切面的折射亮线
    val inset = 1.6.dp.toPx()
    if (size.width > inset * 4 && size.height > inset * 4) {
        val innerBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.60f else 0.26f),
                Color.White.copy(alpha = 0f)
            ),
            startY = inset,
            endY = size.height * 0.48f
        )
        strokeShape(shape, innerBrush, 0.9.dp.toPx(), inset = inset)
    }
}

private fun DrawScope.fillShape(shape: Shape, brush: Brush) {
    val size = this.size
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rectangle -> drawRect(brush = brush, size = size)
        is Outline.Rounded -> drawRoundRect(
            brush = brush,
            cornerRadius = outline.roundRect.topLeftCornerRadius,
            size = size
        )
        is Outline.Generic -> drawPath(path = outline.path, brush = brush)
    }
}

private fun DrawScope.strokeShape(
    shape: Shape,
    brush: Brush,
    strokeWidth: Float,
    inset: Float = 0f
) {
    val rect = Rect(
        left = inset,
        top = inset,
        right = (size.width - inset).coerceAtLeast(inset),
        bottom = (size.height - inset).coerceAtLeast(inset)
    )
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    when (val outline = shape.createOutline(rect.size, layoutDirection, this)) {
        is Outline.Rectangle -> drawRect(brush = brush, topLeft = rect.topLeft, size = rect.size, style = style)
        is Outline.Rounded -> drawRoundRect(
            brush = brush,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = outline.roundRect.topLeftCornerRadius,
            style = style
        )
        is Outline.Generic -> drawPath(path = outline.path, brush = brush, style = style)
    }
}
