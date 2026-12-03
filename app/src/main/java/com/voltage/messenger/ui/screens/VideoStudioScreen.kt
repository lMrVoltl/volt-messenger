package com.voltage.messenger.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voltage.messenger.core.media.IncomingStudioInvite
import com.voltage.messenger.core.media.ScreenCaptureService
import com.voltage.messenger.core.media.StudioPermissions
import com.voltage.messenger.core.media.VideoStudioManager
import com.voltage.messenger.core.media.VideoStudioState
import com.voltage.messenger.model.ChatRoom
import com.voltage.messenger.model.ChatType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IncomingStudioBanner(
    invite: IncomingStudioInvite,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var visible by remember(invite.roomId) { mutableStateOf(false) }
    LaunchedEffect(invite.roomId) {
        delay(190L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(spring(dampingRatio = 0.78f, stiffness = 260f)) { -it } +
            scaleIn(spring(dampingRatio = 0.80f, stiffness = 280f), initialScale = 0.88f) +
            fadeIn(tween(240)),
        exit = slideOutVertically(tween(180)) { -it } + fadeOut(tween(160))
    ) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (invite.isStream) "LIVE-стрим • ${invite.title}" else "Видеозвонок • ${invite.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Ведущий: ${invite.hostName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            TextButton(onClick = onDecline) { Text("Сброс", color = MaterialTheme.colorScheme.error) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onAccept)
            ) {
                Text(
                    "Войти",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoStudioScreen(
    state: VideoStudioState,
    manager: VideoStudioManager,
    invitableChats: List<ChatRoom>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val myPerms = state.myEffectivePerms

    var isDrawMode by remember { mutableStateOf(false) }
    var brushColor by remember { mutableLongStateOf(0xFFFF6D00L) }
    var brushWidth by remember { mutableFloatStateOf(9f) }
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    var showAdminSheet by remember { mutableStateOf(false) }
    var showInviteSheet by remember { mutableStateOf(false) }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) manager.toggleCamera()
        else Toast.makeText(context, "Нужен доступ к камере", Toast.LENGTH_SHORT).show()
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            ScreenCaptureService.start(context)
            scope.launch {
                delay(180L)
                val ok = manager.startScreenShare(res.resultCode, res.data!!)
                if (!ok) Toast.makeText(context, "Не удалось запустить захват экрана", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (!manager.shareImageFromUri(uri)) {
                Toast.makeText(context, "Нет прав или ошибка загрузки фото", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val focusedParticipant = state.participants[state.focusedParticipantId]
        ?: state.participants[state.hostId]
        ?: state.participants.values.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0D14), Color(0xFF111827), Color(0xFF0A0D14))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Основная сцена (видео / экран / добавленное изображение / доска для рисования)
        Box(modifier = Modifier.fillMaxSize()) {
            val sharedImg = state.sharedImage
            val focusedFrame = focusedParticipant?.lastFrame
            when {
                sharedImg != null -> {
                    Image(
                        bitmap = sharedImg,
                        contentDescription = "Изображение на сцене",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                focusedFrame != null -> {
                    Image(
                        bitmap = focusedFrame,
                        contentDescription = focusedParticipant?.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(scheme.primary.copy(alpha = 0.22f))
                                .border(2.dp, scheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (focusedParticipant?.name ?: state.title).take(1).uppercase(),
                                color = Color.White,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            focusedParticipant?.name ?: state.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (state.isStream) "Стрим активен • включите камеру, экран или доску"
                            else "Камера выключена • можно включить видео, экран или рисование",
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Слой интерактивного рисования поверх сцены
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isDrawMode, myPerms.canDraw, brushColor, brushWidth) {
                        if (isDrawMode && myPerms.canDraw) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activePoints.clear()
                                    if (size.width > 0 && size.height > 0) {
                                        activePoints.add((offset.x / size.width) to (offset.y / size.height))
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (size.width > 0 && size.height > 0) {
                                        activePoints.add((change.position.x / size.width) to (change.position.y / size.height))
                                    }
                                },
                                onDragEnd = {
                                    if (activePoints.size >= 2) {
                                        manager.addDrawStroke(brushColor, brushWidth, activePoints.toList())
                                    }
                                    activePoints.clear()
                                },
                                onDragCancel = { activePoints.clear() }
                            )
                        }
                    }
            ) {
                fun drawNormStroke(pts: List<Pair<Float, Float>>, color: Color, width: Float) {
                    if (pts.size < 2) return
                    val path = Path().apply {
                        moveTo(pts[0].first * size.width, pts[0].second * size.height)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].first * size.width, pts[i].second * size.height)
                        }
                    }
                    drawPath(path, color = color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                state.strokes.forEach { s ->
                    drawNormStroke(s.points, Color(s.colorArgb), s.widthPx)
                }
                if (activePoints.size >= 2) {
                    drawNormStroke(activePoints, Color(brushColor), brushWidth)
                }
            }
        }

        // 2. Верхняя панель управления
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.isStream) Color(0xFFDC2626) else Color(0xFF16A34A)
                    ) {
                        Text(
                            if (state.isStream) "LIVE" else "CALL",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            state.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Участников: ${state.participants.size}" + if (state.isAdmin) " • Админ" else "",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (state.myCamOn) {
                        IconButton(onClick = { manager.switchCamera() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Камера", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = {
                            if (myPerms.canInvite) showInviteSheet = true
                            else Toast.makeText(context, "Админ запретил приглашать участников", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.GroupAdd,
                            contentDescription = "Пригласить",
                            tint = if (myPerms.canInvite) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = { showAdminSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Права и участники",
                            tint = if (state.isAdmin) Color(0xFFFFB74D) else Color.White
                        )
                    }
                }
            }

            if (state.sharedImage != null) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🖼 Фото от ${state.sharedImageAuthor ?: "участника"}", color = Color.White, fontSize = 12.sp)
                            if (state.isAdmin || myPerms.canShareImage) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Убрать фото",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp).clickable { manager.clearSharedImage() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Нижняя часть: лента участников + панель рисования + док кнопок
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Лента участников (PIP)
            if (state.participants.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.participants.values.forEach { p ->
                        val isFocused = p.id == focusedParticipant?.id
                        Surface(
                            modifier = Modifier
                                .size(width = 88.dp, height = 110.dp)
                                .clickable { manager.focusParticipant(p.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1F2937),
                            border = BorderStroke(if (isFocused) 2.dp else 1.dp, if (isFocused) scheme.primary else Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val pFrame = p.lastFrame
                                if (pFrame != null) {
                                    Image(pFrame, contentDescription = p.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text(
                                        p.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                Text(
                                    text = (if (p.isAdmin) "👑 " else "") + p.name,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Панель инструментов рисования
            AnimatedVisibility(visible = isDrawMode && myPerms.canDraw) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0xFFFF6D00L, 0xFFEF4444L, 0xFF22C55EL, 0xFF3B82F6L, 0xFFFFFFFFL, 0xFFFACC15L).forEach { col ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(col))
                                            .border(if (brushColor == col) 2.5.dp else 1.dp, if (brushColor == col) Color.White else Color.Gray, CircleShape)
                                            .clickable { brushColor = col }
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { manager.undoMyLastStroke() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Undo, contentDescription = "Отменить", tint = Color.White)
                                }
                                IconButton(onClick = { manager.clearBoard() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Очистить", tint = Color.White)
                                }
                            }
                        }
                        Slider(
                            value = brushWidth,
                            onValueChange = { brushWidth = it },
                            valueRange = 4f..22f,
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
            }

            // Главный док кнопок
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioDockButton(
                        icon = if (state.myMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        active = state.myMicOn,
                        allowed = myPerms.canMic,
                        onClick = {
                            if (!manager.toggleMic()) Toast.makeText(context, "Админ запретил микрофон", Toast.LENGTH_SHORT).show()
                        }
                    )
                    StudioDockButton(
                        icon = if (state.myCamOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        active = state.myCamOn,
                        allowed = myPerms.canCamera,
                        onClick = {
                            if (!myPerms.canCamera) {
                                Toast.makeText(context, "Админ запретил камеру", Toast.LENGTH_SHORT).show()
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                manager.toggleCamera()
                            } else {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                    StudioDockButton(
                        icon = if (state.myScreenOn) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                        active = state.myScreenOn,
                        allowed = myPerms.canShareScreen,
                        onClick = {
                            if (!myPerms.canShareScreen) {
                                Toast.makeText(context, "Админ запретил демонстрацию экрана", Toast.LENGTH_SHORT).show()
                            } else if (state.myScreenOn) {
                                manager.stopScreenShare()
                            } else {
                                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                screenCaptureLauncher.launch(mgr.createScreenCaptureIntent())
                            }
                        }
                    )
                    StudioDockButton(
                        icon = Icons.Rounded.Brush,
                        active = isDrawMode && myPerms.canDraw,
                        allowed = myPerms.canDraw,
                        onClick = {
                            if (!myPerms.canDraw) {
                                isDrawMode = false
                                Toast.makeText(context, "Админ запретил рисование", Toast.LENGTH_SHORT).show()
                            } else {
                                isDrawMode = !isDrawMode
                            }
                        }
                    )
                    StudioDockButton(
                        icon = Icons.Rounded.Image,
                        active = state.sharedImage != null,
                        allowed = myPerms.canShareImage,
                        onClick = {
                            if (!myPerms.canShareImage) {
                                Toast.makeText(context, "Админ запретил добавлять фото", Toast.LENGTH_SHORT).show()
                            } else {
                                imagePicker.launch(arrayOf("image/*"))
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDC2626))
                            .clickable { manager.leaveSession() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "Завершить", tint = Color.White)
                    }
                }
            }
        }
    }

    // Панель администратора и прав участников
    if (showAdminSheet) {
        ModalBottomSheet(onDismissRequest = { showAdminSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (state.isAdmin) "Панель администратора" else "Участники и ваши права",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (state.isAdmin) {
                    Text("Права по умолчанию для новых участников", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    PermSwitchRow("Микрофон", state.defaultPerms.canMic) { manager.updateDefaultPermissions(state.defaultPerms.copy(canMic = it)) }
                    PermSwitchRow("Камера", state.defaultPerms.canCamera) { manager.updateDefaultPermissions(state.defaultPerms.copy(canCamera = it)) }
                    PermSwitchRow("Рисование на доске", state.defaultPerms.canDraw) { manager.updateDefaultPermissions(state.defaultPerms.copy(canDraw = it)) }
                    PermSwitchRow("Добавление изображений", state.defaultPerms.canShareImage) { manager.updateDefaultPermissions(state.defaultPerms.copy(canShareImage = it)) }
                    PermSwitchRow("Демонстрация экрана", state.defaultPerms.canShareScreen) { manager.updateDefaultPermissions(state.defaultPerms.copy(canShareScreen = it)) }
                    PermSwitchRow("Приглашение других", state.defaultPerms.canInvite) { manager.updateDefaultPermissions(state.defaultPerms.copy(canInvite = it)) }
                    HorizontalDivider()
                }

                Text("Участники (${state.participants.size})", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                state.participants.values.forEach { p ->
                    val eff = state.effectivePermsFor(p.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    (if (p.isAdmin) "👑 " else "") + p.name + (if (p.id == state.myId) " (Вы)" else ""),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.isAdmin && !p.isAdmin) {
                                    IconButton(onClick = { manager.kickParticipant(p.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = "Исключить", tint = scheme.error)
                                    }
                                }
                            }
                            if (state.isAdmin && !p.isAdmin) {
                                PermSwitchRow("Микрофон", eff.canMic) { manager.updateUserPermissions(p.id, eff.copy(canMic = it)) }
                                PermSwitchRow("Камера", eff.canCamera) { manager.updateUserPermissions(p.id, eff.copy(canCamera = it)) }
                                PermSwitchRow("Рисование", eff.canDraw) { manager.updateUserPermissions(p.id, eff.copy(canDraw = it)) }
                                PermSwitchRow("Изображения", eff.canShareImage) { manager.updateUserPermissions(p.id, eff.copy(canShareImage = it)) }
                                PermSwitchRow("Экран", eff.canShareScreen) { manager.updateUserPermissions(p.id, eff.copy(canShareScreen = it)) }
                                PermSwitchRow("Приглашать", eff.canInvite) { manager.updateUserPermissions(p.id, eff.copy(canInvite = it)) }
                            } else if (!p.isAdmin) {
                                Text(
                                    "Права: " + listOfNotNull(
                                        if (eff.canMic) "Микрофон" else null,
                                        if (eff.canCamera) "Камера" else null,
                                        if (eff.canDraw) "Рисование" else null,
                                        if (eff.canShareImage) "Фото" else null,
                                        if (eff.canShareScreen) "Экран" else null,
                                        if (eff.canInvite) "Приглашения" else null
                                    ).ifEmpty { listOf("Только просмотр") }.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            } else {
                                Text("Все права администратора", style = MaterialTheme.typography.bodySmall, color = scheme.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Приглашение других участников
    if (showInviteSheet) {
        ModalBottomSheet(onDismissRequest = { showInviteSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Пригласить в звонок / стрим", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val targets = invitableChats.filter { it.type == ChatType.LOCAL_LAN || it.type == ChatType.GROUP_LAN || it.type == ChatType.CHANNEL_LAN }
                if (targets.isEmpty()) {
                    Text("Нет доступных контактов или групп в сети.", color = scheme.onSurfaceVariant)
                } else {
                    targets.take(15).forEach { target ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val pid = if (target.type == ChatType.LOCAL_LAN) target.id.removePrefix("lan_") else null
                                    manager.invitePeer(target.id, pid, target.title)
                                    showInviteSheet = false
                                    Toast.makeText(context, "Приглашение отправлено: ${target.title}", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(target.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text(if (target.isOnline) "В сети" else "Облако", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun StudioDockButton(
    icon: ImageVector,
    active: Boolean,
    allowed: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
                when {
                    !allowed -> Color.White.copy(alpha = 0.08f)
                    active -> MaterialTheme.colorScheme.primary
                    else -> Color.White.copy(alpha = 0.16f)
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (allowed) Color.White else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
        if (!allowed) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(12.dp)
            )
        }
    }
}

@Composable
private fun PermSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
