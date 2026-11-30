package com.voltage.messenger.core.network

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.voltage.messenger.core.storage.ChatStorage
import com.voltage.messenger.model.AttachmentInfo
import com.voltage.messenger.model.ChannelMeta
import com.voltage.messenger.model.PollData
import com.voltage.messenger.model.RelayPeer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

enum class RelayConnectionState(val title: String) {
    DISABLED("Выключен • только локальный P2P"),
    CONNECTING("Подключение к Cloudflare Relay..."),
    CONNECTED("Подключён к облаку (E2EE)"),
    ERROR("Нет связи с облаком • повтор...")
}

private class IncomingCloudFile(
    val msgId: String,
    val peerId: String,
    val senderName: String,
    val serverName: String,
    val caption: String,
    val ts: Long,
    val fileName: String,
    val mimeType: String,
    val expectedSize: Long,
    val isVoice: Boolean,
    val durationSec: Int,
    val totalChunks: Int,
    val groupId: String?,
    val groupName: String?,
    val channelId: String?,
    val channelName: String?,
    val channelOwnerId: String?,
    val tempFile: File,
    val startMs: Long = System.currentTimeMillis()
) {
    var receivedBytes: Long = 0L
    var receivedChunks: Int = 0
}

class RelayClient(
    private val context: Context,
    private val storage: ChatStorage,
    private val myShortId: String,
    private var myNickname: String,
    private var myServerName: String,
    private val onEvent: (IncomingLanEvent) -> Unit
) {
    companion object {
        const val MAX_DIRECT_FILE_BYTES = 15L * 1024L * 1024L // 15 МБ через облако в личке
        const val MAX_ROOM_FILE_BYTES = 5L * 1024L * 1024L    // 5 МБ в группах/каналах
        private const val CHUNK_SIZE = 128 * 1024              // 128 КБ на фрейм (вписывается в лимит 1 МБ WS)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val random = SecureRandom()
    private val incomingFiles = ConcurrentHashMap<String, IncomingCloudFile>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(RelayConnectionState.DISABLED)
    val state: StateFlow<RelayConnectionState> = _state.asStateFlow()

    private val _onlinePeers = MutableStateFlow<List<RelayPeer>>(emptyList())
    val onlinePeers: StateFlow<List<RelayPeer>> = _onlinePeers.asStateFlow()

    private var enabled = false
    private var baseUrl = ""
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private val outbox = ConcurrentLinkedQueue<String>()

    fun configure(isEnabled: Boolean, url: String, nick: String = myNickname, srv: String = myServerName) {
        val cleanUrl = url.trim().replace("https://", "wss://").replace("http://", "ws://")
        val changed = (isEnabled != enabled) || (cleanUrl != baseUrl) || (nick != myNickname) || (srv != myServerName)
        enabled = isEnabled
        baseUrl = cleanUrl
        myNickname = nick
        myServerName = srv

        if (!enabled || baseUrl.isEmpty()) {
            disconnect()
            _state.value = RelayConnectionState.DISABLED
            _onlinePeers.value = emptyList()
            return
        }
        if (changed || webSocket == null) {
            disconnect()
            connectNow()
        }
    }

    private fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        try { webSocket?.close(1000, "reconfigure") } catch (_: Exception) {}
        webSocket = null
    }

    private fun connectNow() {
        if (!enabled || baseUrl.isEmpty()) return
        _state.value = RelayConnectionState.CONNECTING

        val fullUrl = buildString {
            append(baseUrl)
            append(if (baseUrl.contains("?")) "&" else "?")
            append("id=").append(URLEncoder.encode(myShortId, "UTF-8"))
            append("&nick=").append(URLEncoder.encode(myNickname, "UTF-8"))
            append("&srv=").append(URLEncoder.encode(myServerName, "UTF-8"))
        }

        val req = Request.Builder().url(fullUrl).build()
        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                _state.value = RelayConnectionState.CONNECTED
                ws.send(JSONObject().put("type", "sync_rooms").put("since", storage.getLastRoomSyncMs()).toString())
                ws.send(JSONObject().put("type", "who").toString())

                while (true) {
                    val queued = outbox.poll() ?: break
                    if (!ws.send(queued)) { outbox.offer(queued); break }
                }
            }

            override fun onMessage(ws: WebSocket, text: String) { handleServerPacket(text) }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                if (webSocket == ws) webSocket = null
                _onlinePeers.value = emptyList()
                if (enabled) { _state.value = RelayConnectionState.ERROR; scheduleReconnect() }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                if (webSocket == ws) webSocket = null
                _onlinePeers.value = emptyList()
                if (enabled && code != 1000) { _state.value = RelayConnectionState.ERROR; scheduleReconnect() }
            }
        })
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(4000L)
            if (isActive && enabled && webSocket == null) connectNow()
        }
    }

    private fun sendRaw(packet: JSONObject, queueIfOffline: Boolean = true): Boolean {
        val str = packet.toString()
        val ws = webSocket
        if (ws != null && _state.value == RelayConnectionState.CONNECTED) {
            if (ws.send(str)) return true
        }
        if (enabled && queueIfOffline && outbox.size < 100) outbox.offer(str)
        return false
    }

    private fun directSeed(otherId: String): String {
        val a = minOf(myShortId, otherId)
        val b = maxOf(myShortId, otherId)
        return "volt_e2ee_dm_${a}_${b}_v1"
    }

    private fun roomSeed(roomId: String): String = "volt_e2ee_room_${roomId}_v1"

    private fun encrypt(seed: String, plain: String): String {
        val keyBytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ct, 0, combined, iv.size, ct.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(seed: String, b64: String): String? {
        return try {
            val combined = Base64.decode(b64, Base64.NO_WRAP)
            if (combined.size <= 16) return null
            val iv = combined.copyOfRange(0, 12)
            val ct = combined.copyOfRange(12, combined.size)
            val keyBytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    fun sendDirectText(targetId: String, msgId: String, text: String): Boolean {
        val inner = JSONObject().put("type", "text").put("text", text).toString()
        return sendRaw(JSONObject().put("type", "direct").put("to", targetId).put("msgId", msgId).put("ts", System.currentTimeMillis()).put("payload", encrypt(directSeed(targetId), inner)))
    }

    fun sendDirectPoll(targetId: String, msgId: String, poll: PollData): Boolean {
        val inner = JSONObject().put("type", "poll").put("question", poll.question).put("options", JSONArray().apply { poll.options.forEach { put(it) } }).put("isAnonymous", poll.isAnonymous).put("allowsMultiple", poll.allowsMultiple).toString()
        return sendRaw(JSONObject().put("type", "direct").put("to", targetId).put("msgId", msgId).put("ts", System.currentTimeMillis()).put("payload", encrypt(directSeed(targetId), inner)))
    }

    fun sendDirectReaction(targetId: String, msgId: String, emoji: String, delta: Int): Boolean {
        val inner = JSONObject().put("type", "reaction").put("targetMsgId", msgId).put("emoji", emoji).put("delta", delta).toString()
        return sendRaw(JSONObject().put("type", "direct").put("to", targetId).put("msgId", "r_${msgId}_${System.nanoTime()}").put("ts", System.currentTimeMillis()).put("payload", encrypt(directSeed(targetId), inner)))
    }

    fun sendDirectPollVote(targetId: String, msgId: String, optionIndex: Int, delta: Int): Boolean {
        val inner = JSONObject().put("type", "poll_vote").put("targetMsgId", msgId).put("optionIndex", optionIndex).put("delta", delta).toString()
        return sendRaw(JSONObject().put("type", "direct").put("to", targetId).put("msgId", "v_${msgId}_${System.nanoTime()}").put("ts", System.currentTimeMillis()).put("payload", encrypt(directSeed(targetId), inner)))
    }

    fun sendRoomText(roomId: String, roomName: String, isChannel: Boolean, msgId: String, text: String): Boolean {
        val inner = JSONObject().put("type", "text").put("text", text).put("roomName", roomName).put("isChannel", isChannel).put("ownerId", myShortId).toString()
        return sendRaw(JSONObject().put("type", "room").put("roomId", roomId).put("msgId", msgId).put("ts", System.currentTimeMillis()).put("payload", encrypt(roomSeed(roomId), inner)))
    }

    fun sendRoomPoll(roomId: String, roomName: String, isChannel: Boolean, msgId: String, poll: PollData): Boolean {
        val inner = JSONObject().put("type", "poll").put("question", poll.question).put("options", JSONArray().apply { poll.options.forEach { put(it) } }).put("isAnonymous", poll.isAnonymous).put("allowsMultiple", poll.allowsMultiple).put("roomName", roomName).put("isChannel", isChannel).put("ownerId", myShortId).toString()
        return sendRaw(JSONObject().put("type", "room").put("roomId", roomId).put("msgId", msgId).put("ts", System.currentTimeMillis()).put("payload", encrypt(roomSeed(roomId), inner)))
    }

    fun sendRoomReaction(roomId: String, isChannel: Boolean, msgId: String, emoji: String, delta: Int): Boolean {
        val inner = JSONObject().put("type", "reaction").put("targetMsgId", msgId).put("emoji", emoji).put("delta", delta).put("isChannel", isChannel).toString()
        return sendRaw(JSONObject().put("type", "room").put("roomId", roomId).put("msgId", "r_${msgId}_${System.nanoTime()}").put("ts", System.currentTimeMillis()).put("payload", encrypt(roomSeed(roomId), inner)))
    }

    fun sendRoomPollVote(roomId: String, isChannel: Boolean, msgId: String, optionIndex: Int, delta: Int): Boolean {
        val inner = JSONObject().put("type", "poll_vote").put("targetMsgId", msgId).put("optionIndex", optionIndex).put("delta", delta).put("isChannel", isChannel).toString()
        return sendRaw(JSONObject().put("type", "room").put("roomId", roomId).put("msgId", "v_${msgId}_${System.nanoTime()}").put("ts", System.currentTimeMillis()).put("payload", encrypt(roomSeed(roomId), inner)))
    }

    // ==================== ПЕРЕДАЧА ФАЙЛОВ И ГОЛОСОВЫХ ЧЕРЕЗ ОБЛАКО (E2EE ЧАНКИ) ====================

    suspend fun sendDirectFile(
        targetId: String,
        msgId: String,
        caption: String,
        attachment: AttachmentInfo,
        onProgress: (Float, Float) -> Unit
    ): Boolean = sendCloudFileInternal(
        isRoom = false,
        targetOrRoomId = targetId,
        roomName = null,
        isChannel = false,
        msgId = msgId,
        caption = caption,
        attachment = attachment,
        onProgress = onProgress
    )

    suspend fun sendRoomFile(
        roomId: String,
        roomName: String,
        isChannel: Boolean,
        msgId: String,
        caption: String,
        attachment: AttachmentInfo,
        onProgress: (Float, Float) -> Unit
    ): Boolean = sendCloudFileInternal(
        isRoom = true,
        targetOrRoomId = roomId,
        roomName = roomName,
        isChannel = isChannel,
        msgId = msgId,
        caption = caption,
        attachment = attachment,
        onProgress = onProgress
    )

    private suspend fun sendCloudFileInternal(
        isRoom: Boolean,
        targetOrRoomId: String,
        roomName: String?,
        isChannel: Boolean,
        msgId: String,
        caption: String,
        attachment: AttachmentInfo,
        onProgress: (Float, Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (_state.value != RelayConnectionState.CONNECTED) return@withContext false

        val totalSize = when {
            attachment.localPath.isNotEmpty() && File(attachment.localPath).exists() -> File(attachment.localPath).length()
            attachment.sizeBytes > 0L -> attachment.sizeBytes
            else -> 0L
        }
        val maxAllowed = if (isRoom) MAX_ROOM_FILE_BYTES else MAX_DIRECT_FILE_BYTES
        if (totalSize <= 0L || totalSize > maxAllowed) return@withContext false

        val totalChunks = ((totalSize + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt().coerceAtLeast(1)
        val seed = if (isRoom) roomSeed(targetOrRoomId) else directSeed(targetOrRoomId)

        fun wrapEnvelope(wireMsgId: String, inner: JSONObject): JSONObject {
            val env = JSONObject()
                .put("type", if (isRoom) "room" else "direct")
                .put("msgId", wireMsgId)
                .put("ts", System.currentTimeMillis())
                .put("payload", encrypt(seed, inner.toString()))
            if (isRoom) env.put("roomId", targetOrRoomId) else env.put("to", targetOrRoomId)
            return env
        }

        TransferService.begin(context, "Облако: ${attachment.name}")
        try {
            val startInner = JSONObject()
                .put("type", "file_start")
                .put("fileMsgId", msgId)
                .put("fileName", attachment.name)
                .put("mimeType", attachment.mimeType)
                .put("fileSize", totalSize)
                .put("totalChunks", totalChunks)
                .put("caption", caption)
                .put("isVoice", attachment.isVoice)
                .put("durationSec", attachment.durationSec)
            if (isRoom) {
                startInner.put("roomName", roomName ?: "Группа").put("isChannel", isChannel).put("ownerId", myShortId)
            }

            if (!sendRaw(wrapEnvelope("fs_$msgId", startInner), queueIfOffline = false)) return@withContext false

            val stream = if (attachment.localPath.isNotEmpty() && File(attachment.localPath).exists()) {
                FileInputStream(attachment.localPath)
            } else {
                context.contentResolver.openInputStream(Uri.parse(attachment.uriString ?: return@withContext false))
                    ?: return@withContext false
            }

            stream.use { inp ->
                val buf = ByteArray(CHUNK_SIZE)
                var sentBytes = 0L
                var idx = 0
                val startMs = System.currentTimeMillis()

                while (true) {
                    val read = inp.read(buf)
                    if (read <= 0) break
                    val b64 = Base64.encodeToString(buf, 0, read, Base64.NO_WRAP)
                    val chunkInner = JSONObject()
                        .put("type", "file_chunk")
                        .put("fileMsgId", msgId)
                        .put("idx", idx)
                        .put("data", b64)
                    if (isRoom) chunkInner.put("isChannel", isChannel)

                    if (!sendRaw(wrapEnvelope("fc_${msgId}_$idx", chunkInner), queueIfOffline = false)) {
                        return@withContext false
                    }

                    idx++
                    sentBytes += read
                    val mbps = (sentBytes / (1024f * 1024f)) / (((System.currentTimeMillis() - startMs).coerceAtLeast(1L)) / 1000f)
                    val frac = (sentBytes.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.99f)
                    onProgress(frac, mbps)
                    TransferService.update(context, "Облако: ${attachment.name} (${(frac * 100).toInt()}%)", (frac * 100).toInt())
                    delay(18L) // Защита от переполнения очереди WebSocket
                }
            }

            val endInner = JSONObject().put("type", "file_end").put("fileMsgId", msgId)
            if (isRoom) endInner.put("isChannel", isChannel)
            sendRaw(wrapEnvelope("fe_$msgId", endInner), queueIfOffline = false)
            onProgress(1f, 0f)
            true
        } catch (_: Exception) {
            false
        } finally {
            TransferService.end(context)
        }
    }

    private fun handleServerPacket(raw: String) {
        try {
            val json = JSONObject(raw)
            when (json.optString("type")) {
                "peers" -> {
                    val arr = json.optJSONArray("peers") ?: return
                    val list = mutableListOf<RelayPeer>()
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        val id = p.optString("id")
                        if (id.isEmpty() || id == myShortId) continue
                        val nick = p.optString("nick", "Volt User")
                        val srv = p.optString("srv", "Cloud")
                        list.add(RelayPeer(id, nick, srv))
                        storage.saveKnownPeerName(id, nick, srv)
                    }
                    _onlinePeers.value = list.sortedBy { it.nickname.lowercase() }
                }

                "event" -> {
                    val from = json.optString("from")
                    if (from.isEmpty() || from == myShortId) return
                    val nick = json.optString("nick", "Собеседник")
                    val srv = json.optString("srv", "Cloud")
                    val msgId = json.optString("msgId")
                    val ts = json.optLong("ts", System.currentTimeMillis())
                    val roomId = json.optString("roomId").ifBlank { null }
                    val encPayload = json.optString("payload")

                    val seed = if (roomId != null) roomSeed(roomId) else directSeed(from)
                    val plain = decrypt(seed, encPayload) ?: return
                    val inner = JSONObject(plain)
                    val innerType = inner.optString("type")

                    storage.saveKnownPeerName(from, nick, srv)
                    if (roomId != null && ts > storage.getLastRoomSyncMs()) storage.setLastRoomSyncMs(ts)

                    val isChannel = inner.optBoolean("isChannel", false) || (roomId?.startsWith("ch_") == true)
                    val groupId = if (roomId != null && !isChannel) roomId.removePrefix("grp_") else null
                    val channelId = if (roomId != null && isChannel) roomId.removePrefix("ch_") else null
                    val roomName = inner.optString("roomName").ifBlank { null }
                    val ownerId = inner.optString("ownerId").ifBlank { from }

                    if (groupId != null && roomName != null) storage.saveKnownGroup(groupId, roomName)
                    if (channelId != null && roomName != null) storage.saveChannel(ChannelMeta(channelId, roomName, ownerId))

                    when (innerType) {
                        "text" -> {
                            val text = inner.optString("text")
                            if (text.isNotEmpty()) {
                                onEvent(IncomingLanEvent(msgId, from, nick, srv, text, ts, isEncrypted = true, groupId = groupId, groupName = roomName, channelId = channelId, channelName = roomName, channelOwnerId = ownerId))
                            }
                        }

                        "poll" -> {
                            val q = inner.optString("question")
                            val opts = mutableListOf<String>()
                            inner.optJSONArray("options")?.let { a -> for (i in 0 until a.length()) opts.add(a.optString(i)) }
                            if (q.isNotEmpty() && opts.size >= 2) {
                                val poll = PollData(q, opts, isAnonymous = inner.optBoolean("isAnonymous", true), allowsMultiple = inner.optBoolean("allowsMultiple", false))
                                onEvent(IncomingLanEvent(msgId, from, nick, srv, "", ts, poll = poll, isEncrypted = true, groupId = groupId, groupName = roomName, channelId = channelId, channelName = roomName, channelOwnerId = ownerId))
                            }
                        }

                        "reaction" -> {
                            val targetMsgId = inner.optString("targetMsgId").ifBlank { msgId }
                            val emoji = inner.optString("emoji")
                            val delta = inner.optInt("delta", 1)
                            if (emoji.isNotEmpty()) onEvent(IncomingLanEvent(targetMsgId, from, nick, srv, "", ts, groupId = groupId, channelId = channelId, reactionEmoji = emoji, reactionDelta = delta))
                        }

                        "poll_vote" -> {
                            val targetMsgId = inner.optString("targetMsgId").ifBlank { msgId }
                            val optIdx = inner.optInt("optionIndex", -1)
                            val delta = inner.optInt("delta", 1)
                            if (optIdx >= 0) onEvent(IncomingLanEvent(targetMsgId, from, nick, srv, "", ts, groupId = groupId, channelId = channelId, pollVoteOption = optIdx, pollVoteDelta = delta))
                        }

                        "file_start" -> {
                            val fId = inner.optString("fileMsgId")
                            val fileName = inner.optString("fileName", "file.bin")
                            val mimeType = inner.optString("mimeType", "application/octet-stream")
                            val fileSize = inner.optLong("fileSize", 0L)
                            val totalChunks = inner.optInt("totalChunks", 1)
                            val caption = inner.optString("caption", "")
                            val isVoice = inner.optBoolean("isVoice", false)
                            val durationSec = inner.optInt("durationSec", 0)

                            val tmp = File(storage.attachmentsDir, "cloud_${fId.replace(Regex("[^a-zA-Z0-9_-]"), "")}.tmp")
                            if (tmp.exists()) tmp.delete()

                            val state = IncomingCloudFile(fId, from, nick, srv, caption, ts, fileName, mimeType, fileSize, isVoice, durationSec, totalChunks, groupId, roomName, channelId, roomName, ownerId, tmp)
                            incomingFiles[fId] = state

                            val att = AttachmentInfo(fileName, tmp.absolutePath, mimeType, fileSize, isVoice = isVoice, durationSec = durationSec)
                            onEvent(IncomingLanEvent(fId, from, nick, srv, caption, ts, attachment = att, progress = 0f, speedMbps = 0f, isEncrypted = true, groupId = groupId, groupName = roomName, channelId = channelId, channelName = roomName, channelOwnerId = ownerId))
                        }

                        "file_chunk" -> {
                            val fId = inner.optString("fileMsgId")
                            val state = incomingFiles[fId] ?: return
                            val bytes = Base64.decode(inner.optString("data"), Base64.NO_WRAP)
                            FileOutputStream(state.tempFile, true).use { it.write(bytes) }
                            state.receivedBytes += bytes.size
                            state.receivedChunks++

                            val frac = if (state.expectedSize > 0L) (state.receivedBytes.toFloat() / state.expectedSize.toFloat()).coerceIn(0f, 0.99f) else 0.5f
                            val mbps = (state.receivedBytes / (1024f * 1024f)) / (((System.currentTimeMillis() - state.startMs).coerceAtLeast(1L)) / 1000f)
                            val att = AttachmentInfo(state.fileName, state.tempFile.absolutePath, state.mimeType, maxOf(state.expectedSize, state.receivedBytes), isVoice = state.isVoice, durationSec = state.durationSec)
                            onEvent(IncomingLanEvent(fId, state.peerId, state.senderName, state.serverName, state.caption, state.ts, attachment = att, progress = frac, speedMbps = mbps, isEncrypted = true, groupId = state.groupId, groupName = state.groupName, channelId = state.channelId, channelName = state.channelName, channelOwnerId = state.channelOwnerId))
                        }

                        "file_end" -> {
                            val fId = inner.optString("fileMsgId")
                            val state = incomingFiles.remove(fId) ?: return
                            val finalFile = storage.createIncomingFile(state.fileName)
                            if (!state.tempFile.renameTo(finalFile)) {
                                state.tempFile.copyTo(finalFile, overwrite = true)
                                state.tempFile.delete()
                            }
                            if (!state.isVoice) storage.exportToPublicDownloads(finalFile, state.fileName, state.mimeType)
                            val att = AttachmentInfo(state.fileName, finalFile.absolutePath, state.mimeType, finalFile.length(), isVoice = state.isVoice, durationSec = state.durationSec)
                            onEvent(IncomingLanEvent(fId, state.peerId, state.senderName, state.serverName, state.caption, state.ts, attachment = att, progress = null, speedMbps = null, isEncrypted = true, groupId = state.groupId, groupName = state.groupName, channelId = state.channelId, channelName = state.channelName, channelOwnerId = state.channelOwnerId))
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun destroy() {
        enabled = false
        disconnect()
        scope.cancel()
    }
}
