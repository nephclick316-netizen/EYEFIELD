package com.nephclick.eyefield

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.nephclick.eyefield.models.displayName
import com.nephclick.eyefield.utils.CallIntentBridge
import com.nephclick.eyefield.utils.CrashReporter
import com.nephclick.eyefield.utils.IncomingCallData
import com.nephclick.eyefield.utils.LanguageSettings
import com.nephclick.eyefield.utils.NotificationHelper
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import java.util.Collections
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@android.annotation.SuppressLint("InvalidFragmentVersionForActivityResult", "BatteryLife")
class MainActivity : ComponentActivity() {

    @Volatile
    private var isActivityResumed: Boolean = false
    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("MainActivity", "Caught coroutine exception", throwable)
    }
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + coroutineExceptionHandler)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + coroutineExceptionHandler)
    private var backgroundCallWatchJob: Job? = null
    private val wokenCallIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedRoomTimestamps: MutableMap<String, String> = Collections.synchronizedMap(mutableMapOf<String, String>())

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply the user's saved or system language before UI inflation
        try {
            LanguageSettings(this).getLanguage()
        } catch (_: Throwable) {}

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Setup global crash handler before starting background tasks:
        // Never kill the entire app for a non-fatal background worker exception.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            exception.printStackTrace()
            android.util.Log.e("MainActivity", "Uncaught exception on thread ${thread.name}", exception)
            try {
                CrashReporter.handleCrash(exception)
            } catch (_: Throwable) {}

            if (thread == android.os.Looper.getMainLooper().thread) {
                if (previousHandler != null) {
                    previousHandler.uncaughtException(thread, exception)
                } else {
                    exitProcess(0)
                }
            }
        }

        // Ensure call & message notification channels are ready immediately
        NotificationHelper.ensureCallChannel(this)
        NotificationHelper.ensureMessageChannel(this)

        // Request permissions required for reliable lock-screen call wakeups
        ensureCallWakePermissions()

        // Hook up platform call wake bridge so Compose polling also wakes the screen/lockscreen
        CallIntentBridge.onIncomingCallDetectedOnPlatform = { callData, callerName ->
            if (callData.callLogId.isNotEmpty()) {
                wokenCallIds.add(callData.callLogId)
            }
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            val isScreenOffOrLocked = !pm.isInteractive || km.isKeyguardLocked

            NotificationHelper.wakeScreen(this@MainActivity, 45_000L)
            runOnUiThread {
                enableLockScreenDisplay()
            }

            if (isScreenOffOrLocked || !isActivityResumed) {
                NotificationHelper.wakeAndShowIncomingCall(
                    context = applicationContext,
                    roomName = callData.roomName,
                    callerId = callData.callerId,
                    callerName = callerName,
                    isVideoCall = callData.isVideoCall,
                    callLogId = callData.callLogId
                )
                true
            } else {
                false
            }
        }

        // Start a lifecycle-independent background watcher so calls wake the phone even when
        // the screen is off and Compose UI is stopped.
        startBackgroundCallWatcher()

        handleSupabaseDeeplinkSafely(intent)
        handleCallIntent(intent)

        // Register FCM token with Supabase so this device can receive call notifications
        registerFcmToken()
        mainScope.launch {
            try {
                Supabase.client.auth.sessionStatus.collect { status ->
                    if (status is io.github.jan.supabase.auth.status.SessionStatus.Authenticated) {
                        registerFcmToken()
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.e("MainActivity", "Session status listener error", e)
            }
        }

        setContent {
            App()
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        try {
            LanguageSettings(this).getLanguage()
        } catch (_: Throwable) {}
    }

    override fun onPause() {
        isActivityResumed = false
        super.onPause()
    }

    override fun onDestroy() {
        backgroundCallWatchJob?.cancel()
        backgroundScope.cancel()
        mainScope.cancel()
        super.onDestroy()
    }

    private fun handleSupabaseDeeplinkSafely(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "eyefield" && data.host == "login-callback") {
            try {
                com.nephclick.eyefield.Supabase.client.handleDeeplinks(intent)
                // Clear data after handling so configuration changes don't re-import the same token
                intent.data = null
            } catch (t: Throwable) {
                android.util.Log.e("MainActivity", "Error handling Supabase deeplink", t)
            }
        }
    }

    private fun ensureCallWakePermissions() {
        // Request POST_NOTIFICATIONS on Android 13+ without interrupting OAuth/Onboarding flows
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                val requestPermissionLauncher = registerForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { isGranted: Boolean ->
                    if (!isGranted) {
                        android.util.Log.w("MainActivity", "POST_NOTIFICATIONS permission not granted")
                    }
                }
                try {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Throwable) {}
            }
        }
    }

    private fun startBackgroundCallWatcher() {
        backgroundCallWatchJob?.cancel()
        backgroundCallWatchJob = backgroundScope.launch {
            while (isActive) {
                try {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    val isScreenOffOrLocked = !pm.isInteractive || km.isKeyguardLocked

                    // Poll actively when screen is off, locked, or activity is in the background
                    if (isScreenOffOrLocked || !isActivityResumed) {
                        val currentUserId = Supabase.client.auth.currentSessionOrNull()?.user?.id
                        if (!currentUserId.isNullOrEmpty()) {
                            val pendingCalls = Supabase.fetchPendingCallsForUser(currentUserId)
                            if (pendingCalls.isNotEmpty()) {
                                val call = pendingCalls.first()
                                if (call.id.isNotEmpty() && !wokenCallIds.contains(call.id)) {
                                    wokenCallIds.add(call.id)
                                    val profile = Supabase.fetchProfile(call.callerId)
                                    val callerName = profile?.displayName() ?: "Incoming Call"
                                    NotificationHelper.wakeAndShowIncomingCall(
                                        context = applicationContext,
                                        roomName = call.channelName,
                                        callerId = call.callerId,
                                        callerName = callerName,
                                        isVideoCall = call.callType == "video",
                                        callLogId = call.id
                                    )
                                }
                            }
                            // Also check for newly received chat messages while in background/locked
                            try {
                                val rooms = Supabase.fetchChatRooms(currentUserId)
                                for (room in rooms) {
                                    val ts = room.lastMessageTime ?: continue
                                    val lastSeenTs = notifiedRoomTimestamps[room.id]
                                    if (lastSeenTs == null) {
                                        notifiedRoomTimestamps[room.id] = ts
                                    } else if (ts > lastSeenTs) {
                                        notifiedRoomTimestamps[room.id] = ts
                                        val isMuted = com.nephclick.eyefield.utils.PersistentCache.getString("muted_room_${room.id}") == "true"
                                        if (!isMuted) {
                                            val otherId = if (room.user1Id == currentUserId) room.user2Id else room.user1Id
                                            val senderName = Supabase.getCachedProfile(otherId)?.displayName()
                                                ?: Supabase.fetchProfile(otherId)?.displayName()
                                                ?: "EyeField"
                                            val isPrivate = com.nephclick.eyefield.utils.PersistentCache.getString("privacy_mode_${room.id}") != "false"
                                            val preview = if (isPrivate) "New private message" else (room.lastMessage ?: "New message")
                                            NotificationHelper.showMessageNotification(
                                                context = applicationContext,
                                                senderName = senderName,
                                                messagePreview = preview,
                                                roomId = room.id
                                            )
                                        }
                                    }
                                }
                            } catch (_: Throwable) {}
                        }
                    }
                } catch (t: Throwable) {
                    android.util.Log.w("MainActivity", "Background call watcher error: ${t.message}")
                }
                delay(1500L)
            }
        }
    }

    private fun enableLockScreenDisplay() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                keyguardManager.requestDismissKeyguard(this, null)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                )
            }
        } catch (_: Throwable) {}
    }

    private fun registerFcmToken() {
        val prefs = getSharedPreferences("eyefield_prefs", Context.MODE_PRIVATE)
        val cachedToken = prefs.getString("pending_fcm_token", null)

        val syncToken: (String) -> Unit = { tokenToSave ->
            backgroundScope.launch {
                try {
                    val userId = Supabase.client.auth.currentSessionOrNull()?.user?.id
                    if (userId != null) {
                        if (Supabase.saveFcmToken(userId, tokenToSave)) {
                            prefs.edit().remove("pending_fcm_token").apply()
                        }
                    }
                } catch (e: Throwable) {
                    android.util.Log.e("MainActivity", "Failed to save FCM token", e)
                }
            }
        }

        if (!cachedToken.isNullOrEmpty()) {
            syncToken(cachedToken)
        }

        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        android.util.Log.w("MainActivity", "Fetching FCM token failed", task.exception)
                        return@addOnCompleteListener
                    }
                    val token = task.result as? String ?: return@addOnCompleteListener
                    android.util.Log.d("MainActivity", "FCM Token: $token")
                    syncToken(token)
                }
        } catch (t: Throwable) {
            android.util.Log.w("MainActivity", "FirebaseMessaging token fetch skipped", t)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSupabaseDeeplinkSafely(intent)
        handleCallIntent(intent)
    }

    private fun handleCallIntent(intent: Intent?) {
        if (intent == null) return
        val isIncomingCall = intent.getBooleanExtra("is_incoming_call", false) ||
            intent.getBooleanExtra("isIncomingCall", false)
        if (isIncomingCall) {
            val roomName = intent.getStringExtra("room_name")
                ?: intent.getStringExtra("roomName")
                ?: intent.getStringExtra("channel_name")
                ?: intent.getStringExtra("channelName")
                ?: ""
            val callerId = intent.getStringExtra("caller_id")
                ?: intent.getStringExtra("callerId")
                ?: ""
            val isVideoCall = intent.getBooleanExtra("is_video_call", false) ||
                intent.getBooleanExtra("isVideoCall", false)
            val callLogId = intent.getStringExtra("call_log_id")
                ?: intent.getStringExtra("callLogId")
                ?: ""
            val autoAccept = intent.getBooleanExtra("accepted_from_notification", false)

            if (roomName.isNotEmpty() && callerId.isNotEmpty()) {
                if (callLogId.isNotEmpty()) {
                    wokenCallIds.add(callLogId)
                }
                enableLockScreenDisplay()
                CallIntentBridge.triggerIncomingCall(
                    IncomingCallData(
                        callerId = callerId,
                        roomName = roomName,
                        isVideoCall = isVideoCall,
                        callLogId = callLogId,
                        autoAccept = autoAccept
                    )
                )
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
