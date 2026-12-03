package com.voltage.messenger.core.storage

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.voltage.messenger.core.crypto.VoltCrypto
import com.voltage.messenger.model.AppThemeConfig
import com.voltage.messenger.model.AttachmentInfo
import com.voltage.messenger.model.ChannelMeta
import com.voltage.messenger.model.ChatMessage
import com.voltage.messenger.model.DEFAULT_AI_SYSTEM_PROMPT
import com.voltage.messenger.model.DEFAULT_RELAY_URL
import com.voltage.messenger.model.PollData
import com.voltage.messenger.model.ReplyPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

class ChatStorage(private val context: Context) {
    private val prefs = context.getSharedPreferences("volt_messenger_prefs", Context.MODE_PRIVATE)
    private val messagesFile = File(context.filesDir, "messages_v4.json")
    private val peersFile = File(context.filesDir, "known_peers_v1.json")
    private val groupsFile = File(context.filesDir, "known_groups_v1.json")
    private val channelsFile = File(context.filesDir, "known_channels_v1.json")
    private val pinsFile = File(context.filesDir, "pins_v1.json")
    private val archiveFile = File(context.filesDir, "archive_v1.json")
    val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }

    fun getDeviceId(): String {
        val existing = prefs.getString("device_id", null)
        if (existing != null) return existing
        val created = UUID.randomUUID().toString().replace("-", "").take(10)
        prefs.edit().putString("device_id", created).apply()
        return created
    }

    fun getShortId(): String = getDeviceId().take(6)

    fun getNickname(): String = prefs.getString("nickname", null) ?: Build.MODEL.take(16).ifBlank { "Volt User" }

    fun setNickname(name: String) {
        val clean = name.trim().take(24)
        if (clean.isNotEmpty()) prefs.edit().putString("nickname", clean).apply()
    }

    fun getServerName(): String {
        val existing = prefs.getString("server_name", null)
        if (!existing.isNullOrBlank()) return existing
        val modelPart = Build.MODEL.replace(Regex("[^a-zA-Z0-9]"), "").take(8).ifEmpty { "Node" }
        return "Volt-$modelPart"
    }

    fun setServerName(name: String) {
        val clean = name.trim().take(24)
        if (clean.isNotEmpty()) prefs.edit().putString("server_name", clean).apply()
    }

    fun getLastRoomSyncMs(): Long = prefs.getLong("last_room_sync_ms", 0L)
    fun setLastRoomSyncMs(ts: Long) { prefs.edit().putLong("last_room_sync_ms", ts).apply() }

    fun loadThemeConfig(): AppThemeConfig {
        return AppThemeConfig(
            themeMode = prefs.getInt("theme_mode", 0),
            accentPreset = prefs.getInt("accent_preset", 0),
            bubbleRadius = prefs.getInt("bubble_radius", 20),
            wallpaperStyle = prefs.getInt("wallpaper_style", 1),
            aiSystemPrompt = prefs.getString("ai_system_prompt", DEFAULT_AI_SYSTEM_PROMPT) ?: DEFAULT_AI_SYSTEM_PROMPT,
            aiControlEnabled = prefs.getBoolean("ai_control_enabled", true),
            relayEnabled = prefs.getBoolean("relay_v2_enabled", true),
            relayUrl = prefs.getString("relay_v2_url", DEFAULT_RELAY_URL)?.ifBlank { DEFAULT_RELAY_URL } ?: DEFAULT_RELAY_URL,
            bubbleGradient = prefs.getInt("bubble_gradient", 1),
            fontFamilyPreset = prefs.getInt("font_family_preset", 0),
            fontScale = prefs.getFloat("font_scale", 1.0f).coerceIn(0.85f, 1.25f),
            blurEnabled = prefs.getBoolean("blur_enabled", true),
            blurIntensity = prefs.getFloat("blur_intensity", 0.65f).coerceIn(0.2f, 1.0f),
            animationSpeed = prefs.getFloat("animation_speed", 1.0f).coerceIn(0.65f, 1.45f),
            airdropEffectEnabled = prefs.getBoolean("airdrop_effect_enabled", true),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            compactLandscapeScale = prefs.getFloat("compact_landscape_scale", 0.86f).coerceIn(0.76f, 0.96f),
            sendByEnter = prefs.getBoolean("send_by_enter", false),
            largeEmoji = prefs.getBoolean("large_emoji", true),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            privateNotifications = prefs.getBoolean("private_notifications", false),
            blockScreenshots = prefs.getBoolean("block_screenshots", false),
            autoExportDownloads = prefs.getBoolean("auto_export_downloads", true)
        )
    }

    fun saveThemeConfig(cfg: AppThemeConfig) {
        prefs.edit()
            .putInt("theme_mode", cfg.themeMode)
            .putInt("accent_preset", cfg.accentPreset)
            .putInt("bubble_radius", cfg.bubbleRadius)
            .putInt("wallpaper_style", cfg.wallpaperStyle)
            .putString("ai_system_prompt", cfg.aiSystemPrompt)
            .putBoolean("ai_control_enabled", cfg.aiControlEnabled)
            .putBoolean("relay_v2_enabled", cfg.relayEnabled)
            .putString("relay_v2_url", cfg.relayUrl.ifBlank { DEFAULT_RELAY_URL })
            .putInt("bubble_gradient", cfg.bubbleGradient)
            .putInt("font_family_preset", cfg.fontFamilyPreset)
            .putFloat("font_scale", cfg.fontScale)
            .putBoolean("blur_enabled", cfg.blurEnabled)
            .putFloat("blur_intensity", cfg.blurIntensity)
            .putFloat("animation_speed", cfg.animationSpeed)
            .putBoolean("airdrop_effect_enabled", cfg.airdropEffectEnabled)
            .putBoolean("haptics_enabled", cfg.hapticsEnabled)
            .putFloat("compact_landscape_scale", cfg.compactLandscapeScale)
            .putBoolean("send_by_enter", cfg.sendByEnter)
            .putBoolean("large_emoji", cfg.largeEmoji)
            .putBoolean("notifications_enabled", cfg.notificationsEnabled)
            .putBoolean("private_notifications", cfg.privateNotifications)
            .putBoolean("block_screenshots", cfg.blockScreenshots)
            .putBoolean("auto_export_downloads", cfg.autoExportDownloads)
            .apply()
    }

    fun getStorageStats(): Pair<Long, Long> {
        fun dirSize(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return dirSize(attachmentsDir) to dirSize(context.cacheDir)
    }

    fun clearCache(): Long {
        var freed = 0L
        context.cacheDir.walkTopDown().filter { it.isFile }.forEach { f ->
            val len = f.length()
            if (f.delete()) freed += len
        }
        attachmentsDir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { f ->
            val len = f.length()
            if (f.delete()) freed += len
        }
        return freed
    }

    fun getKeyFingerprintEmojis(seed: String = getDeviceId()): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return VoltCrypto.emojisFromHash(bytes)
    }

    fun readAttachmentMeta(uri: Uri): AttachmentInfo? {
        return try {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            val cr = context.contentResolver
            var displayName = "file_${System.currentTimeMillis()}"
            var sizeBytes = 0L
            cr.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mime = cr.getType(uri) ?: "application/octet-stream"
            AttachmentInfo(displayName, "", mime, sizeBytes, uriString = uri.toString())
        } catch (_: Exception) { null }
    }

    suspend fun copyUriToLocal(info: AttachmentInfo): AttachmentInfo = withContext(Dispatchers.IO) {
        if (info.localPath.isNotEmpty() && File(info.localPath).exists()) return@withContext info
        val uriStr = info.uriString ?: return@withContext info
        val uri = Uri.parse(uriStr)
        val safeName = "${System.currentTimeMillis()}_${info.name.replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ._-]"), "_")}"
        val outFile = File(attachmentsDir, safeName)
        context.contentResolver.openInputStream(uri)?.use { inp ->
            outFile.outputStream().use { out -> inp.copyTo(out, 256 * 1024) }
        }
        info.copy(localPath = outFile.absolutePath, sizeBytes = outFile.length())
    }

    suspend fun copyUriToLocalWithProgress(
        info: AttachmentInfo,
        onProgress: (Float, Float) -> Unit
    ): AttachmentInfo = withContext(Dispatchers.IO) {
        if (info.localPath.isNotEmpty() && File(info.localPath).exists()) {
            onProgress(1f, 0f)
            return@withContext info
        }
        val uriStr = info.uriString ?: return@withContext info
        val uri = Uri.parse(uriStr)
        val safeName = "${System.currentTimeMillis()}_${info.name.replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ._-]"), "_")}"
        val outFile = File(attachmentsDir, safeName)
        val total = info.sizeBytes.coerceAtLeast(1L)
        var copied = 0L
        val startedAt = System.currentTimeMillis()
        var lastReport = 0L
        try {
            context.contentResolver.openInputStream(uri)?.use { inp ->
                outFile.outputStream().use { out ->
                    val buf = ByteArray(256 * 1024)
                    while (true) {
                        val read = inp.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        copied += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 80L) {
                            val sec = ((now - startedAt).coerceAtLeast(1L)) / 1000f
                            val mbps = (copied / (1024f * 1024f)) / sec
                            onProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 0.99f), mbps)
                            lastReport = now
                        }
                    }
                }
            }
            onProgress(1f, 0f)
            info.copy(localPath = outFile.absolutePath, sizeBytes = outFile.length())
        } catch (_: Exception) {
            outFile.delete()
            info
        }
    }

    fun createIncomingFile(fileName: String): File {
        val safe = "${System.currentTimeMillis()}_${fileName.replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ._-]"), "_")}"
        return File(attachmentsDir, safe)
    }

    fun exportToPublicDownloads(sourceFile: File, displayName: String, mimeType: String) {
        if (!prefs.getBoolean("auto_export_downloads", true)) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val folder = if (displayName.endsWith(".gguf", ignoreCase = true)) {
            Environment.DIRECTORY_DOWNLOADS + "/VoltModels"
        } else {
            Environment.DIRECTORY_DOWNLOADS + "/VoltMessenger"
        }
        try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, folder)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out, 256 * 1024) }
            }
        } catch (_: Exception) {}
    }

    fun saveKnownPeerName(peerId: String, nickname: String, serverName: String) {
        try {
            val root = if (peersFile.exists()) JSONObject(peersFile.readText()) else JSONObject()
            root.put(peerId, JSONObject().put("nick", nickname).put("srv", serverName))
            peersFile.writeText(root.toString())
        } catch (_: Exception) {}
    }

    fun loadKnownPeers(): Map<String, Pair<String, String>> {
        val result = mutableMapOf<String, Pair<String, String>>()
        if (!peersFile.exists()) return result
        try {
            val root = JSONObject(peersFile.readText())
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                result[id] = o.optString("nick", id) to o.optString("srv", "Volt-Node")
            }
        } catch (_: Exception) {}
        return result
    }

    fun saveKnownGroup(groupId: String, groupName: String) {
        try {
            val root = if (groupsFile.exists()) JSONObject(groupsFile.readText()) else JSONObject()
            root.put(groupId, groupName)
            groupsFile.writeText(root.toString())
        } catch (_: Exception) {}
    }

    fun loadKnownGroups(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        if (!groupsFile.exists()) return result
        try {
            val root = JSONObject(groupsFile.readText())
            val keys = root.keys()
            while (keys.hasNext()) { val id = keys.next(); result[id] = root.optString(id, "Группа") }
        } catch (_: Exception) {}
        return result
    }

    fun saveChannel(meta: ChannelMeta) {
        try {
            val root = if (channelsFile.exists()) JSONObject(channelsFile.readText()) else JSONObject()
            root.put(meta.id, JSONObject().put("title", meta.title).put("ownerId", meta.ownerId))
            channelsFile.writeText(root.toString())
        } catch (_: Exception) {}
    }

    fun loadChannels(): Map<String, ChannelMeta> {
        val result = mutableMapOf<String, ChannelMeta>()
        if (!channelsFile.exists()) return result
        try {
            val root = JSONObject(channelsFile.readText())
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                result[id] = ChannelMeta(id, o.optString("title", "Канал"), o.optString("ownerId", ""))
            }
        } catch (_: Exception) {}
        return result
    }

    fun saveArchivedChats(archived: Set<String>) {
        try {
            archiveFile.writeText(JSONArray().apply { archived.forEach { put(it) } }.toString())
        } catch (_: Exception) {}
    }

    fun loadArchivedChats(): Set<String> {
        if (!archiveFile.exists()) return emptySet()
        return try {
            val arr = JSONArray(archiveFile.readText())
            buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
        } catch (_: Exception) { emptySet() }
    }

    fun savePins(pinnedChats: Set<String>, pinnedMessages: Map<String, String>) {
        try {
            val root = JSONObject()
            root.put("chats", JSONArray().apply { pinnedChats.forEach { put(it) } })
            root.put("messages", JSONObject().apply { pinnedMessages.forEach { (k, v) -> put(k, v) } })
            pinsFile.writeText(root.toString())
        } catch (_: Exception) {}
    }

    fun loadPins(): Pair<Set<String>, Map<String, String>> {
        if (!pinsFile.exists()) return emptySet<String>() to emptyMap()
        return try {
            val root = JSONObject(pinsFile.readText())
            val chats = mutableSetOf<String>()
            root.optJSONArray("chats")?.let { a -> for (i in 0 until a.length()) chats.add(a.optString(i)) }
            val msgs = mutableMapOf<String, String>()
            root.optJSONObject("messages")?.let { o ->
                val keys = o.keys()
                while (keys.hasNext()) { val k = keys.next(); msgs[k] = o.optString(k) }
            }
            chats to msgs
        } catch (_: Exception) { emptySet<String>() to emptyMap() }
    }

    fun loadMessages(): MutableMap<String, MutableList<ChatMessage>> {
        val result = mutableMapOf<String, MutableList<ChatMessage>>()
        if (!messagesFile.exists()) return result
        try {
            val root = JSONObject(messagesFile.readText())
            val keys = root.keys()
            while (keys.hasNext()) {
                val chatId = keys.next()
                val arr = root.optJSONArray(chatId) ?: continue
                val list = mutableListOf<ChatMessage>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val reply = o.optJSONObject("replyTo")?.let { ReplyPreview(it.optString("senderName"), it.optString("text")) }
                    val att = o.optJSONObject("attachment")?.let {
                        AttachmentInfo(it.optString("name"), it.optString("localPath"), it.optString("mimeType", "application/octet-stream"), it.optLong("sizeBytes", 0L), uriString = it.optString("uriString").ifBlank { null }, isVoice = it.optBoolean("isVoice", false), durationSec = it.optInt("durationSec", 0))
                    }
                    val poll = o.optJSONObject("poll")?.let { pObj ->
                        val opts = mutableListOf<String>()
                        pObj.optJSONArray("options")?.let { oa -> for (k in 0 until oa.length()) opts.add(oa.optString(k)) }
                        val votes = mutableMapOf<Int, Int>()
                        pObj.optJSONObject("votes")?.let { vo ->
                            val vk = vo.keys()
                            while (vk.hasNext()) { val idx = vk.next().toIntOrNull() ?: continue; votes[idx] = vo.optInt(idx.toString(), 0) }
                        }
                        val myV = mutableSetOf<Int>()
                        pObj.optJSONArray("myVotes")?.let { ma -> for (k in 0 until ma.length()) myV.add(ma.optInt(k)) }
                        PollData(pObj.optString("question"), opts, votes, myV, pObj.optBoolean("isAnonymous", true), pObj.optBoolean("allowsMultiple", false))
                    }
                    val reactionsMap = mutableMapOf<String, Int>()
                    o.optJSONObject("reactions")?.let { rObj ->
                        val rk = rObj.keys()
                        while (rk.hasNext()) { val e = rk.next(); val cnt = rObj.optInt(e, 0); if (cnt > 0) reactionsMap[e] = cnt }
                    }
                    val myReactionsSet = mutableSetOf<String>()
                    o.optJSONArray("myReactions")?.let { mArr -> for (j in 0 until mArr.length()) myReactionsSet.add(mArr.optString(j)) }

                    val ts = o.optLong("timestamp", System.currentTimeMillis())
                    list.add(
                        ChatMessage(
                            id = o.optString("id"), chatId = chatId, senderName = o.optString("senderName"),
                            text = o.optString("text"), isFromMe = o.optBoolean("isFromMe"), timestamp = ts,
                            timeLabel = ChatMessage.formatTime(ts), isRead = o.optBoolean("isRead", true),
                            isMediaDemo = o.optBoolean("isMediaDemo", false), replyTo = reply, attachment = att,
                            poll = poll, isEncrypted = o.optBoolean("isEncrypted", false),
                            reactions = reactionsMap, myReactions = myReactionsSet,
                            isEdited = o.optBoolean("isEdited", false),
                            forwardedFrom = o.optString("forwardedFrom").ifBlank { null }
                        )
                    )
                }
                result[chatId] = list
            }
        } catch (_: Exception) {}
        return result
    }

    fun saveMessages(map: Map<String, List<ChatMessage>>) {
        try {
            val root = JSONObject()
            map.forEach { (chatId, list) ->
                val arr = JSONArray()
                list.takeLast(150).forEach { msg ->
                    val o = JSONObject()
                        .put("id", msg.id).put("senderName", msg.senderName).put("text", msg.text)
                        .put("isFromMe", msg.isFromMe).put("timestamp", msg.timestamp).put("isRead", msg.isRead)
                        .put("isMediaDemo", msg.isMediaDemo).put("isEncrypted", msg.isEncrypted)
                        .put("isEdited", msg.isEdited)
                    msg.forwardedFrom?.let { o.put("forwardedFrom", it) }
                    msg.replyTo?.let { o.put("replyTo", JSONObject().put("senderName", it.senderName).put("text", it.text)) }
                    msg.attachment?.let {
                        o.put("attachment", JSONObject().put("name", it.name).put("localPath", it.localPath).put("mimeType", it.mimeType).put("sizeBytes", it.sizeBytes).put("uriString", it.uriString ?: "").put("isVoice", it.isVoice).put("durationSec", it.durationSec))
                    }
                    msg.poll?.let { p ->
                        o.put("poll", JSONObject().put("question", p.question).put("options", JSONArray().apply { p.options.forEach { put(it) } }).put("votes", JSONObject().apply { p.votes.forEach { (k, v) -> if (v > 0) put(k.toString(), v) } }).put("myVotes", JSONArray().apply { p.myVotes.forEach { put(it) } }).put("isAnonymous", p.isAnonymous).put("allowsMultiple", p.allowsMultiple))
                    }
                    if (msg.reactions.isNotEmpty()) o.put("reactions", JSONObject().apply { msg.reactions.forEach { (e, c) -> if (c > 0) put(e, c) } })
                    if (msg.myReactions.isNotEmpty()) o.put("myReactions", JSONArray().apply { msg.myReactions.forEach { put(it) } })
                    arr.put(o)
                }
                root.put(chatId, arr)
            }
            messagesFile.writeText(root.toString())
        } catch (_: Exception) {}
    }
}
