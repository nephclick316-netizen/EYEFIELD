package com.nephclick.eyefield.ui.chat

import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import com.nephclick.eyefield.ui.components.AppIcons
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import coil3.compose.AsyncImage
import com.nephclick.eyefield.Supabase
import com.nephclick.eyefield.models.ChatMessage
import com.nephclick.eyefield.models.CallLog
import com.nephclick.eyefield.models.Profile
import com.nephclick.eyefield.models.displayName
import com.nephclick.eyefield.models.generateUUID
import com.nephclick.eyefield.models.getIsoTimestamp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import com.nephclick.eyefield.utils.PersistentCache

import com.nephclick.eyefield.ui.components.UserAvatar
import eyefield.sharedui.generated.resources.Res
import eyefield.sharedui.generated.resources.*

sealed interface ChatTimelineEntry {
    val id: String
    val createdAt: String?

    data class MessageItem(val message: ChatMessage) : ChatTimelineEntry {
        override val id: String get() = message.id
        override val createdAt: String? get() = message.createdAt
    }

    data class CallItem(val callLog: CallLog) : ChatTimelineEntry {
        override val id: String get() = "call_${callLog.id}"
        override val createdAt: String? get() = callLog.createdAt
    }
}

class ChatDetailScreen(
    val roomId: String,
    val otherUser: Profile,
    val forceNormalMode: Boolean = false
) : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val scope = rememberCoroutineScope()
        var messages by remember {
            val cachedJson = com.nephclick.eyefield.utils.PersistentCache.getString("cached_chat_messages_$roomId")
            val initial = if (!cachedJson.isNullOrEmpty()) {
                try {
                    kotlinx.serialization.json.Json.decodeFromString<List<ChatMessage>>(cachedJson)
                } catch (e: Exception) {
                    emptyList()
                }
            } else emptyList()
            mutableStateOf(initial)
        }
        var callLogs by remember {
            val uid = Supabase.client.auth.currentSessionOrNull()?.user?.id ?: ""
            val initialCalls = if (uid.isNotBlank()) {
                Supabase.getCachedCallLogs(uid).filter {
                    (it.callerId == uid && it.receiverId == otherUser.id) ||
                        (it.callerId == otherUser.id && it.receiverId == uid)
                }.sortedBy { it.createdAt }
            } else emptyList()
            mutableStateOf<List<CallLog>>(initialCalls)
        }
        var messageText by remember { mutableStateOf("") }
        var searchQuery by remember { mutableStateOf("") }
        var selectedDateFilter by remember { mutableStateOf<String?>(null) }
        var isOtherUserOnline by remember {
            mutableStateOf(
                try {
                    val lastSeenTime = com.nephclick.eyefield.utils.parseIsoToEpochMillis(otherUser.lastSeen)
                    val now = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                    lastSeenTime > 0L && (now - lastSeenTime) <= 5 * 60 * 1000
                } catch (e: Exception) { false }
            )
        }
        var showSearchPopup by remember { mutableStateOf(false) }
        var showAttachmentPopup by remember { mutableStateOf(false) }
        var showMessageOptions by remember { mutableStateOf<ChatMessage?>(null) }
        var showClearConfirmation by remember { mutableStateOf(false) }
        var showImageSourceDialog by remember { mutableStateOf(false) }
        var showVideoSourceDialog by remember { mutableStateOf(false) }
        var isUploadingMedia by remember { mutableStateOf(false) }
        var chatUploadProgress by remember { mutableStateOf(0f) }
        var isRecording by remember { mutableStateOf(false) }
        var isRecordingLocked by remember { mutableStateOf(false) }
        var recordingDragOffsetX by remember { mutableStateOf(0f) }
        var recordingDragOffsetY by remember { mutableStateOf(0f) }
        val waveformBars = remember { mutableStateListOf<Float>().apply { repeat(18) { add(0.25f) } } }
        var showDatePicker by remember { mutableStateOf(false) }
        var clearConfirmationText by remember { mutableStateOf("") }
        var expandedMenu by remember { mutableStateOf(false) }
        var showReportDialog by remember { mutableStateOf(false) }
        var reportReason by remember { mutableStateOf("") }
        var customReportReason by remember { mutableStateOf("") }
        var showReasonDropdown by remember { mutableStateOf(false) }
        var showReportToast by remember { mutableStateOf(false) }
        var selectedSearchTab by remember { mutableStateOf(0) }
        val searchTabs = listOf(
            stringResource(Res.string.tab_text), 
            stringResource(Res.string.tab_images), 
            stringResource(Res.string.tab_video), 
            stringResource(Res.string.tab_documents), 
            stringResource(Res.string.tab_voice_notes), 
            stringResource(Res.string.tab_others)
        )
        var replyReference by remember { mutableStateOf<ChatMessage?>(null) }
        var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }
        var fullScreenVideoUrl by remember { mutableStateOf<String?>(null) }
        var showContactPickerDialog by remember { mutableStateOf(false) }
        var shareContactsList by remember { mutableStateOf<List<Profile>>(emptyList()) }
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        val audioRecorder = remember { com.nephclick.eyefield.utils.AudioRecorder() }
        var recordingSeconds by remember { mutableStateOf(0) }
        val initialAudioPerm = com.nephclick.eyefield.utils.rememberHasAudioPermission()
        var hasAudioPermission by remember(initialAudioPerm) { mutableStateOf(initialAudioPerm) }
        val audioPermissionLauncher = com.nephclick.eyefield.utils.rememberAudioPermissionLauncher(
            onGranted = { hasAudioPermission = true },
            onDenied = { hasAudioPermission = false }
        )
        val openDocumentWithChooser = com.nephclick.eyefield.utils.rememberOpenDocumentWithChooser()
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        val speechNarrator = com.nephclick.eyefield.utils.rememberSpeechNarrator()
        var showPrivacyOnboarding by remember {
            mutableStateOf(com.nephclick.eyefield.utils.PersistentCache.getString("seen_privacy_onboarding") != "true")
        }
        var isNarrationMuted by remember { mutableStateOf(false) }

        LaunchedEffect(isRecording) {
            if (isRecording) {
                recordingSeconds = 0
                var tick = 0
                while (true) {
                    kotlinx.coroutines.delay(120)
                    tick++
                    if (tick % 8 == 0) recordingSeconds++
                    val amp = audioRecorder.getMaxAmplitude()
                    val normalized = if (amp > 0) {
                        (amp.toFloat() / 16000f).coerceIn(0.18f, 1.0f)
                    } else {
                        (0.2f + kotlin.random.Random.nextFloat() * 0.45f)
                    }
                    // Shift waveform bars left and append real live amplitude on right
                    if (waveformBars.isNotEmpty()) {
                        waveformBars.removeAt(0)
                        waveformBars.add(normalized)
                    }
                }
            }
        }
        val session = Supabase.client.auth.currentSessionOrNull()
        val currentUserId = session?.user?.id ?: ""
        val isDarkMode = com.nephclick.eyefield.utils.GlobalState.isDarkMode.value ?: androidx.compose.foundation.isSystemInDarkTheme()

        // Privacy Mode is ON by default unless explicitly disabled or opened via Seller Chat (forceNormalMode)
        var isPrivacyMode by remember {
            mutableStateOf(
                if (forceNormalMode) false
                else com.nephclick.eyefield.utils.PersistentCache.getString("privacy_mode_${roomId}") != "false"
            )
        }
        // Boundary timestamp: ONLY messages/calls created AFTER Privacy Mode was activated will auto-delete
        var privacyActivatedAt by remember(roomId) {
            val savedTs = com.nephclick.eyefield.utils.PersistentCache.getString("privacy_activated_at_$roomId")?.toLongOrNull()
            val initialTs = if (savedTs != null) savedTs else {
                val now = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                com.nephclick.eyefield.utils.PersistentCache.saveString("privacy_activated_at_$roomId", now.toString())
                now
            }
            mutableStateOf(initialTs)
        }
        // Sync this user's privacy state to chat_rooms so we know if BOTH sides have Privacy Mode active
        LaunchedEffect(roomId, isPrivacyMode, currentUserId) {
            if (currentUserId.isNotBlank()) {
                Supabase.setRoomPrivacyMode(roomId, currentUserId, isPrivacyMode)
                if (!isPrivacyMode) {
                    // When switching OFF Privacy Mode, immediately reload normal call logs so they are never hidden
                    try {
                        callLogs = Supabase.fetchCallLogsBetween(currentUserId, otherUser.id)
                    } catch (_: Exception) {}
                }
            }
        }
        val messageReadTimes = remember { mutableStateMapOf<String, Long>() }
        val senderSentTimes = remember { mutableStateMapOf<String, Long>() }
        val playingVoiceNoteIds = remember { mutableStateMapOf<String, Boolean>() }
        // Persist hidden/expired message IDs across screen exits so disappeared messages NEVER flash back
        val sentAndHiddenIds = remember(roomId) {
            val saved = com.nephclick.eyefield.utils.PersistentCache.getString("privacy_hidden_$roomId")
            val initialIds = if (!saved.isNullOrBlank()) saved.split(",").filter { it.isNotBlank() } else emptyList()
            mutableStateListOf<String>().apply { addAll(initialIds) }
        }
        val persistHiddenId: (String) -> Unit = { id ->
            if (id.isNotBlank() && id !in sentAndHiddenIds) {
                sentAndHiddenIds.add(id)
                com.nephclick.eyefield.utils.PersistentCache.saveString(
                    "privacy_hidden_$roomId",
                    sentAndHiddenIds.takeLast(200).joinToString(",")
                )
            }
        }
        var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
        var editMessageText by remember { mutableStateOf("") }
        var currentClockTime by remember { mutableStateOf(com.nephclick.eyefield.utils.getCurrentTimeMillis()) }

        val handlePostSendDisappear: (ChatMessage) -> Unit = { sentMsg ->
            if (isPrivacyMode) {
                senderSentTimes[sentMsg.id] = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                // Two-sided privacy: let the server expire this message even if nobody's app is open
                scope.launch {
                    if (Supabase.isBothUsersPrivacyActive(roomId)) Supabase.markMessagePrivate(sentMsg.id)
                }
                scope.launch {
                    // Sender side: disappear after 5 seconds with live countdown while still delivered to recipient
                    kotlinx.coroutines.delay(5_000L)
                    if (isPrivacyMode) {
                        persistHiddenId(sentMsg.id)
                        senderSentTimes.remove(sentMsg.id)
                        messages = messages.filter { it.id != sentMsg.id }
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(messages)
                            )
                        } catch (_: Exception) {}
                    }
                }
            }
        }

        // Block screenshots / screen recording while Privacy Mode is on (Android FLAG_SECURE)
        com.nephclick.eyefield.utils.SecureScreen(enabled = isPrivacyMode)

        // Tell the server which incoming private messages were seen, so it deletes them 60s later
        // even if this app is closed before the local timer runs.
        val incomingCountForSeen = messages.count { it.senderId != currentUserId }
        LaunchedEffect(isPrivacyMode, incomingCountForSeen) {
            if (isPrivacyMode && incomingCountForSeen > 0) Supabase.markPrivateMessagesSeen(roomId)
        }

        LaunchedEffect(isPrivacyMode, privacyActivatedAt) {
            while (true) {
                kotlinx.coroutines.delay(1000)
                currentClockTime = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                if (isPrivacyMode) {
                    // 1. Incoming messages created AFTER privacyActivatedAt: delete 60s after read (waiting for playing voice notes)
                    val incoming = messages.filter { msg ->
                        if (msg.senderId == currentUserId) return@filter false
                        val createdMs = com.nephclick.eyefield.utils.parseIsoToEpochMillis(msg.createdAt)
                        // Protect all normal-mode messages created before Privacy Mode was turned on
                        createdMs == 0L || createdMs >= privacyActivatedAt
                    }
                    val toDelete = mutableListOf<ChatMessage>()
                    for (msg in incoming) {
                        val firstSeen = messageReadTimes.getOrPut(msg.id) { currentClockTime }
                        val elapsed = (currentClockTime - firstSeen) / 1000
                        val isVoiceCurrentlyPlaying = playingVoiceNoteIds[msg.id] == true
                        if (elapsed >= 60 && !isVoiceCurrentlyPlaying) {
                            toDelete.add(msg)
                        }
                    }
                    if (toDelete.isNotEmpty()) {
                        val ids = toDelete.map { it.id }.toSet()
                        ids.forEach { persistHiddenId(it) }
                        // Always delete locally downloaded media files on this device when Privacy Mode expires them
                        toDelete.forEach { msg ->
                            val url = msg.mediaUrl
                            if (!url.isNullOrBlank()) {
                                val ext = url.substringAfterLast(".", "jpg").take(5)
                                com.nephclick.eyefield.utils.LocalMediaManager.deleteLocalFile(url, ext)
                            }
                        }
                        messages = messages.filter { it.id !in ids }
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(messages)
                            )
                        } catch (_: Exception) {}
                        // One-sided vs Two-sided Privacy Mode:
                        // Delete from Supabase DB ONLY if BOTH users have Privacy Mode enabled on this room!
                        scope.launch {
                            val bothPrivate = Supabase.isBothUsersPrivacyActive(roomId)
                            if (bothPrivate) {
                                toDelete.forEach { msg ->
                                    try {
                                        com.nephclick.eyefield.Supabase.deleteChatMessage(msg.id)
                                    } catch (_: Exception) {}
                                }
                            }
                        }
                    }
                    // 2. Call logs created AFTER privacyActivatedAt: auto-delete completed calls after 60s
                    val expiredCalls = callLogs.filter { log ->
                        if (log.callStatus == "ringing" || log.callStatus == "accepted") false
                        else {
                            val createdMs = com.nephclick.eyefield.utils.parseIsoToEpochMillis(log.createdAt)
                            createdMs >= privacyActivatedAt && (currentClockTime - createdMs) > 60_000L
                        }
                    }
                    if (expiredCalls.isNotEmpty()) {
                        val expiredIds = expiredCalls.map { it.id }.toSet()
                        expiredIds.forEach { persistHiddenId("call_$it") }
                        callLogs = callLogs.filter { it.id !in expiredIds }
                        scope.launch {
                            val bothPrivate = Supabase.isBothUsersPrivacyActive(roomId)
                            if (bothPrivate) {
                                expiredIds.forEach { cid -> Supabase.deleteCallLog(cid) }
                            }
                        }
                    }
                }
            }
        }

        val pendingIds = remember { mutableStateListOf<String>() }

        LaunchedEffect(roomId) {
            // Immediately filter any previously hidden/deleted messages from local cache before render
            messages = messages.filter { it.id !in sentAndHiddenIds }
            // Signal-style protocol: Instant local cache + server history sync + live updates
            try {
                val fetched = Supabase.fetchChatMessages(roomId)
                    .filter { it.id !in sentAndHiddenIds }
                if (fetched.isNotEmpty() || messages.isNotEmpty()) {
                    val serverIds = fetched.map { it.id }.toSet()
                    val pending = messages.filter { it.id in pendingIds && it.id !in serverIds && it.id !in sentAndHiddenIds }
                    val merged = (fetched + pending).sortedBy { it.createdAt }
                    messages = merged
                    try {
                        com.nephclick.eyefield.utils.PersistentCache.saveString(
                            "cached_chat_messages_$roomId",
                            kotlinx.serialization.json.Json.encodeToString(merged)
                        )
                    } catch (_: Exception) {}
                }
                if (currentUserId.isNotEmpty()) {
                    Supabase.markRoomMessagesReceived(roomId, currentUserId)
                    val fetchedCalls = Supabase.fetchCallLogsBetween(currentUserId, otherUser.id)
                    callLogs = fetchedCalls
                }
            } catch (e: Exception) {
                println("Initial chat fetch failed: ${e.message}")
            }
            if (messages.isNotEmpty()) {
                listState.scrollToItem(messages.lastIndex)
            }

            // Sync polling loop without mutating Compose state destructively
            while (true) {
                kotlinx.coroutines.delay(3000)
                try {
                    val fetched = Supabase.fetchChatMessages(roomId)
                        .filter { it.id !in sentAndHiddenIds }
                    if (fetched.isNotEmpty() || messages.isNotEmpty()) {
                        val serverIds = fetched.map { it.id }.toSet()
                        val pending = messages.filter { it.id in pendingIds && it.id !in serverIds && it.id !in sentAndHiddenIds }
                        val merged = (fetched + pending).sortedBy { it.createdAt }
                        if (merged != messages) {
                            messages = merged
                            try {
                                com.nephclick.eyefield.utils.PersistentCache.saveString(
                                    "cached_chat_messages_$roomId",
                                    kotlinx.serialization.json.Json.encodeToString(merged)
                                )
                            } catch (_: Exception) {}
                        }
                    }
                    val incomingUnread = messages.any { it.senderId != currentUserId && !it.isRead }
                    if (incomingUnread && currentUserId.isNotEmpty()) {
                        Supabase.markRoomMessagesReceived(roomId, currentUserId)
                    }
                    if (currentUserId.isNotEmpty()) {
                        val fetchedCalls = Supabase.fetchCallLogsBetween(currentUserId, otherUser.id).filter { log ->
                            if ("call_${log.id}" in sentAndHiddenIds) return@filter false
                            if (!isPrivacyMode) true
                            else if (log.callStatus == "ringing" || log.callStatus == "accepted") true
                            else {
                                val createdMs = com.nephclick.eyefield.utils.parseIsoToEpochMillis(log.createdAt)
                                // Keep all normal-mode calls created before privacyActivatedAt; only expire post-privacy calls after 60s
                                createdMs < privacyActivatedAt || (com.nephclick.eyefield.utils.getCurrentTimeMillis() - createdMs) <= 60_000L
                            }
                        }
                        if (fetchedCalls != callLogs) {
                            callLogs = fetchedCalls
                        }
                        // Refresh otherUser online status in real time
                        val refreshedOther = Supabase.fetchProfile(otherUser.id)
                        if (refreshedOther != null) {
                            val lastSeenMs = com.nephclick.eyefield.utils.parseIsoToEpochMillis(refreshedOther.lastSeen)
                            val nowMs = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                            isOtherUserOnline = lastSeenMs > 0L && (nowMs - lastSeenMs) <= 5 * 60 * 1000
                        }
                    }
                } catch (e: Exception) {
                    println("Chat sync error: ${e.message}")
                }
            }
        }

        val handleImagePicked: (ByteArray?) -> Unit = { bytes ->
            if (bytes != null) {
                scope.launch {
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = true }
                        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            val compressed = com.nephclick.eyefield.utils.compressImage(bytes)
                            com.nephclick.eyefield.utils.R2Uploader.uploadMedia(compressed, "chat", "image/jpeg", "jpg") { sent, total ->
                                val pct = if (total > 0) sent.toFloat() / total.toFloat() else 0f
                                kotlinx.coroutines.runBlocking { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { chatUploadProgress = pct } }
                            }
                        }
                        val newImageMsg = ChatMessage(
                            id = generateUUID(),
                            roomId = roomId,
                            senderId = currentUserId,
                            text = "Image Attachment",
                            mediaUrl = url,
                            createdAt = getIsoTimestamp()
                        )
                        pendingIds.add(newImageMsg.id)
                        val updated = messages + newImageMsg
                        messages = updated
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(updated)
                            )
                        } catch (_: Exception) {}
                        com.nephclick.eyefield.Supabase.sendMessage(newImageMsg, isPrivate = isPrivacyMode)
                        pendingIds.remove(newImageMsg.id)
                        handlePostSendDisappear(newImageMsg)
                    } catch (e: Exception) {
                        println("Upload failed: ${e.message}")
                    } finally {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = false }
                    }
                }
            }
        }
        val cameraLauncher = com.nephclick.eyefield.utils.rememberCameraLauncher(onImagePicked = handleImagePicked)
        val galleryLauncher = com.nephclick.eyefield.utils.rememberGalleryLauncher(onImagePicked = handleImagePicked)

        val handleVideoPicked: (ByteArray?, String?) -> Unit = { bytes, ext ->
            if (bytes != null && ext != null) {
                scope.launch {
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = true }
                        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            com.nephclick.eyefield.utils.R2Uploader.uploadMedia(bytes, "chat", "video/mp4", ext) { sent, total ->
                                val pct = if (total > 0) sent.toFloat() / total.toFloat() else 0f
                                kotlinx.coroutines.runBlocking { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { chatUploadProgress = pct } }
                            }
                        }
                        val newVideoMsg = ChatMessage(
                            id = generateUUID(),
                            roomId = roomId,
                            senderId = currentUserId,
                            text = "Video Attachment",
                            mediaUrl = url,
                            createdAt = getIsoTimestamp()
                        )
                        pendingIds.add(newVideoMsg.id)
                        val updated = messages + newVideoMsg
                        messages = updated
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(updated)
                            )
                        } catch (_: Exception) {}
                        com.nephclick.eyefield.Supabase.sendMessage(newVideoMsg, isPrivate = isPrivacyMode)
                        pendingIds.remove(newVideoMsg.id)
                        handlePostSendDisappear(newVideoMsg)
                    } catch(e: Exception) { println("Upload failed: ${e.message}") } finally { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = false } }
                }
            }
        }
        val videoCameraLauncher = com.nephclick.eyefield.utils.rememberVideoCameraLauncher(onVideoPicked = handleVideoPicked)
        val videoGalleryLauncher = com.nephclick.eyefield.utils.rememberVideoGalleryLauncher(onVideoPicked = handleVideoPicked)

        val handleDocumentPicked: (ByteArray?, String?, String?) -> Unit = { bytes, type, ext ->
            if (bytes != null && type != null && ext != null) {
                scope.launch {
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = true }
                        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            com.nephclick.eyefield.utils.R2Uploader.uploadMedia(bytes, "chat", type, ext) { sent, total ->
                                val pct = if (total > 0) sent.toFloat() / total.toFloat() else 0f
                                kotlinx.coroutines.runBlocking { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { chatUploadProgress = pct } }
                            }
                        }
                        val newDocMsg = ChatMessage(
                            id = generateUUID(),
                            roomId = roomId,
                            senderId = currentUserId,
                            text = "Document Attachment",
                            mediaUrl = url,
                            createdAt = getIsoTimestamp()
                        )
                        pendingIds.add(newDocMsg.id)
                        val updated = messages + newDocMsg
                        messages = updated
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(updated)
                            )
                        } catch (_: Exception) {}
                        com.nephclick.eyefield.Supabase.sendMessage(newDocMsg, isPrivate = isPrivacyMode)
                        pendingIds.remove(newDocMsg.id)
                        handlePostSendDisappear(newDocMsg)
                    } catch(e: Exception) { println("Upload failed: ${e.message}") } finally { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = false } }
                }
            }
        }
        val documentLauncher = com.nephclick.eyefield.utils.rememberDocumentPickerLauncher(onDocumentPicked = handleDocumentPicked)

        val handleAudioPicked: (ByteArray?, String?, String?) -> Unit = { bytes, displayName, ext ->
            if (bytes != null && ext != null) {
                scope.launch {
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = true; chatUploadProgress = 0f }
                        val mime = when (ext.lowercase()) {
                            "m4a" -> "audio/mp4"
                            "wav" -> "audio/wav"
                            "ogg" -> "audio/ogg"
                            else -> "audio/mpeg"
                        }
                        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            com.nephclick.eyefield.utils.R2Uploader.uploadMedia(bytes, "chat", mime, ext) { sent, total ->
                                val pct = if (total > 0) sent.toFloat() / total.toFloat() else 0f
                                kotlinx.coroutines.runBlocking { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { chatUploadProgress = pct } }
                            }
                        }
                        val safeName = (displayName ?: "Audio.$ext").replace("|", " ")
                        val newAudioMsg = ChatMessage(
                            id = generateUUID(),
                            roomId = roomId,
                            senderId = currentUserId,
                            text = "Audio: $safeName",
                            mediaUrl = url,
                            createdAt = getIsoTimestamp()
                        )
                        pendingIds.add(newAudioMsg.id)
                        val updated = messages + newAudioMsg
                        messages = updated
                        try {
                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                "cached_chat_messages_$roomId",
                                kotlinx.serialization.json.Json.encodeToString(updated)
                            )
                        } catch (_: Exception) {}
                        com.nephclick.eyefield.Supabase.sendMessage(newAudioMsg, isPrivate = isPrivacyMode)
                        pendingIds.remove(newAudioMsg.id)
                        handlePostSendDisappear(newAudioMsg)
                    } catch (e: Exception) { println("Audio upload failed: ${e.message}") } finally {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isUploadingMedia = false }
                    }
                }
            }
        }
        val audioPickerLauncher = com.nephclick.eyefield.utils.rememberAudioPickerLauncher(onAudioPicked = handleAudioPicked)

        val locationPickerLauncher = com.nephclick.eyefield.utils.rememberLocationPickerLauncher { lat, lng, label ->
            if (lat != null && lng != null) {
                scope.launch {
                    val safeLabel = (label ?: "Shared Location").replace("|", " ").replace("]", "")
                    val locMsg = ChatMessage(
                        id = generateUUID(),
                        roomId = roomId,
                        senderId = currentUserId,
                        text = "[LOCATION:$lat|$lng|$safeLabel]",
                        createdAt = getIsoTimestamp()
                    )
                    pendingIds.add(locMsg.id)
                    val updated = messages + locMsg
                    messages = updated
                    try {
                        com.nephclick.eyefield.utils.PersistentCache.saveString(
                            "cached_chat_messages_$roomId",
                            kotlinx.serialization.json.Json.encodeToString(updated)
                        )
                    } catch (_: Exception) {}
                    com.nephclick.eyefield.Supabase.sendMessage(locMsg, isPrivate = isPrivacyMode)
                    pendingIds.remove(locMsg.id)
                    handlePostSendDisappear(locMsg)
                }
            }
        }

        val filteredMessages = messages.filter { msg ->
            val matchesSearch = searchQuery.isBlank() || msg.text.contains(searchQuery, ignoreCase = true)
            val matchesDate = selectedDateFilter == null || msg.createdAt?.startsWith(selectedDateFilter!!) == true
            val matchesTab = when (selectedSearchTab) {
                0 -> true // Text
                1 -> msg.mediaUrl?.endsWith(".jpg") == true || msg.mediaUrl?.endsWith(".png") == true // Images
                2 -> msg.mediaUrl?.endsWith(".mp4") == true // Video
                3 -> msg.mediaUrl?.endsWith(".pdf") == true || msg.mediaUrl?.endsWith(".doc") == true // Documents
                4 -> msg.text == "Field Voice Note" || msg.mediaUrl?.endsWith(".mp3") == true // Voice Notes
                else -> false // Others
            }
            matchesSearch && matchesDate && (if (showSearchPopup) matchesTab else true)
        }

        val timelineEntries = remember(filteredMessages, callLogs, searchQuery, selectedDateFilter) {
            val messageEntries = filteredMessages.map { ChatTimelineEntry.MessageItem(it) }
            val filteredCallLogs = if (searchQuery.isNotBlank()) {
                emptyList()
            } else {
                callLogs.filter { call ->
                    selectedDateFilter == null || call.createdAt?.startsWith(selectedDateFilter!!) == true
                }
            }
            val callEntries = filteredCallLogs.map { ChatTimelineEntry.CallItem(it) }
            (messageEntries + callEntries).sortedBy { it.createdAt ?: "" }
        }

        LaunchedEffect(timelineEntries.size) {
            if (timelineEntries.isNotEmpty()) {
                listState.animateScrollToItem(timelineEntries.lastIndex)
            }
        }

        val performSendMessage: () -> Unit = {
            val textToSend = messageText.trim()
            if (textToSend.isNotEmpty()) {
                messageText = ""
                val prefix = if (replyReference != null) "> Replying to: ${replyReference!!.text.take(20)}...\n\n" else ""
                val finalMessageText = "$prefix$textToSend"
                replyReference = null
                val msgId = generateUUID()
                val nowIso = getIsoTimestamp()
                val newMessage = ChatMessage(
                    id = msgId,
                    roomId = roomId,
                    senderId = currentUserId,
                    text = finalMessageText,
                    mediaUrl = null,
                    isRead = false,
                    createdAt = nowIso
                )
                pendingIds.add(newMessage.id)
                val updated = messages + newMessage
                messages = updated
                try {
                    com.nephclick.eyefield.utils.PersistentCache.saveString(
                        "cached_chat_messages_$roomId",
                        kotlinx.serialization.json.Json.encodeToString(updated)
                    )
                } catch (_: Exception) {}
                scope.launch {
                    try {
                        com.nephclick.eyefield.Supabase.sendMessage(newMessage, isPrivate = isPrivacyMode)
                        pendingIds.remove(newMessage.id)
                        handlePostSendDisappear(newMessage)
                        if (timelineEntries.isNotEmpty()) {
                            listState.animateScrollToItem(timelineEntries.lastIndex)
                        }
                    } catch (e: Exception) {
                        println("Error sending message: ${e.message}")
                    }
                }
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { navigator?.pop() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { navigator?.push(com.nephclick.eyefield.ui.profile.ProfileScreen(otherUser.id)) }
                        ) {
                            UserAvatar(
                                avatarUrl = otherUser.avatarUrl,
                                name = otherUser.displayName(),
                                size = 36.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    otherUser.displayName(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (isOtherUserOnline) stringResource(Res.string.online) else stringResource(Res.string.offline),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = if (isOtherUserOnline) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Privacy Mode Toggle Button (Disappearing Messages - Vector Icon)
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                isPrivacyMode = !isPrivacyMode
                                val flag = if (isPrivacyMode) "true" else "false"
                                com.nephclick.eyefield.utils.PersistentCache.saveString("privacy_mode_${roomId}", flag)
                                com.nephclick.eyefield.utils.PersistentCache.saveString("privacy_mode_user_${otherUser.id}", flag)
                                if (isPrivacyMode) {
                                    // Set boundary timestamp so earlier Normal-Mode messages & calls are NEVER deleted
                                    val now = com.nephclick.eyefield.utils.getCurrentTimeMillis()
                                    privacyActivatedAt = now
                                    com.nephclick.eyefield.utils.PersistentCache.saveString("privacy_activated_at_$roomId", now.toString())
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isPrivacyMode) Color(0xFF10B981).copy(alpha = 0.2f) else Color.Transparent,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.ShieldLock,
                                        contentDescription = stringResource(Res.string.privacy_mode),
                                        tint = if (isPrivacyMode) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { navigator?.push(com.nephclick.eyefield.ui.calls.CallScreen(otherUser, isVideoCall = false, isIncoming = false)) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                org.jetbrains.compose.resources.painterResource(Res.drawable.phone_call),
                                contentDescription = stringResource(Res.string.voice_call),
                                modifier = Modifier.size(20.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.primary)
                            )
                        }
                        IconButton(
                            onClick = { navigator?.push(com.nephclick.eyefield.ui.calls.CallScreen(otherUser, isVideoCall = true, isIncoming = false)) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                org.jetbrains.compose.resources.painterResource(Res.drawable.zoom_video),
                                contentDescription = stringResource(Res.string.video_call),
                                modifier = Modifier.size(20.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.primary)
                            )
                        }
                        IconButton(
                            onClick = { showSearchPopup = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                org.jetbrains.compose.resources.painterResource(Res.drawable.binder),
                                contentDescription = stringResource(Res.string.binder),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { expandedMenu = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.MoreVertical,
                                    contentDescription = stringResource(Res.string.more_options),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = expandedMenu,
                                onDismissRequest = { expandedMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isPrivacyMode) stringResource(Res.string.disable_privacy_mode) else stringResource(Res.string.enable_privacy_mode)) },
                                    onClick = {
                                        expandedMenu = false
                                        isPrivacyMode = !isPrivacyMode
                                        com.nephclick.eyefield.utils.PersistentCache.saveString(
                                            "privacy_mode_${roomId}",
                                            if (isPrivacyMode) "true" else "false"
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.clear_messages)) },
                                    onClick = {
                                        expandedMenu = false
                                        showClearConfirmation = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.report_user)) },
                                    onClick = {
                                        expandedMenu = false
                                        showReportDialog = true
                                    }
                                )
                            }
                        }
                    }
                    if (isPrivacyMode) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.ShieldLock,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(Res.string.privacy_mode_banner),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                    }
                    if (isUploadingMedia) {
                        LinearProgressIndicator(
                            progress = { chatUploadProgress },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                        if (replyReference != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Replying to ${if (replyReference!!.senderId == currentUserId) stringResource(Res.string.replying_to_yourself) else otherUser.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(replyReference!!.text.take(30) + if (replyReference!!.text.length > 30) "..." else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { replyReference = null }, modifier = Modifier.size(24.dp)) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = stringResource(Res.string.cancel),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (isRecording) {
                            // Live animated recording waveform bar
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().height(54.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFEF4444))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${recordingSeconds / 60}:${(recordingSeconds % 60).toString().padStart(2, '0')}",
                                            color = Color(0xFFEF4444),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    // Live animated waveform bars
                                    Row(
                                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                    ) {
                                        waveformBars.forEach { level ->
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height((8 + (level * 22)).dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                    if (isRecordingLocked) {
                                        IconButton(
                                            onClick = {
                                                isRecording = false
                                                isRecordingLocked = false
                                                audioRecorder.stopRecording { _ -> }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Trash,
                                                contentDescription = stringResource(Res.string.cancel),
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = stringResource(Res.string.slide_up_to_lock),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            placeholder = { Text(stringResource(Res.string.message_dots), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = {
                                IconButton(onClick = { showAttachmentPopup = true }) {
                                    androidx.compose.foundation.Image(
                                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.plus),
                                        contentDescription = stringResource(Res.string.add_media),
                                        modifier = Modifier.size(24.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            },
                            trailingIcon = {
                                IconButton(onClick = { cameraLauncher() }) {
                                    androidx.compose.foundation.Image(
                                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.photo_camera_new),
                                        contentDescription = stringResource(Res.string.camera),
                                        modifier = Modifier.size(24.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Send,
                                keyboardType = KeyboardType.Text
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { performSendMessage() }
                            ),
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val stopAndSendVoiceNote: () -> Unit = {
                        isRecording = false
                        isRecordingLocked = false
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        audioRecorder.stopRecording { bytes ->
                            if (bytes != null && bytes.isNotEmpty()) {
                                scope.launch {
                                    isUploadingMedia = true
                                    try {
                                        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                            com.nephclick.eyefield.utils.R2Uploader.uploadMedia(bytes, "chat", "audio/mp4", "m4a")
                                        }
                                        val newVoiceNote = ChatMessage(
                                            id = generateUUID(),
                                            roomId = roomId,
                                            senderId = currentUserId,
                                            text = "Field Voice Note",
                                            mediaUrl = url,
                                            createdAt = getIsoTimestamp()
                                        )
                                        pendingIds.add(newVoiceNote.id)
                                        val updated = messages + newVoiceNote
                                        messages = updated
                                        try {
                                            com.nephclick.eyefield.utils.PersistentCache.saveString(
                                                "cached_chat_messages_$roomId",
                                                kotlinx.serialization.json.Json.encodeToString(updated)
                                            )
                                        } catch (_: Exception) {}
                                        com.nephclick.eyefield.Supabase.sendMessage(newVoiceNote, isPrivate = isPrivacyMode)
                                        pendingIds.remove(newVoiceNote.id)
                                        handlePostSendDisappear(newVoiceNote)
                                        if (timelineEntries.isNotEmpty()) {
                                            listState.animateScrollToItem(timelineEntries.lastIndex)
                                        }
                                    } catch (e: Throwable) {
                                        println("Voice note upload failed: ${e.message}")
                                    } finally {
                                        isUploadingMedia = false
                                    }
                                }
                            }
                        }
                    }
                    if (messageText.isNotBlank() || isRecordingLocked) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable {
                                        if (isRecordingLocked) stopAndSendVoiceNote() else performSendMessage()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.send_3),
                                    contentDescription = stringResource(Res.string.send),
                                    modifier = Modifier.size(22.dp).padding(start = 3.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onPrimary)
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = if (isRecording) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(hasAudioPermission) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (!hasAudioPermission) {
                                                audioPermissionLauncher()
                                                return@awaitEachGesture
                                            }
                                            isRecording = true
                                            isRecordingLocked = false
                                            recordingDragOffsetX = 0f
                                            recordingDragOffsetY = 0f
                                            audioRecorder.startRecording()

                                            var locked = false
                                            var cancelled = false
                                            drag(down.id) { change ->
                                                val dx = change.position.x - change.previousPosition.x
                                                val dy = change.position.y - change.previousPosition.y
                                                recordingDragOffsetX += dx
                                                recordingDragOffsetY += dy
                                                if (recordingDragOffsetY < -90f && !locked) {
                                                    // Dragged up: lock hands-free recording!
                                                    locked = true
                                                    isRecordingLocked = true
                                                } else if (recordingDragOffsetX < -120f && !locked) {
                                                    // Dragged left: cancel recording
                                                    cancelled = true
                                                    isRecording = false
                                                    audioRecorder.stopRecording { _ -> }
                                                }
                                            }

                                            if (!locked && !cancelled && isRecording) {
                                                stopAndSendVoiceNote()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.microphone),
                                    contentDescription = stringResource(Res.string.voice_note),
                                    modifier = Modifier.size(24.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(if (isRecording) Color.White else MaterialTheme.colorScheme.onPrimary)
                                )
                            }
                        }
                    }
                    }
                }
            }
        ) { paddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Unique adaptive WhatsApp-style abstract geometric wallpaper that changes with Light/Dark & Accent Palette
                val wallpaperTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkMode) 0.08f else 0.065f)
                val wallpaperSecondaryTint = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDarkMode) 0.06f else 0.055f)
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 128f
                    val cols = (size.width / step).toInt() + 2
                    val rows = (size.height / step).toInt() + 2
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            val cx = c * step + if (r % 2 == 0) 0f else step * 0.5f
                            val cy = r * step
                            val motif = (r * 3 + c) % 4
                            when (motif) {
                                0 -> {
                                    // Abstract chat bubble outline
                                    drawRoundRect(
                                        color = wallpaperTint,
                                        topLeft = androidx.compose.ui.geometry.Offset(cx - 18f, cy - 12f),
                                        size = androidx.compose.ui.geometry.Size(36f, 24f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4f)
                                    )
                                }
                                1 -> {
                                    // Concentric pulse rings
                                    drawCircle(
                                        color = wallpaperSecondaryTint,
                                        radius = 16f,
                                        center = androidx.compose.ui.geometry.Offset(cx, cy),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
                                    )
                                    drawCircle(
                                        color = wallpaperTint,
                                        radius = 6f,
                                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                                    )
                                }
                                2 -> {
                                    // 4-point sparkle diamond
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        moveTo(cx, cy - 16f)
                                        lineTo(cx + 5f, cy - 5f)
                                        lineTo(cx + 16f, cy)
                                        lineTo(cx + 5f, cy + 5f)
                                        lineTo(cx, cy + 16f)
                                        lineTo(cx - 5f, cy + 5f)
                                        lineTo(cx - 16f, cy)
                                        lineTo(cx - 5f, cy - 5f)
                                        close()
                                    }
                                    drawPath(
                                        path = path,
                                        color = wallpaperTint,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                                    )
                                }
                                else -> {
                                    // Soft diagonal wave arc
                                    drawArc(
                                        color = wallpaperSecondaryTint,
                                        startAngle = 200f,
                                        sweepAngle = 140f,
                                        useCenter = false,
                                        topLeft = androidx.compose.ui.geometry.Offset(cx - 18f, cy - 14f),
                                        size = androidx.compose.ui.geometry.Size(36f, 28f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4f)
                                    )
                                }
                            }
                        }
                    }
                }
                val maxBubbleWidth = maxWidth * 0.82f
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    state = listState
                ) {
                    itemsIndexed(
                        items = timelineEntries,
                        key = { index, entry ->
                            if (entry.id.isNotBlank()) entry.id else "entry_${index}_${entry.createdAt}"
                        }
                    ) { index, entry ->
                        // Date header separator between days
                        val entryDate = entry.createdAt?.take(10) ?: ""
                        val prevDate = if (index > 0) timelineEntries[index - 1].createdAt?.take(10) ?: "" else ""
                        if (entryDate.isNotBlank() && (index == 0 || entryDate != prevDate)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                    shadowElevation = 1.dp,
                                    border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = entryDate,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        when (entry) {
                            is ChatTimelineEntry.CallItem -> {
                                val callLog = entry.callLog
                                val isOutgoing = callLog.callerId == currentUserId
                                val isMissed = (callLog.callStatus == "missed" || callLog.callStatus == "declined") && !isOutgoing

                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shadowElevation = 1.dp,
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.5.dp,
                                            if (isMissed) Color(0xFFEF4444).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .widthIn(min = 190.dp, max = maxBubbleWidth)
                                            .clickable {
                                                navigator?.push(
                                                    com.nephclick.eyefield.ui.calls.CallScreen(
                                                        otherUser,
                                                        isVideoCall = callLog.callType == "video",
                                                        isIncoming = false
                                                    )
                                                )
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isMissed) Color(0xFFEF4444).copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                androidx.compose.foundation.Image(
                                                    painter = org.jetbrains.compose.resources.painterResource(
                                                        if (callLog.callType == "video") Res.drawable.zoom_video else Res.drawable.phone_call
                                                    ),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                                        if (isMissed) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary
                                                    )
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = when {
                                                        isMissed -> if (callLog.callType == "video") "Missed video call" else "Missed voice call"
                                                        isOutgoing -> if (callLog.callType == "video") "Outgoing video call" else "Outgoing voice call"
                                                        else -> if (callLog.callType == "video") "Incoming video call" else "Incoming voice call"
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isMissed) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    androidx.compose.material3.Icon(imageVector = if (isOutgoing) com.nephclick.eyefield.ui.components.AppIcons.ArrowUpRight else com.nephclick.eyefield.ui.components.AppIcons.ArrowDownLeft, contentDescription = null, tint = if (isMissed) Color(0xFFEF4444) else Color.Gray, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = try {
                                                            val str = callLog.createdAt ?: ""
                                                            if (str.length >= 16 && str.contains("T")) {
                                                                str.substringAfter("T").substring(0, 5)
                                                            } else str
                                                        } catch (e: Exception) { "" },
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    val duration = callLog.durationSeconds
                                                    if (duration != null && duration > 0) {
                                                        Text(
                                                            text = " • ${duration / 60}m ${duration % 60}s",
                                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is ChatTimelineEntry.MessageItem -> {
                                val message = entry.message
                                val isMine = message.senderId == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(min = 60.dp, max = maxBubbleWidth)
                                    .pointerInput(message.id) {
                                        detectTapGestures(
                                            onLongPress = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                showMessageOptions = message
                                            }
                                        )
                                    }
                                    .pointerInput(message.id) {
                                        var swipeAccum = 0f
                                        detectHorizontalDragGestures(
                                            onDragEnd = { swipeAccum = 0f },
                                            onHorizontalDrag = { _, dragAmount ->
                                                swipeAccum += dragAmount
                                                if (swipeAccum > 65f) {
                                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                    replyReference = message
                                                    swipeAccum = 0f
                                                }
                                            }
                                        )
                                    },
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isMine) 18.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 18.dp
                                ),
                                color = if (isMine) {
                                    val activePalette = com.nephclick.eyefield.theme.currentAccentPalette()
                                    if (isDarkMode) activePalette.darkSenderBubble else activePalette.lightSenderBubble
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shadowElevation = 1.dp,
                                border = androidx.compose.foundation.BorderStroke(
                                    0.5.dp,
                                    if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                ) {
                                    if (message.text == "Field Voice Note" || message.mediaUrl?.endsWith(".mp3") == true || message.mediaUrl?.endsWith(".m4a") == true || message.mediaUrl?.endsWith(".wav") == true || message.mediaUrl?.endsWith(".ogg") == true) {
                                        val isSharedAudioFile = message.text.startsWith("Audio:") || message.text != "Field Voice Note"
                                        val mediaUrl = message.mediaUrl
                                        val ext = mediaUrl?.substringAfterLast(".", "mp3") ?: "mp3"
                                        var localAudioPath by remember(mediaUrl) {
                                            mutableStateOf(
                                                if (mediaUrl != null) com.nephclick.eyefield.utils.LocalMediaManager.getLocalFilePath(mediaUrl, ext) else null
                                            )
                                        }
                                        var isDownloadingAudio by remember(mediaUrl) { mutableStateOf(false) }
                                        var audioDlProgress by remember(mediaUrl) { mutableStateOf(0f) }

                                        // Receiver downloads shared audio files first (WhatsApp-style); sender & voice notes play inline immediately
                                        if (!isMine && isSharedAudioFile && localAudioPath == null && mediaUrl != null) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (!isDownloadingAudio) {
                                                            isDownloadingAudio = true
                                                            scope.launch {
                                                                localAudioPath = com.nephclick.eyefield.utils.LocalMediaManager.downloadToDevice(mediaUrl, ext) { p -> audioDlProgress = p }
                                                                isDownloadingAudio = false
                                                            }
                                                        }
                                                    }
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = AppIcons.Download,
                                                                contentDescription = stringResource(Res.string.download_audio),
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = message.text.removePrefix("Audio:").trim().ifBlank { stringResource(Res.string.audio_file) },
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (isDownloadingAudio) {
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            LinearProgressIndicator(progress = { audioDlProgress }, modifier = Modifier.fillMaxWidth().height(4.dp))
                                                            Text("${(audioDlProgress * 100).toInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        } else {
                                                            Text(
                                                                text = stringResource(Res.string.download_audio),
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            val audioPlayer = remember { com.nephclick.eyefield.utils.AudioPlayer() }
                                            var isPlaying by remember { mutableStateOf(false) }
                                            var progress by remember { mutableStateOf(0f) }
                                            var speedMultiplier by remember { mutableStateOf(1f) }
                                            val playbackSource = localAudioPath ?: mediaUrl

                                            DisposableEffect(message.id) {
                                                onDispose {
                                                    playingVoiceNoteIds[message.id] = false
                                                    audioPlayer.stop()
                                                }
                                            }

                                            LaunchedEffect(isPlaying) {
                                                playingVoiceNoteIds[message.id] = isPlaying
                                                if (isPlaying) {
                                                    if (progress == 0f) {
                                                        playbackSource?.let { audioPlayer.play(it) }
                                                    } else {
                                                        audioPlayer.resume()
                                                    }
                                                    audioPlayer.setSpeed(speedMultiplier)
                                                    while (progress < 1f) {
                                                        kotlinx.coroutines.delay((100 / speedMultiplier).toLong())
                                                        progress += 0.01f
                                                    }
                                                    isPlaying = false
                                                    playingVoiceNoteIds[message.id] = false
                                                    progress = 0f
                                                    audioPlayer.stop()
                                                } else {
                                                    audioPlayer.pause()
                                                }
                                            }
                                            LaunchedEffect(speedMultiplier) {
                                                if (isPlaying) audioPlayer.setSpeed(speedMultiplier)
                                            }

                                            Column {
                                                if (message.text.startsWith("Audio:")) {
                                                    Text(
                                                        text = message.text.removePrefix("Audio:").trim(),
                                                        color = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (message.text.startsWith("Audio:")) {
                                                        Icon(
                                                            imageVector = AppIcons.MusicNote,
                                                            contentDescription = stringResource(Res.string.audio_file),
                                                            tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    } else {
                                                        androidx.compose.foundation.Image(
                                                            painter = org.jetbrains.compose.resources.painterResource(Res.drawable.microphone),
                                                            contentDescription = stringResource(Res.string.voice_note),
                                                            modifier = Modifier.size(20.dp),
                                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(if (isMine) Color.White else MaterialTheme.colorScheme.onSurface)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.size(28.dp)) {
                                                        Icon(
                                                            imageVector = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                                            tint = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Slider(
                                                        value = progress,
                                                        onValueChange = { progress = it },
                                                        modifier = Modifier.weight(1f, fill = false).widthIn(min = 60.dp, max = 110.dp),
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                            activeTrackColor = if (isMine) Color.LightGray else MaterialTheme.colorScheme.primary
                                                        )
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    TextButton(
                                                        onClick = { speedMultiplier = if (speedMultiplier == 1f) 2f else 1f },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text("x${speedMultiplier.toInt()}", color = if (isMine) Color.White else MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                        }
                                    } else if (message.mediaUrl?.endsWith(".jpg") == true || message.mediaUrl?.endsWith(".png") == true) {
                                        AsyncImage(
                                            model = message.mediaUrl,
                                            contentDescription = stringResource(Res.string.image_attachment),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 220.dp).clip(RoundedCornerShape(8.dp)).clickable { fullScreenImageUrl = message.mediaUrl },
                                            contentScale = ContentScale.Crop
                                        )
                                    } else if (message.mediaUrl?.endsWith(".mp4") == true) {
                                        val mediaUrl = message.mediaUrl!!
                                        var localPath by remember(mediaUrl) { mutableStateOf(com.nephclick.eyefield.utils.LocalMediaManager.getLocalFilePath(mediaUrl, "mp4")) }
                                        var isDownloading by remember(mediaUrl) { mutableStateOf(false) }
                                        var dlProgress by remember(mediaUrl) { mutableStateOf(0f) }

                                        // Sender plays inline directly; Receiver downloads on-device first then plays inline in the in-app VideoPlayer
                                        if (isMine || localPath != null) {
                                            val videoSource = localPath ?: mediaUrl
                                            Box(
                                                modifier = Modifier
                                                    .widthIn(min = 210.dp, max = 260.dp)
                                                    .height(175.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.Black)
                                            ) {
                                                com.nephclick.eyefield.utils.VideoPlayer(
                                                    url = videoSource,
                                                    modifier = Modifier.fillMaxSize(),
                                                    autoPlay = false
                                                )
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .clickable { fullScreenVideoUrl = videoSource }
                                                ) {
                                                    androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.Expand, contentDescription = "Full screen", tint = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp).size(14.dp))
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .widthIn(min = 200.dp, max = 240.dp)
                                                    .height(140.dp)
                                                    .clickable {
                                                        if (!isDownloading) {
                                                            isDownloading = true
                                                            scope.launch {
                                                                localPath = com.nephclick.eyefield.utils.LocalMediaManager.downloadToDevice(mediaUrl, "mp4") { p -> dlProgress = p }
                                                                isDownloading = false
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = AppIcons.Download,
                                                                contentDescription = stringResource(Res.string.download_video),
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    if (isDownloading) {
                                                        LinearProgressIndicator(progress = { dlProgress }, modifier = Modifier.fillMaxWidth(0.8f).height(4.dp))
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text("${(dlProgress * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                                    } else {
                                                        Text(
                                                            text = stringResource(Res.string.download_video),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else if (message.mediaUrl?.endsWith(".pdf") == true || message.mediaUrl?.endsWith(".doc") == true || message.mediaUrl?.endsWith(".docx") == true) {
                                        val mediaUrl = message.mediaUrl!!
                                        val ext = mediaUrl.substringAfterLast(".", "pdf")
                                        val platformCtx = com.nephclick.eyefield.ui.home.LocalPlatformContext()
                                        var localPath by remember(mediaUrl) { mutableStateOf(com.nephclick.eyefield.utils.LocalMediaManager.getLocalFilePath(mediaUrl, ext)) }
                                        var isDownloading by remember(mediaUrl) { mutableStateOf(false) }
                                        var dlProgress by remember(mediaUrl) { mutableStateOf(0f) }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                if (localPath != null) {
                                                    com.nephclick.eyefield.utils.LocalMediaManager.openLocalFile(platformCtx, localPath!!, ext)
                                                } else if (!isDownloading) {
                                                    isDownloading = true
                                                    scope.launch {
                                                        localPath = com.nephclick.eyefield.utils.LocalMediaManager.downloadToDevice(mediaUrl, ext) { p -> dlProgress = p }
                                                        isDownloading = false
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Document,
                                                contentDescription = stringResource(Res.string.open_document),
                                                tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            if (isDownloading) {
                                                LinearProgressIndicator(progress = { dlProgress }, modifier = Modifier.fillMaxWidth(0.75f).height(4.dp))
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("${(dlProgress * 100).toInt()}%", color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                            } else {
                                                Text(
                                                    text = if (localPath != null) stringResource(Res.string.open_document) else stringResource(Res.string.download_to_open),
                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    } else if (message.text.startsWith("[CONTACT:")) {
                                        val payload = message.text.substringAfter("[CONTACT:").substringBefore("]")
                                        val parts = payload.split("|")
                                        val cId = parts.getOrNull(0) ?: ""
                                        val cName = parts.getOrNull(1) ?: "Contact"
                                        val cAvatar = parts.getOrNull(2)?.ifBlank { null }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = androidx.compose.foundation.BorderStroke(0.5.dp, if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.widthIn(min = 190.dp, max = 250.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    com.nephclick.eyefield.ui.components.UserAvatar(
                                                        avatarUrl = cAvatar,
                                                        name = cName,
                                                        size = 42.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = cName,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = stringResource(Res.string.share_contact_item),
                                                            fontSize = 11.sp,
                                                            color = if (isMine) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (cId.isNotBlank()) {
                                                    HorizontalDivider(color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant)
                                                    TextButton(
                                                        onClick = { navigator?.push(com.nephclick.eyefield.ui.profile.ProfileScreen(cId)) },
                                                        modifier = Modifier.fillMaxWidth().height(34.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(Res.string.view_profile),
                                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else if (message.text.startsWith("[LOCATION:")) {
                                        val payload = message.text.substringAfter("[LOCATION:").substringBefore("]")
                                        val parts = payload.split("|")
                                        val lat = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                                        val lng = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0
                                        val locLabel = parts.getOrNull(2)?.ifBlank { "Shared Location" } ?: "Shared Location"
                                        val platformCtx = com.nephclick.eyefield.ui.home.LocalPlatformContext()
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = androidx.compose.foundation.BorderStroke(0.5.dp, if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .widthIn(min = 200.dp, max = 250.dp)
                                                .clickable { com.nephclick.eyefield.utils.openLocationInMaps(platformCtx, lat, lng, locLabel) }
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFFEF4444).copy(alpha = 0.18f),
                                                        modifier = Modifier.size(38.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = AppIcons.MapPin,
                                                                contentDescription = locLabel,
                                                                tint = Color(0xFFEF4444),
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = locLabel,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${((lat * 10000).toInt() / 10000.0)}, ${((lng * 10000).toInt() / 10000.0)}",
                                                            fontSize = 11.sp,
                                                            color = if (isMine) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                HorizontalDivider(color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant)
                                                Text(
                                                    text = stringResource(Res.string.open_in_maps),
                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                                )
                                            }
                                        }
                                    } else if (message.text.startsWith("[PRODUCT_INQUIRY:")) {
                                        val headerLine = message.text.substringAfter("[PRODUCT_INQUIRY:").substringBefore("]")
                                        val bodyText = message.text.substringAfter("]\n", "")
                                        val parts = headerLine.split("|")
                                        val pId = parts.getOrNull(0) ?: ""
                                        val pName = parts.getOrNull(1) ?: "Product"
                                        val pPrice = parts.getOrNull(2) ?: ""
                                        val pThumb = parts.getOrNull(3) ?: ""

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                                border = androidx.compose.foundation.BorderStroke(0.5.dp, if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (pId.isNotBlank()) {
                                                            navigator?.push(com.nephclick.eyefield.ui.home.ProductDetailsScreen(pId))
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (pThumb.isNotBlank()) {
                                                        AsyncImage(
                                                            model = pThumb,
                                                            contentDescription = pName,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = pName,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (pPrice.isNotBlank()) {
                                                            Text(
                                                                text = pPrice,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = Color(0xFFFF9800)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (bodyText.isNotBlank()) {
                                                Text(
                                                    text = bodyText,
                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            if (pId.isNotBlank()) {
                                                Button(
                                                    onClick = { navigator?.push(com.nephclick.eyefield.ui.home.ProductDetailsScreen(pId)) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFFF9800),
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = stringResource(Res.string.view_product_details),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    } else if (message.text.startsWith("> Replying to: ")) {
                                        val lines = message.text.split("\n\n", limit = 2)
                                        val replyPart = lines.getOrNull(0) ?: ""
                                        val actualText = lines.getOrNull(1) ?: ""
                                        
                                        Column {
                                            Row(
                                                modifier = Modifier.clickable {
                                                    val snippet = replyPart.removePrefix("> Replying to: ").removeSuffix("...")
                                                    val origIndex = filteredMessages.indexOfFirst { it.text.contains(snippet) }
                                                    if (origIndex != -1) {
                                                        scope.launch { listState.animateScrollToItem(origIndex) }
                                                    }
                                                }.padding(bottom = 6.dp)
                                                .background(
                                                    if (isMine) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .border(
                                                    width = 0.5.dp,
                                                    color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .height(20.dp)
                                                        .background(if (isMine) Color.White else MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    replyPart.removePrefix("> "),
                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            
                                            val isLink = actualText.contains("http://") || actualText.contains("https://")
                                            val textMod = if (isLink) Modifier.clickable { 
                                                val url = actualText.split(" ").firstOrNull { it.startsWith("http") }
                                                if (url != null) uriHandler.openUri(url)
                                            } else Modifier
                                            Text(
                                                text = actualText,
                                                color = if (isLink) MaterialTheme.colorScheme.primary else if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                fontSize = 15.sp,
                                                modifier = textMod
                                            )
                                        }
                                    } else {
                                        val isLink = message.text.contains("http://") || message.text.contains("https://")
                                        val textMod = if (isLink) Modifier.clickable { 
                                            val url = message.text.split(" ").firstOrNull { it.startsWith("http") }
                                            if (url != null) uriHandler.openUri(url)
                                        } else Modifier
                                        Text(
                                            text = message.text,
                                            color = if (isLink) MaterialTheme.colorScheme.primary else if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 15.sp,
                                            modifier = textMod
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = com.nephclick.eyefield.utils.formatIsoToLocalDisplay(message.createdAt, relative = false),
                                            color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            fontSize = 10.sp
                                        )
                                        if (isMine) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            val isSentToServer = message.id !in pendingIds
                                            val checkIcon = when {
                                                message.isRead -> AppIcons.DoubleCheck
                                                isSentToServer && isOtherUserOnline -> AppIcons.DoubleCheck
                                                else -> AppIcons.SingleCheck
                                            }
                                            val checkTint = if (message.isRead) Color(0xFF34B7F1) else Color.White.copy(alpha = 0.78f)
                                            Icon(
                                                imageVector = checkIcon,
                                                contentDescription = stringResource(Res.string.read_receipt),
                                                tint = checkTint,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        if (isPrivacyMode) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            if (!isMine) {
                                                val readTime = messageReadTimes[message.id] ?: currentClockTime
                                                val remainingSec = (60 - (currentClockTime - readTime) / 1000).coerceAtLeast(0)
                                                Icon(
                                                    imageVector = AppIcons.Timer,
                                                    contentDescription = null,
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = "${remainingSec}s",
                                                    color = Color(0xFFEF4444),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            } else {
                                                val sentAt = senderSentTimes[message.id]
                                                if (sentAt != null) {
                                                    val remainingSenderSec = (5 - (currentClockTime - sentAt) / 1000).coerceIn(0, 5)
                                                    Icon(
                                                        imageVector = AppIcons.Timer,
                                                        contentDescription = null,
                                                        tint = Color(0xFFF4EE8A),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(
                                                        text = "${remainingSenderSec}s",
                                                        color = Color(0xFFF4EE8A),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = AppIcons.ShieldLock,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
        }

        if (showSearchPopup) {
            AlertDialog(
                onDismissRequest = { showSearchPopup = false },
                modifier = Modifier.fillMaxWidth(0.95f),
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        stringResource(Res.string.search_messages_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(stringResource(Res.string.search_messages)) },
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    IconButton(onClick = { showDatePicker = true }) {
                                        androidx.compose.foundation.Image(
                                            painter = org.jetbrains.compose.resources.painterResource(Res.drawable.calendar),
                                            contentDescription = stringResource(Res.string.select_date),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        ScrollableTabRow(
                            selectedTabIndex = selectedSearchTab,
                            edgePadding = 0.dp
                        ) {
                            searchTabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedSearchTab == index,
                                    onClick = { selectedSearchTab = index },
                                    text = { Text(title) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (filteredMessages.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                                Text("${stringResource(Res.string.no_results_found_for)}${searchTabs[selectedSearchTab]}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                                items(filteredMessages) { message ->
                                    val index = filteredMessages.indexOf(message)
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable {
                                        replyReference = message
                                        showSearchPopup = false
                                        scope.launch { listState.animateScrollToItem(index) }
                                    }) {
                                        if (message.mediaUrl?.endsWith(".jpg") == true || message.mediaUrl?.endsWith(".png") == true) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                AsyncImage(model = message.mediaUrl, contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.image_attachment), style = MaterialTheme.typography.bodyMedium, color = if (isDarkMode) Color.White else Color.Black)
                                            }
                                        } else if (message.mediaUrl?.endsWith(".mp4") == true) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.VideoCam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.video_attachment), style = MaterialTheme.typography.bodyMedium, color = if (isDarkMode) Color.White else Color.Black)
                                            }
                                        } else if (message.mediaUrl?.endsWith(".pdf") == true || message.mediaUrl?.endsWith(".doc") == true || message.mediaUrl?.endsWith(".docx") == true) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.Document, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(Res.string.document_attachment), style = MaterialTheme.typography.bodyMedium, color = if (isDarkMode) Color.White else Color.Black)
                                            }
                                        } else if (message.mediaUrl?.endsWith(".mp3") == true) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Voice Note", style = MaterialTheme.typography.bodyMedium, color = if (isDarkMode) Color.White else Color.Black)
                                            }
                                        } else {
                                            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = if (isDarkMode) Color.White else Color.Black)
                                        }
                                        Text(message.createdAt ?: "", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSearchPopup = false }) { Text(stringResource(Res.string.close)) }
                }
            )
        }

        if (showDatePicker) {
            val datePickerState = androidx.compose.material3.rememberDatePickerState()
            androidx.compose.material3.DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            selectedDateFilter = com.nephclick.eyefield.utils.formatEpochToIsoDate(selectedMillis)
                        } else {
                            selectedDateFilter = null
                        }
                        showDatePicker = false
                    }) { Text(stringResource(Res.string.ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false; selectedDateFilter = null }) { Text(stringResource(Res.string.clear)) }
                }
            ) {
                androidx.compose.material3.DatePicker(state = datePickerState)
            }
        }

        if (showAttachmentPopup) {
            ModalBottomSheet(
                onDismissRequest = { showAttachmentPopup = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.share_media),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Camera
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                cameraLauncher()
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Camera,
                                        contentDescription = stringResource(Res.string.camera),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.camera), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        // Gallery Image
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                galleryLauncher()
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF10B981).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Image(
                                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.image_new),
                                        contentDescription = stringResource(Res.string.image),
                                        modifier = Modifier.size(26.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF10B981))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.image), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        // Video
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                showVideoSourceDialog = true
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF8B5CF6).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.foundation.Image(
                                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.clapperboard),
                                        contentDescription = stringResource(Res.string.tab_video),
                                        modifier = Modifier.size(26.dp),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF8B5CF6))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.tab_video), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        // Audio File
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                audioPickerLauncher()
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEC4899).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.MusicNote,
                                        contentDescription = stringResource(Res.string.audio_file),
                                        tint = Color(0xFFEC4899),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.audio_file), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Document
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                documentLauncher()
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Document,
                                        contentDescription = stringResource(Res.string.document),
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.document), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        // Share Contact
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                showContactPickerDialog = true
                                scope.launch {
                                    if (shareContactsList.isEmpty() && currentUserId.isNotBlank()) {
                                        shareContactsList = try {
                                            com.nephclick.eyefield.Supabase.fetchFollowers(currentUserId)
                                        } catch (_: Exception) { emptyList() }
                                    }
                                }
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0EA5E9).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.ContactUser,
                                        contentDescription = stringResource(Res.string.share_contact_item),
                                        tint = Color(0xFF0EA5E9),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.share_contact_item), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        // Share Location
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                showAttachmentPopup = false
                                locationPickerLauncher()
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.MapPin,
                                        contentDescription = stringResource(Res.string.share_location_item),
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(Res.string.share_location_item), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // First-time Privacy Mode Onboarding Dialog with Automatic Voice Narration + Mute Toggle
        if (showPrivacyOnboarding) {
            val narrationScript = stringResource(Res.string.privacy_onboarding_body)
            val activeLang = com.nephclick.eyefield.utils.GlobalState.currentLanguage.value
            LaunchedEffect(showPrivacyOnboarding, isNarrationMuted) {
                if (showPrivacyOnboarding && !isNarrationMuted) {
                    speechNarrator.speak(narrationScript, activeLang)
                } else {
                    speechNarrator.stop()
                }
            }
            AlertDialog(
                onDismissRequest = {
                    speechNarrator.stop()
                    showPrivacyOnboarding = false
                    com.nephclick.eyefield.utils.PersistentCache.saveString("seen_privacy_onboarding", "true")
                },
                containerColor = MaterialTheme.colorScheme.surface,
                icon = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981).copy(alpha = 0.16f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.ShieldLock,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = stringResource(Res.string.privacy_onboarding_title),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = narrationScript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                isNarrationMuted = !isNarrationMuted
                                if (isNarrationMuted) speechNarrator.stop()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isNarrationMuted) stringResource(Res.string.unmute_narration) else stringResource(Res.string.mute_narration),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            speechNarrator.stop()
                            showPrivacyOnboarding = false
                            com.nephclick.eyefield.utils.PersistentCache.saveString("seen_privacy_onboarding", "true")
                        },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(stringResource(Res.string.got_it))
                    }
                }
            )
        }

        if (showMessageOptions != null) {
            val optMsg = showMessageOptions!!
            val canEdit = !isPrivacyMode && optMsg.senderId == currentUserId && optMsg.mediaUrl.isNullOrBlank()
            AlertDialog(
                onDismissRequest = { showMessageOptions = null },
                modifier = Modifier.widthIn(min = 220.dp, max = 280.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(stringResource(Res.string.options), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Column {
                        TextButton(onClick = { replyReference = optMsg; showMessageOptions = null }) { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.foundation.Image(org.jetbrains.compose.resources.painterResource(Res.drawable.reply), contentDescription = "Reply", modifier = Modifier.size(16.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.primary))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(Res.string.reply), color = MaterialTheme.colorScheme.primary) 
                            }
                        }
                        if (canEdit) {
                            TextButton(onClick = {
                                editingMessage = optMsg
                                editMessageText = optMsg.text
                                showMessageOptions = null
                            }) {
                                Text(stringResource(Res.string.edit_message), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        TextButton(onClick = { showMessageOptions = null }) { Text(stringResource(Res.string.forward_message), color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(onClick = { 
                            persistHiddenId(optMsg.id)
                            messages = messages.filter { it.id != optMsg.id }
                            try {
                                com.nephclick.eyefield.utils.PersistentCache.saveString(
                                    "cached_chat_messages_$roomId",
                                    kotlinx.serialization.json.Json.encodeToString(messages)
                                )
                            } catch (_: Exception) {}
                            scope.launch {
                                try {
                                    com.nephclick.eyefield.Supabase.deleteChatMessage(optMsg.id)
                                } catch(e: Exception) {}
                            }
                            showMessageOptions = null 
                        }) { Text(stringResource(Res.string.delete_message), color = MaterialTheme.colorScheme.error) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMessageOptions = null }) { Text(stringResource(Res.string.cancel)) }
                }
            )
        }

        // Edit Message Dialog (available when Privacy Mode is OFF)
        if (editingMessage != null) {
            val targetMsg = editingMessage!!
            AlertDialog(
                onDismissRequest = { editingMessage = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(stringResource(Res.string.edit_message), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    OutlinedTextField(
                        value = editMessageText,
                        onValueChange = { editMessageText = it },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 4
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val updatedText = editMessageText.trim()
                            if (updatedText.isNotEmpty()) {
                                val finalText = if (updatedText.endsWith(" (edited)")) updatedText else "$updatedText (edited)"
                                messages = messages.map { if (it.id == targetMsg.id) it.copy(text = finalText) else it }
                                try {
                                    com.nephclick.eyefield.utils.PersistentCache.saveString(
                                        "cached_chat_messages_$roomId",
                                        kotlinx.serialization.json.Json.encodeToString(messages)
                                    )
                                } catch (_: Exception) {}
                                scope.launch {
                                    Supabase.updateChatMessage(targetMsg.id, finalText)
                                }
                            }
                            editingMessage = null
                        },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(stringResource(Res.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingMessage = null }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        if (showClearConfirmation) {
            AlertDialog(
                onDismissRequest = { showClearConfirmation = false; clearConfirmationText = "" },
                title = { Text(stringResource(Res.string.clear_messages)) },
                text = {
                    Column {
                        Text(stringResource(Res.string.type_clear_message_confirm))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = clearConfirmationText,
                            onValueChange = { clearConfirmationText = it },
                            placeholder = { Text(stringResource(Res.string.clear_message_prompt)) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (clearConfirmationText == "Clear Message") {
                                // Execute clear messages logic here
                                messages = emptyList()
                                showClearConfirmation = false
                                clearConfirmationText = ""
                            }
                        },
                        enabled = clearConfirmationText == "Clear Message"
                    ) {
                        Text(stringResource(Res.string.confirm), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmation = false; clearConfirmationText = "" }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        if (showImageSourceDialog) {
            AlertDialog(
                onDismissRequest = { showImageSourceDialog = false },
                title = { Text(stringResource(Res.string.select_image_source)) },
                text = {
                    Column {
                        TextButton(onClick = { showImageSourceDialog = false; cameraLauncher() }) { Text(stringResource(Res.string.camera)) }
                        TextButton(onClick = { showImageSourceDialog = false; galleryLauncher() }) { Text(stringResource(Res.string.gallery)) }
                    }
                },
                confirmButton = { TextButton(onClick = { showImageSourceDialog = false }) { Text(stringResource(Res.string.cancel)) } }
            )
        }

        if (showVideoSourceDialog) {
            AlertDialog(
                onDismissRequest = { showVideoSourceDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = stringResource(Res.string.select_video_source),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showVideoSourceDialog = false; videoCameraLauncher() }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.Camera,
                                            contentDescription = stringResource(Res.string.camera),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(Res.string.record_video),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF8B5CF6).copy(alpha = 0.10f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showVideoSourceDialog = false; videoGalleryLauncher() }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF8B5CF6).copy(alpha = 0.18f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        androidx.compose.foundation.Image(
                                            painter = org.jetbrains.compose.resources.painterResource(Res.drawable.clapperboard),
                                            contentDescription = stringResource(Res.string.gallery),
                                            modifier = Modifier.size(24.dp),
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF8B5CF6))
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(Res.string.choose_from_gallery),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showVideoSourceDialog = false }) {
                        Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        if (showContactPickerDialog) {
            ModalBottomSheet(
                onDismissRequest = { showContactPickerDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                var contactQuery by remember { mutableStateOf("") }
                val filteredContacts = remember(shareContactsList, contactQuery) {
                    if (contactQuery.isBlank()) shareContactsList
                    else shareContactsList.filter {
                        it.displayName().contains(contactQuery, ignoreCase = true) ||
                                (it.username ?: "").contains(contactQuery, ignoreCase = true)
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(
                        text = stringResource(Res.string.select_contact_to_share),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        placeholder = { Text("Search...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        items(filteredContacts, key = { it.id }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showContactPickerDialog = false
                                        scope.launch {
                                            val safeName = contact.displayName().replace("|", " ").replace("]", "")
                                            val safeAvatar = (contact.avatarUrl ?: "").replace("|", "").replace("]", "")
                                            val contactMsg = ChatMessage(
                                                id = generateUUID(),
                                                roomId = roomId,
                                                senderId = currentUserId,
                                                text = "[CONTACT:${contact.id}|$safeName|$safeAvatar]",
                                                createdAt = getIsoTimestamp()
                                            )
                                            pendingIds.add(contactMsg.id)
                                            val updated = messages + contactMsg
                                            messages = updated
                                            try {
                                                com.nephclick.eyefield.utils.PersistentCache.saveString(
                                                    "cached_chat_messages_$roomId",
                                                    kotlinx.serialization.json.Json.encodeToString(updated)
                                                )
                                            } catch (_: Exception) {}
                                            com.nephclick.eyefield.Supabase.sendMessage(contactMsg, isPrivate = isPrivacyMode)
                                            pendingIds.remove(contactMsg.id)
                                            handlePostSendDisappear(contactMsg)
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.nephclick.eyefield.ui.components.UserAvatar(
                                    avatarUrl = contact.avatarUrl,
                                    name = contact.displayName(),
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(contact.displayName(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    if (!contact.username.isNullOrBlank()) {
                                        Text("@${contact.username}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        if (isUploadingMedia) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = {},
                properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(74.dp)) {
                            CircularProgressIndicator(
                                progress = { chatUploadProgress.coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                strokeWidth = 5.dp
                            )
                            Text(
                                text = "${(chatUploadProgress * 100).toInt()}%",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (chatUploadProgress < 0.99f) "Sending media..." else "Finalizing...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Please keep this screen open while your file uploads securely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { chatUploadProgress.coerceIn(0.02f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        if (fullScreenVideoUrl != null) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { fullScreenVideoUrl = null },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    com.nephclick.eyefield.utils.VideoPlayer(
                        url = fullScreenVideoUrl!!,
                        modifier = Modifier.fillMaxSize(),
                        autoPlay = true
                    )
                    IconButton(
                        onClick = { fullScreenVideoUrl = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(imageVector = AppIcons.Close, contentDescription = stringResource(Res.string.cancel), tint = Color.White)
                    }
                }
            }
        }

        if (fullScreenImageUrl != null) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { fullScreenImageUrl = null }) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { fullScreenImageUrl = null }, contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = fullScreenImageUrl,
                        contentDescription = stringResource(Res.string.full_screen_image),
                        modifier = Modifier.fillMaxWidth().wrapContentHeight()
                    )
                }
            }
        }

        if (showReportDialog) {
            val reasons = listOf(
                stringResource(Res.string.reason_fraud),
                stringResource(Res.string.reason_offensive),
                stringResource(Res.string.reason_scammer),
                stringResource(Res.string.reason_illegal),
                stringResource(Res.string.custom)
            )
            AlertDialog(
                onDismissRequest = { showReportDialog = false },
                title = { Text(stringResource(Res.string.report_user_title)) },
                text = {
                    Column {
                        Text(stringResource(Res.string.why_report_user))
                        Spacer(modifier = Modifier.height(8.dp))
                        Box {
                            OutlinedTextField(
                                value = reportReason.ifBlank { stringResource(Res.string.reason_fraud) },
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth().clickable { showReasonDropdown = true },
                                trailingIcon = { Text("▼") }
                            )
                            DropdownMenu(expanded = showReasonDropdown, onDismissRequest = { showReasonDropdown = false }) {
                                reasons.forEach { r ->
                                    DropdownMenuItem(text = { Text(r) }, onClick = { reportReason = r; showReasonDropdown = false })
                                }
                            }
                        }
                        if (reportReason == stringResource(Res.string.custom)) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customReportReason,
                                onValueChange = { customReportReason = it },
                                placeholder = { Text(stringResource(Res.string.enter_custom_reason)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val currentUserId = Supabase.client.auth.currentSessionOrNull()?.user?.id
                        if (currentUserId != null) {
                            scope.launch {
                                Supabase.createUserReport(com.nephclick.eyefield.models.UserReport(
                                    reporterId = currentUserId,
                                    reportedUserId = otherUser.id,
                                    reason = reportReason.ifBlank { "Fraud, Impersonation, or Fake Account" },
                                    customReason = if (reportReason == "Custom") customReportReason else null
                                ))
                                showReportDialog = false
                                reportReason = ""
                                customReportReason = ""
                                showReportToast = true
                            }
                        }
                    }) {
                        Text(stringResource(Res.string.submit), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReportDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }
        
        if (showReportToast) {
            LaunchedEffect(showReportToast) {
                kotlinx.coroutines.delay(3000)
                showReportToast = false
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Surface(
                    color = Color.Black.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(bottom = 80.dp)
                ) {
                    Text(stringResource(Res.string.report_thanks), color = Color.White, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}
