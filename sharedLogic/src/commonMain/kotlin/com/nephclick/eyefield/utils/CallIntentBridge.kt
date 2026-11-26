package com.nephclick.eyefield.utils

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class IncomingCallData(
    val callerId: String,
    val roomName: String,
    val isVideoCall: Boolean,
    val callLogId: String,
    val autoAccept: Boolean = false
)

object CallIntentBridge {
    private val _incomingCallFlow = MutableSharedFlow<IncomingCallData>(replay = 1)
    val incomingCallFlow = _incomingCallFlow.asSharedFlow()

    /**
     * Platform hook invoked when common polling detects an incoming call.
     * Returns true if the platform handled waking the lockscreen / launching native IncomingCallActivity
     * (because the screen was off, locked, or app was in the background).
     * Returns false if the app is actively visible in the foreground and Compose should push CallScreen directly.
     */
    var onIncomingCallDetectedOnPlatform: ((data: IncomingCallData, callerName: String) -> Boolean)? = null

    fun triggerIncomingCall(data: IncomingCallData) {
        _incomingCallFlow.tryEmit(data)
    }

    fun clear() {
        _incomingCallFlow.resetReplayCache()
    }
}
