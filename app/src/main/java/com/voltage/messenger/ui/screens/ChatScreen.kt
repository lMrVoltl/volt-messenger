package com.voltage.messenger.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.voltage.messenger.core.ai.AiChatMessage
import com.voltage.messenger.core.ai.VoltAiAssistant
import com.voltage.messenger.core.ai.VoltAiClient
import com.voltage.messenger.core.ai.VoltAiStatus
import com.voltage.messenger.core.media.VoicePlaybackState
import com.voltage.messenger.model.AttachmentInfo
import com.voltage.messenger.model.ChatMessage
import com.voltage.messenger.model.ChatRoom
import com.voltage.messenger.model.ChatType
import com.voltage.messenger.model.PollData
import com.voltage.messenger.model.ReplyPreview
import com.voltage.messenger.ui.theme.AppSurface
import com.voltage.messenger.ui.theme.BottomUpCascadeItem
import com.voltage.messenger.ui.theme.LocalThemeConfig
import com.voltage.messenger.ui.theme.chatWallpaperBrush
import com.voltage.messenger.ui.theme.outgoingBubbleBrush
import com.voltage.messenger.ui.theme.outgoingBubbleTextColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    chat: ChatRoom,
    messages: List<ChatMessage>,
    pinnedMessageId: String?,
    aiStatus: VoltAiStatus,
    isAiGenerating: Boolean,
    voicePlayback: VoicePlaybackState,
    aiSystemPrompt: String,
    showBackButton: Boolean = true,
    isFloatingWindow: Boolean = false,
    onOpenInFloatingWindow: (() -> Unit)? = null,
    airdropTriggerTick: Int = 0,
    availableForwardChats: List<ChatRoom> = emptyList(),
    onBack: () -> Unit,
    onPickAttachmentMeta: (Uri) -> AttachmentInfo?,
    onStartVoiceRecord: () -> Boolean,
    onStopVoiceRecord: (Boolean) -> AttachmentInfo?,
    onToggleVoicePlay: (String, String) -> Unit,
    onSeekVoice: (String, Float) -> Unit,
    onPinMessage: (String?) -> Unit,
    onSendPoll: (PollData) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onStartAudioCall: () -> Unit,
    isArchived: Boolean = false,
    onToggleArchive: (() -> Unit)? = null,
    onStartVideoStudio: ((Boolean) -> Unit)? = null,
    onSendMessage: (String, ReplyPreview?, AttachmentInfo?) -> Unit,
    onStopAi: () -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onOpenVoltAi: () -> Unit,
    onEditMessage: (ChatMessage, String) -> Unit = { _, _ -> },
    onForwardMessage: (ChatMessage, String) -> Unit = { _, _ -> },
    onAskAiAboutMessage: (ChatMessage) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val cfg = LocalThemeConfig.current
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var inputText by remember(chat.id) { mutableStateOf("") }
    var pendingReply by remember(chat.id) { mutableStateOf<ReplyPreview?>(null) }
    var editingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var pendingAttachment by remember(chat.id) { mutableStateOf<AttachmentInfo?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }

    var isSearchOpen by remember(chat.id) { mutableStateOf(false) }
    var searchQuery by remember(chat.id) { mutableStateOf("") }

    // Компактное меню выделенных сообщений + мультивыбор
    var menuMessages by remember(chat.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var menuAnchorYPx by remember(chat.id) { mutableFloatStateOf(0f) }
    val multiSelectedIds = remember(chat.id) { mutableStateListOf<String>() }
    val isMultiSelectMode = multiSelectedIds.isNotEmpty()

    // Встроенное окно Volt AI прямо поверх текущего чата (как в Telegram)
    var aiPopupTargets by remember(chat.id) { mutableStateOf<List<ChatMessage>?>(null) }
    var aiPopupAnswer by remember(chat.id) { mutableStateOf("") }
    var aiPopupLoading by remember(chat.id) { mutableStateOf(false) }
    var aiPopupQuestion by remember(chat.id) { mutableStateOf("") }
    var aiPopupJob by remember(chat.id) { mutableStateOf<Job?>(null) }

    var forwardSources by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var showPollDialog by remember { mutableStateOf(false) }
    var fullScreenImagePath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(chat.id) {
        onDispose { aiPopupJob?.cancel() }
    }

    fun startInlineAiQuery(targets: List<ChatMessage>, instruction: String) {
        aiPopupJob?.cancel()
        aiPopupTargets = targets
        aiPopupAnswer = ""
        aiPopupLoading = true

        val combinedQuote = targets.joinToString("\n") { m ->
            val body = m.text.ifBlank { m.attachment?.name ?: m.poll?.question ?: "вложение" }
            "${m.senderName}: «$body»"
        }
        val firstImagePath = targets.firstOrNull { it.attachment?.isImage == true && !it.attachment.localPath.isNullOrEmpty() }
            ?.attachment?.localPath

        val prompt = "$instruction\n\n$combinedQuote"
        aiPopupJob = scope.launch {
            val buffer = StringBuilder()
            var lastUi = 0L
            VoltAiClient.streamCompletion(
                history = listOf(AiChatMessage("user", prompt, firstImagePath)),
                systemPrompt = aiSystemPrompt
            ).catch { e ->
                buffer.append("Нет связи с сервером Volt AI (${e.message ?: "выключен"}). Включи локальный сервер в приложении Volt AI.")
                aiPopupAnswer = buffer.toString()
            }.collect { chunk ->
                buffer.append(chunk)
                val now = System.currentTimeMillis()
                if (now - lastUi >= 35L) {
                    aiPopupAnswer = buffer.toString()
                    lastUi = now
                }
            }
            aiPopupAnswer = VoltAiAssistant.parseResponse(buffer.toString()).cleanText.ifBlank { "Нет ответа от модели." }
            aiPopupLoading = false
        }
    }

    // AirDrop-анимация срабатывает при ЗАВЕРШЕНИИ передачи файла
    var lastPlayedAirdropTick by remember(chat.id) { mutableIntStateOf(airdropTriggerTick) }
    val airdropProgress = remember { Animatable(1f) }

    LaunchedEffect(airdropTriggerTick) {
        if (airdropTriggerTick > lastPlayedAirdropTick) {
            lastPlayedAirdropTick = airdropTriggerTick
            if (cfg.airdropEffectEnabled) {
                if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                airdropProgress.snapTo(0f)
                launch {
                    delay((210 * cfg.animationSpeed).toLong().coerceIn(120L, 350L))
                    if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                airdropProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = (1180 * cfg.animationSpeed).toInt().coerceIn(720, 1800),
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    val filteredMessages = remember(messages, searchQuery, isSearchOpen) {
        if (!isSearchOpen || searchQuery.isBlank()) messages
        else messages.filter {
            it.text.contains(searchQuery, ignoreCase = true) ||
                it.attachment?.name?.contains(searchQuery, ignoreCase = true) == true
        }
    }

    LaunchedEffect(filteredMessages.size, chat.id) {
        if (filteredMessages.isNotEmpty() && !isSearchOpen) {
            listState.animateScrollToItem(filteredMessages.lastIndex)
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onPickAttachmentMeta(uri)?.let { pendingAttachment = it }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isRecordingVoice = onStartVoiceRecord()
        } else {
            Toast.makeText(context, "Нужен доступ к микрофону", Toast.LENGTH_SHORT).show()
        }
    }

    val canWrite = chat.type != ChatType.CHANNEL_LAN || chat.isChannelOwner

    fun triggerSend() {
        val trimmed = inputText.trim()
        val editTarget = editingMessage
        if (editTarget != null) {
            if (trimmed.isNotEmpty()) {
                onEditMessage(editTarget, trimmed)
            }
            editingMessage = null
            inputText = ""
            return
        }
        val att = pendingAttachment
        if (trimmed.isEmpty() && att == null) return
        onSendMessage(trimmed, pendingReply, att)
        inputText = ""
        pendingReply = null
        pendingAttachment = null
    }

    val airdropActive = airdropProgress.value < 0.999f && cfg.airdropEffectEnabled
    val pWave = airdropProgress.value
    val depthCurve = if (airdropActive) {
        when {
            pWave < 0.24f -> sin((pWave / 0.24f) * (PI / 2.0)).toFloat()
            pWave < 0.72f -> {
                val t = (pWave - 0.24f) / 0.48f
                ((cos(t * PI) * 0.5 + 0.5).toFloat() * 1.14f - 0.14f)
            }
            else -> {
                val t = (pWave - 0.72f) / 0.28f
                -0.14f * (1f - t)
            }
        }
    } else 0f

    val isOverlayOpen = menuMessages.isNotEmpty() || aiPopupTargets != null
    val modalBlurDp = if (cfg.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when {
            fullScreenImagePath != null -> (14f * cfg.blurIntensity).dp
            isOverlayOpen || forwardSources.isNotEmpty() || showPollDialog -> (9f * cfg.blurIntensity).dp
            airdropActive && depthCurve > 0.02f -> (11f * depthCurve * cfg.blurIntensity).dp
            else -> 0.dp
        }
    } else 0.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenHeightPx = with(density) { maxHeight.toPx() }

        // Основной контент чата (размывается при открытии меню, а выделенные сообщения рисуются поверх без размытия)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sc = 1f - 0.082f * depthCurve
                    scaleX = sc
                    scaleY = sc
                    rotationX = 4.5f * depthCurve.coerceAtLeast(0f)
                    cameraDistance = 14f * density.density
                }
                .then(if (modalBlurDp > 0.dp) Modifier.blur(modalBlurDp) else Modifier)
                .background(chatWallpaperBrush(cfg.wallpaperStyle, scheme))
                .then(if (isFloatingWindow) Modifier else Modifier.statusBarsPadding().navigationBarsPadding().imePadding())
        ) {
            // Шапка чата (или панель мультивыбора)
            if (!isFloatingWindow) {
                AppSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                    color = scheme.surfaceContainer
                ) {
                    when {
                        isMultiSelectMode -> {
                            val selectedList = messages.filter { it.id in multiSelectedIds }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { multiSelectedIds.clear() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Снять выделение")
                                }
                                Text(
                                    "Выбрано: ${selectedList.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (chat.type != ChatType.AI) {
                                    IconButton(onClick = {
                                        if (selectedList.isNotEmpty()) {
                                            multiSelectedIds.clear()
                                            startInlineAiQuery(selectedList, "Поясни или кратко ответь по этим сообщениям:")
                                        }
                                    }) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Спросить у Volt AI", tint = scheme.primary)
                                    }
                                }
                                IconButton(onClick = {
                                    if (selectedList.isNotEmpty()) {
                                        menuAnchorYPx = screenHeightPx * 0.34f
                                        menuMessages = selectedList
                                    }
                                }) {
                                    Icon(Icons.Rounded.SelectAll, contentDescription = "Действия")
                                }
                                IconButton(onClick = {
                                    selectedList.forEach { onDeleteMessage(it) }
                                    multiSelectedIds.clear()
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = scheme.error)
                                }
                            }
                        }

                        isSearchOpen -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { isSearchOpen = false; searchQuery = "" }) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Закрыть поиск")
                                }
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Поиск по чату...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                                    }
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showBackButton) {
                                    IconButton(onClick = onBack) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                                    }
                                } else {
                                    Spacer(Modifier.width(12.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chat.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (chat.type == ChatType.AI) {
                                            if (isAiGenerating) "Volt AI печатает..." else when (aiStatus) {
                                                VoltAiStatus.READY -> "Локальный ИИ готов"
                                                VoltAiStatus.CHECKING -> "Проверка Volt AI..."
                                                VoltAiStatus.SERVER_OFFLINE -> "Сервер Volt AI выключен"
                                                else -> "Volt AI"
                                            }
                                        } else chat.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chat.isOnline) scheme.primary else scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (onOpenInFloatingWindow != null) {
                                    IconButton(onClick = onOpenInFloatingWindow) {
                                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "В плавающем окне")
                                    }
                                }
                                IconButton(onClick = { isSearchOpen = true }) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Поиск")
                                }
                                if (onStartVideoStudio != null && chat.type != ChatType.AI) {
                                    val isStreamDefault = chat.type == ChatType.CHANNEL_LAN
                                    IconButton(onClick = { onStartVideoStudio(isStreamDefault) }) {
                                        Icon(
                                            if (isStreamDefault) Icons.Rounded.LiveTv else Icons.Rounded.Videocam,
                                            contentDescription = if (isStreamDefault) "Начать стрим" else "Видеозвонок"
                                        )
                                    }
                                }
                                if (chat.type == ChatType.LOCAL_LAN && chat.peerHost != null) {
                                    IconButton(onClick = onStartAudioCall) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Аудиозвонок")
                                    }
                                }
                                if (onToggleArchive != null) {
                                    IconButton(onClick = onToggleArchive) {
                                        Icon(
                                            if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            contentDescription = if (isArchived) "Из архива" else "В архив"
                                        )
                                    }
                                }
                                if (chat.type == ChatType.AI) {
                                    IconButton(onClick = onOpenVoltAi) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Открыть Volt AI")
                                    }
                                }
                                if (canWrite && chat.type != ChatType.AI) {
                                    IconButton(onClick = { showPollDialog = true }) {
                                        Icon(Icons.Rounded.Poll, contentDescription = "Опрос")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Закреплённое сообщение
            val pinnedMsg = remember(messages, pinnedMessageId) { messages.firstOrNull { it.id == pinnedMessageId } }
            AnimatedVisibility(visible = pinnedMsg != null) {
                pinnedMsg?.let { pm ->
                    AppSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .clickable {
                                val idx = filteredMessages.indexOfFirst { it.id == pm.id }
                                if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Закреплено • ${pm.senderName}", style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                                Text(pm.text.ifBlank { pm.attachment?.name ?: pm.poll?.question ?: "Сообщение" }, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onPinMessage(null) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Открепить", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Лента сообщений
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredMessages, key = { _, it -> it.id }) { idx, msg ->
                    val isSelected = msg.id in multiSelectedIds
                    val isHighlightedInMenu = menuMessages.any { it.id == msg.id }
                    val fromBottom = (filteredMessages.lastIndex - idx).coerceAtLeast(0)
                    BottomUpCascadeItem(
                        indexFromBottom = fromBottom,
                        stepDelayMs = 34L,
                        travelPx = 46f,
                        animKey = msg.id,
                        modifier = Modifier.animateItem()
                    ) {
                    SwipeableMessageBubble(
                        message = msg,
                        maxBubbleWidthDp = if (isFloatingWindow) 205 else 300,
                        showSenderName = !msg.isFromMe && (chat.type == ChatType.GROUP_LAN || chat.type == ChatType.CHANNEL_LAN),
                        voicePlayback = voicePlayback,
                        isMultiSelectMode = isMultiSelectMode,
                        isSelected = isSelected,
                        isDimmedDuplicate = isHighlightedInMenu,
                        onTap = { anchorY ->
                            if (isMultiSelectMode) {
                                if (isSelected) multiSelectedIds.remove(msg.id) else multiSelectedIds.add(msg.id)
                            } else {
                                menuAnchorYPx = anchorY
                                menuMessages = listOf(msg)
                            }
                        },
                        onLongTap = { anchorY ->
                            if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (msg.id !in multiSelectedIds) multiSelectedIds.add(msg.id)
                            menuAnchorYPx = anchorY
                        },
                        onSwipeReply = {
                            if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingMessage = null
                            pendingReply = ReplyPreview(msg.senderName, msg.text.ifBlank { msg.attachment?.name ?: "Вложение" })
                        },
                        onToggleVoicePlay = onToggleVoicePlay,
                        onSeekVoice = onSeekVoice,
                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                        onToggleReaction = { emoji -> onToggleReaction(msg, emoji) },
                        onOpenImage = { path -> fullScreenImagePath = path },
                        onOpenFile = { att -> openAttachmentFile(context, att) }
                    )
                    }
                }
            }

            // Нижняя панель ввода
            if (canWrite) {
                AppSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    color = scheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        val bannerTitle = when {
                            editingMessage != null -> "Редактирование"
                            pendingReply != null -> "Ответ: ${pendingReply?.senderName}"
                            pendingAttachment != null -> "Файл: ${pendingAttachment?.name} (${pendingAttachment?.formattedSize()})"
                            else -> null
                        }
                        val bannerBody = when {
                            editingMessage != null -> editingMessage?.text.orEmpty()
                            pendingReply != null -> pendingReply?.text.orEmpty()
                            pendingAttachment != null -> "Готово к отправке"
                            else -> null
                        }
                        AnimatedVisibility(visible = bannerTitle != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        if (bannerTitle != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(scheme.primaryContainer.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bannerTitle, style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                                    if (!bannerBody.isNullOrBlank()) {
                                        Text(bannerBody, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(
                                    onClick = { editingMessage = null; pendingReply = null; pendingAttachment = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Отмена", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        }

                        if (isRecordingVoice) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { onStopVoiceRecord(true); isRecordingVoice = false }) {
                                    Text("Отмена", color = scheme.error)
                                }
                                Text("🎤 Запись голосового...", color = scheme.primary, fontWeight = FontWeight.Medium)
                                IconButton(onClick = {
                                    val voiceAtt = onStopVoiceRecord(false)
                                    isRecordingVoice = false
                                    if (voiceAtt != null) {
                                        onSendMessage("", pendingReply, voiceAtt)
                                        pendingReply = null
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить голосовое", tint = scheme.primary)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = "Прикрепить")
                                }

                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    placeholder = { Text(if (editingMessage != null) "Изменить сообщение..." else "Сообщение...") },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onPreviewKeyEvent { ev ->
                                            if (cfg.sendByEnter && ev.key == Key.Enter && ev.type == KeyEventType.KeyUp) {
                                                triggerSend()
                                                true
                                            } else false
                                        }
                                )

                                Spacer(Modifier.width(4.dp))

                                val actionMode = when {
                                    isAiGenerating && chat.type == ChatType.AI -> 0
                                    editingMessage != null -> 1
                                    inputText.isNotBlank() || pendingAttachment != null -> 2
                                    else -> 3
                                }
                                AnimatedContent(
                                    targetState = actionMode,
                                    transitionSpec = {
                                        (scaleIn(spring(dampingRatio = 0.72f, stiffness = 460f), initialScale = 0.65f) + fadeIn(tween(140))) togetherWith
                                            (scaleOut(tween(110), targetScale = 0.65f) + fadeOut(tween(110)))
                                    },
                                    label = "sendMicSwitch"
                                ) { mode ->
                                    when (mode) {
                                        0 -> IconButton(onClick = onStopAi) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Стоп", tint = scheme.error)
                                        }
                                        1 -> IconButton(onClick = { triggerSend() }) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Сохранить", tint = scheme.primary)
                                        }
                                        2 -> IconButton(onClick = { triggerSend() }) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить", tint = scheme.primary)
                                        }
                                        else -> IconButton(onClick = {
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                                isRecordingVoice = onStartVoiceRecord()
                                            } else {
                                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Mic, contentDescription = "Голосовое")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Компактное полупрозрачное меню возле выделенного/выделенных сообщений (сами сообщения БЕЗ размытия)
        AnimatedVisibility(
            visible = menuMessages.isNotEmpty(),
            enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.84f, stiffness = 420f), initialScale = 0.92f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.94f)
        ) {
            val activeMsgs = menuMessages
            if (activeMsgs.isNotEmpty()) {
                val single = activeMsgs.singleOrNull()
                val alignEnd = activeMsgs.last().isFromMe
                val topAnchorDp = with(density) {
                    (menuAnchorYPx - 110f).coerceIn(48f, (screenHeightPx * 0.42f).coerceAtLeast(60f)).toDp()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { menuMessages = emptyList() }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = topAnchorDp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Компактная полоска реакций (для одного сообщения)
                        if (single != null) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = scheme.surfaceContainerHigh.copy(alpha = 0.76f),
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                                shadowElevation = 10.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf("❤️", "🔥", "👍", "😂", "😮", "😢").forEach { emoji ->
                                        Text(
                                            text = emoji,
                                            fontSize = 21.sp,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    onToggleReaction(single, emoji)
                                                    menuMessages = emptyList()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Чёткие, НЕРАЗМЫТЫЕ выделенные сообщения прямо поверх размытого фона
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
                        ) {
                            activeMsgs.takeLast(3).forEach { m ->
                                MessageBubbleBody(
                                    message = m,
                                    maxBubbleWidthDp = if (isFloatingWindow) 205 else 290,
                                    showSenderName = !m.isFromMe && (chat.type == ChatType.GROUP_LAN || chat.type == ChatType.CHANNEL_LAN),
                                    voicePlayback = voicePlayback,
                                    onToggleVoicePlay = onToggleVoicePlay,
                                    onSeekVoice = onSeekVoice,
                                    onVotePoll = { onVotePoll(m, it) },
                                    onOpenImage = { fullScreenImagePath = it; menuMessages = emptyList() },
                                    onOpenFile = { openAttachmentFile(context, it); menuMessages = emptyList() }
                                )
                            }
                            if (activeMsgs.size > 3) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = scheme.primaryContainer.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        "+ ещё ${activeMsgs.size - 3} сообщ.",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Компактное полупрозрачное меню действий (как в Telegram)
                        Surface(
                            modifier = Modifier.width(232.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                            shadowElevation = 14.dp
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                if (single != null) {
                                    CompactMenuRow(Icons.AutoMirrored.Rounded.Reply, "Ответить") {
                                        editingMessage = null
                                        pendingReply = ReplyPreview(single.senderName, single.text.ifBlank { single.attachment?.name ?: "Вложение" })
                                        menuMessages = emptyList()
                                    }
                                    CompactMenuRow(Icons.Rounded.SelectAll, "Выбрать") {
                                        if (single.id !in multiSelectedIds) multiSelectedIds.add(single.id)
                                        menuMessages = emptyList()
                                    }
                                    if (single.isFromMe && single.text.isNotBlank() && single.poll == null) {
                                        CompactMenuRow(Icons.Rounded.Edit, "Редактировать") {
                                            pendingReply = null
                                            editingMessage = single
                                            inputText = single.text
                                            menuMessages = emptyList()
                                        }
                                    }
                                }
                                if (availableForwardChats.isNotEmpty()) {
                                    CompactMenuRow(Icons.AutoMirrored.Rounded.Forward, "Переслать") {
                                        forwardSources = activeMsgs
                                        menuMessages = emptyList()
                                        multiSelectedIds.clear()
                                    }
                                }
                                val copyable = activeMsgs.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.joinToString("\n")
                                if (copyable.isNotBlank()) {
                                    CompactMenuRow(Icons.Rounded.ContentCopy, "Копировать") {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Volt", copyable))
                                        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                                        menuMessages = emptyList()
                                        multiSelectedIds.clear()
                                    }
                                }
                                if (single != null) {
                                    CompactMenuRow(Icons.Rounded.PushPin, if (pinnedMessageId == single.id) "Открепить" else "Закрепить") {
                                        onPinMessage(if (pinnedMessageId == single.id) null else single.id)
                                        menuMessages = emptyList()
                                    }
                                }
                                if (chat.type != ChatType.AI && activeMsgs.any { it.text.isNotBlank() || it.attachment?.isImage == true }) {
                                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 2.dp))
                                    CompactMenuRow(Icons.Rounded.AutoAwesome, "Спросить у Volt AI", tint = scheme.primary) {
                                        val targets = activeMsgs
                                        menuMessages = emptyList()
                                        multiSelectedIds.clear()
                                        startInlineAiQuery(targets, "Поясни или кратко ответь на это сообщение:")
                                    }
                                }
                                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 2.dp))
                                CompactMenuRow(Icons.Rounded.Delete, "Удалить", tint = scheme.error) {
                                    activeMsgs.forEach { onDeleteMessage(it) }
                                    menuMessages = emptyList()
                                    multiSelectedIds.clear()
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        // Встроенное окно Volt AI прямо поверх текущего чата (как в Telegram)
        AnimatedVisibility(
            visible = aiPopupTargets != null,
            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.84f, stiffness = 360f), initialScale = 0.92f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f)
        ) {
            val targets = aiPopupTargets
            if (targets != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            aiPopupJob?.cancel()
                            aiPopupTargets = null
                            aiPopupLoading = false
                        }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .heightIn(max = 520.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        shape = RoundedCornerShape(24.dp),
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)),
                        shadowElevation = 18.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Заголовок окна ИИ
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (aiPopupLoading) "Volt AI думает..." else "Volt AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (aiPopupLoading) {
                                    IconButton(
                                        onClick = { aiPopupJob?.cancel(); aiPopupLoading = false },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Стоп", tint = scheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        aiPopupJob?.cancel()
                                        aiPopupTargets = null
                                        aiPopupLoading = false
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", modifier = Modifier.size(18.dp))
                                }
                            }

                            // Цитата выбранного сообщения (чётко без размытия)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = scheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    val title = if (targets.size == 1) targets[0].senderName else "Сообщений: ${targets.size}"
                                    Text(title, style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        targets.joinToString(" • ") { it.text.ifBlank { it.attachment?.name ?: "вложение" } },
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Быстрые действия
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Пояснить" to "Поясни простыми словами смысл этого сообщения:",
                                    "Перевести" to "Переведи на русский язык:",
                                    "Кратко" to "Перескажи максимально кратко суть:",
                                    "Придумать ответ" to "Напиши короткий естественный вариант ответа на это сообщение:"
                                ).forEach { (label, prompt) ->
                                    AssistChip(
                                        onClick = { startInlineAiQuery(targets, prompt) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            if (aiPopupLoading && aiPopupAnswer.isEmpty()) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            // Потоковый ответ ИИ
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .heightIn(min = 72.dp, max = 230.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(scheme.surface.copy(alpha = 0.72f))
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = aiPopupAnswer.ifBlank { "Генерирую ответ..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurface
                                )
                            }

                            // Свой вопрос по сообщению
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = aiPopupQuestion,
                                    onValueChange = { aiPopupQuestion = it },
                                    placeholder = { Text("Свой вопрос...", style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        val q = aiPopupQuestion.trim()
                                        if (q.isNotEmpty()) {
                                            aiPopupQuestion = ""
                                            startInlineAiQuery(targets, q)
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Спросить", tint = scheme.primary)
                                }
                            }

                            // Кнопки результата
                            if (aiPopupAnswer.isNotBlank() && !aiPopupLoading) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Volt AI", aiPopupAnswer))
                                        Toast.makeText(context, "Ответ скопирован", Toast.LENGTH_SHORT).show()
                                    }) { Text("Копировать") }
                                    if (canWrite) {
                                        TextButton(onClick = {
                                            inputText = aiPopupAnswer
                                            aiPopupTargets = null
                                        }) { Text("В поле ввода") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Глубокий AirDrop-эффект (3-слойная световая волна + верхний импульс + свечение граней)
        if (airdropActive) {
            val p = airdropProgress.value
            val primaryColor = scheme.primary
            val tertiaryColor = scheme.tertiary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = Offset(size.width * 0.5f, size.height * 0.04f)
                val maxRadius = size.height * 1.45f
                val r1 = maxRadius * p
                val r2 = maxRadius * (p - 0.11f).coerceAtLeast(0f)
                val r3 = maxRadius * (p - 0.22f).coerceAtLeast(0f)
                val fade = (1f - p).coerceIn(0f, 1f)
                val rise = (p / 0.14f).coerceIn(0f, 1f)
                val alpha = fade * rise

                val coreRadius = (size.width * (0.45f + 0.75f * p)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f * alpha),
                            primaryColor.copy(alpha = 0.52f * alpha),
                            tertiaryColor.copy(alpha = 0.24f * alpha),
                            Color.Transparent
                        ),
                        center = origin,
                        radius = coreRadius
                    ),
                    radius = coreRadius,
                    center = origin
                )

                val borderAlpha = (depthCurve.coerceAtLeast(0f) * 0.55f).coerceIn(0f, 0.55f)
                if (borderAlpha > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = borderAlpha),
                                Color.Transparent,
                                tertiaryColor.copy(alpha = borderAlpha * 0.55f)
                            )
                        )
                    )
                }

                if (r1 > 1f) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.32f * alpha),
                        radius = r1,
                        center = origin,
                        style = Stroke(width = (32f * fade + 6f).dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f * alpha),
                        radius = r1,
                        center = origin,
                        style = Stroke(width = (4.5f * fade + 1.2f).dp.toPx())
                    )
                }
                if (r2 > 1f) {
                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.55f * alpha),
                        radius = r2,
                        center = origin,
                        style = Stroke(width = (12f * fade + 2f).dp.toPx())
                    )
                }
                if (r3 > 1f) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.38f * alpha),
                        radius = r3,
                        center = origin,
                        style = Stroke(width = (6f * fade + 1f).dp.toPx())
                    )
                }
            }
        }

        // Полноэкранный просмотр фото с зумом
        AnimatedVisibility(
            visible = fullScreenImagePath != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            fullScreenImagePath?.let { path ->
                FullscreenImageViewer(path = path, onDismiss = { fullScreenImagePath = null })
            }
        }
    }

    // Диалог пересылки
    if (forwardSources.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { forwardSources = emptyList() },
            title = { Text(if (forwardSources.size == 1) "Переслать в чат" else "Переслать (${forwardSources.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableForwardChats.take(12).forEach { target ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    forwardSources.forEach { src -> onForwardMessage(src, target.id) }
                                    forwardSources = emptyList()
                                    Toast.makeText(context, "Переслано в ${target.title}", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceContainerHigh
                        ) {
                            Text(target.title, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { forwardSources = emptyList() }) { Text("Закрыть") } }
        )
    }

    // Диалог создания опроса
    if (showPollDialog) {
        PollCreateDialog(
            onDismiss = { showPollDialog = false },
            onCreate = { poll ->
                onSendPoll(poll)
                showPollDialog = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableMessageBubble(
    message: ChatMessage,
    maxBubbleWidthDp: Int = 300,
    showSenderName: Boolean,
    voicePlayback: VoicePlaybackState,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    isDimmedDuplicate: Boolean,
    onTap: (Float) -> Unit,
    onLongTap: (Float) -> Unit,
    onSwipeReply: () -> Unit,
    onToggleVoicePlay: (String, String) -> Unit,
    onSeekVoice: (String, Float) -> Unit,
    onVotePoll: (Int) -> Unit,
    onToggleReaction: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenFile: (AttachmentInfo) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var rawDrag by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(260f) }
    val animOffset by animateFloatAsState(
        targetValue = rawDrag,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "swipeReply"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> lastY = coords.positionInRoot().y }
            .graphicsLayer { alpha = if (isDimmedDuplicate) 0.15f else 1f }
            .then(
                if (isSelected) Modifier.clip(RoundedCornerShape(16.dp)).background(scheme.primary.copy(alpha = 0.14f)).padding(vertical = 2.dp)
                else Modifier
            )
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (rawDrag <= -110f) onSwipeReply()
                        rawDrag = 0f
                    },
                    onDragCancel = { rawDrag = 0f },
                    onHorizontalDrag = { _, delta ->
                        rawDrag = (rawDrag + delta).coerceIn(-160f, 0f)
                    }
                )
            }
    ) {
        if (animOffset < -20f) {
            Icon(
                Icons.AutoMirrored.Rounded.Reply,
                contentDescription = null,
                tint = scheme.primary.copy(alpha = (-animOffset / 120f).coerceIn(0f, 1f)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animOffset.roundToInt(), 0) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectMode) {
                Icon(
                    if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(22.dp)
                        .clickable { onTap(lastY) }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start
            ) {
                Box(
                    modifier = Modifier.combinedClickable(
                        onClick = { onTap(lastY) },
                        onLongClick = { onLongTap(lastY) }
                    )
                ) {
                    MessageBubbleBody(
                        message = message,
                        maxBubbleWidthDp = maxBubbleWidthDp,
                        showSenderName = showSenderName,
                        voicePlayback = voicePlayback,
                        onToggleVoicePlay = onToggleVoicePlay,
                        onSeekVoice = onSeekVoice,
                        onVotePoll = onVotePoll,
                        onOpenImage = onOpenImage,
                        onOpenFile = onOpenFile
                    )
                }

                if (message.reactions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        message.reactions.forEach { (emoji, count) ->
                            val mine = emoji in message.myReactions
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (mine) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                modifier = Modifier.clickable { onToggleReaction(emoji) }
                            ) {
                                Text(
                                    "$emoji $count",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubbleBody(
    message: ChatMessage,
    maxBubbleWidthDp: Int,
    showSenderName: Boolean,
    voicePlayback: VoicePlaybackState,
    onToggleVoicePlay: (String, String) -> Unit,
    onSeekVoice: (String, Float) -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenFile: (AttachmentInfo) -> Unit
) {
    val cfg = LocalThemeConfig.current
    val scheme = MaterialTheme.colorScheme
    val bubbleShape = RoundedCornerShape(
        topStart = cfg.bubbleRadius.dp,
        topEnd = cfg.bubbleRadius.dp,
        bottomStart = if (message.isFromMe) cfg.bubbleRadius.dp else 6.dp,
        bottomEnd = if (message.isFromMe) 6.dp else cfg.bubbleRadius.dp
    )
    val textColor = if (message.isFromMe) outgoingBubbleTextColor(cfg.bubbleGradient, scheme) else scheme.onSurface

    Box(
        modifier = Modifier
            .widthIn(min = 76.dp, max = maxBubbleWidthDp.dp)
            .clip(bubbleShape)
            .then(
                if (message.isFromMe) Modifier.background(outgoingBubbleBrush(cfg.bubbleGradient, scheme))
                else Modifier.background(scheme.surfaceContainerHigh.copy(alpha = if (cfg.blurEnabled) 0.92f else 1f))
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showSenderName) {
                Text(message.senderName, style = MaterialTheme.typography.labelMedium, color = scheme.primary, fontWeight = FontWeight.SemiBold)
            }
            message.forwardedFrom?.let { fwd ->
                Text("Переслано от $fwd", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.78f), fontStyle = FontStyle.Italic)
            }
            message.replyTo?.let { rep ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(textColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Column {
                        Text(rep.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = textColor)
                        Text(rep.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = textColor.copy(alpha = 0.85f))
                    }
                }
            }

            message.attachment?.let { att ->
                when {
                    att.isImage && att.localPath.isNotEmpty() -> {
                        val bmp by produceState<ImageBitmap?>(null, att.localPath) {
                            value = withContext(Dispatchers.IO) { decodeScaledBitmap(att.localPath, 900) }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp!!,
                                contentDescription = att.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 240.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenImage(att.localPath) }
                            )
                        } else {
                            FileRowCard(att, textColor) { onOpenFile(att) }
                        }
                    }
                    att.isVoice -> {
                        val isActive = voicePlayback.activeMessageId == message.id
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { if (att.localPath.isNotEmpty()) onToggleVoicePlay(message.id, att.localPath) }) {
                                Icon(
                                    if (isActive && voicePlayback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Воспроизвести",
                                    tint = textColor
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Slider(
                                    value = if (isActive) voicePlayback.progress else 0f,
                                    onValueChange = { if (isActive) onSeekVoice(message.id, it) }
                                )
                                Text("🎤 ${att.formattedDuration()}", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
                            }
                        }
                    }
                    else -> FileRowCard(att, textColor) { onOpenFile(att) }
                }
            }

            message.transferProgress?.let { prog ->
                LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                val speed = message.transferSpeedMbps?.let { String.format(Locale.US, " • %.1f МБ/с", it) }.orEmpty()
                Text("${(prog * 100).toInt()}%$speed", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
            }

            message.poll?.let { poll ->
                Text("📊 ${poll.question}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = textColor)
                poll.options.forEachIndexed { idx, opt ->
                    val cnt = poll.votes[idx] ?: 0
                    val pct = if (poll.totalVotes > 0) (cnt * 100 / poll.totalVotes) else 0
                    val chosen = idx in poll.myVotes
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVotePoll(idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = textColor.copy(alpha = if (chosen) 0.24f else 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (chosen) "✓ $opt" else opt, style = MaterialTheme.typography.bodySmall, color = textColor)
                            Text("$pct%", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.85f))
                        }
                    }
                }
                Text("Голосов: ${poll.totalVotes}", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.72f))
            }

            if (message.text.isNotBlank()) {
                val isSingleEmoji = cfg.largeEmoji && message.text.length <= 4 && message.text.none { it.isLetterOrDigit() }
                if (isSingleEmoji) {
                    Text(message.text, fontSize = 36.sp)
                } else {
                    Text(
                        text = buildFormattedText(message.text, textColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }

            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (message.isEncrypted) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(11.dp), tint = textColor.copy(alpha = 0.65f))
                }
                if (message.isEdited) {
                    Text("изм.", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.68f))
                }
                Text(message.timeLabel, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.72f))
                if (message.isFromMe) {
                    Icon(
                        if (message.isRead) Icons.Rounded.DoneAll else Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = textColor.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FileRowCard(att: AttachmentInfo, textColor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(textColor.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.InsertDriveFile, contentDescription = null, tint = textColor)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(att.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = textColor)
            Text(att.formattedSize(), style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun FullscreenImageViewer(path: String, onDismiss: () -> Unit) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { decodeScaledBitmap(path, 2048) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 4f)
                    offset = if (scale > 1f) offset + pan else Offset.Zero
                }
            }
    ) {
        bmp?.let { img ->
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
        }
    }
}

@Composable
private fun PollCreateDialog(onDismiss: () -> Unit, onCreate: (PollData) -> Unit) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var multiple by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Создать опрос") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Вопрос") }, singleLine = true)
                options.forEachIndexed { idx, value ->
                    OutlinedTextField(value = value, onValueChange = { options[idx] = it }, label = { Text("Вариант ${idx + 1}") }, singleLine = true)
                }
                if (options.size < 5) {
                    TextButton(onClick = { options.add("") }) { Text("+ Добавить вариант") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = multiple, onCheckedChange = { multiple = it })
                    Text("Несколько ответов")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
                if (question.isNotBlank() && cleanOpts.size >= 2) {
                    onCreate(PollData(question.trim(), cleanOpts, allowsMultiple = multiple))
                }
            }) { Text("Отправить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun buildFormattedText(raw: String, baseColor: Color): AnnotatedString = buildAnnotatedString {
    val regex = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|`(.+?)`""")
    var lastIdx = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIdx) append(raw.substring(lastIdx, match.range.first))
        when {
            match.groups[1] != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groups[1]!!.value) }
            match.groups[2] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groups[2]!!.value) }
            match.groups[3] != null -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = baseColor.copy(alpha = 0.14f))) { append(match.groups[3]!!.value) }
        }
        lastIdx = match.range.last + 1
    }
    if (lastIdx < raw.length) append(raw.substring(lastIdx))
}

private fun decodeScaledBitmap(path: String, maxDim: Int): ImageBitmap? {
    return try {
        val f = File(path)
        if (!f.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
    } catch (_: Exception) { null }
}

private fun openAttachmentFile(context: Context, att: AttachmentInfo) {
    try {
        val f = if (att.localPath.isNotEmpty()) File(att.localPath) else null
        val uri = when {
            f != null && f.exists() -> FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            !att.uriString.isNullOrBlank() -> Uri.parse(att.uriString)
            else -> null
        }
        if (uri == null) {
            Toast.makeText(context, "Файл ещё не загружен", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, att.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Нет приложения для открытия файла", Toast.LENGTH_SHORT).show()
    }
}
