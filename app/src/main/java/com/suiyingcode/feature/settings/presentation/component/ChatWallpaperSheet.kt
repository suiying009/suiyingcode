package com.suiyingcode.feature.settings.presentation.component

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.suiyingcode.R
import com.suiyingcode.core.theme.Spacing
import com.suiyingcode.core.ui.AdaptiveModalBottomSheet
import com.suiyingcode.core.ui.WallpaperBackdrop
import com.suiyingcode.feature.settings.data.repository.ChatWallpaperSettings
import compose.icons.FeatherIcons
import compose.icons.feathericons.Image

/**
 * 聊天壁纸设置弹窗：实时预览 + 遮罩浓度与模糊度滑块 + 选图/移除。
 *
 * 滑块使用本地状态驱动，避免拖动时走「写 DataStore → 回读 → 整个页面重组」的往返；
 * 实际落盘由 ViewModel 侧节流，弹窗预览则即时使用本地值。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatWallpaperSheet(
    settings: ChatWallpaperSettings,
    onPickImage: (Uri) -> Unit,
    onDimChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickImage(uri) }

    // 弹窗每次打开都重建，初值取当前设置即可。
    var dimPercent by remember { mutableFloatStateOf((settings.dim * 100f).coerceIn(0f, 80f)) }
    var blurValue by remember { mutableFloatStateOf(settings.blur.coerceIn(0f, ChatWallpaperSettings.MAX_BLUR)) }
    val hasImage = settings.imagePath != null

    AdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl)
        ) {
            Text(
                text = stringResource(R.string.chat_wallpaper_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.settings_chat_wallpaper_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.md)
            )

            // 预览：与聊天页相同的渲染层，滑块变化立刻可见
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasImage) {
                    WallpaperBackdrop(
                        imagePath = settings.imagePath,
                        dim = dimPercent / 100f,
                        blur = blurValue,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Icon(
                            imageVector = FeatherIcons.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_wallpaper_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))

            WallpaperSliderRow(
                label = stringResource(R.string.chat_wallpaper_dim),
                valueLabel = "${dimPercent.toInt()}%",
                value = dimPercent,
                onValueChange = { percent ->
                    dimPercent = percent
                    onDimChange(percent / 100f)
                },
                valueRange = 0f..80f,
                enabled = hasImage
            )
            WallpaperSliderRow(
                label = stringResource(R.string.chat_wallpaper_blur),
                valueLabel = "${blurValue.toInt()}dp",
                value = blurValue,
                onValueChange = { value ->
                    blurValue = value
                    onBlurChange(value)
                },
                valueRange = 0f..ChatWallpaperSettings.MAX_BLUR,
                enabled = hasImage,
                modifier = Modifier.padding(top = Spacing.sm)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Button(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.chat_wallpaper_pick))
                }
                OutlinedButton(
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    enabled = hasImage,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.chat_wallpaper_remove))
                }
            }
        }
    }
}

@Composable
private fun WallpaperSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled
        )
    }
}
