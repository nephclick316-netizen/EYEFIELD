package com.nephclick.eyefield.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * App-wide snackbar. Any screen can call [AppSnackbar.show] — e.g. "Saved" with an Undo action —
 * without owning a Scaffold. Rendered once by [AppSnackbarHost] in App.kt, above every screen.
 */
object AppSnackbar {
    data class Message(val text: String, val actionLabel: String? = null, val onAction: (() -> Unit)? = null)

    private val channel = Channel<Message>(capacity = Channel.CONFLATED)
    internal val messages = channel.receiveAsFlow()

    fun show(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        channel.trySend(Message(text, actionLabel, onAction))
    }
}

@Composable
fun AppSnackbarHost() {
    val state = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        AppSnackbar.messages.collect { msg ->
            state.currentSnackbarData?.dismiss()
            val result = state.showSnackbar(
                message = msg.text,
                actionLabel = msg.actionLabel,
                withDismissAction = msg.actionLabel == null,
                duration = if (msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) msg.onAction?.invoke()
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        SnackbarHost(state, modifier = Modifier.navigationBarsPadding().padding(bottom = 72.dp, start = 12.dp, end = 12.dp))
    }
}
