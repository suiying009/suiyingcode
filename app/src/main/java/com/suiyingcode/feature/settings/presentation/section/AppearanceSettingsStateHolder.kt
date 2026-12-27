package com.suiyingcode.feature.settings.presentation.section

import android.net.Uri
import com.suiyingcode.core.theme.ThemePackSlot
import com.suiyingcode.feature.plugin.domain.PluginManager
import com.suiyingcode.feature.plugin.domain.PluginTheme
import com.suiyingcode.feature.settings.data.repository.AppearanceConfiguration
import com.suiyingcode.feature.settings.data.repository.BackgroundSettingsRepository
import com.suiyingcode.feature.settings.data.repository.ChatWallpaperRepository
import com.suiyingcode.feature.settings.data.repository.ChatWallpaperSettings
import com.suiyingcode.feature.settings.data.repository.ThemePackRepository
import com.suiyingcode.feature.settings.data.repository.ThemeSettingsRepository
import com.suiyingcode.feature.settings.domain.model.AppThemeMode
import com.suiyingcode.feature.terminal.data.repository.TerminalSettingsRepository
import com.suiyingcode.feature.terminal.domain.model.TerminalSettings
import dagger.hilt.android.scopes.ViewModelScoped
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@ViewModelScoped
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppearanceSettingsStateHolder @Inject constructor(
    private val themeSettingsRepository: ThemeSettingsRepository,
    private val themePacks: ThemePackRepository,
    private val pluginManager: PluginManager,
    private val backgroundSettingsRepository: BackgroundSettingsRepository,
    private val chatWallpaperRepository: ChatWallpaperRepository,
    private val terminalSettingsRepository: TerminalSettingsRepository
) : SectionStateHolder() {
    private companion object {
        /** 背景透明度停止拖动后的落盘延迟。 */
        const val BACKGROUND_ALPHA_WRITE_DEBOUNCE_MS = 80L

        /** 聊天壁纸滑块停止拖动后的落盘延迟。 */
        const val CHAT_WALLPAPER_WRITE_DEBOUNCE_MS = 80L
    }

    /** 终端个性化配置。 */
    lateinit var terminalSettings: StateFlow<TerminalSettings>
        private set

    fun setTerminalTheme(themeId: String) {
        viewModelScope.launch { terminalSettingsRepository.setThemeId(themeId) }
    }

    fun setTerminalFontSize(sizeSp: Int) {
        viewModelScope.launch { terminalSettingsRepository.setFontSizeSp(sizeSp) }
    }

    fun setTerminalCursorStyle(style: Int) {
        viewModelScope.launch { terminalSettingsRepository.setCursorStyle(style) }
    }

    fun setTerminalFontPath(path: String) {
        viewModelScope.launch { terminalSettingsRepository.setFontPath(path) }
    }

    fun setTerminalShowPluginTabs(enabled: Boolean) {
        viewModelScope.launch { terminalSettingsRepository.setShowPluginTabs(enabled) }
    }

    private val _themeMode = MutableStateFlow(AppThemeMode.AUTO)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _themePresetId = MutableStateFlow<String?>(null)
    val themePresetId: StateFlow<String?> = _themePresetId.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(false)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    internal lateinit var appearance: StateFlow<AppearanceConfiguration>
        private set
    internal lateinit var availableThemePacks: StateFlow<List<PluginTheme>>
        private set
    internal val themePacksLoaded = pluginManager.isLoaded

    /** 全局自定义背景图文件路径（null=未设置），供设置弹窗展示与预览。 */
    private val _backgroundImagePath = MutableStateFlow<String?>(null)
    val backgroundImagePath: StateFlow<String?> = _backgroundImagePath.asStateFlow()

    /** 背景图不透明度（0~0.2，实际范围由 BackgroundSettingsRepository 的 MIN/MAX 决定），实时写 DataStore，全局背景同步变化。 */
    private val _backgroundAlpha = MutableStateFlow(BackgroundSettingsRepository.DEFAULT_ALPHA)
    val backgroundAlpha: StateFlow<Float> = _backgroundAlpha.asStateFlow()

    /** 透明度落盘的节流 job，见 [setBackgroundAlpha]。 */
    private var backgroundAlphaWriteJob: Job? = null

    /** 聊天页自定义壁纸设置（路径 / 遮罩浓度 / 模糊度）。 */
    private val _chatWallpaper = MutableStateFlow(ChatWallpaperSettings.Default)
    val chatWallpaper: StateFlow<ChatWallpaperSettings> = _chatWallpaper.asStateFlow()

    /** 聊天壁纸滑块落盘的节流 job，见 [setChatWallpaperDim] / [setChatWallpaperBlur]。 */
    private var chatWallpaperDimWriteJob: Job? = null
    private var chatWallpaperBlurWriteJob: Job? = null

    override fun onAttached() {
        terminalSettings = terminalSettingsRepository.settingsFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, TerminalSettings())
        appearance = themePacks.appearanceFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppearanceConfiguration.Default)
        availableThemePacks = pluginManager.plugins
            .map { installed -> installed.filter { it.isActive }.flatMap { it.content.themes }.sortedBy { it.spec.name } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        viewModelScope.launch {
            themeSettingsRepository.themeModeFlow.collectLatest {
                _themeMode.value = it
            }
        }

        viewModelScope.launch {
            themeSettingsRepository.themePresetIdFlow.collectLatest {
                _themePresetId.value = it
            }
        }

        viewModelScope.launch {
            themeSettingsRepository.dynamicColorFlow.collectLatest {
                _dynamicColorEnabled.value = it
            }
        }

        viewModelScope.launch {
            backgroundSettingsRepository.imagePathFlow.collectLatest {
                _backgroundImagePath.value = it
            }
        }

        viewModelScope.launch {
            backgroundSettingsRepository.alphaFlow.collectLatest {
                _backgroundAlpha.value = it
            }
        }

        viewModelScope.launch {
            chatWallpaperRepository.settingsFlow.collectLatest {
                _chatWallpaper.value = it
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themeSettingsRepository.setThemeMode(mode)
        }
    }

    fun setThemePreset(id: String) {
        viewModelScope.launch {
            themeSettingsRepository.setThemePresetId(id)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themeSettingsRepository.setDynamicColorEnabled(enabled)
        }
    }

    internal fun loadThemePacks() {
        viewModelScope.launch(Dispatchers.IO) { pluginManager.ensureLoaded() }
    }

    internal suspend fun applyThemePack(theme: PluginTheme, slots: Set<ThemePackSlot>): Boolean =
        pluginManager.applyTheme(theme, slots)

    internal suspend fun selectAppearancePreset(id: String): Boolean = updateThemeSource {
        themeSettingsRepository.setThemePresetId(id)
    }

    internal suspend fun selectDynamicAppearance(): Boolean = updateThemeSource {
        themeSettingsRepository.setDynamicColorEnabled(true)
    }

    internal suspend fun useBuiltInIcons(): Boolean = updateThemeSource {
        themePacks.useBuiltInIcons()
    }

    internal suspend fun selectTerminalAppearance(id: String): Boolean = updateThemeSource {
        terminalSettingsRepository.setThemeId(id)
    }

    internal suspend fun useBuiltInEditorTheme(): Boolean = updateThemeSource {
        themePacks.useBuiltInEditorTheme()
    }

    internal suspend fun selectAppearanceBackground(usePersonal: Boolean): Boolean = updateThemeSource {
        backgroundAlphaWriteJob?.cancel()
        themePacks.selectBackground(usePersonal)
    }

    internal suspend fun resetAppearanceSources(): Boolean = updateThemeSource {
        backgroundAlphaWriteJob?.cancel()
        themePacks.resetSources()
    }

    private suspend fun updateThemeSource(update: suspend () -> Unit): Boolean = try {
        update()
        true
    } catch (_: IOException) {
        false
    }

    /** 选择新背景图（拷贝到私有目录后替换）。 */
    fun setBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            backgroundSettingsRepository.setBackgroundImage(uri)
        }
    }

    /** 移除背景图。 */
    fun clearBackgroundImage() {
        viewModelScope.launch {
            backgroundSettingsRepository.clearBackground()
        }
    }

    /**
     * 调节背景图透明度（0~0.2，实际范围由 BackgroundSettingsRepository 的 MIN_ALPHA/MAX_ALPHA 决定）。
     *
     * 滑块拖动会连续打进数十个值，DataStore 的写是串行的，逐个落盘会积压出肉眼可见的延迟，
     * 回读又会把整个设置页带着重组。此处只保留最后一个值，停手约 80ms 后写一次。
     */
    fun setBackgroundAlpha(alpha: Float) {
        backgroundAlphaWriteJob?.cancel()
        backgroundAlphaWriteJob = viewModelScope.launch {
            delay(BACKGROUND_ALPHA_WRITE_DEBOUNCE_MS)
            backgroundSettingsRepository.setBackgroundAlpha(alpha)
        }
    }

    /** 选择聊天壁纸：压缩拷贝到私有目录后替换旧图。 */
    fun setChatWallpaper(uri: Uri) {
        viewModelScope.launch {
            chatWallpaperRepository.setWallpaper(uri)
        }
    }

    /** 移除聊天壁纸。 */
    fun clearChatWallpaper() {
        chatWallpaperDimWriteJob?.cancel()
        chatWallpaperBlurWriteJob?.cancel()
        viewModelScope.launch {
            chatWallpaperRepository.clearWallpaper()
        }
    }

    /** 调节聊天壁纸遮罩浓度（0~0.8），停手约 80ms 后落盘。 */
    fun setChatWallpaperDim(dim: Float) {
        chatWallpaperDimWriteJob?.cancel()
        chatWallpaperDimWriteJob = viewModelScope.launch {
            delay(CHAT_WALLPAPER_WRITE_DEBOUNCE_MS)
            chatWallpaperRepository.setDim(dim)
        }
    }

    /** 调节聊天壁纸模糊度（0~30dp），停手约 80ms 后落盘。 */
    fun setChatWallpaperBlur(blur: Float) {
        chatWallpaperBlurWriteJob?.cancel()
        chatWallpaperBlurWriteJob = viewModelScope.launch {
            delay(CHAT_WALLPAPER_WRITE_DEBOUNCE_MS)
            chatWallpaperRepository.setBlur(blur)
        }
    }
}
