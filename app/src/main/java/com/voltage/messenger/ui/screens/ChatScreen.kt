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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.voltage.messenger.core.ai.VoltAiStatus
import com.voltage.messenger.core.media.VoicePlaybackState
import com.voltage.messenger.model.AttachmentInfo
import com.voltage.messenger.model.ChatMessage
import com.voltage.messenger.model.ChatRoom
import com.voltage.messenger.model.ChatType
import com.voltage.messenger.model.PollData
import com.voltage.messenger.model.ReplyPreview
import com.voltage.messenger.ui.theme.AppSurface
import com.voltage.messenger.ui.theme.LocalThemeConfig
import com.voltage.messenger.ui.theme.chatWallpaperBrush
import com.voltage.messenger.ui.theme.outgoingBubbleBrush
import com.voltage.messenger.ui.theme.outgoingBubbleTextColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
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

    var inputText by remember(chat.id) { mutableStateOf("") }
    var pendingReply by remember(chat.id) { mutableStateOf<ReplyPreview?>(null) }
    var editingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var pendingAttachment by remember(chat.id) { mutableStateOf<AttachmentInfo?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }

    var isSearchOpen by remember(chat.id) { mutableStateOf(false) }
    var searchQuery by remember(chat.id) { mutableStateOf("") }

    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardSource by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var fullScreenImagePath by remember { mutableStateOf<String?>(null) }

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
                    kotlinx.coroutines.delay((210 * cfg.animationSpeed).toLong().coerceIn(120L, 350L))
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
                ((kotlin.math.cos(t * PI) * 0.5 + 0.5).toFloat() * 1.14f - 0.14f)
            }
            else -> {
                val t = (pWave - 0.72f) / 0.28f
                -0.14f * (1f - t)
            }
        }
    } else 0f

    val modalBlurDp = if (cfg.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when {
            fullScreenImagePath != null -> (14f * cfg.blurIntensity).dp
            selectedMessage != null || forwardSource != null || showPollDialog -> (8f * cfg.blurIntensity).dp
            airdropActive && depthCurve > 0.02f -> (11f * depthCurve * cfg.blurIntensity).dp
            else -> 0.dp
        }
    } else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sc = 1f - 0.082f * depthCurve
                    scaleX = sc
                    scaleY = sc
                    rotationX = 4.5f * depthCurve.coerceAtLeast(0f)
                    cameraDistance = 14f * density
                }
                .then(if (modalBlurDp > 0.dp) Modifier.blur(modalBlurDp) else Modifier)
                .background(chatWallpaperBrush(cfg.wallpaperStyle, scheme))
                .then(if (isFloatingWindow) Modifier else Modifier.statusBarsPadding().navigationBarsPadding().imePadding())
        ) {
            // Шапка чата (Frosted Material You)
            if (!isFloatingWindow) {
            AppSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                color = scheme.surfaceContainer
            ) {
                if (isSearchOpen) {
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
                } else {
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
                                    if (isAiGenerating) "Volt AI печатает..." else when (aiStatus) { VoltAiStatus.READY -> "Локальный сервер готов"; VoltAiStatus.CHECKING -> "Проверка Volt AI..."; VoltAiStatus.SERVER_OFFLINE -> "Сервер выключен"; else -> "Volt AI не установлен" }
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
                items(filteredMessages, key = { it.id }) { msg ->
                    SwipeableMessageBubble(
                        message = msg,
                        maxBubbleWidthDp = if (isFloatingWindow) 205 else 300,
                        showSenderName = !msg.isFromMe && (chat.type == ChatType.GROUP_LAN || chat.type == ChatType.CHANNEL_LAN),
                        voicePlayback = voicePlayback,
                        onTap = { selectedMessage = msg },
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

            // Нижняя панель ввода
            if (canWrite) {
                AppSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    color = scheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        // Панель ответа / редактирования / вложения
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

                                when {
                                    isAiGenerating && chat.type == ChatType.AI -> {
                                        IconButton(onClick = onStopAi) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Стоп", tint = scheme.error)
                                        }
                                    }
                                    inputText.isNotBlank() || pendingAttachment != null || editingMessage != null -> {
                                        IconButton(onClick = { triggerSend() }) {
                                            Icon(
                                                if (editingMessage != null) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Отправить",
                                                tint = scheme.primary
                                            )
                                        }
                                    }
                                    else -> {
                                        IconButton(onClick = {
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

                // 1. Яркое световое ядро у верхнего края (как NameDrop / AirDrop)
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

                // 2. Свечение граней экрана на пике погружения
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

                // 3. Три расходящихся световых кольца с ореолом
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

    // Нижнее меню действий с сообщением
    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("❤️", "🔥", "👍", "😂", "😮", "😢").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 26.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(msg, emoji)
                                    selectedMessage = null
                                }
                                .padding(8.dp)
                        )
                    }
                }
                ActionSheetRow(Icons.AutoMirrored.Rounded.Reply, "Ответить") {
                    editingMessage = null
                    pendingReply = ReplyPreview(msg.senderName, msg.text.ifBlank { msg.attachment?.name ?: "Вложение" })
                    selectedMessage = null
                }
                if (msg.isFromMe && msg.text.isNotBlank() && msg.poll == null) {
                    ActionSheetRow(Icons.Rounded.Edit, "Редактировать") {
                        pendingReply = null
                        editingMessage = msg
                        inputText = msg.text
                        selectedMessage = null
                    }
                }
                if (availableForwardChats.isNotEmpty()) {
                    ActionSheetRow(Icons.AutoMirrored.Rounded.Forward, "Переслать") {
                        forwardSource = msg
                        selectedMessage = null
                    }
                }
                if (msg.text.isNotBlank()) {
                    ActionSheetRow(Icons.Rounded.ContentCopy, "Копировать текст") {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Volt", msg.text))
                        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                        selectedMessage = null
                    }
                }
                ActionSheetRow(Icons.Rounded.PushPin, if (pinnedMessageId == msg.id) "Открепить" else "Закрепить") {
                    onPinMessage(if (pinnedMessageId == msg.id) null else msg.id)
                    selectedMessage = null
                }
                if (chat.type != ChatType.AI && msg.text.isNotBlank()) {
                    ActionSheetRow(Icons.Rounded.AutoAwesome, "Спросить у Volt AI") {
                        onAskAiAboutMessage(msg)
                        selectedMessage = null
                    }
                }
                ActionSheetRow(Icons.Rounded.Delete, "Удалить", tint = scheme.error) {
                    onDeleteMessage(msg)
                    selectedMessage = null
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Диалог пересылки
    forwardSource?.let { src ->
        AlertDialog(
            onDismissRequest = { forwardSource = null },
            title = { Text("Переслать в чат") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableForwardChats.take(12).forEach { target ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onForwardMessage(src, target.id)
                                    forwardSource = null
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
            confirmButton = { TextButton(onClick = { forwardSource = null }) { Text("Закрыть") } }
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

@Composable
private fun SwipeableMessageBubble(
    message: ChatMessage,
    maxBubbleWidthDp: Int = 300,
    showSenderName: Boolean,
    voicePlayback: VoicePlaybackState,
    onTap: () -> Unit,
    onSwipeReply: () -> Unit,
    onToggleVoicePlay: (String, String) -> Unit,
    onSeekVoice: (String, Float) -> Unit,
    onVotePoll: (Int) -> Unit,
    onToggleReaction: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenFile: (AttachmentInfo) -> Unit
) {
    val cfg = LocalThemeConfig.current
    val scheme = MaterialTheme.colorScheme
    var rawDrag by remember { mutableFloatStateOf(0f) }
    val animOffset by animateFloatAsState(
        targetValue = rawDrag,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "swipeReply"
    )

    val bubbleShape = RoundedCornerShape(
        topStart = cfg.bubbleRadius.dp,
        topEnd = cfg.bubbleRadius.dp,
        bottomStart = if (message.isFromMe) cfg.bubbleRadius.dp else 6.dp,
        bottomEnd = if (message.isFromMe) 6.dp else cfg.bubbleRadius.dp
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (rawDrag <= -110f) onSwipeReply()
                        rawDrag = 0f
                    },
                    onDragCancel = { rawDrag = 0f },
                    onHorizontalDrag = { _, delta ->
                        val next = (rawDrag + delta).coerceIn(-160f, 0f)
                        rawDrag = next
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animOffset.roundToInt(), 0) },
            horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start
        ) {
            val textColor = if (message.isFromMe) outgoingBubbleTextColor(cfg.bubbleGradient, scheme) else scheme.onSurface

            Box(
                modifier = Modifier
                    .widthIn(min = 76.dp, max = maxBubbleWidthDp.dp)
                    .clip(bubbleShape)
                    .then(
                        if (message.isFromMe) Modifier.background(outgoingBubbleBrush(cfg.bubbleGradient, scheme))
                        else Modifier.background(scheme.surfaceContainerHigh.copy(alpha = if (cfg.blurEnabled) 0.90f else 1f))
                    )
                    .clickable(onClick = onTap)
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

                    // Вложение (фото / голосовое / файл)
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

                    // Прогресс передачи файла
                    message.transferProgress?.let { prog ->
                        LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                        val speed = message.transferSpeedMbps?.let { String.format(Locale.US, " • %.1f МБ/с", it) }.orEmpty()
                        Text("${(prog * 100).toInt()}%$speed", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
                    }

                    // Опрос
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

                    // Текст сообщения с форматированием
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

                    // Время, шифрование, изм., галочки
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

            // Реакции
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
private fun ActionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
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
