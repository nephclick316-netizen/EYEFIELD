package com.nephclick.eyefield.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.nephclick.eyefield.services.IncomingCallService
import com.nephclick.eyefield.ui.IncomingCallActivity

object NotificationHelper {
    const val CALL_CHANNEL_ID = "incoming_calls_channel_v5"
    const val CALL_NOTIFICATION_ID = 102
    const val MESSAGE_CHANNEL_ID = "eyefield_messages_channel_v1"

    fun ensureMessageChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (nm.getNotificationChannel(MESSAGE_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    MESSAGE_CHANNEL_ID,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming EyeField chat messages"
                    enableLights(true)
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showMessageNotification(
        context: Context,
        senderName: String,
        messagePreview: String,
        roomId: String
    ) {
        try {
            ensureMessageChannel(context)
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("chat_room_id", roomId)
            }
            val pendingIntent = if (launchIntent != null) {
                PendingIntent.getActivity(
                    context,
                    roomId.hashCode(),
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else null

            val notif = NotificationCompat.Builder(context, MESSAGE_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle(senderName.ifBlank { "EyeField" })
                .setContentText(messagePreview.ifBlank { "New message" })
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(2000 + (roomId.hashCode() and 0x7FFF), notif)
        } catch (t: Throwable) {
            android.util.Log.w("NotificationHelper", "Failed showing message notification: ${t.message}")
        }
    }

    fun ensureCallChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = nm.getNotificationChannel(CALL_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CALL_CHANNEL_ID,
                    "Incoming Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming Call Alerts and Full-Screen Ringing"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    enableLights(true)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500, 1000)
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .build()
                    )
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun wakeScreen(context: Context, durationMs: Long = 30_000L) {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.FULL_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "eyefield:incoming_call_screen_wake"
            )
            wl.acquire(durationMs)
        } catch (t: Throwable) {
            android.util.Log.w("NotificationHelper", "Failed to acquire screen wake lock: ${t.message}")
        }
    }

    fun buildCallNotification(
        context: Context,
        roomName: String,
        callerId: String,
        callerName: String,
        isVideoCall: Boolean,
        callLogId: String
    ): Notification {
        ensureCallChannel(context)

        val fullScreenIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(IncomingCallService.EXTRA_CALLER_NAME, callerName)
            putExtra(IncomingCallService.EXTRA_ROOM_NAME, roomName)
            putExtra(IncomingCallService.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallService.EXTRA_IS_VIDEO_CALL, isVideoCall)
            putExtra(IncomingCallService.EXTRA_CALL_LOG_ID, callLogId)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            callLogId.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(context, IncomingCallService::class.java).apply {
            action = IncomingCallService.ACTION_ACCEPT_CALL
            putExtra(IncomingCallService.EXTRA_CALLER_NAME, callerName)
            putExtra(IncomingCallService.EXTRA_ROOM_NAME, roomName)
            putExtra(IncomingCallService.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallService.EXTRA_IS_VIDEO_CALL, isVideoCall)
            putExtra(IncomingCallService.EXTRA_CALL_LOG_ID, callLogId)
        }
        val acceptPendingIntent = PendingIntent.getService(
            context,
            1,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, IncomingCallService::class.java).apply {
            action = IncomingCallService.ACTION_DECLINE_CALL
            putExtra(IncomingCallService.EXTRA_CALL_LOG_ID, callLogId)
        }
        val declinePendingIntent = PendingIntent.getService(
            context,
            2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callTypeLabel = if (isVideoCall) "Incoming Video Call" else "Incoming Voice Call"

        val builder = NotificationCompat.Builder(context, CALL_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle(callerName)
            .setContentText(callTypeLabel)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    Person.Builder().setName(callerName).setImportant(true).build(),
                    declinePendingIntent,
                    acceptPendingIntent
                ).setIsVideo(isVideoCall)
            )
        } else {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePendingIntent)
            builder.addAction(android.R.drawable.ic_menu_call, "Accept", acceptPendingIntent)
        }

        return builder.build().apply {
            flags = flags or Notification.FLAG_INSISTENT
        }
    }

    fun showDirectCallNotification(
        context: Context,
        roomName: String,
        callerId: String,
        callerName: String,
        isVideoCall: Boolean,
        callLogId: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = buildCallNotification(
            context = context,
            roomName = roomName,
            callerId = callerId,
            callerName = callerName,
            isVideoCall = isVideoCall,
            callLogId = callLogId
        )
        nm.notify(CALL_NOTIFICATION_ID, notification)
    }

    /**
     * Wakes the screen immediately, starts IncomingCallService (which posts the foreground
     * CallStyle notification with FullScreenIntent and plays ringtone/vibration), and directly
     * launches IncomingCallActivity over the lockscreen.
     */
    fun wakeAndShowIncomingCall(
        context: Context,
        roomName: String,
        callerId: String,
        callerName: String,
        isVideoCall: Boolean,
        callLogId: String
    ) {
        wakeScreen(context, 45_000L)
        ensureCallChannel(context)

        val serviceIntent = Intent(context, IncomingCallService::class.java).apply {
            action = IncomingCallService.ACTION_START_CALL
            putExtra(IncomingCallService.EXTRA_CALLER_NAME, callerName)
            putExtra(IncomingCallService.EXTRA_ROOM_NAME, roomName)
            putExtra(IncomingCallService.EXTRA_CALLER_ID, callerId)
            putExtra(IncomingCallService.EXTRA_IS_VIDEO_CALL, isVideoCall)
            putExtra(IncomingCallService.EXTRA_CALL_LOG_ID, callLogId)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationHelper", "startForegroundService failed, falling back to direct notification: ${e.message}", e)
            showDirectCallNotification(context, roomName, callerId, callerName, isVideoCall, callLogId)
        }

        // Also directly start IncomingCallActivity so the full-screen call UI immediately pops up
        // on top of the lockscreen even if the OS delays or suppresses fullScreenIntent.
        try {
            val activityIntent = Intent(context, IncomingCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                putExtra(IncomingCallService.EXTRA_CALLER_NAME, callerName)
                putExtra(IncomingCallService.EXTRA_ROOM_NAME, roomName)
                putExtra(IncomingCallService.EXTRA_CALLER_ID, callerId)
                putExtra(IncomingCallService.EXTRA_IS_VIDEO_CALL, isVideoCall)
                putExtra(IncomingCallService.EXTRA_CALL_LOG_ID, callLogId)
            }
            context.startActivity(activityIntent)
        } catch (t: Throwable) {
            android.util.Log.w("NotificationHelper", "Direct IncomingCallActivity launch blocked by OS (fullScreenIntent will handle): ${t.message}")
        }
    }
}
