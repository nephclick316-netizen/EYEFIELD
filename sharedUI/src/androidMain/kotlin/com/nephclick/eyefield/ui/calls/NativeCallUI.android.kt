package com.nephclick.eyefield.ui.calls

import android.Manifest
import android.view.SurfaceView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import io.agora.rtc2.video.VideoCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import eyefield.sharedui.generated.resources.Res
import eyefield.sharedui.generated.resources.telephone
import eyefield.sharedui.generated.resources.microphone
import eyefield.sharedui.generated.resources.volume
import eyefield.sharedui.generated.resources.volume_mute
import eyefield.sharedui.generated.resources.video
import eyefield.sharedui.generated.resources.photo_camera
import eyefield.sharedui.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun NativeCallUI(
    roomName: String,
    token: String,
    appId: String,
    userAccount: String,
    isVideoCall: Boolean,
    otherUserName: String,
    otherUserAvatarUrl: String?,
    onCallEnded: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var rtcEngine by remember { mutableStateOf<RtcEngine?>(null) }
    var isMicMuted by remember { mutableStateOf(false) }
    var isCameraOff by remember { mutableStateOf(!isVideoCall) }
    var isSpeakerOn by remember { mutableStateOf(isVideoCall) }
    var isFrontCamera by remember { mutableStateOf(true) }

    var isConnected by remember { mutableStateOf(false) }
    var remoteUid by remember { mutableStateOf<Int?>(null) }
    var isRemoteVideoMuted by remember { mutableStateOf(false) }
    var isRemoteLeft by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var callDuration by remember { mutableStateOf(0) }

    // Connection health
    var isReconnecting by remember { mutableStateOf(false) }          // our own link dropped, SDK is retrying
    var isRemoteReconnecting by remember { mutableStateOf(false) }    // the other side dropped, waiting for them
    var localQuality by remember { mutableStateOf(0) }                 // Agora QUALITY_* (0 unknown, 1 best … 6 down)
    var remoteQuality by remember { mutableStateOf(0) }
    var isOnHoldForPhoneCall by remember { mutableStateOf(false) }    // a cellular call / other app took audio focus
    var audioRoute by remember { mutableStateOf(if (isVideoCall) Constants.AUDIO_ROUTE_SPEAKERPHONE else Constants.AUDIO_ROUTE_EARPIECE) }
    var remoteDropJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val strCallDropped = stringResource(Res.string.call_dropped_lost)

    // RtcEngine Event Handler
    val rtcEventHandler = remember {
        object : IRtcEngineEventHandler() {
            override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
                android.util.Log.d("AgoraCall", "onJoinChannelSuccess: channel=$channel, uid=$uid")
                coroutineScope.launch {
                    isConnected = true
                }
            }

            override fun onUserJoined(uid: Int, elapsed: Int) {
                android.util.Log.d("AgoraCall", "onUserJoined: uid=$uid")
                coroutineScope.launch {
                    remoteDropJob?.cancel()
                    remoteDropJob = null
                    isRemoteReconnecting = false
                    remoteUid = uid
                    isRemoteLeft = false
                }
            }

            override fun onConnectionStateChanged(state: Int, reason: Int) {
                android.util.Log.d("AgoraCall", "onConnectionStateChanged: state=$state reason=$reason")
                coroutineScope.launch {
                    when (state) {
                        Constants.CONNECTION_STATE_RECONNECTING -> isReconnecting = true
                        Constants.CONNECTION_STATE_CONNECTED -> isReconnecting = false
                        Constants.CONNECTION_STATE_FAILED -> {
                            isReconnecting = false
                            Toast.makeText(context, strCallDropped, Toast.LENGTH_LONG).show()
                            rtcEngine?.leaveChannel()
                            RtcEngine.destroy()
                            rtcEngine = null
                            onCallEnded()
                        }
                    }
                }
            }

            override fun onRejoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
                coroutineScope.launch { isReconnecting = false }
            }

            override fun onNetworkQuality(uid: Int, txQuality: Int, rxQuality: Int) {
                // uid 0 = this device; anything else = the other participant
                val q = maxOf(txQuality, rxQuality)
                coroutineScope.launch {
                    if (uid == 0) localQuality = q else if (uid == remoteUid) remoteQuality = q
                }
            }

            override fun onAudioRouteChanged(routing: Int) {
                coroutineScope.launch { audioRoute = routing }
            }

            override fun onUserOffline(uid: Int, reason: Int) {
                android.util.Log.d("AgoraCall", "onUserOffline: uid=$uid, reason=$reason")
                coroutineScope.launch {
                    if (remoteUid == uid || remoteUid == null) {
                        if (reason == Constants.USER_OFFLINE_DROPPED) {
                            // Network drop on their side — wait for them to rejoin instead of hanging up
                            isRemoteReconnecting = true
                            remoteDropJob?.cancel()
                            remoteDropJob = coroutineScope.launch {
                                delay(20_000)
                                if (isRemoteReconnecting) {
                                    isRemoteReconnecting = false
                                    remoteUid = null
                                    isRemoteLeft = true
                                    delay(1500)
                                    rtcEngine?.leaveChannel()
                                    RtcEngine.destroy()
                                    rtcEngine = null
                                    onCallEnded()
                                }
                            }
                            return@launch
                        }
                        remoteUid = null
                        isRemoteLeft = true
                        delay(1500)
                        rtcEngine?.leaveChannel()
                        RtcEngine.destroy()
                        rtcEngine = null
                        onCallEnded()
                    }
                }
            }

            override fun onUserMuteVideo(uid: Int, muted: Boolean) {
                android.util.Log.d("AgoraCall", "onUserMuteVideo: uid=$uid, muted=$muted")
                coroutineScope.launch {
                    if (uid == remoteUid) {
                        isRemoteVideoMuted = muted
                    }
                }
            }

            override fun onError(err: Int) {
                android.util.Log.e("AgoraCall", "onError: code=$err")
            }
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true

        if (audioGranted && (!isVideoCall || cameraGranted)) {
            try {
                android.util.Log.d("AgoraCall", "Permissions granted. Initializing RtcEngine with appId=$appId, roomName=$roomName")
                val config = RtcEngineConfig().apply {
                    mContext = context
                    mAppId = appId
                    mEventHandler = rtcEventHandler
                }
                val engine = RtcEngine.create(config).apply {
                    setAudioProfile(Constants.AUDIO_PROFILE_SPEECH_STANDARD, Constants.AUDIO_SCENARIO_DEFAULT)
                    setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION)
                    if (isVideoCall) {
                        enableVideo()
                        // Adaptive quality: 640x360@15fps baseline, Agora lowers resolution/fps on weak networks
                        setVideoEncoderConfiguration(
                            io.agora.rtc2.video.VideoEncoderConfiguration(
                                io.agora.rtc2.video.VideoEncoderConfiguration.VD_640x360,
                                io.agora.rtc2.video.VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_15,
                                io.agora.rtc2.video.VideoEncoderConfiguration.STANDARD_BITRATE,
                                io.agora.rtc2.video.VideoEncoderConfiguration.ORIENTATION_MODE.ORIENTATION_MODE_ADAPTIVE
                            ).apply {
                                degradationPrefer = io.agora.rtc2.video.VideoEncoderConfiguration.DEGRADATION_PREFERENCE.MAINTAIN_BALANCED
                            }
                        )
                        startPreview()
                    } else {
                        enableAudio()
                    }

                    // Setup default audio routing (Signal protocol: voice = earpiece, video = speaker)
                    setDefaultAudioRoutetoSpeakerphone(isVideoCall)
                    setEnableSpeakerphone(isVideoCall)

                    val options = io.agora.rtc2.ChannelMediaOptions().apply {
                        channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
                        clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
                        publishMicrophoneTrack = true
                        publishCameraTrack = isVideoCall
                        autoSubscribeAudio = true
                        autoSubscribeVideo = isVideoCall
                    }

                    val result = joinChannelWithUserAccount(token, roomName, userAccount, options)
                    android.util.Log.d("AgoraCall", "joinChannelWithUserAccount result: $result")
                }
                rtcEngine = engine
            } catch (e: Exception) {
                android.util.Log.e("AgoraCall", "RtcEngine.create exception: ${e.message}", e)
                Toast.makeText(context, "Call connection failed: ${e.message}", Toast.LENGTH_LONG).show()
                onCallEnded()
            }
        } else {
            Toast.makeText(context, "Microphone/Camera permission required for calls", Toast.LENGTH_SHORT).show()
            onCallEnded()
        }
    }

    // Call duration timer (unrestricted duration)
    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000)
                callDuration++
            }
        }
    }

    // Auto-hide controls in video calls after 5 seconds
    LaunchedEffect(showControls, isVideoCall) {
        if (isVideoCall && showControls && isConnected) {
            delay(5000)
            showControls = false
        }
    }

    // Request permissions on entry
    LaunchedEffect(Unit) {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (isVideoCall) {
            permissions.add(Manifest.permission.CAMERA)
        }
        permissionsLauncher.launch(permissions.toTypedArray())
    }

    fun leaveChannel() {
        try {
            rtcEngine?.stopPreview()
            rtcEngine?.leaveChannel()
            RtcEngine.destroy()
        } catch (e: Exception) {
            android.util.Log.e("AgoraCall", "leaveChannel error: ${e.message}", e)
        }
        rtcEngine = null
    }

    BackHandler {
        leaveChannel()
        onCallEnded()
    }

    val activity = context as? android.app.Activity
    DisposableEffect(isVideoCall) {
        // Keep screen on continuously during the call so Android screen timeout never locks device
        activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // For audio calls, acquire proximity screen off wake lock so the screen goes black when held against the ear,
        // and turns back on without locking the device when moved away from the ear
        var proximityWakeLock: android.os.PowerManager.WakeLock? = null
        if (!isVideoCall) {
            try {
                val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
                if (powerManager != null && powerManager.isWakeLockLevelSupported(android.os.PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    proximityWakeLock = powerManager.newWakeLock(
                        android.os.PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                        "eyefield:call_proximity_wakelock"
                    )
                    proximityWakeLock.acquire()
                }
            } catch (e: Throwable) {
                android.util.Log.w("AgoraCall", "Proximity wake lock not available: ${e.message}")
            }
        }

        // Audio focus: pauses music/videos for the call, and puts the call on hold when a
        // cellular call (or another call app) takes the audio.
        val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
        val focusListener = android.media.AudioManager.OnAudioFocusChangeListener { change ->
            when (change) {
                android.media.AudioManager.AUDIOFOCUS_LOSS,
                android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    isOnHoldForPhoneCall = true
                    rtcEngine?.muteLocalAudioStream(true)
                    rtcEngine?.muteAllRemoteAudioStreams(true)
                }
                android.media.AudioManager.AUDIOFOCUS_GAIN -> {
                    isOnHoldForPhoneCall = false
                    rtcEngine?.muteLocalAudioStream(isMicMuted)
                    rtcEngine?.muteAllRemoteAudioStreams(false)
                }
            }
        }
        val focusRequest = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .build()
        } else null
        try {
            if (focusRequest != null) audioManager?.requestAudioFocus(focusRequest)
            else @Suppress("DEPRECATION") audioManager?.requestAudioFocus(
                focusListener, android.media.AudioManager.STREAM_VOICE_CALL, android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        } catch (_: Throwable) {}

        onDispose {
            try {
                if (focusRequest != null) audioManager?.abandonAudioFocusRequest(focusRequest)
                else @Suppress("DEPRECATION") audioManager?.abandonAudioFocus(focusListener)
            } catch (_: Throwable) {}
            remoteDropJob?.cancel()
            try {
                if (proximityWakeLock?.isHeld == true) {
                    proximityWakeLock.release()
                }
            } catch (_: Throwable) {}
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            leaveChannel()
        }
    }

    fun formatDuration(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins >= 60) {
            val hrs = mins / 60
            val remMins = mins % 60
            String.format("%02d:%02d:%02d", hrs, remMins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    LaunchedEffect(audioRoute) { isSpeakerOn = audioRoute == Constants.AUDIO_ROUTE_SPEAKERPHONE }
    val isBluetooth = audioRoute == Constants.AUDIO_ROUTE_BLUETOOTH_DEVICE_HFP || audioRoute == Constants.AUDIO_ROUTE_BLUETOOTH_DEVICE_A2DP
    val isHeadset = audioRoute == Constants.AUDIO_ROUTE_HEADSET || audioRoute == Constants.AUDIO_ROUTE_HEADSETNOMIC
    // Poor = Agora quality 4 (poor) / 5 (bad) / 6 (down) on either side
    val worstQuality = maxOf(localQuality, remoteQuality)
    val strOnHold = stringResource(Res.string.call_on_hold_phone)
    val strReconnecting = stringResource(Res.string.call_reconnecting)
    val strRemoteDropped = stringResource(Res.string.call_remote_dropped, otherUserName)
    val strWeakLocal = stringResource(Res.string.call_weak_local)
    val strWeakRemote = stringResource(Res.string.call_weak_remote, otherUserName)
    val connectionBanner: String? = when {
        isOnHoldForPhoneCall -> strOnHold
        isReconnecting -> strReconnecting
        isRemoteReconnecting -> strRemoteDropped
        isConnected && worstQuality >= 4 -> if (localQuality >= remoteQuality) strWeakLocal else strWeakRemote
        else -> null
    }

    @Composable
    fun ConnectionBanner(modifier: Modifier = Modifier) {
        AnimatedVisibility(visible = connectionBanner != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isReconnecting || isRemoteReconnecting || isOnHoldForPhoneCall) Color(0xE6B45309) else Color(0xCC1F2937)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isReconnecting || isRemoteReconnecting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        SignalBars(quality = worstQuality)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(connectionBanner ?: "", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (isVideoCall) {
        // ==========================================
        // PROFESSIONAL VIDEO CALL UI
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    showControls = !showControls
                }
        ) {
            // Full Screen Remote Video Canvas
            if (remoteUid != null && !isRemoteVideoMuted) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceView(ctx).apply {
                            rtcEngine?.setupRemoteVideo(
                                VideoCanvas(this, VideoCanvas.RENDER_MODE_HIDDEN, remoteUid!!)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Remote video placeholder
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0A0F1D))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                .background(Color(0xFF334155)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!otherUserAvatarUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = otherUserAvatarUrl,
                                    contentDescription = otherUserName,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = otherUserName.take(1).uppercase(),
                                    color = Color.White,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = otherUserName,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isRemoteLeft) {
                                "Call Ended"
                            } else if (isRemoteVideoMuted) {
                                "Camera turned off"
                            } else if (!isConnected) {
                                "Connecting video..."
                            } else {
                                "Waiting for video feed..."
                            },
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Local Video Preview PiP (Picture-in-Picture)
            if (!isCameraOff) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 16.dp)
                        .size(width = 110.dp, height = 155.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).apply {
                                setZOrderMediaOverlay(true)
                                rtcEngine?.setupLocalVideo(
                                    VideoCanvas(this, VideoCanvas.RENDER_MODE_HIDDEN, 0)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 16.dp)
                        .size(width = 110.dp, height = 155.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .background(Color(0xFF1E293B)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(Res.drawable.photo_camera),
                            contentDescription = "Camera Off",
                            modifier = Modifier.size(24.dp),
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Cam Off", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
            }

            // Top Header Overlay Bar (fades on tap)
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Participant pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = otherUserName,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "•  ${if (isConnected) formatDuration(callDuration) else "Connecting"}",
                                color = if (isConnected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                                fontSize = 13.sp
                            )
                            if (isConnected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                SignalBars(quality = worstQuality)
                            }
                        }
                    }

                    // Switch camera action button
                    IconButton(
                        onClick = {
                            rtcEngine?.switchCamera()
                            isFrontCamera = !isFrontCamera
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.photo_camera),
                            contentDescription = "Switch Camera",
                            modifier = Modifier.size(20.dp),
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                    }
                }
            }

            // Connection banner (always visible, independent of controls)
            ConnectionBanner(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp)
            )

            // Bottom Controls Bar (fades on tap)
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = Color(0xCC0F172A),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Switch camera
                        IconButton(
                            onClick = {
                                rtcEngine?.switchCamera()
                                isFrontCamera = !isFrontCamera
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.photo_camera),
                                contentDescription = "Flip Cam",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(Color.White)
                            )
                        }

                        // Toggle Camera on/off
                        IconButton(
                            onClick = {
                                isCameraOff = !isCameraOff
                                rtcEngine?.muteLocalVideoStream(isCameraOff)
                                rtcEngine?.enableLocalVideo(!isCameraOff)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isCameraOff) Color(0xFFEF4444) else Color.White.copy(alpha = 0.15f))
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.video),
                                contentDescription = "Toggle Video",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(Color.White)
                            )
                        }

                        // Toggle Mic
                        IconButton(
                            onClick = {
                                isMicMuted = !isMicMuted
                                rtcEngine?.muteLocalAudioStream(isMicMuted)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isMicMuted) Color(0xFFEF4444) else Color.White.copy(alpha = 0.15f))
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.microphone),
                                contentDescription = "Toggle Mic",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(Color.White)
                            )
                        }

                        // Toggle Speaker
                        IconButton(
                            onClick = {
                                isSpeakerOn = !isSpeakerOn
                                rtcEngine?.setEnableSpeakerphone(isSpeakerOn)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isSpeakerOn) Color(0xFF3B82F6) else Color.White.copy(alpha = 0.15f))
                        ) {
                            Image(
                                painter = painterResource(if (isSpeakerOn) Res.drawable.volume else Res.drawable.volume_mute),
                                contentDescription = "Toggle Speaker",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(Color.White)
                            )
                        }

                        // End Call
                        IconButton(
                            onClick = {
                                leaveChannel()
                                onCallEnded()
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.telephone),
                                contentDescription = "End Call",
                                modifier = Modifier.size(26.dp).rotate(135f),
                                colorFilter = ColorFilter.tint(Color.White)
                            )
                        }
                    }
                }
            }
        }
    } else {
        // ==========================================
        // PROFESSIONAL VOICE CALL UI
        // ==========================================
        val infiniteTransition = rememberInfiniteTransition()
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF1E293B),
                            Color(0xFF0F172A)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Encryption badge & Call Mode
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = com.nephclick.eyefield.ui.components.AppIcons.ShieldLock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "EyeField Voice Call",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                            if (isConnected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                SignalBars(quality = worstQuality)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ConnectionBanner()
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isConnected) formatDuration(callDuration) else "Connecting...",
                        color = if (isConnected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Center: Animated Pulsing Avatar & Contact Info
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(200.dp)
                    ) {
                        // Outer Pulsing Ring
                        if (isConnected && !isRemoteLeft) {
                            Box(
                                modifier = Modifier
                                    .size(170.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3B82F6).copy(alpha = pulseAlpha))
                            )
                        }

                        // Main Avatar Card
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .background(Color(0xFF334155)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!otherUserAvatarUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = otherUserAvatarUrl,
                                    contentDescription = otherUserName,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = otherUserName.take(1).uppercase(),
                                    color = Color.White,
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = otherUserName,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isRemoteLeft) {
                            "Call Ended"
                        } else if (!isConnected) {
                            "Connecting..."
                        } else if (isMicMuted) {
                            "Microphone Muted"
                        } else {
                            "Voice Call Active"
                        },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 16.sp
                    )
                }

                // Bottom: Action Control Dock
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mic Mute Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    isMicMuted = !isMicMuted
                                    rtcEngine?.muteLocalAudioStream(isMicMuted)
                                },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMicMuted) Color(0xFFEF4444) else Color.White.copy(alpha = 0.15f)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.microphone),
                                    contentDescription = "Mute",
                                    modifier = Modifier.size(26.dp),
                                    colorFilter = ColorFilter.tint(Color.White)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isMicMuted) "Unmute" else "Mute",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }

                        // End Call Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    leaveChannel()
                                    onCallEnded()
                                },
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.telephone),
                                    contentDescription = "End Call",
                                    modifier = Modifier.size(32.dp).rotate(135f),
                                    colorFilter = ColorFilter.tint(Color.White)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "End Call",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }

                        // Speakerphone Button
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    isSpeakerOn = !isSpeakerOn
                                    rtcEngine?.setEnableSpeakerphone(isSpeakerOn)
                                },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSpeakerOn) Color(0xFF3B82F6) else Color.White.copy(alpha = 0.15f)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(if (isSpeakerOn) Res.drawable.volume else Res.drawable.volume_mute),
                                    contentDescription = "Speaker",
                                    modifier = Modifier.size(26.dp),
                                    colorFilter = ColorFilter.tint(Color.White)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    isBluetooth -> stringResource(Res.string.route_bluetooth)
                                    isHeadset -> stringResource(Res.string.route_headset)
                                    isSpeakerOn -> stringResource(Res.string.route_speaker)
                                    else -> stringResource(Res.string.route_earpiece)
                                },
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Four-bar signal indicator driven by Agora network quality (1 = excellent … 6 = down, 0 = unknown). */
@Composable
private fun SignalBars(quality: Int, modifier: Modifier = Modifier) {
    val activeBars = when (quality) {
        1 -> 4
        2 -> 3
        3 -> 2
        4, 5 -> 1
        6 -> 0
        else -> 4
    }
    val color = when {
        activeBars >= 3 -> Color(0xFF4ADE80)
        activeBars == 2 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }
    Row(modifier = modifier.height(12.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 1..4) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 0.75.dp)
                    .width(3.dp)
                    .height((3 * i).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i <= activeBars) color else Color.White.copy(alpha = 0.25f))
            )
        }
    }
}
