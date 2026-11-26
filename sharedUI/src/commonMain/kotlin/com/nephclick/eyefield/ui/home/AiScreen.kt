package com.nephclick.eyefield.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import com.nephclick.eyefield.Supabase
import com.nephclick.eyefield.models.PromotionalCard
import eyefield.sharedui.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

class AiScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val uriHandler = LocalUriHandler.current

        data class Message(val text: String, val isUser: Boolean)
        val chatLog = remember { mutableStateListOf<Message>() }
        var currentInput by remember { mutableStateOf("") }
        var isTyping by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()
        var openRouterKey by remember { mutableStateOf<String?>(null) }
        var promoBanners by remember { mutableStateOf<List<PromotionalCard>>(emptyList()) }

        LaunchedEffect(Unit) {
            launch {
                try {
                    val keys = Supabase.fetchApiKeys()
                    openRouterKey = keys.openrouterKey
                } catch (_: Exception) {}
            }
            launch {
                try {
                    promoBanners = Supabase.fetchPromotionalCards()
                } catch (_: Exception) {}
            }
        }

        val aiUnavailableMsg = stringResource(Res.string.ai_unavailable_msg)
        fun sendMessage(text: String) {
            if (text.isBlank()) return
            chatLog.add(Message(text, true))
            currentInput = ""
            isTyping = true

            coroutineScope.launch {
                val apiKey = openRouterKey
                if (apiKey.isNullOrBlank()) {
                    chatLog.add(Message(aiUnavailableMsg, false))
                    isTyping = false
                    return@launch
                }
                val response = com.nephclick.eyefield.utils.GoogleImageSearchService.chat(text)
                chatLog.add(Message(response, false))
                isTyping = false
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.endocard_companion_title),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        TextButton(onClick = { navigator.pop() }) {
                            Text(stringResource(Res.string.back))
                        }
                    },
                    actions = {
                        TextButton(onClick = { navigator.push(AllProductsScreen()) }) {
                            Text(stringResource(Res.string.products))
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Admin Best Product Banners Carousel (from Admin Dashboard / Web)
                if (promoBanners.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Text(
                            text = stringResource(Res.string.featured_banners),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(promoBanners, key = { it.id.ifBlank { it.imageUrl } }) { banner ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .width(240.dp)
                                        .height(112.dp)
                                        .clickable {
                                            val target = banner.link
                                            when {
                                                !target.isNullOrBlank() && target.startsWith("profile:") ->
                                                    navigator.push(com.nephclick.eyefield.ui.profile.ProfileScreen(target.removePrefix("profile:")))
                                                !target.isNullOrBlank() && target.startsWith("product:") ->
                                                    navigator.push(ProductDetailsScreen(target.removePrefix("product:")))
                                                !target.isNullOrBlank() && target.startsWith("http") ->
                                                    try { uriHandler.openUri(target) } catch (_: Exception) {}
                                                !target.isNullOrBlank() ->
                                                    navigator.push(ProductDetailsScreen(target))
                                                else -> navigator.push(AllProductsScreen())
                                            }
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model = banner.imageUrl,
                                            contentDescription = banner.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.5f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = banner.title.ifBlank { stringResource(Res.string.featured_product) },
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Chat Log Area
                if (chatLog.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(Res.string.endocard_companion_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(Res.string.how_can_i_help),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chatLog) { msg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = if (!msg.isUser) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                    modifier = Modifier.widthIn(max = 270.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        if (isTyping) {
                            item {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(
                                            text = "...",
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Row
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentInput,
                        onValueChange = { currentInput = it },
                        placeholder = { Text(stringResource(Res.string.message_dots), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                    Button(
                        onClick = { sendMessage(currentInput) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(stringResource(Res.string.send), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
