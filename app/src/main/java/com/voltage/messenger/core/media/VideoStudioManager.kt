package com.voltage.messenger.core.media

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.util.Base64
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

const val VOLT_STUDIO_SIGNAL_PREFIX = "@@VOLT_STUDIO_V1@@"

@Immutable
data class StudioPermissions(
    val canMic: Boolean = true,
    val canCamera: Boolean = true,
    val canDraw: Boolean = true,
    val canShareImage: Boolean = false,
    val canShareScreen: Boolean = false,
    val canInvite: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject()
        .put("mic", canMic)
        .put("cam", canCamera)
        .put("draw", canDraw)
        .put("img", canShareImage)
        .put("scr", canShareScreen)
        .put("inv", canInvite)

    companion object {
        val ADMIN_ALL = StudioPermissions(true, true, true, true, true, true)
        val DEFAULT_CALL = StudioPermissions(canMic = true, canCamera = true, canDraw = true, canShareImage = false, canShareScreen = false, canInvite = false)
        val DEFAULT_STREAM = StudioPermissions(canMic = false, canCamera = false, canDraw = false, canShareImage = false, canShareScreen = false, canInvite = false)

        fun fromJson(o: JSONObject?): StudioPermissions {
            if (o == null) return DEFAULT_CALL
            return StudioPermissions(
                canMic = o.optBoolean("mic", true),
                canCamera = o.optBoolean("cam", true),
                canDraw = o.optBoolean("draw", true),
                canShareImage = o.optBoolean("img", false),
                canShareScreen = o.optBoolean("scr", false),
                canInvite = o.optBoolean("inv", false)
            )
        }
    }
}

@Immutable
data class StudioParticipant(
    val id: String,
    val name: String,
    val isAdmin: Boolean = false,
    val micOn: Boolean = true,
    val camOn: Boolean = false,
    val screenOn: Boolean = false,
    val customPerms: StudioPermissions? = null,
    val lastFrame: ImageBitmap? = null
)

@Immutable
data class DrawStroke(
    val id: String = UUID.randomUUID().toString().take(8),
    val authorId: String,
    val colorArgb: Long,
    val widthPx: Float,
    val points: List<Pair<Float, Float>>
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("a", authorId)
        .put("c", colorArgb)
        .put("w", widthPx.toDouble())
        .put("p", JSONArray().apply {
            points.forEach { (x, y) -> put(JSONArray().put(x.toDouble()).put(y.toDouble())) }
        })

    companion object {
        fun fromJson(o: JSONObject): DrawStroke {
            val pts = mutableListOf<Pair<Float, Float>>()
            o.optJSONArray("p")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val pair = arr.optJSONArray(i) ?: continue
                    pts.add(pair.optDouble(0).toFloat() to pair.optDouble(1).toFloat())
                }
            }
            return DrawStroke(
                id = o.optString("id", UUID.randomUUID().toString().take(8)),
                authorId = o.optString("a", ""),
                colorArgb = o.optLong("c", 0xFFFF5722L),
                widthPx = o.optDouble("w", 8.0).toFloat(),
                points = pts
            )
        }
    }
}

@Immutable
data class IncomingStudioInvite(
    val roomId: String,
    val chatId: String,
    val title: String,
    val hostId: String,
    val hostName: String,
    val isStream: Boolean,
    val defaultPerms: StudioPermissions
)

@Immutable
data class VideoStudioState(
    val isActive: Boolean = false,
    val roomId: String = "",
    val chatId: String = "",
    val title: String = "",
    val isStream: Boolean = false,
    val hostId: String = "",
    val myId: String = "",
    val defaultPerms: StudioPermissions = StudioPermissions.DEFAULT_CALL,
    val participants: Map<String, StudioParticipant> = emptyMap(),
    val focusedParticipantId: String? = null,
    val myMicOn: Boolean = true,
    val myCamOn: Boolean = false,
    val isFrontCamera: Boolean = true,
    val myScreenOn: Boolean = false,
    val sharedImage: ImageBitmap? = null,
    val sharedImageAuthor: String? = null,
    val strokes: List<DrawStroke> = emptyList(),
    val incomingInvite: IncomingStudioInvite? = null,
    val statusBanner: String? = null
) {
    val isAdmin: Boolean get() = isActive && myId == hostId

    fun effectivePermsFor(userId: String): StudioPermissions {
        if (userId == hostId) return StudioPermissions.ADMIN_ALL
        return participants[userId]?.customPerms ?: defaultPerms
    }

    val myEffectivePerms: StudioPermissions get() = effectivePermsFor(myId)
}

class VideoStudioManager(
    private val context: Context,
    private val myId: String,
    private val getNickname: () -> String,
    private val onSendSignal: (chatId: String, targetPeerId: String?, payload: String) -> Unit
) {
    private val _state = MutableStateFlow(VideoStudioState(myId = myId))
    val state: StateFlow<VideoStudioState> = _state.asStateFlow()

    private val bgThread = HandlerThread("VoltStudioMedia").apply { start() }
    private val bgHandler = Handler(bgThread.looper)

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var cameraReader: ImageReader? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var screenReader: ImageReader? = null

    private var lastFrameSentMs = 0L

    fun startSession(chatId: String, title: String, isStream: Boolean) {
        val roomId = UUID.randomUUID().toString().take(8)
        val defaults = if (isStream) StudioPermissions.DEFAULT_STREAM else StudioPermissions.DEFAULT_CALL
        val me = StudioParticipant(id = myId, name = getNickname(), isAdmin = true, micOn = true)
        _state.value = VideoStudioState(
            isActive = true,
            roomId = roomId,
            chatId = chatId,
            title = title,
            isStream = isStream,
            hostId = myId,
            myId = myId,
            defaultPerms = defaults,
            participants = mapOf(myId to me),
            focusedParticipantId = myId,
            myMicOn = true,
            statusBanner = if (isStream) "Стрим запущен • Вы администратор" else "Видеозвонок создан • Вы администратор"
        )
        broadcastSignal(
            JSONObject()
                .put("t", "START")
                .put("r", roomId)
                .put("c", chatId)
                .put("title", title)
                .put("h", myId)
                .put("hn", getNickname())
                .put("s", isStream)
                .put("dp", defaults.toJson())
        )
    }

    fun acceptIncomingInvite() {
        val inv = _state.value.incomingInvite ?: return
        val me = StudioParticipant(
            id = myId,
            name = getNickname(),
            isAdmin = false,
            micOn = inv.defaultPerms.canMic
        )
        val host = StudioParticipant(id = inv.hostId, name = inv.hostName, isAdmin = true, micOn = true)
        _state.value = VideoStudioState(
            isActive = true,
            roomId = inv.roomId,
            chatId = inv.chatId,
            title = inv.title,
            isStream = inv.isStream,
            hostId = inv.hostId,
            myId = myId,
            defaultPerms = inv.defaultPerms,
            participants = mapOf(inv.hostId to host, myId to me),
            focusedParticipantId = inv.hostId,
            myMicOn = inv.defaultPerms.canMic,
            incomingInvite = null,
            statusBanner = "Подключено к ${inv.hostName}"
        )
        broadcastSignal(
            JSONObject()
                .put("t", "JOIN")
                .put("r", inv.roomId)
                .put("u", myId)
                .put("n", getNickname())
        )
    }

    fun declineIncomingInvite() {
        _state.update { it.copy(incomingInvite = null) }
    }

    fun invitePeer(peerChatId: String, peerId: String?, peerName: String) {
        val st = _state.value
        if (!st.isActive || !st.myEffectivePerms.canInvite) return
        val payload = VOLT_STUDIO_SIGNAL_PREFIX + JSONObject()
            .put("t", "START")
            .put("r", st.roomId)
            .put("c", st.chatId)
            .put("title", st.title)
            .put("h", st.hostId)
            .put("hn", st.participants[st.hostId]?.name ?: getNickname())
            .put("s", st.isStream)
            .put("dp", st.defaultPerms.toJson())
            .toString()
        onSendSignal(peerChatId, peerId, payload)
        _state.update { it.copy(statusBanner = "Приглашение отправлено: $peerName") }
    }

    fun leaveSession() {
        val st = _state.value
        if (st.isActive) {
            broadcastSignal(
                JSONObject()
                    .put("t", if (st.isAdmin) "END" else "LEAVE")
                    .put("r", st.roomId)
                    .put("u", myId)
            )
        }
        stopCamera()
        stopScreenShare()
        _state.value = VideoStudioState(myId = myId)
    }

    fun toggleMic(): Boolean {
        val st = _state.value
        if (!st.myEffectivePerms.canMic) return false
        val next = !st.myMicOn
        _state.update { s ->
            val me = s.participants[myId]?.copy(micOn = next)
            s.copy(myMicOn = next, participants = if (me != null) s.participants + (myId to me) else s.participants)
        }
        broadcastSignal(JSONObject().put("t", "STATE").put("r", st.roomId).put("u", myId).put("mic", next).put("cam", st.myCamOn).put("scr", st.myScreenOn))
        return true
    }

    @SuppressLint("MissingPermission")
    fun toggleCamera(): Boolean {
        val st = _state.value
        if (!st.myEffectivePerms.canCamera) return false
        if (st.myCamOn) {
            stopCamera()
            _state.update { s ->
                val me = s.participants[myId]?.copy(camOn = false, lastFrame = if (s.myScreenOn) s.participants[myId]?.lastFrame else null)
                s.copy(myCamOn = false, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
            broadcastSignal(JSONObject().put("t", "STATE").put("r", st.roomId).put("u", myId).put("mic", st.myMicOn).put("cam", false).put("scr", st.myScreenOn))
            return true
        }
        stopScreenShare()
        val started = startCameraInternal(st.isFrontCamera)
        if (started) {
            _state.update { s ->
                val me = s.participants[myId]?.copy(camOn = true, screenOn = false)
                s.copy(myCamOn = true, myScreenOn = false, focusedParticipantId = myId, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
            broadcastSignal(JSONObject().put("t", "STATE").put("r", st.roomId).put("u", myId).put("mic", st.myMicOn).put("cam", true).put("scr", false))
        }
        return started
    }

    fun switchCamera() {
        val st = _state.value
        if (!st.myCamOn) return
        val nextFront = !st.isFrontCamera
        _state.update { it.copy(isFrontCamera = nextFront) }
        stopCamera()
        startCameraInternal(nextFront)
    }

    fun startScreenShare(resultCode: Int, data: Intent): Boolean {
        val st = _state.value
        if (!st.myEffectivePerms.canShareScreen) return false
        stopCamera()
        stopScreenShare()
        return try {
            val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val proj = mgr.getMediaProjection(resultCode, data) ?: return false
            mediaProjection = proj
            proj.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopScreenShare()
                }
            }, bgHandler)

            val w = 360
            val h = 640
            val dpi = context.resources.displayMetrics.densityDpi
            val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
            screenReader = reader
            reader.setOnImageAvailableListener({ r ->
                val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastFrameSentMs >= 380L) {
                        lastFrameSentMs = now
                        val plane = img.planes[0]
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding = rowStride - pixelStride * w
                        val rawBmp = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888)
                        rawBmp.copyPixelsFromBuffer(plane.buffer)
                        val cropped = Bitmap.createBitmap(rawBmp, 0, 0, w, h)
                        rawBmp.recycle()
                        publishLocalFrame(cropped, quality = 48)
                    }
                } catch (_: Exception) {
                } finally {
                    img.close()
                }
            }, bgHandler)

            virtualDisplay = proj.createVirtualDisplay(
                "VoltScreenShare", w, h, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface, null, bgHandler
            )
            _state.update { s ->
                val me = s.participants[myId]?.copy(camOn = false, screenOn = true)
                s.copy(myCamOn = false, myScreenOn = true, focusedParticipantId = myId, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
            broadcastSignal(JSONObject().put("t", "STATE").put("r", st.roomId).put("u", myId).put("mic", st.myMicOn).put("cam", false).put("scr", true))
            true
        } catch (_: Exception) {
            ScreenCaptureService.stop(context)
            false
        }
    }

    fun stopScreenShare() {
        try { virtualDisplay?.release() } catch (_: Exception) {}
        virtualDisplay = null
        try { screenReader?.close() } catch (_: Exception) {}
        screenReader = null
        try { mediaProjection?.stop() } catch (_: Exception) {}
        mediaProjection = null
        try { ScreenCaptureService.stop(context) } catch (_: Exception) {}
        val st = _state.value
        if (st.myScreenOn) {
            _state.update { s ->
                val me = s.participants[myId]?.copy(screenOn = false)
                s.copy(myScreenOn = false, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
            broadcastSignal(JSONObject().put("t", "STATE").put("r", st.roomId).put("u", myId).put("mic", st.myMicOn).put("cam", st.myCamOn).put("scr", false))
        }
    }

    fun shareImageFromUri(uri: Uri): Boolean {
        val st = _state.value
        if (!st.myEffectivePerms.canShareImage) return false
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return false
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
            val maxDim = 640f
            val scale = minOf(maxDim / raw.width, maxDim / raw.height, 1f)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true) else raw
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 60, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            _state.update { it.copy(sharedImage = scaled.asImageBitmap(), sharedImageAuthor = getNickname()) }
            broadcastSignal(JSONObject().put("t", "IMG").put("r", st.roomId).put("u", myId).put("n", getNickname()).put("b", b64))
            true
        } catch (_: Exception) { false }
    }

    fun clearSharedImage() {
        val st = _state.value
        if (!st.isAdmin && !st.myEffectivePerms.canShareImage) return
        _state.update { it.copy(sharedImage = null, sharedImageAuthor = null) }
        broadcastSignal(JSONObject().put("t", "IMG_CLR").put("r", st.roomId).put("u", myId))
    }

    fun addDrawStroke(colorArgb: Long, widthPx: Float, points: List<Pair<Float, Float>>): Boolean {
        val st = _state.value
        if (!st.myEffectivePerms.canDraw || points.size < 2) return false
        val stroke = DrawStroke(authorId = myId, colorArgb = colorArgb, widthPx = widthPx, points = points)
        _state.update { it.copy(strokes = (it.strokes + stroke).takeLast(120)) }
        broadcastSignal(JSONObject().put("t", "DRAW").put("r", st.roomId).put("u", myId).put("d", stroke.toJson()))
        return true
    }

    fun undoMyLastStroke() {
        val st = _state.value
        val last = st.strokes.lastOrNull { it.authorId == myId || st.isAdmin } ?: return
        _state.update { s -> s.copy(strokes = s.strokes.filterNot { it.id == last.id }) }
        broadcastSignal(JSONObject().put("t", "DRAW_DEL").put("r", st.roomId).put("id", last.id))
    }

    fun clearBoard() {
        val st = _state.value
        if (!st.isAdmin && !st.myEffectivePerms.canDraw) return
        _state.update { it.copy(strokes = emptyList()) }
        broadcastSignal(JSONObject().put("t", "DRAW_CLR").put("r", st.roomId).put("u", myId))
    }

    fun focusParticipant(userId: String) {
        _state.update { it.copy(focusedParticipantId = userId) }
    }

    // --- Административные функции ---

    fun updateDefaultPermissions(perms: StudioPermissions) {
        val st = _state.value
        if (!st.isAdmin) return
        _state.update { it.copy(defaultPerms = perms) }
        broadcastSignal(JSONObject().put("t", "PERM_DEF").put("r", st.roomId).put("p", perms.toJson()))
    }

    fun updateUserPermissions(targetId: String, perms: StudioPermissions?) {
        val st = _state.value
        if (!st.isAdmin || targetId == myId) return
        _state.update { s ->
            val p = s.participants[targetId]?.copy(customPerms = perms)
            s.copy(participants = if (p != null) s.participants + (targetId to p) else s.participants)
        }
        val msg = JSONObject().put("t", "PERM_USER").put("r", st.roomId).put("target", targetId)
        if (perms != null) msg.put("p", perms.toJson())
        broadcastSignal(msg)
    }

    fun kickParticipant(targetId: String) {
        val st = _state.value
        if (!st.isAdmin || targetId == myId) return
        _state.update { it.copy(participants = it.participants - targetId) }
        broadcastSignal(JSONObject().put("t", "KICK").put("r", st.roomId).put("target", targetId))
    }

    // --- Обработка входящих сигналов из LAN и Cloudflare Relay ---

    fun handleIncomingSignal(senderId: String, senderName: String, rawText: String): Boolean {
        if (!rawText.startsWith(VOLT_STUDIO_SIGNAL_PREFIX)) return false
        return try {
            val o = JSONObject(rawText.removePrefix(VOLT_STUDIO_SIGNAL_PREFIX))
            val type = o.optString("t")
            val roomId = o.optString("r")
            val st = _state.value

            when (type) {
                "START" -> {
                    if (!st.isActive && o.optString("h") != myId) {
                        _state.update {
                            it.copy(
                                incomingInvite = IncomingStudioInvite(
                                    roomId = roomId,
                                    chatId = o.optString("c"),
                                    title = o.optString("title", senderName),
                                    hostId = o.optString("h", senderId),
                                    hostName = o.optString("hn", senderName),
                                    isStream = o.optBoolean("s", false),
                                    defaultPerms = StudioPermissions.fromJson(o.optJSONObject("dp"))
                                )
                            )
                        }
                    }
                }
                "JOIN" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        val uname = o.optString("n", senderName)
                        val part = StudioParticipant(id = uid, name = uname, isAdmin = uid == st.hostId, micOn = st.defaultPerms.canMic)
                        _state.update { it.copy(participants = it.participants + (uid to part), statusBanner = "$uname присоединился") }
                        if (st.isAdmin) {
                            broadcastSignal(JSONObject().put("t", "PERM_DEF").put("r", st.roomId).put("p", st.defaultPerms.toJson()))
                        }
                    }
                }
                "LEAVE" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        _state.update { it.copy(participants = it.participants - uid) }
                    }
                }
                "END" -> {
                    if (st.isActive && st.roomId == roomId) {
                        stopCamera()
                        stopScreenShare()
                        _state.value = VideoStudioState(myId = myId)
                    } else if (st.incomingInvite?.roomId == roomId) {
                        _state.update { it.copy(incomingInvite = null) }
                    }
                }
                "KICK" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val target = o.optString("target")
                        if (target == myId) {
                            stopCamera()
                            stopScreenShare()
                            _state.value = VideoStudioState(myId = myId)
                        } else {
                            _state.update { it.copy(participants = it.participants - target) }
                        }
                    }
                }
                "STATE" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        _state.update { s ->
                            val cur = s.participants[uid] ?: StudioParticipant(uid, senderName, uid == s.hostId)
                            val updated = cur.copy(
                                micOn = o.optBoolean("mic", cur.micOn),
                                camOn = o.optBoolean("cam", cur.camOn),
                                screenOn = o.optBoolean("scr", cur.screenOn)
                            )
                            s.copy(participants = s.participants + (uid to updated))
                        }
                    }
                }
                "FRAME" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        if (uid != myId) {
                            val bytes = Base64.decode(o.optString("b"), Base64.DEFAULT)
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            if (bmp != null) {
                                _state.update { s ->
                                    val cur = s.participants[uid] ?: StudioParticipant(uid, senderName, uid == s.hostId, camOn = true)
                                    val updated = cur.copy(lastFrame = bmp, camOn = true)
                                    s.copy(participants = s.participants + (uid to updated))
                                }
                            }
                        }
                    }
                }
                "IMG" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        if (st.effectivePermsFor(uid).canShareImage) {
                            val bytes = Base64.decode(o.optString("b"), Base64.DEFAULT)
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            if (bmp != null) {
                                _state.update { it.copy(sharedImage = bmp, sharedImageAuthor = o.optString("n", senderName)) }
                            }
                        }
                    }
                }
                "IMG_CLR" -> {
                    if (st.isActive && st.roomId == roomId) {
                        _state.update { it.copy(sharedImage = null, sharedImageAuthor = null) }
                    }
                }
                "DRAW" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val uid = o.optString("u", senderId)
                        if (st.effectivePermsFor(uid).canDraw) {
                            val stroke = DrawStroke.fromJson(o.getJSONObject("d"))
                            _state.update { it.copy(strokes = (it.strokes + stroke).takeLast(120)) }
                        }
                    }
                }
                "DRAW_DEL" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val sid = o.optString("id")
                        _state.update { s -> s.copy(strokes = s.strokes.filterNot { it.id == sid }) }
                    }
                }
                "DRAW_CLR" -> {
                    if (st.isActive && st.roomId == roomId) {
                        _state.update { it.copy(strokes = emptyList()) }
                    }
                }
                "PERM_DEF" -> {
                    if (st.isActive && st.roomId == roomId && !st.isAdmin) {
                        val nextPerms = StudioPermissions.fromJson(o.optJSONObject("p"))
                        _state.update { it.copy(defaultPerms = nextPerms, statusBanner = "Админ обновил права комнаты") }
                        enforceMyPermissions()
                    }
                }
                "PERM_USER" -> {
                    if (st.isActive && st.roomId == roomId) {
                        val target = o.optString("target")
                        val custom = o.optJSONObject("p")?.let { StudioPermissions.fromJson(it) }
                        _state.update { s ->
                            val cur = s.participants[target]
                            val nextMap = if (cur != null) s.participants + (target to cur.copy(customPerms = custom)) else s.participants
                            s.copy(
                                participants = nextMap,
                                statusBanner = if (target == myId) "Админ изменил ваши права" else s.statusBanner
                            )
                        }
                        if (target == myId) enforceMyPermissions()
                    }
                }
            }
            true
        } catch (_: Exception) {
            true
        }
    }

    private fun enforceMyPermissions() {
        val st = _state.value
        val perms = st.myEffectivePerms
        if (!perms.canCamera && st.myCamOn) {
            stopCamera()
            _state.update { s ->
                val me = s.participants[myId]?.copy(camOn = false)
                s.copy(myCamOn = false, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
        }
        if (!perms.canShareScreen && st.myScreenOn) {
            stopScreenShare()
        }
        if (!perms.canMic && st.myMicOn) {
            _state.update { s ->
                val me = s.participants[myId]?.copy(micOn = false)
                s.copy(myMicOn = false, participants = if (me != null) s.participants + (myId to me) else s.participants)
            }
        }
    }

    private fun broadcastSignal(json: JSONObject) {
        val st = _state.value
        if (!st.isActive) return
        onSendSignal(st.chatId, null, VOLT_STUDIO_SIGNAL_PREFIX + json.toString())
    }

    @SuppressLint("MissingPermission")
    private fun startCameraInternal(useFront: Boolean): Boolean {
        return try {
            val mgr = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val targetFacing = if (useFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val camId = mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
            } ?: mgr.cameraIdList.firstOrNull() ?: return false

            val sensorOrientation = mgr.getCameraCharacteristics(camId).get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            val reader = ImageReader.newInstance(320, 240, ImageFormat.YUV_420_888, 2)
            cameraReader = reader
            reader.setOnImageAvailableListener({ r ->
                val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastFrameSentMs >= 320L) {
                        lastFrameSentMs = now
                        val bmp = yuvToBitmap(img, sensorOrientation, useFront)
                        if (bmp != null) publishLocalFrame(bmp, quality = 45)
                    }
                } catch (_: Exception) {
                } finally {
                    img.close()
                }
            }, bgHandler)

            mgr.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    try {
                        val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(reader.surface)
                        }
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(listOf(reader.surface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                captureSession = session
                                try { session.setRepeatingRequest(req.build(), null, bgHandler) } catch (_: Exception) {}
                            }
                            override fun onConfigureFailed(session: CameraCaptureSession) {}
                        }, bgHandler)
                    } catch (_: Exception) {}
                }
                override fun onDisconnected(camera: CameraDevice) { stopCamera() }
                override fun onError(camera: CameraDevice, error: Int) { stopCamera() }
            }, bgHandler)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun stopCamera() {
        try { captureSession?.close() } catch (_: Exception) {}
        captureSession = null
        try { cameraDevice?.close() } catch (_: Exception) {}
        cameraDevice = null
        try { cameraReader?.close() } catch (_: Exception) {}
        cameraReader = null
    }

    private fun publishLocalFrame(bitmap: Bitmap, quality: Int) {
        val st = _state.value
        if (!st.isActive) return
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val imgBmp = bitmap.asImageBitmap()
        _state.update { s ->
            val me = s.participants[myId]?.copy(lastFrame = imgBmp)
            s.copy(participants = if (me != null) s.participants + (myId to me) else s.participants)
        }
        broadcastSignal(JSONObject().put("t", "FRAME").put("r", st.roomId).put("u", myId).put("b", b64))
    }

    private fun yuvToBitmap(image: Image, rotationDeg: Int, mirror: Boolean): Bitmap? {
        val w = image.width
        val h = image.height
        val nv21 = ByteArray(w * h * 3 / 2)
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val yRowStride = yPlane.rowStride
        var pos = 0
        for (row in 0 until h) {
            yBuf.position(row * yRowStride)
            yBuf.get(nv21, pos, w)
            pos += w
        }

        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer
        val uvRowStride = vPlane.rowStride
        val uvPixelStride = vPlane.pixelStride
        val halfH = h / 2
        val halfW = w / 2
        for (row in 0 until halfH) {
            for (col in 0 until halfW) {
                val idx = row * uvRowStride + col * uvPixelStride
                nv21[pos++] = vBuf.get(idx)
                nv21[pos++] = uBuf.get(idx)
            }
        }

        val yuv = YuvImage(nv21, ImageFormat.NV21, w, h, null)
        val out = ByteArrayOutputStream()
        yuv.compressToJpeg(Rect(0, 0, w, h), 65, out)
        val raw = BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size()) ?: return null
        val matrix = Matrix().apply {
            postRotate(rotationDeg.toFloat())
            if (mirror) postScale(-1f, 1f)
        }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated != raw) raw.recycle()
        return rotated
    }

    fun destroy() {
        stopCamera()
        stopScreenShare()
        bgThread.quitSafely()
    }
}
