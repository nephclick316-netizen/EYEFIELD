package com.nephclick.eyefield.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import com.nephclick.eyefield.Supabase
import com.nephclick.eyefield.models.*
import com.nephclick.eyefield.ui.profile.ProfileScreen
import org.jetbrains.compose.resources.stringResource
import eyefield.sharedui.generated.resources.*
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import io.github.jan.supabase.auth.auth

class AdminDashboardScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val isAdmin = com.nephclick.eyefield.utils.rememberIsAdmin()
        if (!isAdmin) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(Res.string.admin_dashboard)) },
                        navigationIcon = { IconButton(onClick = { navigator.pop() }) { Icon(com.nephclick.eyefield.ui.components.AppIcons.ArrowBack, contentDescription = "Back") } }
                    )
                }
            ) { pv ->
                Box(modifier = Modifier.fillMaxSize().padding(pv), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.admin_access_denied), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
            return
        }
        val coroutineScope = rememberCoroutineScope()
        var selectedTab by remember { mutableStateOf(0) }
        val tabs = listOf(
            stringResource(Res.string.admin_reports),
            stringResource(Res.string.admin_users),
            stringResource(Res.string.admin_statistics),
            stringResource(Res.string.admin_promo_card),
            "Content & Market",
            "Kope Leads",
            "App Controls",
            stringResource(Res.string.admin_api_keys)
        )

        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text(stringResource(Res.string.admin_dashboard), fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { navigator.pop() }) {
                                androidx.compose.material3.Icon(imageVector = com.nephclick.eyefield.ui.components.AppIcons.ArrowBack, contentDescription = "Back")
                            }
                        }
                    )
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) }
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                when (selectedTab) {
                    0 -> ReportsTab()
                    1 -> UsersTab()
                    2 -> StatisticsTab()
                    3 -> PromoCardTab()
                    4 -> ContentManagerTab()
                    5 -> KopeLeadsTab()
                    6 -> AppControlsTab()
                    7 -> ApiKeysTab()
                }
            }
        }
    }

    @Composable
    private fun ReportsTab() {
        var postReports by remember { mutableStateOf<List<PostReport>>(emptyList()) }
        var userReports by remember { mutableStateOf<List<UserReport>>(emptyList()) }
        var productReports by remember { mutableStateOf<List<ProductReport>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var adminUploadProgress by remember { mutableStateOf(0f) }

        LaunchedEffect(Unit) {
            postReports = Supabase.fetchPostReports()
            userReports = Supabase.fetchUserReports()
            productReports = Supabase.fetchProductReports()
            isLoading = false
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            item {
                Text(stringResource(Res.string.admin_post_reports), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (postReports.isEmpty()) {
                item { Text(stringResource(Res.string.admin_no_post_reports), color = Color.Gray); Spacer(modifier = Modifier.height(16.dp)) }
            } else {
                items(postReports) { report ->
                    PostReportItem(report)
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(Res.string.admin_product_reports), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (productReports.isEmpty()) {
                item { Text(stringResource(Res.string.admin_no_product_reports), color = Color.Gray); Spacer(modifier = Modifier.height(16.dp)) }
            } else {
                items(productReports) { report ->
                    ProductReportItem(report)
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(Res.string.admin_user_reports), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (userReports.isEmpty()) {
                item { Text(stringResource(Res.string.admin_no_user_reports), color = Color.Gray); Spacer(modifier = Modifier.height(16.dp)) }
            } else {
                items(userReports) { report ->
                    UserReportItem(report)
                }
            }
        }
    }

    @Composable
    private fun PostReportItem(report: PostReport) {
        val navigator = LocalNavigator.currentOrThrow
        var post by remember { mutableStateOf<Post?>(null) }
        var reporter by remember { mutableStateOf<Profile?>(null) }

        LaunchedEffect(report) {
            // Assume we have a way to fetch a single post or we filter from all posts
            val allPosts = Supabase.fetchPosts()
            post = allPosts.find { it.id == report.postId }
            reporter = Supabase.fetchProfile(report.userId)
        }

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Reason: ${report.reason}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                if (!report.customReason.isNullOrBlank()) {
                    Text("Custom: ${report.customReason}", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Reported by: ${reporter?.fullName ?: "Loading..."}", modifier = Modifier.clickable {
                    if (reporter != null) navigator.push(ProfileScreen(reporter!!.id))
                }, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                if (post != null) {
                    Text("${stringResource(Res.string.admin_post_caption)}${post?.content ?: stringResource(Res.string.admin_no_caption)}", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(stringResource(Res.string.admin_loading_post_details), color = Color.Gray)
                }
            }
        }
    }

    @Composable
    private fun ProductReportItem(report: ProductReport) {
        val navigator = LocalNavigator.currentOrThrow
        var product by remember { mutableStateOf<Product?>(null) }
        var reporter by remember { mutableStateOf<Profile?>(null) }

        LaunchedEffect(report) {
            product = Supabase.fetchProductDetails(report.productId)
            reporter = Supabase.fetchProfile(report.reporterId)
        }

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${stringResource(Res.string.admin_reason)}${report.reason}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                if (!report.customReason.isNullOrBlank()) {
                    Text("${stringResource(Res.string.admin_custom)}${report.customReason}", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("${stringResource(Res.string.admin_reported_by)}${reporter?.fullName ?: stringResource(Res.string.admin_loading)}", modifier = Modifier.clickable {
                    if (reporter != null) navigator.push(ProfileScreen(reporter!!.id))
                }, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                if (product != null) {
                    Text("${stringResource(Res.string.admin_product_name)}${product?.name}", fontWeight = FontWeight.Bold)
                    Text("${stringResource(Res.string.admin_product_caption)}${product?.description ?: stringResource(Res.string.admin_no_description)}", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(stringResource(Res.string.admin_loading_product_details), color = Color.Gray)
                }
            }
        }
    }

    @Composable
    private fun UserReportItem(report: UserReport) {
        val navigator = LocalNavigator.currentOrThrow
        var reportedUser by remember { mutableStateOf<Profile?>(null) }
        var reporter by remember { mutableStateOf<Profile?>(null) }

        LaunchedEffect(report) {
            reportedUser = Supabase.fetchProfile(report.reportedUserId)
            reporter = Supabase.fetchProfile(report.reporterId)
        }

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${stringResource(Res.string.admin_reason)}${report.reason}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                if (!report.customReason.isNullOrBlank()) {
                    Text("${stringResource(Res.string.admin_custom)}${report.customReason}", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("${stringResource(Res.string.admin_reported_by)}${reporter?.fullName ?: stringResource(Res.string.admin_loading)}", modifier = Modifier.clickable {
                    if (reporter != null) navigator.push(ProfileScreen(reporter!!.id))
                }, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("${stringResource(Res.string.admin_reported_user)}${reportedUser?.fullName ?: stringResource(Res.string.admin_loading)}", modifier = Modifier.clickable {
                    if (reportedUser != null) navigator.push(ProfileScreen(reportedUser!!.id))
                }, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    @Composable
    private fun UsersTab() {
        var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        val coroutineScope = rememberCoroutineScope()
        val navigator = LocalNavigator.currentOrThrow

        LaunchedEffect(Unit) {
            users = Supabase.fetchAllProfiles()
            isLoading = false
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            items(users) { user ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).clickable { navigator.push(ProfileScreen(user.id)) }) {
                            Text(user.fullName ?: stringResource(Res.string.admin_unknown_user), fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            Text("${stringResource(Res.string.admin_status)}${user.status.replaceFirstChar { it.uppercase() }}", color = if (user.status == "suspended") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        val newStatus = if (user.status == "suspended") "active" else "suspended"
                                        Supabase.updateUserStatus(user.id, newStatus)
                                        users = Supabase.fetchAllProfiles() // refresh
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text(if (user.status == "suspended") stringResource(Res.string.admin_unsuspend) else stringResource(Res.string.admin_suspend))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        Supabase.deleteProfile(user.id)
                                        users = Supabase.fetchAllProfiles() // refresh
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(Res.string.admin_delete))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun StatisticsTab() {
        var usersCount by remember { mutableStateOf(0) }
        var postsCount by remember { mutableStateOf(0) }
        var productsCount by remember { mutableStateOf(0) }
        var isLoading by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            usersCount = Supabase.fetchAllProfiles().size
            postsCount = Supabase.fetchPosts().size
            productsCount = Supabase.fetchProducts().size
            isLoading = false
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        val maxCount = maxOf(usersCount, postsCount, productsCount, 1)

        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            item {
                Text(stringResource(Res.string.admin_app_statistics), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))

                // Simple Bar Chart
                Column(modifier = Modifier.fillMaxWidth()) {
                    StatBar("Users", usersCount, maxCount, MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    StatBar("Posts", postsCount, maxCount, MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(16.dp))
                    StatBar("Products", productsCount, maxCount, MaterialTheme.colorScheme.tertiary)
                }

                Spacer(modifier = Modifier.height(32.dp))
                Text(stringResource(Res.string.admin_detailed_metrics), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("${stringResource(Res.string.admin_total_users)}$usersCount", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${stringResource(Res.string.admin_total_echoes)}$postsCount", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${stringResource(Res.string.admin_total_products)}$productsCount", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    @Composable
    private fun StatBar(label: String, count: Int, maxCount: Int, color: Color) {
        val fraction = count.toFloat() / maxCount.toFloat()
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("$label: $count", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth().height(24.dp).background(Color.LightGray, RoundedCornerShape(12.dp))) {
                Box(modifier = Modifier.fillMaxWidth(fraction).height(24.dp).background(color, RoundedCornerShape(12.dp)))
            }
        }
    }

    @Composable
    private fun PromoCardTab() {
        var productSearchQuery by remember { mutableStateOf("") }
        var allProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
        var sellerNamesById by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
        var selectedProduct by remember { mutableStateOf<Product?>(null) }

        var promoteToEndocard by remember { mutableStateOf(true) }
        var promoteToCascadeaBanner by remember { mutableStateOf(true) }
        var promoteToLimitedOffer by remember { mutableStateOf(true) }
        var tapDestination by remember { mutableStateOf("product") } // "product" or "profile"

        var imageUrl by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Global") }
        var showToast by remember { mutableStateOf(false) }
        val coroutineScope = rememberCoroutineScope()
        var selectedImageBytes by remember { mutableStateOf<ByteArray?>(null) }
        var isLoading by remember { mutableStateOf(false) }
        var adminUploadProgress by remember { mutableStateOf(0f) }
        val imagePickerLauncher = com.nephclick.eyefield.utils.rememberGalleryLauncher { bytes ->
            selectedImageBytes = bytes
        }

        LaunchedEffect(Unit) {
            try {
                val prods = Supabase.fetchProducts()
                allProducts = prods
                val profilesMap = mutableMapOf<String, String>()
                prods.map { it.sellerId }.distinct().forEach { sid ->
                    val p = Supabase.getCachedProfile(sid) ?: Supabase.fetchProfile(sid)
                    if (p != null) {
                        profilesMap[sid] = "${p.displayName()} @${p.username ?: ""}"
                    }
                }
                sellerNamesById = profilesMap
            } catch (_: Exception) {}
        }

        val matchingProducts = remember(allProducts, sellerNamesById, productSearchQuery) {
            val q = productSearchQuery.trim()
            if (q.isBlank()) allProducts.take(15)
            else allProducts.filter { p ->
                p.name.contains(q, ignoreCase = true) ||
                    (sellerNamesById[p.sellerId]?.contains(q, ignoreCase = true) == true)
            }.take(20)
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(Res.string.admin_create_promo_card), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                // Search Product by Name or Seller Name
                OutlinedTextField(
                    value = productSearchQuery,
                    onValueChange = { productSearchQuery = it },
                    label = { Text(stringResource(Res.string.admin_search_product_or_seller)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            // Matching products list
            items(matchingProducts, key = { it.id }) { prod ->
                val isSel = selectedProduct?.id == prod.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        if (isSel) 1.5.dp else 0.5.dp,
                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { selectedProduct = prod }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val thumb = prod.mediaUrls.firstOrNull()
                        if (!thumb.isNullOrBlank()) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = prod.name,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                text = sellerNamesById[prod.sellerId] ?: prod.sellerId.take(8),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (prod.isLimitedEdition) {
                            Text("Limited", color = Color(0xFFEF4444), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Placement Checkboxes (Endocard / Cascadea Banner / Cascadea Limited Offer)
                Text(stringResource(Res.string.admin_placement), fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = promoteToEndocard, onCheckedChange = { promoteToEndocard = it })
                    Text("Endocard Virtual Companion")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = promoteToCascadeaBanner, onCheckedChange = { promoteToCascadeaBanner = it })
                    Text("Cascadea Banner Cards")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = promoteToLimitedOffer, onCheckedChange = { promoteToLimitedOffer = it })
                    Text("Cascadea Limited Offer")
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Tap Destination (Product Details vs Seller Profile)
                Text(stringResource(Res.string.admin_tap_destination), fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = tapDestination == "product", onClick = { tapDestination = "product" })
                    Text(stringResource(Res.string.view_product_details))
                    Spacer(modifier = Modifier.width(12.dp))
                    RadioButton(selected = tapDestination == "profile", onClick = { tapDestination = "profile" })
                    Text(stringResource(Res.string.view_profile))
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Optional Custom Banner Upload (falls back to selected product's own image automatically!)
                if (selectedImageBytes != null) {
                    Text("${stringResource(Res.string.admin_image_selected)}${selectedImageBytes!!.size / 1024}${stringResource(Res.string.admin_kb)}", color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { selectedImageBytes = null }) { Text(stringResource(Res.string.admin_remove_image)) }
                } else {
                    OutlinedButton(onClick = { imagePickerLauncher() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.admin_upload_promo_image))
                    }
                    Text(
                        text = stringResource(Res.string.admin_auto_reuse_product_image),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text(stringResource(Res.string.admin_country_placeholder)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                if (isLoading) {
                    val pct = (adminUploadProgress * 100).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(progress = { adminUploadProgress }, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publishing $pct%", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = {
                        val chosen = selectedProduct ?: return@Button
                        coroutineScope.launch {
                            try {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isLoading = true; adminUploadProgress = 0f }
                                val finalImageUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                    if (selectedImageBytes != null) {
                                        val croppedBanner = com.nephclick.eyefield.utils.applyImageAdjustments(
                                            bytes = selectedImageBytes!!,
                                            cropAspect = 16f / 9f
                                        )
                                        com.nephclick.eyefield.utils.R2Uploader.uploadMedia(croppedBanner, "promo", "image/jpeg", "jpg") { sent, total ->
                                            val pct = if (total > 0) sent.toFloat() / total.toFloat() else 0f
                                            kotlinx.coroutines.runBlocking { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { adminUploadProgress = pct } }
                                        }
                                    } else {
                                        // Automatically reuse selected product's own image if no custom banner uploaded
                                        chosen.mediaUrls.firstOrNull() ?: imageUrl.ifBlank { "https://via.placeholder.com/400x200" }
                                    }
                                }
                                val targetLink = if (tapDestination == "profile") "profile:${chosen.sellerId}" else "product:${chosen.id}"
                                if (promoteToLimitedOffer) {
                                    Supabase.setProductLimitedOffer(chosen.id, true)
                                }
                                if (promoteToEndocard) {
                                    Supabase.createPromotionalCard(
                                        PromotionalCard(
                                            title = chosen.name,
                                            imageUrl = finalImageUrl,
                                            link = targetLink,
                                            active = true
                                        )
                                    )
                                }
                                if (promoteToCascadeaBanner) {
                                    Supabase.createPromoCard(
                                        PromoCard(
                                            imageUrl = finalImageUrl,
                                            productId = if (tapDestination == "product") chosen.id else null,
                                            externalUrl = if (tapDestination == "profile") targetLink else null,
                                            country = country
                                        )
                                    )
                                }
                                showToast = true
                                selectedImageBytes = null
                                allProducts = Supabase.fetchProducts()
                            } catch (e: Exception) {
                                println("Promo publish failed: ${e.message}")
                            } finally {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { isLoading = false }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(24.dp),
                    enabled = selectedProduct != null && !isLoading
                ) {
                    Text(stringResource(Res.string.admin_submit_promo_card), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
                var showSqlDialog by remember { mutableStateOf(false) }
                val clipboard = LocalClipboardManager.current
                TextButton(onClick = { showSqlDialog = true }) {
                    Text("Telemetry SQL / Setup")
                }
                if (showSqlDialog) {
                    AlertDialog(onDismissRequest = { showSqlDialog = false }, title = { Text("Create telemetry table") }, text = {
                        Column {
                            Text("Run the following SQL in your Supabase SQL editor to create the client_telemetry table:")
                            Spacer(modifier = Modifier.height(8.dp))
                            val sql = """
                                CREATE TABLE IF NOT EXISTS public.client_telemetry (
                                  id bigserial PRIMARY KEY,
                                  user_id text,
                                  permission_denied_count integer,
                                  wake_failures integer,
                                  ts bigint
                                );
                            """.trimIndent()
                            Text(sql, style = MaterialTheme.typography.bodySmall)
                        }
                    }, confirmButton = {
                        TextButton(onClick = {
                            // Copy SQL to clipboard
                            try {
                                clipboard.setText(AnnotatedString("CREATE TABLE IF NOT EXISTS public.client_telemetry (id bigserial PRIMARY KEY, user_id text, permission_denied_count integer, wake_failures integer, ts bigint);"))
                            } catch (_: Throwable) {}
                            showSqlDialog = false
                        }) { Text("Copy SQL") }
                    }, dismissButton = {
                        TextButton(onClick = { showSqlDialog = false }) { Text("Close") }
                    })
                }

                if (showToast) {
                    LaunchedEffect(showToast) {
                        kotlinx.coroutines.delay(3000)
                        showToast = false
                    }
                    Text(stringResource(Res.string.admin_promo_card_success), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }

    @Composable
    private fun ApiKeysTab() {
        var openRouterKey by remember { mutableStateOf("") }
        var googleApiKey by remember { mutableStateOf("") }
        var showToast by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(true) }
        val coroutineScope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            val keys = Supabase.fetchApiKeys()
            openRouterKey = keys.openrouterKey ?: ""
            googleApiKey = keys.googleApiKey ?: ""
            isLoading = false
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            item {
                Text(stringResource(Res.string.admin_api_keys_config), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(stringResource(Res.string.admin_openrouter_key), fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = openRouterKey,
                    onValueChange = { openRouterKey = it },
                    placeholder = { Text("sk-or-v1-...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(stringResource(Res.string.admin_google_api_key), fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = googleApiKey,
                    onValueChange = { googleApiKey = it },
                    placeholder = { Text("AIzaSy...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(32.dp))
                
                Button(
                    onClick = {
                        coroutineScope.launch {
                            Supabase.updateApiKeys(ApiKeys(
                                id = 1,
                                openrouterKey = openRouterKey.ifBlank { null },
                                googleApiKey = googleApiKey.ifBlank { null }
                            ))
                            showToast = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(Res.string.admin_save_api_keys))
                }

                if (showToast) {
                    LaunchedEffect(showToast) {
                        kotlinx.coroutines.delay(3000)
                        showToast = false
                    }
                    Text(stringResource(Res.string.admin_api_keys_success), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
    }

    @Composable
    private fun ContentManagerTab() {
        val scope = rememberCoroutineScope()
        var subTab by remember { mutableStateOf(0) } // 0: Products, 1: Echoes Posts, 2: Pulses, 3: Active Promos
        var searchQuery by remember { mutableStateOf("") }
        var products by remember { mutableStateOf<List<Product>>(emptyList()) }
        var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
        var pulses by remember { mutableStateOf<List<Pulse>>(emptyList()) }
        // Moderation deletes go through a confirmation; kind = "product" | "post" | "pulse"
        var pendingDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
        var adminDeleting by remember { mutableStateOf(false) }
        var adminDeleteError by remember { mutableStateOf<String?>(null) }
        val adminDeleteFailedStr = stringResource(Res.string.delete_failed)
        pendingDelete?.let { (kind, id) ->
            com.nephclick.eyefield.ui.components.ConfirmDeleteDialog(
                title = stringResource(when (kind) { "post" -> Res.string.delete_post; "pulse" -> Res.string.delete_pulse; else -> Res.string.delete_product }),
                message = stringResource(when (kind) { "post" -> Res.string.delete_post_confirm; "pulse" -> Res.string.delete_pulse_confirm; else -> Res.string.delete_product_confirm }),
                isWorking = adminDeleting,
                errorMessage = adminDeleteError,
                onConfirm = {
                    adminDeleting = true
                    adminDeleteError = null
                    scope.launch {
                        val ok = when (kind) {
                            "post" -> Supabase.deletePost(id)
                            "pulse" -> Supabase.deletePulse(id)
                            else -> Supabase.deleteProduct(id)
                        }
                        adminDeleting = false
                        if (ok) {
                            when (kind) {
                                "post" -> posts = posts.filter { it.id != id }
                                "pulse" -> pulses = pulses.filter { it.id != id }
                                else -> products = products.filter { it.id != id }
                            }
                            pendingDelete = null
                        } else adminDeleteError = adminDeleteFailedStr
                    }
                },
                onDismiss = { pendingDelete = null; adminDeleteError = null }
            )
        }
        var endocardPromos by remember { mutableStateOf<List<PromotionalCard>>(emptyList()) }
        var cascadeaPromos by remember { mutableStateOf<List<PromoCard>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            try {
                products = Supabase.fetchProducts()
                posts = Supabase.fetchPosts()
                pulses = Supabase.fetchPulses()
                endocardPromos = Supabase.fetchPromotionalCards()
                cascadeaPromos = Supabase.fetchPromoCards()
            } catch (_: Exception) {}
            isLoading = false
        }

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Products", "Echoes", "Pulses", "Banners").forEachIndexed { idx, label ->
                    val sel = subTab == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).clickable { subTab = idx }
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(vertical = 8.dp).wrapContentWidth(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter by title or content...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (subTab) {
                        0 -> {
                            val filtered = products.filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) }
                            items(filtered, key = { it.id }) { prod ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold)
                                            Text("${prod.currency} ${prod.currentPrice} • ${if (prod.isLimitedEdition) "Limited Offer" else "Standard"}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        TextButton(onClick = {
                                            val next = !prod.isLimitedEdition
                                            scope.launch {
                                                Supabase.setProductLimitedOffer(prod.id, next)
                                                products = Supabase.fetchProducts()
                                            }
                                        }) { Text(if (prod.isLimitedEdition) "Unset Ltd" else "Set Ltd") }
                                        TextButton(onClick = {
                                            pendingDelete = "product" to prod.id
                                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                        1 -> {
                            val filtered = posts.filter { searchQuery.isBlank() || (it.content ?: "").contains(searchQuery, true) }
                            items(filtered, key = { it.id }) { post ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(post.content?.take(80) ?: "(Media Post)", fontWeight = FontWeight.SemiBold)
                                            Text("Post ID: ${post.id.take(8)} • ${post.mediaUrls.size} media", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        TextButton(onClick = {
                                            pendingDelete = "post" to post.id
                                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                        2 -> {
                            items(pulses, key = { it.id }) { pulse ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Pulse (${pulse.mediaType})", fontWeight = FontWeight.Bold)
                                            Text("Expires: ${pulse.expiresAt ?: "-"}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        TextButton(onClick = {
                                            pendingDelete = "pulse" to pulse.id
                                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                        3 -> {
                            item { Text("Endocard Companion Banners (${endocardPromos.size})", fontWeight = FontWeight.Bold) }
                            items(endocardPromos) { card ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(card.title, fontWeight = FontWeight.Bold)
                                            Text(card.link ?: "", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        TextButton(onClick = {
                                            val cid = card.id ?: return@TextButton
                                            endocardPromos = endocardPromos.filter { it.id != cid }
                                            scope.launch { Supabase.deletePromotionalCard(cid) }
                                        }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(8.dp)); Text("Cascadea Carousel Banners (${cascadeaPromos.size})", fontWeight = FontWeight.Bold) }
                            items(cascadeaPromos) { card ->
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Country: ${card.country ?: "Global"}", fontWeight = FontWeight.Bold)
                                            Text(card.externalUrl ?: "product:${card.productId ?: ""}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                        TextButton(onClick = {
                                            val cid = card.id ?: return@TextButton
                                            cascadeaPromos = cascadeaPromos.filter { it.id != cid }
                                            scope.launch { Supabase.deletePromoCard(cid) }
                                        }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun KopeLeadsTab() {
        var companies by remember { mutableStateOf<List<KopeCompany>>(emptyList()) }
        var individuals by remember { mutableStateOf<List<KopeIndividual>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        val clipboard = LocalClipboardManager.current

        LaunchedEffect(Unit) {
            companies = Supabase.fetchKopeCompanies()
            individuals = Supabase.fetchKopeIndividuals()
            isLoading = false
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text("Kope Companies (${companies.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(companies) { c ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(c.companyName, fontWeight = FontWeight.Bold)
                            Text("Country: ${c.country}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            Text(c.description ?: "", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { clipboard.setText(AnnotatedString("${c.companyName} | ${c.country} | ${c.description ?: ""}")) }) {
                                Text("Copy Details")
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(8.dp)); Text("Kope Individuals (${individuals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(individuals) { ind ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(ind.fullName, fontWeight = FontWeight.Bold)
                            Text("Country: ${ind.country}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            Text(ind.description ?: "", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { clipboard.setText(AnnotatedString("${ind.fullName} | ${ind.country} | ${ind.description ?: ""}")) }) {
                                Text("Copy Details")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AppControlsTab() {
        var maintenanceMode by remember { mutableStateOf(com.nephclick.eyefield.utils.PersistentCache.getString("admin_maintenance_mode") == "true") }
        var announcementText by remember { mutableStateOf(com.nephclick.eyefield.utils.PersistentCache.getString("admin_global_announcement") ?: "") }
        var minVersion by remember { mutableStateOf(com.nephclick.eyefield.utils.PersistentCache.getString("admin_min_version") ?: "1.0.30") }
        var aiEnabled by remember { mutableStateOf(com.nephclick.eyefield.utils.PersistentCache.getString("admin_ai_enabled") != "false") }
        var savedMsg by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Platform Controls & Feature Flags", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", fontWeight = FontWeight.Bold)
                            Text("Temporarily pause non-admin writes during upgrades", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Endocard Virtual Companion", fontWeight = FontWeight.Bold)
                            Text("Enable or pause AI companion access globally", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                        Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = announcementText,
                    onValueChange = { announcementText = it },
                    label = { Text("Global Announcement Banner") },
                    placeholder = { Text("e.g. Welcome to EyeField v30!") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = minVersion,
                    onValueChange = { minVersion = it },
                    label = { Text("Minimum Supported App Version") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Button(
                    onClick = {
                        com.nephclick.eyefield.utils.PersistentCache.saveString("admin_maintenance_mode", if (maintenanceMode) "true" else "false")
                        com.nephclick.eyefield.utils.PersistentCache.saveString("admin_ai_enabled", if (aiEnabled) "true" else "false")
                        com.nephclick.eyefield.utils.PersistentCache.saveString("admin_global_announcement", announcementText)
                        com.nephclick.eyefield.utils.PersistentCache.saveString("admin_min_version", minVersion)
                        savedMsg = true
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Save App Controls", fontWeight = FontWeight.Bold)
                }
                if (savedMsg) {
                    Spacer(Modifier.height(8.dp))
                    Text("Controls saved successfully!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
