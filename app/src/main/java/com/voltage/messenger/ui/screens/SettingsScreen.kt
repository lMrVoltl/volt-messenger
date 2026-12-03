package com.voltage.messenger.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.voltage.messenger.BuildConfig
import com.voltage.messenger.core.network.RelayConnectionState
import com.voltage.messenger.core.storage.ChatStorage
import com.voltage.messenger.core.update.ReleaseInfo
import com.voltage.messenger.core.update.UpdateManager
import com.voltage.messenger.model.AppThemeConfig
import com.voltage.messenger.model.DEFAULT_AI_SYSTEM_PROMPT
import com.voltage.messenger.model.DEFAULT_RELAY_URL
import com.voltage.messenger.ui.theme.AnimatedDownloadProgressBar
import com.voltage.messenger.ui.theme.AppSurface
import com.voltage.messenger.ui.theme.BottomUpCascadeItem
import com.voltage.messenger.ui.theme.PulsingUpdateEmblem
import com.voltage.messenger.ui.theme.chatWallpaperBrush
import com.voltage.messenger.ui.theme.outgoingBubbleBrush
import com.voltage.messenger.ui.theme.outgoingBubbleTextColor
import kotlinx.coroutines.launch
import java.util.Locale

private enum class SettingsSection(val title: String) {
    ROOT("Настройки"),
    APPEARANCE("Оформление"),
    CHATS("Настройки чатов"),
    NOTIFICATIONS("Уведомления и звуки"),
    PRIVACY("Конфиденциальность"),
    STORAGE("Данные и память"),
    NETWORK("Сеть и Cloudflare Relay"),
    AI("Локальный Volt AI"),
    UPDATES("Обновления")
}

@Composable
fun SettingsScreen(
    config: AppThemeConfig,
    nickname: String,
    serverName: String,
    lanIp: String,
    lanPort: Int,
    fingerprintEmojis: String,
    relayState: RelayConnectionState,
    storage: ChatStorage? = null,
    onIdentityChange: (String, String) -> Unit,
    onConfigChange: (AppThemeConfig) -> Unit,
    onBack: () -> Unit
) {
    var section by remember { mutableStateOf(SettingsSection.ROOT) }
    val context = LocalContext.current

    BackHandler(enabled = section != SettingsSection.ROOT) {
        section = SettingsSection.ROOT
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (section == SettingsSection.ROOT) onBack() else section = SettingsSection.ROOT
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
            }
            AnimatedContent(
                targetState = section.title,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "settingsTitle"
            ) { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val stiffness = (260f / config.animationSpeed).coerceIn(140f, 450f)
                val sp = spring<IntOffset>(dampingRatio = 0.86f, stiffness = stiffness)
                if (targetState != SettingsSection.ROOT) {
                    (slideInHorizontally(sp) { it } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(sp) { -it / 4 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(sp) { -it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(sp) { it } + fadeOut(tween(180)))
                }
            },
            label = "settingsNav"
        ) { current ->
            when (current) {
                SettingsSection.ROOT -> SettingsRootList(
                    nickname = nickname,
                    serverName = serverName,
                    relayState = relayState,
                    onSelect = { section = it }
                )

                SettingsSection.APPEARANCE -> AppearanceSettings(config, onConfigChange)
                SettingsSection.CHATS -> ChatBehaviorSettings(config, onConfigChange)
                SettingsSection.NOTIFICATIONS -> NotificationSettings(config, onConfigChange)
                SettingsSection.PRIVACY -> PrivacySettings(config, fingerprintEmojis, onConfigChange)
                SettingsSection.STORAGE -> StorageSettings(config, storage, onConfigChange)
                SettingsSection.NETWORK -> NetworkSettings(config, nickname, serverName, lanIp, lanPort, relayState, onIdentityChange, onConfigChange)
                SettingsSection.AI -> AiSettings(config, onConfigChange)
                SettingsSection.UPDATES -> UpdatesSettings(context)
            }
        }
    }
}

@Composable
private fun SettingsRootList(
    nickname: String,
    serverName: String,
    relayState: RelayConnectionState,
    onSelect: (SettingsSection) -> Unit
) {
    // Каскад снизу вверх: нижние категории выплывают первыми, профиль — последним
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 8, stepDelayMs = 42L) {
            AppSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(SettingsSection.NETWORK) },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nickname, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Узел: $serverName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(relayState.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        }

        AppSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column {
                BottomUpCascadeItem(indexFromBottom = 7, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Palette, "Оформление", "Material You, градиенты, блюр, шрифт", Color(0xFF3B82F6)) { onSelect(SettingsSection.APPEARANCE) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 6, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Tune, "Настройки чатов", "Анимации, AirDrop, ландшафт, жесты", Color(0xFF10B981)) { onSelect(SettingsSection.CHATS) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 5, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Notifications, "Уведомления и звуки", "Пуши и приватный предпросмотр", Color(0xFFF59E0B)) { onSelect(SettingsSection.NOTIFICATIONS) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 4, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Security, "Конфиденциальность", "Защита от скриншотов, ключи E2EE", Color(0xFFEF4444)) { onSelect(SettingsSection.PRIVACY) }
                }
            }
        }

        AppSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column {
                BottomUpCascadeItem(indexFromBottom = 3, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Storage, "Данные и память", "Размер файлов, очистка кэша, Загрузки", Color(0xFF8B5CF6)) { onSelect(SettingsSection.STORAGE) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 2, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.Cloud, "Сеть и Cloudflare Relay", "Облако, профиль, локальный IP и порт", Color(0xFF06B6D4)) { onSelect(SettingsSection.NETWORK) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 1, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.AutoAwesome, "Локальный Volt AI", "Системный промпт и команды управления", Color(0xFFEC4899)) { onSelect(SettingsSection.AI) }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                BottomUpCascadeItem(indexFromBottom = 0, stepDelayMs = 42L) {
                    SettingsMenuRow(Icons.Rounded.SystemUpdate, "Обновления", "Volt Messenger v${BuildConfig.VERSION_NAME}", Color(0xFF6366F1)) { onSelect(SettingsSection.UPDATES) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AppearanceSettings(config: AppThemeConfig, onConfigChange: (AppThemeConfig) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(chatWallpaperBrush(config.wallpaperStyle, scheme))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(config.bubbleRadius.dp),
                        color = scheme.surfaceContainerHigh
                    ) {
                        Text(
                            "Привет! Как тебе новый Material You?",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(RoundedCornerShape(config.bubbleRadius.dp))
                            .background(outgoingBubbleBrush(config.bubbleGradient, scheme))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "Огонь! И градиент, и блюр плавные ⚡",
                            color = outgoingBubbleTextColor(config.bubbleGradient, scheme),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 3) {
            SectionCard("Тема и палитра Material You") {
                ChipRow(
                    options = listOf("Системная", "Светлая", "Тёмная"),
                    selected = config.themeMode,
                    onSelect = { onConfigChange(config.copy(themeMode = it)) }
                )
                Spacer(Modifier.height(8.dp))
                ChipRow(
                    options = listOf("Material You", "Индиго", "Изумруд", "Аметист", "Закат"),
                    selected = config.accentPreset,
                    onSelect = { onConfigChange(config.copy(accentPreset = it)) }
                )
            }
        }

        BottomUpCascadeItem(indexFromBottom = 2) {
            SectionCard("Градиент пузырей и фон чата") {
                Text("Градиент исходящих сообщений", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                ChipRow(
                    options = listOf("Плоский", "Акцент", "Океан", "Закат", "Изумруд", "Аметист"),
                    selected = config.bubbleGradient,
                    onSelect = { onConfigChange(config.copy(bubbleGradient = it)) }
                )
                Spacer(Modifier.height(8.dp))
                Text("Фон переписки", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                ChipRow(
                    options = listOf("Чистый", "Мягкий", "Аврора", "Глубина"),
                    selected = config.wallpaperStyle,
                    onSelect = { onConfigChange(config.copy(wallpaperStyle = it)) }
                )
                Spacer(Modifier.height(8.dp))
                Text("Скругление пузырей: ${config.bubbleRadius} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = config.bubbleRadius.toFloat(),
                    onValueChange = { onConfigChange(config.copy(bubbleRadius = it.toInt())) },
                    valueRange = 8f..28f
                )
            }
        }

        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Размытие (Blur) и стекло") {
                ToggleRow("Прозрачность и Blur-эффекты", "Полупрозрачные панели и размытие фона", config.blurEnabled) {
                    onConfigChange(config.copy(blurEnabled = it))
                }
                AnimatedVisibility(visible = config.blurEnabled, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column {
                        Text("Сила размытия: ${(config.blurIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = config.blurIntensity,
                            onValueChange = { onConfigChange(config.copy(blurIntensity = it)) },
                            valueRange = 0.2f..1.0f
                        )
                    }
                }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Типографика и шрифт") {
                ChipRow(
                    options = listOf("Системный", "Sans", "Моно", "Serif"),
                    selected = config.fontFamilyPreset,
                    onSelect = { onConfigChange(config.copy(fontFamilyPreset = it)) }
                )
                Spacer(Modifier.height(8.dp))
                Text("Размер шрифта: ${(config.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = config.fontScale,
                    onValueChange = { onConfigChange(config.copy(fontScale = it)) },
                    valueRange = 0.85f..1.25f
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ChatBehaviorSettings(config: AppThemeConfig, onConfigChange: (AppThemeConfig) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 2) {
            SectionCard("Анимации и физика") {
                Text("Плавность анимаций: ${String.format(Locale.US, "%.2fx", config.animationSpeed)}", style = MaterialTheme.typography.bodySmall)
                Text("Больше — длиннее и мягче переходы (каскады, AirDrop, свайп-переворот)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = config.animationSpeed,
                    onValueChange = { onConfigChange(config.copy(animationSpeed = it)) },
                    valueRange = 0.65f..1.45f
                )
                ToggleRow("AirDrop-эффект (файлы и звонки)", "Световая волна, 3D-погружение и блюр", config.airdropEffectEnabled) {
                    onConfigChange(config.copy(airdropEffectEnabled = it))
                }
                ToggleRow("Тактильный отклик (Haptics)", "Виброотклик при свайпах и отправке", config.hapticsEnabled) {
                    onConfigChange(config.copy(hapticsEnabled = it))
                }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Горизонтальный режим (Split-View)") {
                Text("Масштаб интерфейса: ${(config.compactLandscapeScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                Text("В горизонтальном режиме сделай свайп слева направо, чтобы перенести список чатов на правую сторону.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = config.compactLandscapeScale,
                    onValueChange = { onConfigChange(config.copy(compactLandscapeScale = it)) },
                    valueRange = 0.76f..0.96f
                )
            }
        }

        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Удобство переписки") {
                ToggleRow("Крупные эмодзи", "Увеличивать одиночные смайлы", config.largeEmoji) {
                    onConfigChange(config.copy(largeEmoji = it))
                }
                ToggleRow("Отправка по клавише Enter", "Удобно с внешней клавиатурой", config.sendByEnter) {
                    onConfigChange(config.copy(sendByEnter = it))
                }
            }
        }
    }
}

@Composable
private fun NotificationSettings(config: AppThemeConfig, onConfigChange: (AppThemeConfig) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Уведомления в шторке") {
                ToggleRow("Показывать уведомления", "Приходят, когда Volt Messenger свёрнут", config.notificationsEnabled) {
                    onConfigChange(config.copy(notificationsEnabled = it))
                }
                ToggleRow("Скрывать текст сообщений", "В шторке будет только «Новое сообщение»", config.privateNotifications) {
                    onConfigChange(config.copy(privateNotifications = it))
                }
            }
        }
    }
}

@Composable
private fun PrivacySettings(
    config: AppThemeConfig,
    fingerprintEmojis: String,
    onConfigChange: (AppThemeConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Защита экрана") {
                ToggleRow("Запретить скриншоты и запись экрана", "Включает системный FLAG_SECURE", config.blockScreenshots) {
                    onConfigChange(config.copy(blockScreenshots = it))
                }
            }
        }
        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Сквозное шифрование (E2EE)") {
                Text("Все сообщения, голосовые, файлы и звонки шифруются AES-256-GCM.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("Отпечаток твоего устройства:", style = MaterialTheme.typography.labelMedium)
                Text(fingerprintEmojis, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun StorageSettings(
    config: AppThemeConfig,
    storage: ChatStorage?,
    onConfigChange: (AppThemeConfig) -> Unit
) {
    val context = LocalContext.current
    var attBytes by remember { mutableLongStateOf(0L) }
    var cacheBytes by remember { mutableLongStateOf(0L) }

    fun refresh() {
        storage?.getStorageStats()?.let { (a, c) -> attBytes = a; cacheBytes = c }
    }
    LaunchedEffect(Unit) { refresh() }

    fun fmt(bytes: Long): String = when {
        bytes < 1024L -> "$bytes Б"
        bytes < 1024L * 1024L -> "${bytes / 1024L} КБ"
        else -> String.format(Locale.US, "%.2f МБ", bytes / (1024.0 * 1024.0))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Использование памяти") {
                Text("Принятые файлы и голосовые: ${fmt(attBytes)}", style = MaterialTheme.typography.bodyMedium)
                Text("Временный кэш и обновления: ${fmt(cacheBytes)}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val freed = storage?.clearCache() ?: 0L
                        refresh()
                        Toast.makeText(context, "Очищено: ${fmt(freed)}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Очистить кэш")
                }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Файлы") {
                ToggleRow("Автосохранение в «Загрузки»", "Копировать принятые файлы в Downloads/VoltMessenger", config.autoExportDownloads) {
                    onConfigChange(config.copy(autoExportDownloads = it))
                }
            }
        }
    }
}

@Composable
private fun NetworkSettings(
    config: AppThemeConfig,
    nickname: String,
    serverName: String,
    lanIp: String,
    lanPort: Int,
    relayState: RelayConnectionState,
    onIdentityChange: (String, String) -> Unit,
    onConfigChange: (AppThemeConfig) -> Unit
) {
    val context = LocalContext.current
    var nickText by remember(nickname) { mutableStateOf(nickname) }
    var srvText by remember(serverName) { mutableStateOf(serverName) }
    var relayUrlText by remember(config.relayUrl) { mutableStateOf(config.relayUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 2) {
            SectionCard("Твой профиль и узел") {
                OutlinedTextField(value = nickText, onValueChange = { nickText = it }, label = { Text("Никнейм") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = srvText, onValueChange = { srvText = it }, label = { Text("Имя узла (сервера)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onIdentityChange(nickText.ifBlank { nickname }, srvText.ifBlank { serverName })
                        Toast.makeText(context, "Профиль обновлён", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сохранить профиль") }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Cloudflare Relay (Интернет)") {
                Text("Статус: ${relayState.title}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                ToggleRow("Облачный релей", "Работа через мобильный интернет и разные Wi-Fi", config.relayEnabled) {
                    onConfigChange(config.copy(relayEnabled = it))
                }
                OutlinedTextField(value = relayUrlText, onValueChange = { relayUrlText = it }, label = { Text("WebSocket URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onConfigChange(config.copy(relayUrl = relayUrlText.trim().ifBlank { DEFAULT_RELAY_URL })) }, modifier = Modifier.weight(1f)) {
                        Text("Применить")
                    }
                    OutlinedButton(onClick = { relayUrlText = DEFAULT_RELAY_URL; onConfigChange(config.copy(relayUrl = DEFAULT_RELAY_URL)) }) {
                        Text("Сброс")
                    }
                }
            }
        }

        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Локальная сеть (LAN P2P)") {
                Text("IP-адрес устройства: $lanIp", style = MaterialTheme.typography.bodyMedium)
                Text("Порт TCP: $lanPort", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AiSettings(config: AppThemeConfig, onConfigChange: (AppThemeConfig) -> Unit) {
    var prompt by remember(config.aiSystemPrompt) { mutableStateOf(config.aiSystemPrompt) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Управление через Volt AI") {
                ToggleRow("Команды управления приложением", "Смена темы, ника, создание групп и каналов текстом", config.aiControlEnabled) {
                    onConfigChange(config.copy(aiControlEnabled = it))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Системный промпт") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onConfigChange(config.copy(aiSystemPrompt = prompt.trim().ifBlank { DEFAULT_AI_SYSTEM_PROMPT })) }, modifier = Modifier.weight(1f)) {
                        Text("Сохранить")
                    }
                    OutlinedButton(onClick = { prompt = DEFAULT_AI_SYSTEM_PROMPT; onConfigChange(config.copy(aiSystemPrompt = DEFAULT_AI_SYSTEM_PROMPT)) }) {
                        Text("По умолчанию")
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatesSettings(context: android.content.Context) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    var statusTitle by remember { mutableStateOf("Volt Messenger") }
    var statusSubtitle by remember { mutableStateOf("Нажми, чтобы проверить новые сборки на GitHub") }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var isUpToDate by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Главная Hero-карточка обновлений
        BottomUpCascadeItem(indexFromBottom = 2) {
            AppSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    scheme.primaryContainer.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PulsingUpdateEmblem(
                            isChecking = isChecking,
                            isDownloading = isDownloading,
                            isUpToDate = isUpToDate
                        )

                        AnimatedContent(
                            targetState = statusTitle,
                            transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(140)) },
                            label = "updTitle"
                        ) { t ->
                            Text(
                                text = t,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    "v${BuildConfig.VERSION_NAME} • build ${BuildConfig.VERSION_CODE}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        // Красивая анимация проверки / скачивания
                        AnimatedVisibility(
                            visible = isChecking || isDownloading,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedDownloadProgressBar(
                                    progress = progress,
                                    isIndeterminate = isChecking || (isDownloading && progress <= 0.02f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        if (isChecking) "Связь с GitHub Releases..." else "Загрузка APK-пакета...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                    if (isDownloading) {
                                        Text(
                                            "${(progress * 100).toInt().coerceIn(0, 100)}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        val newer = release?.takeIf { it.isNewer }
                        if (newer != null) {
                            Button(
                                enabled = !isChecking && !isDownloading,
                                onClick = {
                                    isDownloading = true
                                    progress = 0.02f
                                    statusTitle = "Скачивание ${newer.versionName}"
                                    statusSubtitle = "Подпись совпадает — обновится поверх без потери чатов"
                                    scope.launch {
                                        val dl = UpdateManager.downloadApk(context, newer.downloadUrl) { progress = it }
                                        isDownloading = false
                                        dl.onSuccess { file ->
                                            progress = 1f
                                            statusTitle = "Готово к установке!"
                                            statusSubtitle = "Открываю системный установщик..."
                                            UpdateManager.installApk(context, file)
                                        }.onFailure { e ->
                                            statusTitle = "Сбой загрузки"
                                            statusSubtitle = e.message ?: "Проверь интернет или VPN"
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Скачать и установить ${newer.versionName}", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            enabled = !isChecking && !isDownloading,
                            onClick = {
                                isChecking = true
                                isUpToDate = false
                                statusTitle = "Проверяю обновления..."
                                statusSubtitle = "Ищу последний релиз Volt Messenger"
                                scope.launch {
                                    val res = UpdateManager.checkLatestRelease()
                                    isChecking = false
                                    res.onSuccess { info ->
                                        release = info
                                        if (info.isNewer) {
                                            isUpToDate = false
                                            statusTitle = "Доступна ${info.versionName}"
                                            statusSubtitle = "Новая сборка готова к загрузке"
                                        } else {
                                            isUpToDate = true
                                            statusTitle = "Установлена последняя версия"
                                            statusSubtitle = "Обновлений пока нет (${info.versionName})"
                                        }
                                    }.onFailure { e ->
                                        isUpToDate = false
                                        statusTitle = "Не удалось проверить"
                                        statusSubtitle = e.message ?: "Ошибка сети"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Проверить обновления")
                        }
                    }
                }
            }
        }

        // Информационные карточки (каскад снизу вверх)
        BottomUpCascadeItem(indexFromBottom = 1) {
            SectionCard("Что нового в ветке v1.1") {
                Text("• Каскадные анимации снизу вверх в чатах, архиве и настройках", style = MaterialTheme.typography.bodySmall)
                Text("• Эффект AirDrop сверху вниз при входящих звонках и приглашениях", style = MaterialTheme.typography.bodySmall)
                Text("• Встроенное окно Volt AI и компактное полупрозрачное меню сообщений", style = MaterialTheme.typography.bodySmall)
                Text("• Видеозвонки, стримы, доска рисования и права администратора", style = MaterialTheme.typography.bodySmall)
            }
        }

        BottomUpCascadeItem(indexFromBottom = 0) {
            SectionCard("Канал сборок VOLTAGE") {
                Text("Источник: GitHub Releases (автоподпись PKCS12)", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                Text("Все чаты, настройки и файлы сохраняются при обновлении.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    AppSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { idx, label ->
            FilterChip(
                selected = selected == idx,
                onClick = { onSelect(idx) },
                label = { Text(label) }
            )
        }
    }
}
