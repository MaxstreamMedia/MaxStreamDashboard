package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxstream.dashboard.data.AdminAuthUser
import com.maxstream.dashboard.data.DashboardConfig
import com.maxstream.dashboard.data.DashboardConfigStore
import com.maxstream.dashboard.data.GitHubReleaseDto
import com.maxstream.dashboard.data.ManagedAddonRow
import com.maxstream.dashboard.data.ManagedPluginRow
import com.maxstream.dashboard.data.ManagedProfileRow
import com.maxstream.dashboard.data.MaxStreamServerConfigRow
import com.maxstream.dashboard.data.OmniSourceOverrideRow
import com.maxstream.dashboard.data.PLAN_PRESETS
import com.maxstream.dashboard.data.PlanAddonRow
import com.maxstream.dashboard.data.PlanPluginRow
import com.maxstream.dashboard.data.PlanPreset
import com.maxstream.dashboard.data.RepoPluginEntryDto
import com.maxstream.dashboard.data.SupabaseAdminClient
import com.maxstream.dashboard.data.TvLoginSessionRow
import com.maxstream.dashboard.data.UserEntitlementRow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class DashboardSection(val label: String, val icon: ImageVector, val group: String) {
    OVERVIEW("Command Center", Icons.Rounded.Dashboard, "Operations"),
    USERS("Users & Plans", Icons.Rounded.Group, "Operations"),
    ACTIVITY("Watchlist & Activity", Icons.Rounded.Visibility, "Operations"),
    STORE("Addon & Plugin Store", Icons.Rounded.Storefront, "Content & Sync"),
    PROFILES("Profiles & Overrides", Icons.Rounded.Extension, "Content & Sync"),
    BILLING("Plans & Razorpay", Icons.Rounded.CreditCard, "Monetization"),
    SUPABASE("Supabase Control", Icons.Rounded.Storage, "Infrastructure"),
    SETTINGS("Settings", Icons.Rounded.Settings, "Infrastructure"),
}

@Composable
fun DashboardApp() {
    val adminClient = remember { SupabaseAdminClient() }
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(DashboardConfigStore.load()) }
    var activePalette by remember { mutableStateOf(MaxPalettes.White) }
    var activeSection by remember {
        mutableStateOf(
            if (config.serviceRoleKey.isBlank()) DashboardSection.SETTINGS else DashboardSection.OVERVIEW,
        )
    }
    var navHistory by remember { mutableStateOf(listOf(activeSection)) }
    var navIndex by remember { mutableStateOf(0) }

    fun navigateTo(section: DashboardSection) {
        if (section == activeSection) return
        val truncated = navHistory.take(navIndex + 1) + section
        navHistory = truncated
        navIndex = truncated.lastIndex
        activeSection = section
    }

    fun navigateBack() {
        if (navIndex > 0) {
            navIndex -= 1
            activeSection = navHistory[navIndex]
        }
    }

    fun navigateForward() {
        if (navIndex < navHistory.lastIndex) {
            navIndex += 1
            activeSection = navHistory[navIndex]
        }
    }

    var users by remember { mutableStateOf<List<AdminAuthUser>>(emptyList()) }
    var entitlementsByUser by remember { mutableStateOf<Map<String, UserEntitlementRow>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isErrorBanner by remember { mutableStateOf(false) }

    fun showStatus(message: String, isError: Boolean = false) {
        statusBanner = message
        isErrorBanner = isError
    }

    val currentVersion = remember { adminClient.getCurrentDashboardVersion() }
    var availableRelease by remember { mutableStateOf<GitHubReleaseDto?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var installingUpdate by remember { mutableStateOf(false) }

    fun checkForUpdate(manual: Boolean = false) {
        scope.launch {
            checkingUpdate = true
            adminClient.checkLatestDashboardRelease()
                .onSuccess { release ->
                    checkingUpdate = false
                    if (release != null && adminClient.isNewerVersion(release.tagName, currentVersion)) {
                        availableRelease = release
                        if (manual) showStatus("Update available: ${release.tagName}", false)
                    } else {
                        availableRelease = null
                        if (manual) showStatus("MaxStream Dashboard is up to date (v$currentVersion).", false)
                    }
                }
                .onFailure { err ->
                    checkingUpdate = false
                    if (manual) showStatus("Update check failed: ${err.message}", true)
                }
        }
    }

    fun installAvailableUpdate() {
        val release = availableRelease ?: return
        val msiAsset = release.assets.firstOrNull { it.name.endsWith(".msi", ignoreCase = true) }
        if (msiAsset == null) {
            showStatus("No MSI installer found in release ${release.tagName}.", true)
            return
        }
        scope.launch {
            installingUpdate = true
            showStatus("Downloading ${msiAsset.name}...", false)
            adminClient.downloadAndLaunchMsiUpdate(msiAsset.browserDownloadUrl, msiAsset.name)
                .onSuccess {
                    installingUpdate = false
                    showStatus("Installer launched for ${release.tagName}. Complete the setup wizard to finish updating.", false)
                }
                .onFailure { err ->
                    installingUpdate = false
                    showStatus("Update install failed: ${err.message}", true)
                }
        }
    }

    fun refreshAll() {
        if (config.serviceRoleKey.isBlank()) {
            showStatus("Enter your Supabase Service Role Key in Settings to connect.", isError = true)
            return
        }
        scope.launch {
            isLoading = true
            val usersResult = adminClient.listUsers(config)
            val entResult = adminClient.listEntitlements(config)
            isLoading = false
            usersResult.onSuccess { list -> users = list }
                .onFailure { showStatus("Failed to load users: ${it.message}", isError = true) }
            entResult.onSuccess { list -> entitlementsByUser = list.associateBy { it.userId } }
                .onFailure { showStatus("Failed to load entitlements: ${it.message}", isError = true) }
            if (usersResult.isSuccess && entResult.isSuccess) {
                showStatus("Synced ${users.size} accounts and ${entitlementsByUser.size} entitlements.")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (config.serviceRoleKey.isNotBlank()) {
            refreshAll()
        }
        checkForUpdate(manual = false)
    }

    MaxStreamTheme(palette = activePalette) {
        val palette = LocalMaxPalette.current
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            DashboardSidebar(
                activeSection = activeSection,
                isConnected = config.serviceRoleKey.isNotBlank() && users.isNotEmpty(),
                isLoading = isLoading,
                currentVersion = currentVersion,
                updateTag = availableRelease?.tagName,
                installingUpdate = installingUpdate,
                onInstallUpdate = ::installAvailableUpdate,
                onSelectSection = ::navigateTo,
                onRefresh = ::refreshAll,
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.outline),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 28.dp, vertical = 20.dp),
            ) {
                // Touch-friendly Top Navigation Bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = ::navigateBack,
                                enabled = navIndex > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (navIndex > 0) palette.textPrimary else palette.textMuted,
                                )
                            }
                            IconButton(
                                onClick = ::navigateForward,
                                enabled = navIndex < navHistory.lastIndex,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Forward",
                                    tint = if (navIndex < navHistory.lastIndex) palette.textPrimary else palette.textMuted,
                                )
                            }
                            Text(
                                text = "${activeSection.group} / ${activeSection.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MaxSecondaryButton(
                                text = if (isLoading) "Syncing..." else "Sync All",
                                enabled = !isLoading,
                                onClick = ::refreshAll,
                            )
                        }
                    }
                }

                statusBanner?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        color = if (isErrorBanner) palette.redBg else palette.greenBg,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = msg,
                                color = if (isErrorBanner) palette.red else palette.green,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Dismiss",
                                color = palette.textMuted,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.clickable { statusBanner = null }.padding(start = 12.dp),
                            )
                        }
                    }
                }

                when (activeSection) {
                    DashboardSection.OVERVIEW -> OverviewScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        entitlements = entitlementsByUser,
                        onNavigate = ::navigateTo,
                        onRefresh = ::refreshAll,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.USERS -> UsersAndPlansScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        entitlements = entitlementsByUser,
                        onRefresh = ::refreshAll,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.ACTIVITY -> WatchlistActivityScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        entitlementsByUser = entitlementsByUser,
                        onNotify = { showStatus(it, isError = true) },
                    )
                    DashboardSection.STORE -> AddonStoreScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.PROFILES -> ProfilesAndAddonsScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        entitlements = entitlementsByUser,
                        onRefresh = ::refreshAll,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.BILLING -> BillingCatalogScreen(config = config)
                    DashboardSection.SUPABASE -> SupabaseControlScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        onRefreshAll = ::refreshAll,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.SETTINGS -> SettingsScreen(
                        config = config,
                        adminClient = adminClient,
                        activePalette = activePalette,
                        currentVersion = currentVersion,
                        availableRelease = availableRelease,
                        checkingUpdate = checkingUpdate,
                        installingUpdate = installingUpdate,
                        onCheckUpdate = { checkForUpdate(manual = true) },
                        onInstallUpdate = ::installAvailableUpdate,
                        onSelectPalette = { activePalette = it },
                        onConfigSaved = { updated ->
                            config = updated
                            DashboardConfigStore.save(updated)
                            refreshAll()
                        },
                        onStatus = ::showStatus,
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardSidebar(
    activeSection: DashboardSection,
    isConnected: Boolean,
    isLoading: Boolean,
    currentVersion: String,
    updateTag: String?,
    installingUpdate: Boolean,
    onInstallUpdate: () -> Unit,
    onSelectSection: (DashboardSection) -> Unit,
    onRefresh: () -> Unit,
) {
    val palette = LocalMaxPalette.current
    Surface(
        modifier = Modifier.width(280.dp).fillMaxHeight(),
        color = palette.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 24.dp, bottom = 20.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                val wordmarkBitmap = remember {
                    runCatching {
                        useResource("icons/maxstream-wordmark.png") { loadImageBitmap(it) }
                    }.getOrNull()
                }
                if (wordmarkBitmap != null) {
                    Image(
                        painter = BitmapPainter(wordmarkBitmap),
                        contentDescription = "MaxStream",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(34.dp).fillMaxWidth(0.78f),
                    )
                } else {
                    Text(
                        text = "MaxStream",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Operations & Supabase Console",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
                Spacer(modifier = Modifier.height(14.dp))
                MaxInfoBadge(
                    text = if (isConnected) "Connected" else "Setup Required",
                    containerColor = if (isConnected) palette.greenBg else palette.goldBg,
                    contentColor = if (isConnected) palette.green else palette.gold,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = palette.outline)
            Spacer(modifier = Modifier.height(10.dp))

            val sidebarScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(sidebarScroll)
                    .touchDragScroll(sidebarScroll),
            ) {
                var lastGroup: String? = null
                DashboardSection.entries.forEach { section ->
                    if (section.group != lastGroup) {
                        lastGroup = section.group
                        Text(
                            text = section.group.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                        )
                    }
                    MaxSidebarItem(
                        label = section.label,
                        icon = section.icon,
                        selected = section == activeSection,
                        onClick = { onSelectSection(section) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (updateTag != null) {
                    MaxPrimaryButton(
                        text = if (installingUpdate) "Updating..." else "Update ($updateTag)",
                        onClick = onInstallUpdate,
                        enabled = !installingUpdate,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                MaxSecondaryButton(
                    text = if (isLoading) "Syncing..." else "Sync Now",
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "v$currentVersion",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun OverviewScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    entitlements: Map<String, UserEntitlementRow>,
    onNavigate: (DashboardSection) -> Unit,
    onRefresh: () -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()
    val activeCount = entitlements.values.count { it.status == "active" }
    val customCount = entitlements.values.count { it.status == "active" && (it.allowCustomAddons || it.allowCustomPlugins) }
    val totalSlots = entitlements.values.filter { it.status == "active" }.sumOf { it.maxProfiles }

    var tvCodeInput by remember { mutableStateOf("") }
    var selectedTvUser by remember { mutableStateOf<AdminAuthUser?>(users.firstOrNull()) }
    var pendingTvSessions by remember { mutableStateOf<List<TvLoginSessionRow>>(emptyList()) }
    var loadingTv by remember { mutableStateOf(false) }

    fun loadTvSessions() {
        if (config.serviceRoleKey.isBlank()) return
        scope.launch {
            loadingTv = true
            adminClient.listTvLoginSessions(config)
                .onSuccess { pendingTvSessions = it }
            loadingTv = false
        }
    }

    LaunchedEffect(users) {
        if (selectedTvUser == null && users.isNotEmpty()) {
            selectedTvUser = users.first()
        }
    }

    LaunchedEffect(config.serviceRoleKey) {
        if (config.serviceRoleKey.isNotBlank()) {
            loadTvSessions()
        }
    }

    MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Overview",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Manage MaxStream users, subscriptions, profiles, and managed addons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                }
                MaxPrimaryButton(text = "Refresh", onClick = onRefresh)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MaxStatCard(
                    title = "Total Accounts",
                    value = users.size.toString(),
                    subtitle = "Registered users",
                    accent = palette.accent,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "Active Paid Plans",
                    value = activeCount.toString(),
                    subtitle = "Active subscriptions",
                    accent = palette.green,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "BYOC Enabled",
                    value = customCount.toString(),
                    subtitle = "Custom addon/plugin access",
                    accent = palette.gold,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "Allocated Profiles",
                    value = totalSlots.toString(),
                    subtitle = "Across active plans",
                    accent = palette.accent,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            MaxSectionLabel("QUICK ACTIONS")
            MaxSurfaceCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MaxPrimaryButton(
                        text = "Open Addon Store",
                        onClick = { onNavigate(DashboardSection.STORE) },
                    )
                    MaxSecondaryButton(
                        text = "Manage Users & Plans",
                        onClick = { onNavigate(DashboardSection.USERS) },
                    )
                    MaxSecondaryButton(
                        text = "Profiles & Addons",
                        onClick = { onNavigate(DashboardSection.PROFILES) },
                    )
                    MaxSecondaryButton(
                        text = "Plans & Razorpay",
                        onClick = { onNavigate(DashboardSection.BILLING) },
                    )
                }
            }
        }

        item {
            MaxSectionLabel("TV LOGIN APPROVER (1-CLICK)")
            MaxSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Approve TV QR / Short Codes directly without opening Supabase",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    MaxSecondaryButton(
                        text = if (loadingTv) "Checking..." else "Refresh TV Codes",
                        enabled = !loadingTv && config.serviceRoleKey.isNotBlank(),
                        onClick = { loadTvSessions() },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Approve as Account:",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    users.take(5).forEach { user ->
                        val selected = user.id == selectedTvUser?.id
                        Surface(
                            onClick = { selectedTvUser = user },
                            color = if (selected) palette.accent else palette.card,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = user.email ?: user.id.take(8),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (selected) palette.onAccent else palette.textPrimary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MaxInputField(
                        value = tvCodeInput,
                        onValueChange = { tvCodeInput = it },
                        label = "TV Code (optional)",
                        placeholder = "e.g. UNJ-S2D (leave blank to approve all pending)",
                        modifier = Modifier.weight(1f),
                    )
                    MaxPrimaryButton(
                        text = if (tvCodeInput.isBlank()) "Approve All Pending" else "Approve Code",
                        enabled = selectedTvUser != null && config.serviceRoleKey.isNotBlank(),
                        onClick = {
                            val user = selectedTvUser ?: return@MaxPrimaryButton
                            scope.launch {
                                adminClient.approveTvLoginSession(
                                    config = config,
                                    userId = user.id,
                                    codeOrUserCode = tvCodeInput.ifBlank { null },
                                ).onSuccess {
                                    val label = tvCodeInput.ifBlank { "all pending TV sessions" }
                                    tvCodeInput = ""
                                    loadTvSessions()
                                    onStatus("Approved $label for ${user.email ?: user.id}", false)
                                }.onFailure {
                                    onStatus("Failed to approve TV login: ${it.message}", true)
                                }
                            }
                        },
                    )
                }

                if (pendingTvSessions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.outline)
                    Spacer(modifier = Modifier.height(10.dp))
                    pendingTvSessions.forEachIndexed { idx, session ->
                        if (idx > 0) HorizontalDivider(color = palette.outline)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${session.userCode ?: session.code.take(8)} • ${session.deviceName ?: "Android TV"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Session: ${session.code.take(12)}...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                            MaxPrimaryButton(
                                text = "Approve",
                                enabled = selectedTvUser != null,
                                onClick = {
                                    val user = selectedTvUser ?: return@MaxPrimaryButton
                                    scope.launch {
                                        adminClient.approveTvLoginSession(
                                            config = config,
                                            userId = user.id,
                                            codeOrUserCode = session.code,
                                        ).onSuccess {
                                            loadTvSessions()
                                            onStatus("Approved ${session.userCode ?: session.deviceName} for ${user.email ?: user.id}", false)
                                        }.onFailure {
                                            onStatus("Approve failed: ${it.message}", true)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersAndPlansScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    entitlements: Map<String, UserEntitlementRow>,
    onRefresh: () -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<AdminAuthUser?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredUsers = remember(users, search) {
        if (search.isBlank()) users
        else users.filter {
            (it.email ?: "").contains(search, ignoreCase = true) ||
                it.id.contains(search, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Users & Subscriptions",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
            )
            MaxPrimaryButton(text = "+ Create User", onClick = { showCreateDialog = true })
        }

        Spacer(modifier = Modifier.height(14.dp))
        MaxInputField(
            value = search,
            onValueChange = { search = it },
            label = "Search users",
            placeholder = "Filter by email or user UUID...",
        )
        Spacer(modifier = Modifier.height(16.dp))

        MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredUsers, key = { it.id }) { user ->
                val ent = entitlements[user.id]
                val isActive = ent?.status == "active"
                MaxSurfaceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.email ?: "(Anonymous / No Email)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = user.id,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInfoBadge(
                                text = ent?.planCode ?: "free",
                                containerColor = if (isActive) palette.focusBackground else palette.card,
                                contentColor = if (isActive) palette.accent else palette.textMuted,
                            )
                            MaxInfoBadge(text = "${ent?.maxProfiles ?: 1} profiles")
                            MaxInfoBadge(
                                text = if (ent?.allowCustomAddons == true) "BYOC ON" else "LOCKED",
                                containerColor = if (ent?.allowCustomAddons == true) palette.greenBg else palette.goldBg,
                                contentColor = if (ent?.allowCustomAddons == true) palette.green else palette.gold,
                            )
                            MaxSecondaryButton(
                                text = "Edit Plan",
                                onClick = { editingUser = user },
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        adminClient.deleteUser(config, user.id)
                                            .onSuccess {
                                                onStatus("Deleted user ${user.email ?: user.id}", false)
                                                onRefresh()
                                            }
                                            .onFailure {
                                                onStatus("Delete failed: ${it.message}", true)
                                            }
                                    }
                                },
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.red)
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { user ->
        EditEntitlementDialog(
            user = user,
            current = entitlements[user.id],
            onDismiss = { editingUser = null },
            onSave = { updated ->
                scope.launch {
                    adminClient.upsertEntitlement(config, updated)
                        .onSuccess {
                            editingUser = null
                            onStatus("Updated plan for ${user.email ?: user.id} (${updated.planCode})", false)
                            onRefresh()
                        }
                        .onFailure {
                            onStatus("Failed to update plan: ${it.message}", true)
                        }
                }
            },
        )
    }

    if (showCreateDialog) {
        CreateUserDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { email, password ->
                scope.launch {
                    adminClient.createUser(config, email, password)
                        .onSuccess { created ->
                            showCreateDialog = false
                            onStatus("Created user ${created.email}", false)
                            onRefresh()
                        }
                        .onFailure {
                            onStatus("Create user failed: ${it.message}", true)
                        }
                }
            },
        )
    }
}

@Composable
private fun EditEntitlementDialog(
    user: AdminAuthUser,
    current: UserEntitlementRow?,
    onDismiss: () -> Unit,
    onSave: (UserEntitlementRow) -> Unit,
) {
    val palette = LocalMaxPalette.current
    var planCode by remember { mutableStateOf(current?.planCode ?: "base_29") }
    var status by remember { mutableStateOf(current?.status ?: "active") }
    var maxProfiles by remember { mutableStateOf(current?.maxProfiles ?: 1) }
    var allowCustomAddons by remember { mutableStateOf(current?.allowCustomAddons ?: false) }
    var allowCustomPlugins by remember { mutableStateOf(current?.allowCustomPlugins ?: false) }
    var periodEnd by remember {
        mutableStateOf(
            current?.currentPeriodEnd ?: Instant.now().plus(30, ChronoUnit.DAYS).toString(),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text("Edit Plan: ${user.email ?: user.id}", color = palette.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Preset", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PLAN_PRESETS.forEach { preset ->
                        val selected = preset.code == planCode
                        Surface(
                            onClick = {
                                planCode = preset.code
                                status = if (preset.code == "free") "inactive" else "active"
                                maxProfiles = preset.maxProfiles
                                allowCustomAddons = preset.allowCustomAddons
                                allowCustomPlugins = preset.allowCustomPlugins
                            },
                            color = if (selected) palette.accent else palette.card,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = preset.code,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (selected) palette.onAccent else palette.textPrimary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Subscription Active", color = palette.textPrimary)
                    Switch(
                        checked = status == "active",
                        onCheckedChange = { status = if (it) "active" else "inactive" },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Max Profiles: $maxProfiles", color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxSecondaryButton(text = "-", onClick = { if (maxProfiles > 1) maxProfiles-- })
                        MaxSecondaryButton(text = "+", onClick = { if (maxProfiles < 6) maxProfiles++ })
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowCustomAddons, onCheckedChange = { allowCustomAddons = it })
                    Text("Allow Custom Addons (BYOC)", color = palette.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowCustomPlugins, onCheckedChange = { allowCustomPlugins = it })
                    Text("Allow Custom Extensions (.cs3 / JS)", color = palette.textPrimary)
                }

                MaxInputField(
                    value = periodEnd,
                    onValueChange = { periodEnd = it },
                    label = "Period End (ISO-8601)",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaxSecondaryButton(
                        text = "+30 Days",
                        onClick = { periodEnd = Instant.now().plus(30, ChronoUnit.DAYS).toString() },
                    )
                    MaxSecondaryButton(
                        text = "+365 Days",
                        onClick = { periodEnd = Instant.now().plus(365, ChronoUnit.DAYS).toString() },
                    )
                }
            }
        },
        confirmButton = {
            MaxPrimaryButton(
                text = "Save Plan",
                onClick = {
                    onSave(
                        UserEntitlementRow(
                            userId = user.id,
                            planCode = planCode,
                            status = status,
                            maxProfiles = maxProfiles.coerceIn(1, 6),
                            allowCustomAddons = allowCustomAddons,
                            allowCustomPlugins = allowCustomPlugins,
                            paymentProvider = "admin_dashboard",
                            currentPeriodEnd = periodEnd.ifBlank { null },
                        ),
                    )
                },
            )
        },
        dismissButton = {
            MaxSecondaryButton(text = "Cancel", onClick = onDismiss)
        },
    )
}

@Composable
private fun CreateUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    val palette = LocalMaxPalette.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Create MaxStream Account", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MaxInputField(value = email, onValueChange = { email = it }, label = "Email")
                MaxInputField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = {
            MaxPrimaryButton(
                text = "Create User",
                enabled = email.isNotBlank() && password.length >= 6,
                onClick = { onCreate(email, password) },
            )
        },
        dismissButton = {
            MaxSecondaryButton(text = "Cancel", onClick = onDismiss)
        },
    )
}

@Composable
private fun ProfilesAndAddonsScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    entitlements: Map<String, UserEntitlementRow>,
    onRefresh: () -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()
    var isPlanMode by remember { mutableStateOf(true) }
    var selectedPlan by remember { mutableStateOf<PlanPreset>(PLAN_PRESETS.first { it.code == "base_29" }) }
    var planAddons by remember { mutableStateOf<List<PlanAddonRow>>(emptyList()) }
    var planPlugins by remember { mutableStateOf<List<PlanPluginRow>>(emptyList()) }
    var newPlanAddonUrl by remember { mutableStateOf("") }
    var newPlanPluginUrl by remember { mutableStateOf("") }
    var loadingPlanDetails by remember { mutableStateOf(false) }

    var selectedUser by remember { mutableStateOf<AdminAuthUser?>(users.firstOrNull()) }
    var profiles by remember { mutableStateOf<List<ManagedProfileRow>>(emptyList()) }
    var selectedProfileIndex by remember { mutableStateOf(1) }
    var addons by remember { mutableStateOf<List<ManagedAddonRow>>(emptyList()) }
    var plugins by remember { mutableStateOf<List<ManagedPluginRow>>(emptyList()) }
    var newAddonUrl by remember { mutableStateOf("") }
    var newPluginUrl by remember { mutableStateOf("") }
    var loadingDetails by remember { mutableStateOf(false) }

    var omniOverrides by remember { mutableStateOf<List<OmniSourceOverrideRow>>(emptyList()) }
    var repoInspectUrl by remember { mutableStateOf("") }
    var loadingRepoPlugins by remember { mutableStateOf(false) }
    var repoPlugins by remember { mutableStateOf<List<RepoPluginEntryDto>>(emptyList()) }
    var manualSourceKey by remember { mutableStateOf("") }
    var manualAlias by remember { mutableStateOf("") }
    var manualTags by remember { mutableStateOf("") }
    var manualIconUrl by remember { mutableStateOf("") }

    fun loadGlobalOverrides() {
        scope.launch {
            runCatching { adminClient.listOmniSourceOverrides(config) }
                .onSuccess { omniOverrides = it }
                .onFailure { onStatus("Failed to load Omni overrides: ${it.message}", true) }
        }
    }

    LaunchedEffect(Unit) {
        loadGlobalOverrides()
    }

    fun loadUserDetails(user: AdminAuthUser?, profileId: Int = selectedProfileIndex) {
        if (user == null) return
        scope.launch {
            loadingDetails = true
            var targetProfile = profileId
            adminClient.listProfiles(config, user.id).onSuccess { list ->
                profiles = list
                if (list.isNotEmpty() && list.none { it.profileIndex == targetProfile }) {
                    targetProfile = list.first().profileIndex
                    selectedProfileIndex = targetProfile
                }
            }
            adminClient.listAddons(config, user.id, targetProfile).onSuccess { addons = it }
            adminClient.listPlugins(config, user.id, targetProfile).onSuccess { plugins = it }
            loadingDetails = false
        }
    }

    fun loadPlanDetails(planCode: String = selectedPlan.code) {
        scope.launch {
            loadingPlanDetails = true
            runCatching { adminClient.listPlanAddons(config, planCode) }
                .onSuccess { planAddons = it }
                .onFailure { onStatus("Failed to load plan addons: ${it.message}", true) }
            runCatching { adminClient.listPlanPlugins(config, planCode) }
                .onSuccess { planPlugins = it }
                .onFailure { onStatus("Failed to load plan plugins: ${it.message}", true) }
            loadingPlanDetails = false
        }
    }

    LaunchedEffect(selectedPlan.code) {
        loadPlanDetails(selectedPlan.code)
    }

    LaunchedEffect(selectedUser?.id, selectedProfileIndex) {
        loadUserDetails(selectedUser, selectedProfileIndex)
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(modifier = Modifier.width(280.dp).fillMaxHeight()) {
            MaxSectionLabel("MANAGEMENT MODE")
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(true to "Plan Mode", false to "User Mode").forEach { (planFlag, label) ->
                    val active = isPlanMode == planFlag
                    Surface(
                        onClick = { isPlanMode = planFlag },
                        modifier = Modifier.weight(1f),
                        color = if (active) palette.accent else palette.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) palette.accent else palette.outline),
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                            color = if (active) palette.onAccent else palette.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            MaxSectionLabel(if (isPlanMode) "SELECT PLAN" else "SELECT ACCOUNT")
            Spacer(modifier = Modifier.height(6.dp))
            if (isPlanMode) {
                MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PLAN_PRESETS, key = { it.code }) { preset ->
                        val selected = preset.code == selectedPlan.code
                        Surface(
                            onClick = { selectedPlan = preset },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (selected) palette.focusBackground else palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "${preset.title} (${preset.priceLabel})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = preset.code,
                                    color = palette.textMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            } else {
                MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(users, key = { it.id }) { user ->
                        val selected = user.id == selectedUser?.id
                        val userEnt = entitlements[user.id]
                        val isOverride = userEnt?.addonMode?.equals("user", ignoreCase = true) == true
                        Surface(
                            onClick = { selectedUser = user },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (selected) palette.focusBackground else palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = user.email ?: user.id,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "${userEnt?.planCode ?: "free"} • ${if (isOverride) "User Override" else "Plan Mode"}",
                                    color = if (isOverride) palette.accent else palette.textMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }

        MaxScrollableColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isPlanMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPlan.title} (${selectedPlan.priceLabel})",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Addons & plugins configured here auto-activate when this plan is activated for any user (unless User Override is ON).",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        MaxPrimaryButton(
                            text = if (loadingPlanDetails) "Syncing..." else "Sync Plan to Active Users",
                            enabled = !loadingPlanDetails,
                            onClick = {
                                scope.launch {
                                    runCatching { adminClient.syncPlanToUsers(config, selectedPlan.code) }
                                        .onSuccess { count ->
                                            onStatus("Synced ${selectedPlan.title} to $count active plan-mode user(s).", false)
                                        }
                                        .onFailure { err ->
                                            onStatus("Plan sync failed: ${err.message}", true)
                                        }
                                }
                            },
                        )
                    }
                }

                item {
                    MaxSectionLabel("PLAN ADDONS (${planAddons.size})")
                    MaxSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInputField(
                                value = newPlanAddonUrl,
                                onValueChange = { newPlanAddonUrl = it },
                                label = "Stremio Addon Manifest URL",
                                placeholder = "https://.../manifest.json",
                                modifier = Modifier.weight(1f),
                            )
                            MaxPrimaryButton(
                                text = "Add to Plan",
                                enabled = newPlanAddonUrl.isNotBlank(),
                                onClick = {
                                    val url = newPlanAddonUrl.trim()
                                    scope.launch {
                                        runCatching {
                                            adminClient.upsertPlanAddon(
                                                config = config,
                                                planCode = selectedPlan.code,
                                                url = url,
                                                sortOrder = planAddons.size,
                                            )
                                        }.onSuccess {
                                            newPlanAddonUrl = ""
                                            loadPlanDetails(selectedPlan.code)
                                            onStatus("Added addon to ${selectedPlan.title}. Click Sync Plan to push to existing users.", false)
                                        }.onFailure { err ->
                                            onStatus("Failed to add plan addon: ${err.message}", true)
                                        }
                                    }
                                },
                            )
                        }
                        if (planAddons.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = palette.outline)
                        }
                        planAddons.forEachIndexed { idx, addon ->
                            if (idx > 0) HorizontalDivider(color = palette.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = addon.url,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                addon.id?.let { id ->
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching { adminClient.deletePlanAddon(config, id) }
                                                    .onSuccess { loadPlanDetails(selectedPlan.code) }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.red)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    MaxSectionLabel("PLAN PLUGINS & REPOS (${planPlugins.size})")
                    MaxSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInputField(
                                value = newPlanPluginUrl,
                                onValueChange = { newPlanPluginUrl = it },
                                label = "Cloudstream / Nuvio Repo URL",
                                placeholder = "https://.../repo.json",
                                modifier = Modifier.weight(1f),
                            )
                            MaxPrimaryButton(
                                text = "Add to Plan",
                                enabled = newPlanPluginUrl.isNotBlank(),
                                onClick = {
                                    val url = newPlanPluginUrl.trim()
                                    scope.launch {
                                        runCatching {
                                            adminClient.upsertPlanPlugin(
                                                config = config,
                                                planCode = selectedPlan.code,
                                                url = url,
                                                sortOrder = planPlugins.size,
                                            )
                                        }.onSuccess {
                                            newPlanPluginUrl = ""
                                            loadPlanDetails(selectedPlan.code)
                                            onStatus("Added plugin repo to ${selectedPlan.title}. Click Sync Plan to push to existing users.", false)
                                        }.onFailure { err ->
                                            onStatus("Failed to add plan plugin: ${err.message}", true)
                                        }
                                    }
                                },
                            )
                        }
                        if (planPlugins.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = palette.outline)
                        }
                        planPlugins.forEachIndexed { idx, plugin ->
                            if (idx > 0) HorizontalDivider(color = palette.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = plugin.url,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                plugin.id?.let { id ->
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching { adminClient.deletePlanPlugin(config, id) }
                                                    .onSuccess { loadPlanDetails(selectedPlan.code) }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.red)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    val userEnt = selectedUser?.let { entitlements[it.id] }
                    val isOverride = userEnt?.addonMode?.equals("user", ignoreCase = true) == true
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = selectedUser?.email ?: "Select a user",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                            )
                            if (loadingDetails) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                        }
                        selectedUser?.let { user ->
                            MaxSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "User Override Mode (${if (isOverride) "ON — Overrides Plan Mode" else "OFF — Inherits Plan Mode"})",
                                            color = palette.textPrimary,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "When OFF, this user automatically receives addons/plugins from their active plan (${userEnt?.planCode ?: "free"}).",
                                            color = palette.textMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Switch(
                                        checked = isOverride,
                                        onCheckedChange = { checked ->
                                            val newMode = if (checked) "user" else "plan"
                                            scope.launch {
                                                runCatching {
                                                    adminClient.updateUserAddonMode(config, user.id, newMode)
                                                }.onSuccess {
                                                    onRefresh()
                                                    loadUserDetails(user)
                                                    onStatus("Switched ${user.email ?: user.id} to ${if (checked) "User Override Mode" else "Plan Mode"}.", false)
                                                }.onFailure { err ->
                                                    onStatus("Failed to update mode: ${err.message}", true)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    MaxSectionLabel("PROFILES (${profiles.size})")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.forEach { profile ->
                            val active = profile.profileIndex == selectedProfileIndex
                            Surface(
                                onClick = { selectedProfileIndex = profile.profileIndex },
                                color = if (active) palette.accent else palette.card,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(
                                    text = "#${profile.profileIndex} ${profile.name}",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    color = if (active) palette.onAccent else palette.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }

                item {
                    MaxSectionLabel("MANAGED ADDONS (${addons.size})")
                    MaxSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInputField(
                                value = newAddonUrl,
                                onValueChange = { newAddonUrl = it },
                                label = "Addon Manifest URL",
                                placeholder = "https://.../manifest.json",
                                modifier = Modifier.weight(1f),
                            )
                            MaxPrimaryButton(
                                text = "Push",
                                enabled = selectedUser != null && newAddonUrl.isNotBlank(),
                                onClick = {
                                    val user = selectedUser ?: return@MaxPrimaryButton
                                    val url = newAddonUrl.trim()
                                    scope.launch {
                                        adminClient.addAddon(
                                            config,
                                            ManagedAddonRow(
                                                userId = user.id,
                                                profileId = selectedProfileIndex,
                                                url = url,
                                                sortOrder = addons.size,
                                            ),
                                        ).onSuccess {
                                            newAddonUrl = ""
                                            loadUserDetails(user)
                                            onStatus("Pushed addon to profile #$selectedProfileIndex", false)
                                        }.onFailure {
                                            onStatus("Failed to push addon: ${it.message}", true)
                                        }
                                    }
                                },
                            )
                        }
                        if (addons.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = palette.outline)
                        }
                        addons.forEachIndexed { idx, addon ->
                            if (idx > 0) HorizontalDivider(color = palette.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = addon.url,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                addon.id?.let { id ->
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                adminClient.deleteAddon(config, id).onSuccess {
                                                    loadUserDetails(selectedUser)
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.red)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    MaxSectionLabel("MANAGED EXTENSIONS / REPOS (${plugins.size})")
                    MaxSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInputField(
                                value = newPluginUrl,
                                onValueChange = { newPluginUrl = it },
                                label = "Extension Repo URL",
                                placeholder = "https://.../repo.json or manifest.json",
                                modifier = Modifier.weight(1f),
                            )
                            MaxPrimaryButton(
                                text = "Push",
                                enabled = selectedUser != null && newPluginUrl.isNotBlank(),
                                onClick = {
                                    val user = selectedUser ?: return@MaxPrimaryButton
                                    val url = newPluginUrl.trim()
                                    scope.launch {
                                        adminClient.addPlugin(
                                            config,
                                            ManagedPluginRow(
                                                userId = user.id,
                                                profileId = selectedProfileIndex,
                                                url = url,
                                                enabled = true,
                                                sortOrder = plugins.size,
                                            ),
                                        ).onSuccess {
                                            newPluginUrl = ""
                                            loadUserDetails(user)
                                            onStatus("Pushed extension repo to profile #$selectedProfileIndex", false)
                                        }.onFailure {
                                            onStatus("Failed to push extension: ${it.message}", true)
                                        }
                                    }
                                },
                            )
                        }
                        if (plugins.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = palette.outline)
                        }
                        plugins.forEachIndexed { idx, plugin ->
                            if (idx > 0) HorizontalDivider(color = palette.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = plugin.url,
                                    color = palette.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                plugin.id?.let { id ->
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                adminClient.deletePlugin(config, id).onSuccess {
                                                    loadUserDetails(selectedUser)
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.red)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                MaxSectionLabel("GLOBAL OMNI SOURCES & DISPLAY MODE")
                Spacer(modifier = Modifier.height(6.dp))
                MaxSurfaceCard {
                    val globalModeRow = omniOverrides.firstOrNull { it.sourceKey == "__global_display_mode__" }
                    val isIconGrid = globalModeRow?.displayAlias?.equals("icon_grid", ignoreCase = true) == true
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Provider Selector Mode: ${if (isIconGrid) "Icon Grid" else "Alias List"}",
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Toggle across all Mobile & TV apps between custom alias list and icon grid.",
                                color = palette.textMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(
                            checked = isIconGrid,
                            onCheckedChange = { checked ->
                                val modeValue = if (checked) "icon_grid" else "alias"
                                scope.launch {
                                    runCatching {
                                        adminClient.upsertOmniSourceOverride(
                                            config = config,
                                            sourceKey = "__global_display_mode__",
                                            displayAlias = modeValue,
                                            enabled = true,
                                        )
                                    }.onSuccess {
                                        onStatus("Global Omni display mode set to ${if (checked) "Icon Grid" else "Alias List"}.", false)
                                        loadGlobalOverrides()
                                    }.onFailure {
                                        onStatus("Failed to update display mode: ${it.message}", true)
                                    }
                                }
                            },
                        )
                    }

                    HorizontalDivider(color = palette.outline, modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "Cloudstream Repo Inspector (Selective Allow-List)",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaxInputField(
                            value = repoInspectUrl,
                            onValueChange = { repoInspectUrl = it },
                            label = "Cloudstream repo.json URL",
                            modifier = Modifier.weight(1f),
                        )
                        MaxPrimaryButton(
                            text = if (loadingRepoPlugins) "Loading..." else "Inspect Repo",
                            enabled = !loadingRepoPlugins && repoInspectUrl.isNotBlank(),
                            onClick = {
                                loadingRepoPlugins = true
                                scope.launch {
                                    runCatching { adminClient.fetchCloudstreamRepoPlugins(repoInspectUrl) }
                                        .onSuccess { list ->
                                            loadingRepoPlugins = false
                                            repoPlugins = list
                                            onStatus("Loaded ${list.size} plugins from repository.", false)
                                        }
                                        .onFailure { err ->
                                            loadingRepoPlugins = false
                                            onStatus("Repo inspect failed: ${err.message}", true)
                                        }
                                }
                            },
                        )
                    }

                    if (repoPlugins.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        repoPlugins.forEachIndexed { idx, plugin ->
                            if (idx > 0) HorizontalDivider(color = palette.outline, modifier = Modifier.padding(vertical = 6.dp))
                            val sourceKey = plugin.internalName?.takeIf { it.isNotBlank() } ?: plugin.name
                            val existing = omniOverrides.firstOrNull { it.sourceKey.equals(sourceKey, ignoreCase = true) }
                            var aliasDraft by remember(sourceKey, existing?.displayAlias) {
                                mutableStateOf(existing?.displayAlias.orEmpty())
                            }
                            var tagsDraft by remember(sourceKey, existing?.tags) {
                                mutableStateOf(existing?.tags.orEmpty())
                            }
                            val isAllowed = existing?.enabled ?: false

                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${plugin.name} ($sourceKey)",
                                            color = palette.textPrimary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "Lang: ${plugin.language ?: "multi"} • Icon: ${plugin.iconUrl?.take(48) ?: "none"}",
                                            color = palette.textMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Switch(
                                        checked = isAllowed,
                                        onCheckedChange = { checked ->
                                            scope.launch {
                                                runCatching {
                                                    adminClient.upsertOmniSourceOverride(
                                                        config = config,
                                                        sourceKey = sourceKey,
                                                        repoUrl = repoInspectUrl,
                                                        displayAlias = aliasDraft,
                                                        tags = tagsDraft,
                                                        iconUrl = plugin.iconUrl,
                                                        enabled = checked,
                                                    )
                                                }.onSuccess {
                                                    loadGlobalOverrides()
                                                }.onFailure {
                                                    onStatus("Failed to update $sourceKey: ${it.message}", true)
                                                }
                                            }
                                        },
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MaxInputField(
                                        value = aliasDraft,
                                        onValueChange = { aliasDraft = it },
                                        label = "Display Alias (e.g. Server 1)",
                                        modifier = Modifier.weight(1f),
                                    )
                                    MaxInputField(
                                        value = tagsDraft,
                                        onValueChange = { tagsDraft = it },
                                        label = "Tags (e.g. Hindi, 4K)",
                                        modifier = Modifier.weight(1f),
                                    )
                                    MaxPrimaryButton(
                                        text = "Save",
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    adminClient.upsertOmniSourceOverride(
                                                        config = config,
                                                        sourceKey = sourceKey,
                                                        repoUrl = repoInspectUrl,
                                                        displayAlias = aliasDraft,
                                                        tags = tagsDraft,
                                                        iconUrl = plugin.iconUrl,
                                                        enabled = isAllowed,
                                                    )
                                                }.onSuccess {
                                                    onStatus("Saved override for $sourceKey.", false)
                                                    loadGlobalOverrides()
                                                }.onFailure {
                                                    onStatus("Save failed: ${it.message}", true)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.outline, modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "Manual Override / Saved Global Rules",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaxInputField(
                            value = manualSourceKey,
                            onValueChange = { manualSourceKey = it },
                            label = "Source Key / ID",
                            modifier = Modifier.weight(1f),
                        )
                        MaxInputField(
                            value = manualAlias,
                            onValueChange = { manualAlias = it },
                            label = "Alias",
                            modifier = Modifier.weight(1f),
                        )
                        MaxInputField(
                            value = manualTags,
                            onValueChange = { manualTags = it },
                            label = "Tags",
                            modifier = Modifier.weight(1f),
                        )
                        MaxInputField(
                            value = manualIconUrl,
                            onValueChange = { manualIconUrl = it },
                            label = "Icon URL",
                            modifier = Modifier.weight(1f),
                        )
                        MaxPrimaryButton(
                            text = "Save",
                            enabled = manualSourceKey.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        adminClient.upsertOmniSourceOverride(
                                            config = config,
                                            sourceKey = manualSourceKey,
                                            repoUrl = repoInspectUrl.takeIf { it.isNotBlank() },
                                            displayAlias = manualAlias,
                                            tags = manualTags,
                                            iconUrl = manualIconUrl,
                                            enabled = true,
                                        )
                                    }.onSuccess {
                                        manualSourceKey = ""
                                        manualAlias = ""
                                        manualTags = ""
                                        manualIconUrl = ""
                                        onStatus("Saved manual Omni override.", false)
                                        loadGlobalOverrides()
                                    }.onFailure {
                                        onStatus("Failed to save override: ${it.message}", true)
                                    }
                                }
                            },
                        )
                    }

                    val savedRules = omniOverrides.filter { it.sourceKey != "__global_display_mode__" }
                    if (savedRules.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        savedRules.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = palette.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${row.sourceKey} -> ${row.displayAlias?.ifBlank { "(no alias)" } ?: "(no alias)"}",
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    val meta = buildString {
                                        if (!row.tags.isNullOrBlank()) append("Tags: ${row.tags}  ")
                                        if (!row.repoUrl.isNullOrBlank()) append("Repo: ${row.repoUrl.take(40)}")
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            color = palette.textMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = row.enabled,
                                        onCheckedChange = { checked ->
                                            scope.launch {
                                                runCatching {
                                                    adminClient.toggleOmniSourceEnabled(config, row.sourceKey, checked)
                                                }.onSuccess {
                                                    loadGlobalOverrides()
                                                }.onFailure {
                                                    onStatus("Failed to toggle ${row.sourceKey}: ${it.message}", true)
                                                }
                                            }
                                        },
                                    )
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    adminClient.deleteOmniSourceOverride(config, row.sourceKey)
                                                }.onSuccess {
                                                    loadGlobalOverrides()
                                                }.onFailure {
                                                    onStatus("Failed to delete ${row.sourceKey}: ${it.message}", true)
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.red)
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

@Composable
private fun BillingCatalogScreen(config: DashboardConfig) {
    val palette = LocalMaxPalette.current
    MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text(
                text = "Plans & Razorpay Integration",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cloud profile management tiers & automated Razorpay webhook.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
            )
        }

        items(PLAN_PRESETS) { preset ->
            MaxSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${preset.title} (${preset.code})",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxInfoBadge(
                            text = preset.priceLabel,
                            containerColor = palette.focusBackground,
                            contentColor = palette.accent,
                        )
                        MaxInfoBadge(text = "${preset.maxProfiles} profiles")
                    }
                }
            }
        }

        item {
            MaxSectionLabel("RAZORPAY WEBHOOK ENDPOINT")
            MaxSurfaceCard {
                val webhookUrl = "${config.supabaseUrl.trimEnd('/')}/functions/v1/razorpay-webhook"
                Text(
                    text = "Webhook URL: $webhookUrl",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.green,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Pass Razorpay notes: user_id=<uuid>, plan_code=base_29|plus_39|family_59, allow_custom_addons=true|false, allow_custom_plugins=true|false",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    activePalette: MaxPalette,
    currentVersion: String,
    availableRelease: GitHubReleaseDto?,
    checkingUpdate: Boolean,
    installingUpdate: Boolean,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onSelectPalette: (MaxPalette) -> Unit,
    onConfigSaved: (DashboardConfig) -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()
    var supabaseUrl by remember { mutableStateOf(config.supabaseUrl) }
    var serviceRoleKey by remember { mutableStateOf(config.serviceRoleKey) }
    var testing by remember { mutableStateOf(false) }

    MaxScrollableColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Configure your Supabase admin connection and dashboard appearance.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
            )
        }

        item {
            MaxSectionLabel("THEME ACCENT")
            MaxSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MaxPalettes.all.forEach { option ->
                        val selected = option.name == activePalette.name
                        Surface(
                            onClick = { onSelectPalette(option) },
                            color = if (selected) palette.focusBackground else palette.card,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) option.accent else palette.outline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(option.accent, CircleShape),
                                )
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            MaxSectionLabel("SUPABASE CONNECTION")
            MaxSurfaceCard {
                MaxInputField(
                    value = supabaseUrl,
                    onValueChange = { supabaseUrl = it },
                    label = "Supabase Project URL",
                    placeholder = "https://ypdlhmvuotptyjiredjl.supabase.co",
                )
                Spacer(modifier = Modifier.height(12.dp))
                MaxInputField(
                    value = serviceRoleKey,
                    onValueChange = { serviceRoleKey = it },
                    label = "Supabase Service Role Key (stored locally only)",
                    placeholder = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(modifier = Modifier.height(16.dp))
                MaxPrimaryButton(
                    text = if (testing) "Testing..." else "Test & Save Connection",
                    enabled = !testing && supabaseUrl.isNotBlank() && serviceRoleKey.isNotBlank(),
                    onClick = {
                        val candidate = config.copy(
                            supabaseUrl = supabaseUrl.trim(),
                            serviceRoleKey = serviceRoleKey.trim(),
                        )
                        testing = true
                        scope.launch {
                            adminClient.testConnection(candidate)
                                .onSuccess {
                                    testing = false
                                    onConfigSaved(candidate)
                                    onStatus("Connected and saved configuration locally.", false)
                                }
                                .onFailure {
                                    testing = false
                                    onStatus("Connection failed: ${it.message}", true)
                                }
                        }
                    },
                )
            }
        }

        item {
            MaxSectionLabel("MAXSTREAM SELF-HOST CAPABILITIES")
            var serverConfig by remember { mutableStateOf(MaxStreamServerConfigRow()) }
            var savingServerConfig by remember { mutableStateOf(false) }
            LaunchedEffect(config.serviceRoleKey) {
                if (config.serviceRoleKey.isNotBlank()) {
                    runCatching { adminClient.getMaxStreamServerConfig(config) }
                        .onSuccess { serverConfig = it }
                }
            }
            MaxSurfaceCard {
                MaxInputField(
                    value = serverConfig.defaultCatalogUrl,
                    onValueChange = { serverConfig = serverConfig.copy(defaultCatalogUrl = it) },
                    label = "Default Catalog URL (MaxStream)",
                    placeholder = "https://v3-cinemeta.strem.io/manifest.json",
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Watch Party Enabled", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = serverConfig.watchPartyEnabled,
                        onCheckedChange = { serverConfig = serverConfig.copy(watchPartyEnabled = it) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Collections Sync Enabled", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = serverConfig.collectionsSyncEnabled,
                        onCheckedChange = { serverConfig = serverConfig.copy(collectionsSyncEnabled = it) },
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                MaxPrimaryButton(
                    text = if (savingServerConfig) "Saving..." else "Save Server Capabilities",
                    enabled = !savingServerConfig && config.serviceRoleKey.isNotBlank(),
                    onClick = {
                        savingServerConfig = true
                        scope.launch {
                            runCatching { adminClient.saveMaxStreamServerConfig(config, serverConfig) }
                                .onSuccess {
                                    savingServerConfig = false
                                    onStatus("Saved MaxStream server capabilities to Supabase.", false)
                                }
                                .onFailure { err ->
                                    savingServerConfig = false
                                    onStatus("Failed to save capabilities: ${err.message}", true)
                                }
                        }
                    },
                )
            }
        }

        item {
            MaxSectionLabel("APP UPDATES")
            MaxSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (availableRelease != null) {
                                "Update Available: ${availableRelease.tagName}"
                            } else {
                                "Current Version: v$currentVersion"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (availableRelease != null) palette.accent else palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (availableRelease != null) {
                                "A new MaxStream Dashboard MSI release is ready to install."
                            } else {
                                "Check GitHub Releases for newer MaxStream Dashboard builds."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MaxSecondaryButton(
                            text = if (checkingUpdate) "Checking..." else "Check for Updates",
                            enabled = !checkingUpdate && !installingUpdate,
                            onClick = onCheckUpdate,
                        )
                        if (availableRelease != null) {
                            MaxPrimaryButton(
                                text = if (installingUpdate) "Downloading..." else "Install ${availableRelease.tagName}",
                                enabled = !installingUpdate,
                                onClick = onInstallUpdate,
                            )
                        }
                    }
                }
            }
        }
    }
}
