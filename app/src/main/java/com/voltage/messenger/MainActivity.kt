package com.voltage.messenger

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voltage.messenger.core.ai.AiAppAction
import com.voltage.messenger.core.ai.AiChatMessage
import com.voltage.messenger.core.ai.VoltAiAssistant
import com.voltage.messenger.core.ai.VoltAiClient
import com.voltage.messenger.core.ai.VoltAiStatus
import com.voltage.messenger.core.media.VOLT_STUDIO_SIGNAL_PREFIX
import com.voltage.messenger.core.media.VideoStudioManager
import com.voltage.messenger.core.media.VoiceAudioManager
import com.voltage.messenger.core.network.IncomingLanEvent
import com.voltage.messenger.core.network.LanMessenger
import com.voltage.messenger.core.network.NotificationHelper
import com.voltage.messenger.core.network.RelayClient
import com.voltage.messenger.core.network.RelayConnectionState
import com.voltage.messenger.core.storage.ChatStorage
import com.voltage.messenger.model.AppThemeConfig
import com.voltage.messenger.model.AttachmentInfo
import com.voltage.messenger.model.CallStatus
import com.voltage.messenger.model.ChannelMeta
import com.voltage.messenger.model.ChatMessage
import com.voltage.messenger.model.ChatRoom
import com.voltage.messenger.model.ChatType
import com.voltage.messenger.model.ReplyPreview
import com.voltage.messenger.ui.screens.CallOverlay
import com.voltage.messenger.ui.screens.ChatListScreen
import com.voltage.messenger.ui.screens.ChatScreen
import com.voltage.messenger.ui.screens.ArchiveBannerBar
import com.voltage.messenger.ui.screens.ArchiveScreen
import com.voltage.messenger.ui.screens.FloatingChatWindow
import com.voltage.messenger.ui.screens.IncomingStudioBanner
import com.voltage.messenger.ui.screens.VideoStudioScreen
import com.voltage.messenger.ui.screens.SettingsScreen
import com.voltage.messenger.ui.theme.TopDownIncomingWaveOverlay
import com.voltage.messenger.ui.theme.VoltMessengerTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val CHAT_ID_SAVED = "saved_messages"
private const val CHAT_ID_AI = "volt_ai_local"
private const val GROUP_ID_ROOM_ALL = "room_all"

private val VOLT_AI_GUIDE_TEXT = """
📘 Как пользоваться локальным ИИ (Volt AI)

1. Настройка в приложении Volt AI:
• Установи приложение Volt AI и скачай хотя бы одну языковую модель (или прими файл .gguf от друга прямо здесь — он сам сохранится в папку VoltModels).
• Загрузи модель в память и включи локальный сервер в настройках Volt AI.

2. Возможности в Volt Messenger:
• Пиши вопросы или прикрепляй фото (скрепка).
• Управляй приложением текстом: напиши «измени ник на ...», «включи светлую тему», «создай канал ...» или «открой настройки».
• В любом другом чате нажми на сообщение → «Спросить у Volt AI».

💡 Напиши слово «инструкция», чтобы открыть эту памятку снова.
""".trimIndent()

private sealed interface AppRoute {
    data object List : AppRoute
    data class Chat(val chatId: String) : AppRoute
    data object Settings : AppRoute
    data object Archive : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        unlockHighRefreshRate()
        setContent {
            val storage = remember { ChatStorage(this) }
            var themeConfig by remember { mutableStateOf(storage.loadThemeConfig()) }

            LaunchedEffect(themeConfig.blockScreenshots) {
                if (themeConfig.blockScreenshots) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            VoltMessengerTheme(config = themeConfig) {
                VoltMessengerApp(
                    storage = storage,
                    themeConfig = themeConfig,
                    onThemeConfigChange = { themeConfig = it; storage.saveThemeConfig(it) }
                )
            }
        }
    }

    private fun unlockHighRefreshRate() {
        try {
            val modes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display?.supportedModes
            else { @Suppress("DEPRECATION") windowManager.defaultDisplay?.supportedModes }
            val maxRate = modes?.maxOfOrNull { it.refreshRate } ?: return
            val lp = window.attributes; lp.preferredRefreshRate = maxRate; window.attributes = lp
        } catch (_: Exception) {}
    }
}

@Composable
fun VoltMessengerApp(
    storage: ChatStorage,
    themeConfig: AppThemeConfig,
    onThemeConfigChange: (AppThemeConfig) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val myShortId = remember { storage.getShortId() }
    val voiceManager = remember { VoiceAudioManager(context) }
    val voicePlayback by voiceManager.playback.collectAsState()

    var nickname by remember { mutableStateOf(storage.getNickname()) }
    var serverName by remember { mutableStateOf(storage.getServerName()) }
    val fingerprint = remember { storage.getKeyFingerprintEmojis() }

    var route by remember { mutableStateOf<AppRoute>(AppRoute.List) }
    var selectedChatId by rememberSaveable { mutableStateOf(CHAT_ID_SAVED) }
    var isListOnRight by rememberSaveable { mutableStateOf(false) }
    var floatingChatId by rememberSaveable { mutableStateOf<String?>(null) }
    var isFloatingMinimized by rememberSaveable { mutableStateOf(false) }

    var isAppInForeground by remember { mutableStateOf(true) }
    var aiStatus by remember { mutableStateOf(VoltAiStatus.CHECKING) }
    var isAiGenerating by remember { mutableStateOf(false) }
    var aiJob by remember { mutableStateOf<Job?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var archivedChats by remember { mutableStateOf(storage.loadArchivedChats()) }
    fun toggleArchiveChat(cid: String) { archivedChats = if (cid in archivedChats) archivedChats - cid else archivedChats + cid; storage.saveArchivedChats(archivedChats) }
    val initialPins = remember { storage.loadPins() }
    var pinnedChats by remember {
        mutableStateOf(if (initialPins.first.isEmpty()) setOf(CHAT_ID_SAVED, CHAT_ID_AI, "grp_$GROUP_ID_ROOM_ALL") else initialPins.first)
    }
    val pinnedMessages = remember { mutableStateMapOf<String, String>().apply { putAll(initialPins.second) } }

    val unreadCounts = remember { mutableStateMapOf<String, Int>() }
    val completedTransferTicks = remember { mutableStateMapOf<String, Int>() }
    fun triggerAirdropFor(chatId: String) { completedTransferTicks[chatId] = (completedTransferTicks[chatId] ?: 0) + 1 }
    val knownPeers = remember { mutableStateMapOf<String, Pair<String, String>>().apply { putAll(storage.loadKnownPeers()) } }
    val knownGroups = remember { mutableStateMapOf<String, String>().apply { put(GROUP_ID_ROOM_ALL, "Общая комната"); putAll(storage.loadKnownGroups()) } }
    val knownChannels = remember { mutableStateMapOf<String, ChannelMeta>().apply { putAll(storage.loadChannels()) } }

    val messagesByChat = remember {
        mutableStateMapOf<String, List<ChatMessage>>().apply {
            storage.loadMessages().forEach { (k, v) -> put(k, v) }
            if (get(CHAT_ID_SAVED).isNullOrEmpty()) {
                put(CHAT_ID_SAVED, listOf(ChatMessage(chatId = CHAT_ID_SAVED, senderName = "Избранное", text = "Личное пространство для заметок, файлов, опросов и голосовых.", isFromMe = false)))
            }
            if (get(CHAT_ID_AI).isNullOrEmpty()) {
                put(CHAT_ID_AI, listOf(ChatMessage(chatId = CHAT_ID_AI, senderName = "Volt AI", text = VOLT_AI_GUIDE_TEXT, isFromMe = false)))
            }
        }
    }

    fun persistAll() { storage.saveMessages(messagesByChat.toMap()) }
    fun persistPins() { storage.savePins(pinnedChats, pinnedMessages.toMap()) }

    fun upsertMessage(chatId: String, msg: ChatMessage, countUnread: Boolean = true, preserveIfExists: Boolean = false) {
        val current = messagesByChat[chatId] ?: emptyList()
        val idx = current.indexOfFirst { it.id == msg.id }
        if (idx >= 0) {
            if (preserveIfExists && msg.transferProgress == null && current[idx].transferProgress == null) return
            val copy = current.toMutableList(); copy[idx] = msg; messagesByChat[chatId] = copy
        } else {
            messagesByChat[chatId] = current + msg
            val activeChat = (route as? AppRoute.Chat)?.chatId
            if (countUnread && activeChat != chatId && (floatingChatId != chatId || isFloatingMinimized) && !msg.isFromMe) unreadCounts[chatId] = (unreadCounts[chatId] ?: 0) + 1
        }
        if (msg.transferProgress == null) persistAll()
    }

    fun applyRemoteReaction(chatId: String, msgId: String, emoji: String, delta: Int) {
        val list = messagesByChat[chatId] ?: return
        messagesByChat[chatId] = list.map { m ->
            if (m.id == msgId) {
                val updated = m.reactions.toMutableMap()
                val next = ((updated[emoji] ?: 0) + delta).coerceAtLeast(0)
                if (next == 0) updated.remove(emoji) else updated[emoji] = next
                m.copy(reactions = updated)
            } else m
        }
        persistAll()
    }

    fun applyRemotePollVote(chatId: String, msgId: String, optionIndex: Int, delta: Int) {
        val list = messagesByChat[chatId] ?: return
        messagesByChat[chatId] = list.map { m ->
            val p = m.poll
            if (m.id == msgId && p != null) {
                val updated = p.votes.toMutableMap()
                val next = ((updated[optionIndex] ?: 0) + delta).coerceAtLeast(0)
                if (next == 0) updated.remove(optionIndex) else updated[optionIndex] = next
                m.copy(poll = p.copy(votes = updated))
            } else m
        }
        persistAll()
    }


    val videoStudioRef = remember { arrayOfNulls<VideoStudioManager>(1) }

    fun handleIncomingNetworkEvent(ev: IncomingLanEvent) {
        scope.launch {
            val chatId = when {
                ev.channelId != null -> {
                    knownChannels[ev.channelId] = ChannelMeta(ev.channelId, ev.channelName ?: knownChannels[ev.channelId]?.title ?: "Канал", ev.channelOwnerId ?: ev.peerId)
                    "ch_${ev.channelId}"
                }
                ev.groupId != null -> {
                    knownGroups[ev.groupId] = ev.groupName ?: knownGroups[ev.groupId] ?: "Группа"
                    "grp_${ev.groupId}"
                }
                else -> {
                    knownPeers[ev.peerId] = ev.senderName to ev.serverName
                    "lan_${ev.peerId}"
                }
            }

            if (ev.text.startsWith(VOLT_STUDIO_SIGNAL_PREFIX)) {
                videoStudioRef[0]?.handleIncomingSignal(ev.peerId, ev.senderName, ev.text)
                return@launch
            }
            when {
                ev.reactionEmoji != null -> applyRemoteReaction(chatId, ev.messageId, ev.reactionEmoji, ev.reactionDelta)
                ev.pollVoteOption != null -> applyRemotePollVote(chatId, ev.messageId, ev.pollVoteOption, ev.pollVoteDelta)
                else -> {
                    upsertMessage(
                        chatId = chatId,
                        msg = ChatMessage(
                            id = ev.messageId, chatId = chatId, senderName = ev.senderName, text = ev.text,
                            isFromMe = false, timestamp = ev.timestamp, attachment = ev.attachment, poll = ev.poll,
                            transferProgress = ev.progress, transferSpeedMbps = ev.speedMbps, isEncrypted = ev.isEncrypted
                        ),
                        preserveIfExists = true
                    )
                    if (ev.attachment != null && ev.progress == null) triggerAirdropFor(chatId)
                    if (!isAppInForeground && ev.progress == null && themeConfig.notificationsEnabled) {
                        val preview = if (themeConfig.privateNotifications) {
                            "Новое сообщение"
                        } else when {
                            ev.poll != null -> "📊 ${ev.poll.question}"
                            ev.attachment?.isVoice == true -> "🎤 Голосовое сообщение"
                            ev.attachment != null -> "📎 ${ev.attachment.name}"
                            else -> ev.text
                        }
                        if (preview.isNotBlank()) {
                            val title = ev.channelName ?: ev.groupName ?: ev.senderName
                            NotificationHelper.showMessage(context, chatId, title, preview)
                        }
                    }
                }
            }
        }
    }

    fun updateMessageText(chatId: String, msgId: String, newText: String, markEdited: Boolean = false) {
        val current = messagesByChat[chatId] ?: return
        messagesByChat[chatId] = current.map {
            if (it.id == msgId) it.copy(text = newText, isEdited = it.isEdited || markEdited) else it
        }
        if (markEdited) persistAll()
    }

    fun updateTransferProgress(chatId: String, msgId: String, progress: Float?, speedMbps: Float?, attachment: AttachmentInfo? = null) {
        val current = messagesByChat[chatId] ?: return
        messagesByChat[chatId] = current.map {
            if (it.id == msgId) it.copy(transferProgress = progress, transferSpeedMbps = speedMbps, attachment = attachment ?: it.attachment) else it
        }
        if (progress == null) persistAll()
    }

    val lanMessenger = remember {
        LanMessenger(context, storage, storage.getDeviceId(), nickname, serverName, onEvent = { handleIncomingNetworkEvent(it) })
    }

    val relayClient = remember {
        RelayClient(context, storage, myShortId, nickname, serverName, onEvent = { handleIncomingNetworkEvent(it) })
    }


    val lanPeers by lanMessenger.peers.collectAsState()
    val isLanActive by lanMessenger.isLanActive.collectAsState()
    val lanPort by lanMessenger.localPort.collectAsState()
    val lanIp by lanMessenger.localIp.collectAsState()
    val callState by lanMessenger.callState.collectAsState()

    val relayState by relayClient.state.collectAsState()
    val relayPeers by relayClient.onlinePeers.collectAsState()

    val videoStudioManager = remember {
        VideoStudioManager(
            context = context,
            myId = myShortId,
            getNickname = { nickname },
            onSendSignal = { targetChatId, explicitPeerId, payload ->
                scope.launch {
                    val sigId = UUID.randomUUID().toString()
                    when {
                        explicitPeerId != null || targetChatId.startsWith("lan_") -> {
                            val pid = explicitPeerId ?: targetChatId.removePrefix("lan_")
                            val peer = lanMessenger.peers.value.firstOrNull { it.id == pid }
                            val sentLan = peer != null && lanMessenger.sendTextMessage(peer, sigId, payload)
                            if (!sentLan && themeConfig.relayEnabled) relayClient.sendDirectText(pid, sigId, payload)
                        }
                        targetChatId.startsWith("grp_") -> {
                            val gid = targetChatId.removePrefix("grp_")
                            val gname = knownGroups[gid] ?: "Группа"
                            lanMessenger.peers.value.forEach { lanMessenger.sendTextMessage(it, sigId, payload, groupId = gid, groupName = gname) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomText(targetChatId, gname, false, sigId, payload)
                        }
                        targetChatId.startsWith("ch_") -> {
                            val cid = targetChatId.removePrefix("ch_")
                            val cname = knownChannels[cid]?.title ?: "Канал"
                            lanMessenger.peers.value.forEach { lanMessenger.sendTextMessage(it, sigId, payload, channelId = cid, channelName = cname) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomText(targetChatId, cname, true, sigId, payload)
                        }
                    }
                }
            }
        ).also { videoStudioRef[0] = it }
    }
    val studioState by videoStudioManager.state.collectAsState()

    LaunchedEffect(themeConfig.relayEnabled, themeConfig.relayUrl) {
        relayClient.configure(themeConfig.relayEnabled, themeConfig.relayUrl, nickname, serverName)
    }

    val acceptCallPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) lanMessenger.acceptIncomingCall()
        else { Toast.makeText(context, "Нужен доступ к микрофону", Toast.LENGTH_SHORT).show(); lanMessenger.declineIncomingCall() }
    }

    DisposableEffect(Unit) {
        lanMessenger.start()
        onDispose { videoStudioManager.destroy(); lanMessenger.destroy(); relayClient.destroy(); voiceManager.destroy() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppInForeground = true
                    scope.launch { aiStatus = VoltAiClient.checkStatus(context) }
                }
                Lifecycle.Event.ON_PAUSE -> isAppInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun updateIdentity(newNick: String, newServer: String) {
        nickname = newNick; serverName = newServer
        storage.setNickname(newNick); storage.setServerName(newServer)
        lanMessenger.updateIdentity(newNick, newServer)
        relayClient.configure(themeConfig.relayEnabled, themeConfig.relayUrl, newNick, newServer)
    }

    val allChats = remember(lanPeers, relayPeers, relayState, unreadCounts.toMap(), aiStatus, messagesByChat.keys.toSet(), knownPeers.toMap(), knownGroups.toMap(), knownChannels.toMap(), pinnedChats) {
        val totalOnlineCount = (lanPeers.map { it.id } + relayPeers.map { it.id }).toSet().size
        val cloudConnected = relayState == RelayConnectionState.CONNECTED

        buildList {
            add(ChatRoom(CHAT_ID_SAVED, "Избранное", "Заметки, файлы и голосовые", ChatType.SAVED, isPinned = CHAT_ID_SAVED in pinnedChats, unreadCount = unreadCounts[CHAT_ID_SAVED] ?: 0, avatarColorIndex = 0))
            add(ChatRoom(CHAT_ID_AI, "Volt AI", "Локальная нейросеть", ChatType.AI, isOnline = aiStatus == VoltAiStatus.READY, isPinned = CHAT_ID_AI in pinnedChats, unreadCount = unreadCounts[CHAT_ID_AI] ?: 0, avatarColorIndex = 1))

            knownGroups.forEach { (gid, gname) ->
                val cid = "grp_$gid"
                val sub = if (cloudConnected) "Облако + LAN • в сети: ${totalOnlineCount + 1}" else "Локальная группа • рядом: ${lanPeers.size + 1}"
                add(ChatRoom(cid, gname, sub, ChatType.GROUP_LAN, isOnline = totalOnlineCount > 0 || cloudConnected, isCloudOnline = cloudConnected, isPinned = cid in pinnedChats, unreadCount = unreadCounts[cid] ?: 0, avatarColorIndex = 2))
            }

            knownChannels.values.forEach { ch ->
                val cid = "ch_${ch.id}"
                val isOwner = ch.ownerId == myShortId
                add(ChatRoom(cid, ch.title, if (isOwner) "Твой канал • вещание" else "Канал", ChatType.CHANNEL_LAN, isOnline = totalOnlineCount > 0 || cloudConnected, isCloudOnline = cloudConnected, isPinned = cid in pinnedChats, unreadCount = unreadCounts[cid] ?: 0, avatarColorIndex = 0, isChannelOwner = isOwner))
            }

            val addedIds = mutableSetOf<String>()
            lanPeers.forEachIndexed { idx, peer ->
                val cid = "lan_${peer.id}"
                addedIds.add(cid)
                val alsoCloud = relayPeers.any { it.id == peer.id }
                add(ChatRoom(cid, peer.nickname, "Wi-Fi • ${peer.serverName}", ChatType.LOCAL_LAN, isOnline = true, isCloudOnline = alsoCloud, isPinned = cid in pinnedChats, unreadCount = unreadCounts[cid] ?: 0, avatarColorIndex = (idx + 2) % 3, peerHost = peer.host, peerPort = peer.port, serverName = peer.serverName))
            }

            relayPeers.forEachIndexed { idx, rPeer ->
                val cid = "lan_${rPeer.id}"
                if (cid !in addedIds) {
                    addedIds.add(cid)
                    add(ChatRoom(cid, rPeer.nickname, "☁️ Облако • онлайн", ChatType.LOCAL_LAN, isOnline = true, isCloudOnline = true, isPinned = cid in pinnedChats, unreadCount = unreadCounts[cid] ?: 0, avatarColorIndex = (idx + 1) % 3, serverName = "☁️ ${rPeer.serverName}"))
                }
            }

            messagesByChat.keys.filter { it.startsWith("lan_") && it !in addedIds }.forEachIndexed { idx, cid ->
                val pid = cid.removePrefix("lan_")
                val meta = knownPeers[pid]
                add(ChatRoom(cid, meta?.first ?: pid, if (cloudConnected) "Офлайн • доставка через облако" else "Не в сети", ChatType.LOCAL_LAN, isOnline = false, isCloudOnline = false, isPinned = cid in pinnedChats, unreadCount = unreadCounts[cid] ?: 0, avatarColorIndex = (idx + 2) % 3, serverName = meta?.second))
            }
        }
    }

    fun executeAiAction(act: AiAppAction): String = when (act) {
        is AiAppAction.SetNickname -> { updateIdentity(act.nickname, serverName); "Ник изменён на «${act.nickname}»" }
        is AiAppAction.SetServerName -> { updateIdentity(nickname, act.serverName); "Сервер переименован в «${act.serverName}»" }
        is AiAppAction.SetThemeMode -> { onThemeConfigChange(themeConfig.copy(themeMode = act.mode)); "Включена ${listOf("системная", "светлая", "тёмная").getOrElse(act.mode) { "" }} тема" }
        is AiAppAction.SetAccentPreset -> { onThemeConfigChange(themeConfig.copy(accentPreset = act.preset)); "Палитра изменена на «${listOf("Material You", "Индиго", "Изумруд", "Аметист", "Закат").getOrElse(act.preset) { "" }}»" }
        is AiAppAction.CreateGroup -> { val gid = UUID.randomUUID().toString().take(8); knownGroups[gid] = act.name; storage.saveKnownGroup(gid, act.name); "Создана группа «${act.name}»" }
        is AiAppAction.CreateChannel -> { val chId = UUID.randomUUID().toString().take(8); val meta = ChannelMeta(chId, act.name, myShortId); knownChannels[chId] = meta; storage.saveChannel(meta); "Создан канал «${act.name}»" }
        is AiAppAction.OpenSettings -> { route = AppRoute.Settings; "Открыл настройки" }
    }

    fun sendToAi(promptText: String, replyTo: ReplyPreview?, attachment: AttachmentInfo?) {
        if (isAiGenerating) return
        val effectiveText = promptText.ifBlank { attachment?.let { "Прикреплён файл: ${it.name}" }.orEmpty() }
        val userMsgId = UUID.randomUUID().toString()
        upsertMessage(CHAT_ID_AI, ChatMessage(id = userMsgId, chatId = CHAT_ID_AI, senderName = nickname, text = promptText, isFromMe = true, replyTo = replyTo, attachment = attachment))

        val normalized = effectiveText.trim().lowercase().trimEnd('!', '.', '?')
        if (normalized == "инструкция" || normalized == "/help" || normalized == "помощь") {
            upsertMessage(CHAT_ID_AI, ChatMessage(chatId = CHAT_ID_AI, senderName = "Volt AI", text = VOLT_AI_GUIDE_TEXT, isFromMe = false))
            return
        }

        val directAction = VoltAiAssistant.detectDirectAction(effectiveText, themeConfig.aiControlEnabled)
        if (directAction != null) {
            val report = executeAiAction(directAction)
            upsertMessage(CHAT_ID_AI, ChatMessage(chatId = CHAT_ID_AI, senderName = "Volt AI", text = "⚡ Готово! $report.", isFromMe = false))
            return
        }

        val replyId = UUID.randomUUID().toString()
        upsertMessage(CHAT_ID_AI, ChatMessage(id = replyId, chatId = CHAT_ID_AI, senderName = "Volt AI", text = "Печатает...", isFromMe = false))
        isAiGenerating = true

        aiJob = scope.launch {
            var readyImagePath: String? = null
            if (attachment != null && attachment.isImage) {
                val localAtt = storage.copyUriToLocal(attachment)
                updateTransferProgress(CHAT_ID_AI, userMsgId, null, null, localAtt)
                readyImagePath = localAtt.localPath
            }

            val compactSystem = VoltAiAssistant.buildSystemPrompt(themeConfig.aiSystemPrompt, nickname, serverName, themeConfig, lanPeers.size + relayPeers.size)
            val history = (messagesByChat[CHAT_ID_AI] ?: emptyList())
                .filter { !it.isMediaDemo && it.id != replyId && it.text != VOLT_AI_GUIDE_TEXT && (it.text.isNotBlank() || it.id == userMsgId) }
                .takeLast(6)
                .map { msg ->
                    AiChatMessage(if (msg.isFromMe) "user" else "assistant", msg.text.ifBlank { "Опиши это изображение." }, if (msg.id == userMsgId) readyImagePath else null)
                }

            val buffer = StringBuilder(); var lastUiUpdate = 0L
            VoltAiClient.streamCompletion(history, compactSystem)
                .catch { e ->
                    buffer.append("Нет связи с сервером Volt AI (${e.message ?: "выключен"}). Включи сервер в приложении Volt AI.")
                    updateMessageText(CHAT_ID_AI, replyId, buffer.toString())
                    aiStatus = VoltAiStatus.SERVER_OFFLINE
                }
                .collect { chunk ->
                    buffer.append(chunk)
                    val now = System.currentTimeMillis()
                    if (now - lastUiUpdate >= 35L) { updateMessageText(CHAT_ID_AI, replyId, buffer.toString()); lastUiUpdate = now }
                }

            updateMessageText(CHAT_ID_AI, replyId, VoltAiAssistant.parseResponse(buffer.toString()).cleanText.ifBlank { "Нет ответа от модели." })
            persistAll()
            isAiGenerating = false
        }
    }

    fun sendToChat(chat: ChatRoom, text: String, reply: ReplyPreview?, attachment: AttachmentInfo?, forwardedFrom: String? = null) {
        when (chat.type) {
            ChatType.AI -> sendToAi(text, reply, attachment)
            ChatType.SAVED -> {
                val msgId = UUID.randomUUID().toString()
                val needsCopy = attachment != null && attachment.localPath.isEmpty()
                upsertMessage(chat.id, ChatMessage(id = msgId, chatId = chat.id, senderName = nickname, text = text, isFromMe = true, replyTo = reply, attachment = attachment, transferProgress = if (needsCopy) 0f else null, forwardedFrom = forwardedFrom))
                if (needsCopy && attachment != null) {
                    scope.launch {
                        val ready = storage.copyUriToLocalWithProgress(attachment) { p, mbps ->
                            scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) }
                        }
                        updateTransferProgress(chat.id, msgId, null, null, ready)
                        triggerAirdropFor(chat.id)
                    }
                } else if (attachment != null) {
                    triggerAirdropFor(chat.id)
                }
            }
            ChatType.LOCAL_LAN -> {
                val pid = chat.id.removePrefix("lan_")
                val lanPeer = lanPeers.firstOrNull { it.id == pid }
                val msgId = UUID.randomUUID().toString()
                upsertMessage(chat.id, ChatMessage(id = msgId, chatId = chat.id, senderName = nickname, text = text, isFromMe = true, replyTo = reply, attachment = attachment, transferProgress = if (attachment != null) 0f else null, isEncrypted = true, forwardedFrom = forwardedFrom))
                scope.launch {
                    if (attachment != null) {
                        val readyAtt = if (attachment.localPath.isEmpty() && attachment.isImage) storage.copyUriToLocal(attachment).also { updateTransferProgress(chat.id, msgId, 0f, 0f, it) } else attachment
                        if (lanPeer != null) {
                            val ok = lanMessenger.sendFileMessage(lanPeer, msgId, text, readyAtt) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                            updateTransferProgress(chat.id, msgId, null, null)
                            if (ok) triggerAirdropFor(chat.id) else Toast.makeText(context, "Ошибка локальной передачи файла", Toast.LENGTH_SHORT).show()
                        } else if (themeConfig.relayEnabled && relayState == RelayConnectionState.CONNECTED) {
                            if (readyAtt.sizeBytes > RelayClient.MAX_DIRECT_FILE_BYTES) {
                                updateTransferProgress(chat.id, msgId, null, null)
                                Toast.makeText(context, "Через интернет пока до 15 МБ. Большие файлы передавай по Wi-Fi.", Toast.LENGTH_LONG).show()
                            } else {
                                val ok = relayClient.sendDirectFile(pid, msgId, text, readyAtt) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                                updateTransferProgress(chat.id, msgId, null, null)
                                if (ok) triggerAirdropFor(chat.id) else Toast.makeText(context, "Не удалось отправить файл через облако", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            updateTransferProgress(chat.id, msgId, null, null)
                            Toast.makeText(context, "Нет связи ни по Wi-Fi, ни с облаком", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val sentLan = lanPeer != null && lanMessenger.sendTextMessage(lanPeer, msgId, text)
                        if (!sentLan) {
                            if (themeConfig.relayEnabled) relayClient.sendDirectText(pid, msgId, text)
                            else Toast.makeText(context, "Собеседник не в локальной сети, а облако выключено", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            ChatType.GROUP_LAN -> {
                val groupId = chat.id.removePrefix("grp_")
                val msgId = UUID.randomUUID().toString()
                upsertMessage(chat.id, ChatMessage(id = msgId, chatId = chat.id, senderName = nickname, text = text, isFromMe = true, replyTo = reply, attachment = attachment, transferProgress = if (attachment != null) 0f else null, isEncrypted = true, forwardedFrom = forwardedFrom))
                scope.launch {
                    if (attachment != null) {
                        val readyAtt = if (attachment.localPath.isEmpty() && attachment.isImage) storage.copyUriToLocal(attachment).also { updateTransferProgress(chat.id, msgId, 0f, 0f, it) } else attachment
                        lanPeers.forEach { peer ->
                            lanMessenger.sendFileMessage(peer, msgId, text, readyAtt, groupId = groupId, groupName = chat.title) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                        }
                        if (themeConfig.relayEnabled && relayState == RelayConnectionState.CONNECTED && readyAtt.sizeBytes <= RelayClient.MAX_ROOM_FILE_BYTES) {
                            relayClient.sendRoomFile(chat.id, chat.title, false, msgId, text, readyAtt) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                        }
                        updateTransferProgress(chat.id, msgId, null, null)
                        triggerAirdropFor(chat.id)
                    } else {
                        lanPeers.forEach { peer -> lanMessenger.sendTextMessage(peer, msgId, text, groupId = groupId, groupName = chat.title) }
                        if (themeConfig.relayEnabled) relayClient.sendRoomText(chat.id, chat.title, false, msgId, text)
                    }
                }
            }
            ChatType.CHANNEL_LAN -> {
                val chId = chat.id.removePrefix("ch_")
                val msgId = UUID.randomUUID().toString()
                upsertMessage(chat.id, ChatMessage(id = msgId, chatId = chat.id, senderName = chat.title, text = text, isFromMe = true, replyTo = reply, attachment = attachment, transferProgress = if (attachment != null) 0f else null, isEncrypted = true, forwardedFrom = forwardedFrom))
                scope.launch {
                    if (attachment != null) {
                        val readyAtt = if (attachment.localPath.isEmpty() && attachment.isImage) storage.copyUriToLocal(attachment).also { updateTransferProgress(chat.id, msgId, 0f, 0f, it) } else attachment
                        lanPeers.forEach { peer ->
                            lanMessenger.sendFileMessage(peer, msgId, text, readyAtt, channelId = chId, channelName = chat.title) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                        }
                        if (themeConfig.relayEnabled && relayState == RelayConnectionState.CONNECTED && readyAtt.sizeBytes <= RelayClient.MAX_ROOM_FILE_BYTES) {
                            relayClient.sendRoomFile(chat.id, chat.title, true, msgId, text, readyAtt) { p, mbps -> scope.launch { updateTransferProgress(chat.id, msgId, if (p >= 1f) null else p, mbps) } }
                        }
                        updateTransferProgress(chat.id, msgId, null, null)
                        triggerAirdropFor(chat.id)
                    } else {
                        lanPeers.forEach { peer -> lanMessenger.sendTextMessage(peer, msgId, text, channelId = chId, channelName = chat.title) }
                        if (themeConfig.relayEnabled) relayClient.sendRoomText(chat.id, chat.title, true, msgId, text)
                    }
                }
            }
        }
    }

    @Composable
    fun RenderChatList(onSelectChat: (ChatRoom) -> Unit) {
        val visibleChats = remember(allChats, archivedChats) { allChats.filter { it.id !in archivedChats } }
        val archivedOnly = remember(allChats, archivedChats) { allChats.filter { it.id in archivedChats } }
        Column(modifier = Modifier.fillMaxSize()) {
            if (archivedOnly.isNotEmpty()) {
                ArchiveBannerBar(
                    archivedCount = archivedOnly.size,
                    unreadTotal = archivedOnly.sumOf { it.unreadCount },
                    onClick = { route = AppRoute.Archive }
                )
            }
            Box(modifier = Modifier.weight(1f)) {
        ChatListScreen(
            chats = visibleChats,
            messagesByChat = messagesByChat,
            aiStatus = aiStatus,
            isLanActive = isLanActive || relayState == RelayConnectionState.CONNECTED,
            lanIp = lanIp,
            lanPort = lanPort,
            lanPeers = lanPeers,
            nickname = nickname,
            serverName = if (relayState == RelayConnectionState.CONNECTED) "$serverName • ☁️" else serverName,
            fingerprintEmojis = fingerprint,
            onIdentityChange = { n, s -> updateIdentity(n, s) },
            onAddManualPeer = { ip, port -> lanMessenger.addManualPeer(ip, port) },
            onCreateGroup = { name ->
                val gid = UUID.randomUUID().toString().take(8)
                knownGroups[gid] = name; storage.saveKnownGroup(gid, name)
                selectedChatId = "grp_$gid"; route = AppRoute.Chat("grp_$gid")
            },
            onCreateChannel = { name ->
                val chId = UUID.randomUUID().toString().take(8)
                val meta = ChannelMeta(chId, name, myShortId)
                knownChannels[chId] = meta; storage.saveChannel(meta)
                selectedChatId = "ch_$chId"; route = AppRoute.Chat("ch_$chId")
            },
            onTogglePinChat = { cid -> pinnedChats = if (cid in pinnedChats) pinnedChats - cid else pinnedChats + cid; persistPins() },
            onOpenSettings = { route = AppRoute.Settings },
            onChatClick = onSelectChat,
            onOpenAiClick = { unreadCounts[CHAT_ID_AI] = 0; selectedChatId = CHAT_ID_AI; route = AppRoute.Chat(CHAT_ID_AI) },
            onOpenSavedClick = { unreadCounts[CHAT_ID_SAVED] = 0; selectedChatId = CHAT_ID_SAVED; route = AppRoute.Chat(CHAT_ID_SAVED) }
        )
            }
        }
    }

    @Composable
    fun RenderChatPane(chat: ChatRoom, showBack: Boolean, isFloating: Boolean = false) {
        ChatScreen(
            chat = chat,
            messages = messagesByChat[chat.id] ?: emptyList(),
            pinnedMessageId = pinnedMessages[chat.id],
            aiStatus = aiStatus,
            isAiGenerating = isAiGenerating,
            voicePlayback = voicePlayback,
            aiSystemPrompt = themeConfig.aiSystemPrompt,
            showBackButton = showBack,
            isFloatingWindow = isFloating,
            onOpenInFloatingWindow = if (isFloating) null else {
                {
                    floatingChatId = chat.id
                    isFloatingMinimized = false
                    unreadCounts[chat.id] = 0
                    if (route is AppRoute.Chat) route = AppRoute.List
                }
            },
            airdropTriggerTick = completedTransferTicks[chat.id] ?: 0,
            availableForwardChats = allChats.filter { it.id != chat.id },
            onBack = { route = AppRoute.List },
            onPickAttachmentMeta = { uri -> storage.readAttachmentMeta(uri) },
            onStartVoiceRecord = { voiceManager.startRecording() },
            onStopVoiceRecord = { discard ->
                voiceManager.stopRecording(discard)?.let { (file, sec) -> AttachmentInfo(file.name, file.absolutePath, "audio/mp4", file.length(), isVoice = true, durationSec = sec) }
            },
            onToggleVoicePlay = { msgId, path -> voiceManager.togglePlay(msgId, path) },
            onSeekVoice = { msgId, frac -> voiceManager.seekTo(msgId, frac) },
            onPinMessage = { msgId -> if (msgId == null) pinnedMessages.remove(chat.id) else pinnedMessages[chat.id] = msgId; persistPins() },
            onSendPoll = { poll ->
                val msgId = UUID.randomUUID().toString()
                upsertMessage(chat.id, ChatMessage(id = msgId, chatId = chat.id, senderName = if (chat.type == ChatType.CHANNEL_LAN) chat.title else nickname, text = "", isFromMe = true, poll = poll, isEncrypted = chat.type != ChatType.SAVED))
                scope.launch {
                    when (chat.type) {
                        ChatType.LOCAL_LAN -> {
                            val pid = chat.id.removePrefix("lan_")
                            val lanPeer = lanPeers.firstOrNull { it.id == pid }
                            val sentLan = lanPeer != null && lanMessenger.sendPollMessage(lanPeer, msgId, poll)
                            if (!sentLan && themeConfig.relayEnabled) relayClient.sendDirectPoll(pid, msgId, poll)
                        }
                        ChatType.GROUP_LAN -> {
                            val gid = chat.id.removePrefix("grp_")
                            lanPeers.forEach { lanMessenger.sendPollMessage(it, msgId, poll, groupId = gid, groupName = chat.title) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomPoll(chat.id, chat.title, false, msgId, poll)
                        }
                        ChatType.CHANNEL_LAN -> {
                            val cid = chat.id.removePrefix("ch_")
                            lanPeers.forEach { lanMessenger.sendPollMessage(it, msgId, poll, channelId = cid, channelName = chat.title) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomPoll(chat.id, chat.title, true, msgId, poll)
                        }
                        else -> Unit
                    }
                }
            },
            onVotePoll = { msg, optIdx ->
                val p = msg.poll ?: return@ChatScreen
                val already = optIdx in p.myVotes
                val changes = mutableListOf<Pair<Int, Int>>()
                val nextVotes = p.votes.toMutableMap()
                val nextMy = p.myVotes.toMutableSet()
                if (already) {
                    nextMy.remove(optIdx)
                    val v = ((nextVotes[optIdx] ?: 0) - 1).coerceAtLeast(0)
                    if (v == 0) nextVotes.remove(optIdx) else nextVotes[optIdx] = v
                    changes.add(optIdx to -1)
                } else {
                    if (!p.allowsMultiple && nextMy.isNotEmpty()) {
                        nextMy.toList().forEach { prev ->
                            nextMy.remove(prev)
                            val v = ((nextVotes[prev] ?: 0) - 1).coerceAtLeast(0)
                            if (v == 0) nextVotes.remove(prev) else nextVotes[prev] = v
                            changes.add(prev to -1)
                        }
                    }
                    nextMy.add(optIdx)
                    nextVotes[optIdx] = (nextVotes[optIdx] ?: 0) + 1
                    changes.add(optIdx to 1)
                }
                upsertMessage(chat.id, msg.copy(poll = p.copy(votes = nextVotes, myVotes = nextMy)), countUnread = false)
                scope.launch {
                    changes.forEach { (idx, delta) ->
                        when (chat.type) {
                            ChatType.LOCAL_LAN -> {
                                val pid = chat.id.removePrefix("lan_")
                                val lanPeer = lanPeers.firstOrNull { it.id == pid }
                                val ok = lanPeer != null && lanMessenger.sendPollVote(lanPeer, msg.id, idx, delta)
                                if (!ok && themeConfig.relayEnabled) relayClient.sendDirectPollVote(pid, msg.id, idx, delta)
                            }
                            ChatType.GROUP_LAN -> {
                                val gid = chat.id.removePrefix("grp_")
                                lanPeers.forEach { lanMessenger.sendPollVote(it, msg.id, idx, delta, groupId = gid) }
                                if (themeConfig.relayEnabled) relayClient.sendRoomPollVote(chat.id, false, msg.id, idx, delta)
                            }
                            ChatType.CHANNEL_LAN -> {
                                val cid = chat.id.removePrefix("ch_")
                                lanPeers.forEach { lanMessenger.sendPollVote(it, msg.id, idx, delta, channelId = cid) }
                                if (themeConfig.relayEnabled) relayClient.sendRoomPollVote(chat.id, true, msg.id, idx, delta)
                            }
                            else -> Unit
                        }
                    }
                }
            },
            onToggleReaction = { msg, emoji ->
                val already = emoji in msg.myReactions
                val delta = if (already) -1 else 1
                val nextMy = if (already) msg.myReactions - emoji else msg.myReactions + emoji
                val nextMap = msg.reactions.toMutableMap()
                val nextCnt = ((nextMap[emoji] ?: 0) + delta).coerceAtLeast(0)
                if (nextCnt == 0) nextMap.remove(emoji) else nextMap[emoji] = nextCnt
                upsertMessage(chat.id, msg.copy(reactions = nextMap, myReactions = nextMy), countUnread = false)
                scope.launch {
                    when (chat.type) {
                        ChatType.LOCAL_LAN -> {
                            val pid = chat.id.removePrefix("lan_")
                            val lanPeer = lanPeers.firstOrNull { it.id == pid }
                            val ok = lanPeer != null && lanMessenger.sendReaction(lanPeer, msg.id, emoji, delta)
                            if (!ok && themeConfig.relayEnabled) relayClient.sendDirectReaction(pid, msg.id, emoji, delta)
                        }
                        ChatType.GROUP_LAN -> {
                            val gid = chat.id.removePrefix("grp_")
                            lanPeers.forEach { lanMessenger.sendReaction(it, msg.id, emoji, delta, groupId = gid) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomReaction(chat.id, false, msg.id, emoji, delta)
                        }
                        ChatType.CHANNEL_LAN -> {
                            val cid = chat.id.removePrefix("ch_")
                            lanPeers.forEach { lanMessenger.sendReaction(it, msg.id, emoji, delta, channelId = cid) }
                            if (themeConfig.relayEnabled) relayClient.sendRoomReaction(chat.id, true, msg.id, emoji, delta)
                        }
                        else -> Unit
                    }
                }
            },
            isArchived = chat.id in archivedChats,
            onToggleArchive = {
                toggleArchiveChat(chat.id)
                Toast.makeText(context, if (chat.id in archivedChats) "Перемещено в архив" else "Возвращено из архива", Toast.LENGTH_SHORT).show()
            },
            onStartVideoStudio = { isStream ->
                videoStudioManager.startSession(chat.id, chat.title, isStream)
            },
            onStartAudioCall = {
                val peer = lanPeers.firstOrNull { "lan_${it.id}" == chat.id }
                if (peer != null) lanMessenger.startCall(peer)
                else Toast.makeText(context, "Звонки пока работают только в одной Wi-Fi сети", Toast.LENGTH_SHORT).show()
            },
            onSendMessage = { text, reply, attachment -> sendToChat(chat, text, reply, attachment) },
            onStopAi = { aiJob?.cancel(); isAiGenerating = false },
            onDeleteMessage = { msg ->
                messagesByChat[chat.id] = (messagesByChat[chat.id] ?: emptyList()).filterNot { it.id == msg.id }
                if (pinnedMessages[chat.id] == msg.id) { pinnedMessages.remove(chat.id); persistPins() }
                persistAll()
            },
            onOpenVoltAi = { VoltAiClient.launchVoltAi(context) },
            onEditMessage = { msg, newText -> updateMessageText(chat.id, msg.id, newText, markEdited = true) },
            onForwardMessage = { src, targetChatId ->
                allChats.firstOrNull { it.id == targetChatId }?.let { target ->
                    sendToChat(target, src.text, null, src.attachment, forwardedFrom = src.senderName)
                }
            },
            onAskAiAboutMessage = { msg ->
                selectedChatId = CHAT_ID_AI
                route = AppRoute.Chat(CHAT_ID_AI)
                sendToAi("Поясни или ответь на это сообщение от ${msg.senderName}:\n«${msg.text}»", null, null)
            }
        )
    }

    BackHandler(enabled = route !is AppRoute.List && callState.status == CallStatus.IDLE) { route = AppRoute.List }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 560.dp
        val baseDensity = LocalDensity.current

        AnimatedContent(
            targetState = isLandscapeSplit,
            transitionSpec = {
                val dur = (440 * themeConfig.animationSpeed).toInt().coerceIn(260, 750)
                (fadeIn(tween(dur)) + scaleIn(tween(dur), initialScale = 0.94f)) togetherWith
                    (fadeOut(tween((dur * 0.7f).toInt())) + scaleOut(tween((dur * 0.7f).toInt()), targetScale = 1.04f))
            },
            label = "orientationTransition"
        ) { landscape ->
            if (landscape) {
                val compactDensity = Density(
                    density = baseDensity.density * themeConfig.compactLandscapeScale,
                    fontScale = baseDensity.fontScale
                )
                CompositionLocalProvider(LocalDensity provides compactDensity) {
                    if (route is AppRoute.Archive) {
                        ArchiveScreen(
                            archivedChats = allChats.filter { it.id in archivedChats },
                            messagesByChat = messagesByChat,
                            onOpenChat = { clicked ->
                                unreadCounts[clicked.id] = 0
                                selectedChatId = clicked.id
                                route = AppRoute.Chat(clicked.id)
                            },
                            onUnarchive = { cid -> toggleArchiveChat(cid) },
                            onBack = { route = AppRoute.List }
                        )
                    } else if (route is AppRoute.Settings) {
                        SettingsScreen(
                            config = themeConfig,
                            nickname = nickname,
                            serverName = serverName,
                            lanIp = lanIp,
                            lanPort = lanPort,
                            fingerprintEmojis = fingerprint,
                            relayState = relayState,
                            storage = storage,
                            onIdentityChange = { n, s -> updateIdentity(n, s) },
                            onConfigChange = onThemeConfigChange,
                            onBack = { route = AppRoute.List }
                        )
                    } else {
                        val activeId = (route as? AppRoute.Chat)?.chatId ?: selectedChatId
                        val activeChat = allChats.firstOrNull { it.id == activeId } ?: allChats.firstOrNull()

                        val flipStiffness = (145f / themeConfig.animationSpeed).coerceIn(85f, 260f)
                        val flipProgress by animateFloatAsState(
                            targetValue = if (isListOnRight) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = flipStiffness),
                            label = "splitFlip"
                        )
                        val midArc = sin(flipProgress * PI).toFloat()

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(isListOnRight, themeConfig.hapticsEnabled) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                        var totalDx = 0f
                                        var totalDy = 0f
                                        var triggered = false
                                        val thresholdPx = 115.dp.toPx()

                                        while (true) {
                                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            val delta = change.position - change.previousPosition
                                            totalDx += delta.x
                                            totalDy += delta.y

                                            if (!triggered && abs(totalDx) > thresholdPx && abs(totalDx) > abs(totalDy) * 1.85f) {
                                                if (!isListOnRight && totalDx > thresholdPx) {
                                                    isListOnRight = true
                                                    triggered = true
                                                    if (themeConfig.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                } else if (isListOnRight && totalDx < -thresholdPx && down.position.x > size.width * 0.55f) {
                                                    isListOnRight = false
                                                    triggered = true
                                                    if (themeConfig.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            val density = LocalDensity.current
                            val listWidthDp = (maxWidth * 0.34f).coerceIn(220.dp, 360.dp)
                            val chatWidthDp = maxWidth - listWidthDp
                            val listWidthPx = with(density) { listWidthDp.toPx() }
                            val chatWidthPx = with(density) { chatWidthDp.toPx() }

                            // Панель чата (уходит слегка вглубь во время переворота)
                            Box(
                                modifier = Modifier
                                    .width(chatWidthDp)
                                    .fillMaxHeight()
                                    .offset { IntOffset(((1f - flipProgress) * listWidthPx).roundToInt(), 0) }
                                    .zIndex(1f)
                                    .graphicsLayer {
                                        val sc = 1f - 0.045f * midArc
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = 1f - 0.14f * midArc
                                    }
                            ) {
                                if (activeChat != null) {
                                    RenderChatPane(chat = activeChat, showBack = false)
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("Выбери чат", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            // Лента чатов (плавно перелетает слева направо и обратно)
                            Box(
                                modifier = Modifier
                                    .width(listWidthDp)
                                    .fillMaxHeight()
                                    .offset { IntOffset((flipProgress * chatWidthPx).roundToInt(), 0) }
                                    .zIndex(2f)
                                    .graphicsLayer {
                                        val sc = 1f - 0.025f * midArc
                                        scaleX = sc
                                        scaleY = sc
                                        shadowElevation = 24f * midArc
                                    }
                            ) {
                                RenderChatList { clicked ->
                                    unreadCounts[clicked.id] = 0
                                    selectedChatId = clicked.id
                                    route = AppRoute.Chat(clicked.id)
                                }
                            }
                        }
                    }
                }
            } else {
                val navStiffness = (240f / themeConfig.animationSpeed).coerceIn(130f, 440f)
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        val sp = spring<IntOffset>(dampingRatio = 0.86f, stiffness = navStiffness)
                        val dur = (240 * themeConfig.animationSpeed).toInt().coerceIn(140, 420)
                        if (targetState !is AppRoute.List) {
                            (slideInHorizontally(sp) { it } + fadeIn(tween(dur))) togetherWith
                                (slideOutHorizontally(sp) { -it / 4 } + fadeOut(tween((dur * 0.8f).toInt())))
                        } else {
                            (slideInHorizontally(sp) { -it / 4 } + fadeIn(tween(dur))) togetherWith
                                (slideOutHorizontally(sp) { it } + fadeOut(tween((dur * 0.8f).toInt())))
                        }
                    },
                    label = "portraitNav"
                ) { currentRoute ->
                    when (currentRoute) {
                        is AppRoute.List -> RenderChatList { clicked ->
                            unreadCounts[clicked.id] = 0
                            selectedChatId = clicked.id
                            route = AppRoute.Chat(clicked.id)
                        }

                        is AppRoute.Archive -> ArchiveScreen(
                            archivedChats = allChats.filter { it.id in archivedChats },
                            messagesByChat = messagesByChat,
                            onOpenChat = { clicked ->
                                unreadCounts[clicked.id] = 0
                                selectedChatId = clicked.id
                                route = AppRoute.Chat(clicked.id)
                            },
                            onUnarchive = { cid -> toggleArchiveChat(cid) },
                            onBack = { route = AppRoute.List }
                        )

                        is AppRoute.Settings -> SettingsScreen(
                            config = themeConfig,
                            nickname = nickname,
                            serverName = serverName,
                            lanIp = lanIp,
                            lanPort = lanPort,
                            fingerprintEmojis = fingerprint,
                            relayState = relayState,
                            storage = storage,
                            onIdentityChange = { n, s -> updateIdentity(n, s) },
                            onConfigChange = onThemeConfigChange,
                            onBack = { route = AppRoute.List }
                        )

                        is AppRoute.Chat -> {
                            val chat = allChats.firstOrNull { it.id == currentRoute.chatId }
                            if (chat == null) route = AppRoute.List
                            else RenderChatPane(chat = chat, showBack = true)
                        }
                    }
                }
            }
        }

        val floatingChat = floatingChatId?.let { fid -> allChats.firstOrNull { it.id == fid } }
        if (floatingChat != null) {
            Box(modifier = Modifier.fillMaxSize().zIndex(50f)) {
                FloatingChatWindow(
                    chat = floatingChat,
                    allChats = allChats,
                    isMinimized = isFloatingMinimized,
                    unreadCount = unreadCounts[floatingChat.id] ?: 0,
                    onToggleMinimize = {
                        isFloatingMinimized = !isFloatingMinimized
                        if (!isFloatingMinimized) unreadCounts[floatingChat.id] = 0
                    },
                    onExpandToMain = {
                        floatingChatId = null
                        isFloatingMinimized = false
                        selectedChatId = floatingChat.id
                        unreadCounts[floatingChat.id] = 0
                        route = AppRoute.Chat(floatingChat.id)
                    },
                    onSwitchChat = { newId ->
                        floatingChatId = newId
                        unreadCounts[newId] = 0
                    },
                    onClose = {
                        floatingChatId = null
                        isFloatingMinimized = false
                    },
                    content = {
                        RenderChatPane(chat = floatingChat, showBack = false, isFloating = true)
                    }
                )
            }
        }

        val incomingWaveTrigger: Any? = when {
            studioState.incomingInvite != null -> "studio_${studioState.incomingInvite?.roomId}"
            callState.status == CallStatus.INCOMING -> "call_${callState.peerId}_${callState.peerName}"
            else -> null
        }
        Box(modifier = Modifier.fillMaxSize().zIndex(75f)) {
            TopDownIncomingWaveOverlay(triggerKey = incomingWaveTrigger)
        }

        studioState.incomingInvite?.let { inv ->
            Box(modifier = Modifier.fillMaxSize().zIndex(76f), contentAlignment = Alignment.TopCenter) {
                IncomingStudioBanner(
                    invite = inv,
                    onAccept = { videoStudioManager.acceptIncomingInvite() },
                    onDecline = { videoStudioManager.declineIncomingInvite() }
                )
            }
        }

        AnimatedVisibility(
            modifier = Modifier.zIndex(80f),
            visible = studioState.isActive,
            enter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.96f),
            exit = fadeOut(tween(180))
        ) {
            VideoStudioScreen(
                state = studioState,
                manager = videoStudioManager,
                invitableChats = allChats
            )
        }

        AnimatedVisibility(
            modifier = Modifier.zIndex(60f),
            visible = callState.status != CallStatus.IDLE,
            enter = slideInVertically(spring(dampingRatio = 0.80f, stiffness = 250f)) { if (callState.status == CallStatus.INCOMING) -it / 2 else it } +
                scaleIn(spring(dampingRatio = 0.82f, stiffness = 260f), initialScale = 0.92f) +
                fadeIn(tween(260, delayMillis = if (callState.status == CallStatus.INCOMING) 170 else 0)),
            exit = slideOutVertically(spring(dampingRatio = 0.88f, stiffness = 340f)) { it } + fadeOut(tween(180))
        ) {
            CallOverlay(
                state = callState,
                onAccept = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) lanMessenger.acceptIncomingCall()
                    else acceptCallPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onDecline = { lanMessenger.declineIncomingCall() },
                onEnd = { lanMessenger.endCall() },
                onToggleMute = { lanMessenger.toggleMute() },
                onToggleSpeaker = { lanMessenger.toggleSpeaker() }
            )
        }
    }
}
