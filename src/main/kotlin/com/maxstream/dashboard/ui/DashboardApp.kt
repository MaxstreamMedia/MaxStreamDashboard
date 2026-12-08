package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxstream.dashboard.data.AdminAuthUser
import com.maxstream.dashboard.data.DashboardConfig
import com.maxstream.dashboard.data.DashboardConfigStore
import com.maxstream.dashboard.data.ManagedAddonRow
import com.maxstream.dashboard.data.ManagedPluginRow
import com.maxstream.dashboard.data.ManagedProfileRow
import com.maxstream.dashboard.data.PLAN_PRESETS
import com.maxstream.dashboard.data.SupabaseAdminClient
import com.maxstream.dashboard.data.UserEntitlementRow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class DashboardSection(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard),
    USERS("Users & Plans", Icons.Rounded.Group),
    PROFILES("Profiles & Addons", Icons.Rounded.Extension),
    BILLING("Plans & Razorpay", Icons.Rounded.CreditCard),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

@Composable
fun DashboardApp() {
    val adminClient = remember { SupabaseAdminClient() }
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(DashboardConfigStore.load()) }
    var activeSection by remember {
        mutableStateOf(
            if (config.serviceRoleKey.isBlank()) DashboardSection.SETTINGS else DashboardSection.OVERVIEW,
        )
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
                showStatus("Synced ${users.size} users and ${entitlementsByUser.size} entitlements.")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (config.serviceRoleKey.isNotBlank()) {
            refreshAll()
        }
    }

    MaxStreamTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaxStreamColors.Background),
        ) {
            DashboardSidebar(
                activeSection = activeSection,
                isConnected = config.serviceRoleKey.isNotBlank() && users.isNotEmpty(),
                isLoading = isLoading,
                onSelectSection = { activeSection = it },
                onRefresh = ::refreshAll,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(24.dp),
            ) {
                statusBanner?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        color = if (isErrorBanner) MaxStreamColors.RedBg else MaxStreamColors.GreenBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isErrorBanner) MaxStreamColors.Red.copy(alpha = 0.5f) else MaxStreamColors.Green.copy(alpha = 0.5f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = msg,
                                color = if (isErrorBanner) MaxStreamColors.Red else MaxStreamColors.Green,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Dismiss",
                                color = MaxStreamColors.TextSecondary,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.clickable { statusBanner = null }.padding(start = 12.dp),
                            )
                        }
                    }
                }

                when (activeSection) {
                    DashboardSection.OVERVIEW -> OverviewScreen(
                        users = users,
                        entitlements = entitlementsByUser,
                        onNavigate = { activeSection = it },
                        onRefresh = ::refreshAll,
                    )
                    DashboardSection.USERS -> UsersAndPlansScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        entitlements = entitlementsByUser,
                        onRefresh = ::refreshAll,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.PROFILES -> ProfilesAndAddonsScreen(
                        config = config,
                        adminClient = adminClient,
                        users = users,
                        onStatus = ::showStatus,
                    )
                    DashboardSection.BILLING -> BillingCatalogScreen(config = config)
                    DashboardSection.SETTINGS -> SettingsScreen(
                        config = config,
                        adminClient = adminClient,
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
    onSelectSection: (DashboardSection) -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
            .background(MaxStreamColors.BackgroundElevated)
            .padding(18.dp),
    ) {
        Text(
            text = "MaxStream",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaxStreamColors.TextPrimary,
        )
        Text(
            text = "Operations Dashboard",
            style = MaterialTheme.typography.bodySmall,
            color = MaxStreamColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(14.dp))
        MaxInfoBadge(
            text = if (isConnected) "Connected to Supabase" else "Not Connected",
            containerColor = if (isConnected) MaxStreamColors.GreenBg else MaxStreamColors.GoldBg,
            contentColor = if (isConnected) MaxStreamColors.Green else MaxStreamColors.Gold,
        )
        Spacer(modifier = Modifier.height(22.dp))
        HorizontalDivider(color = MaxStreamColors.Border)
        Spacer(modifier = Modifier.height(14.dp))

        DashboardSection.entries.forEach { section ->
            val selected = section == activeSection
            Surface(
                onClick = { onSelectSection(section) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                color = if (selected) MaxStreamColors.PrimaryContainer else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = section.label,
                        tint = if (selected) MaxStreamColors.Primary else MaxStreamColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) MaxStreamColors.TextPrimary else MaxStreamColors.TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        MaxSecondaryButton(
            text = if (isLoading) "Syncing..." else "Sync Now",
            onClick = onRefresh,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun OverviewScreen(
    users: List<AdminAuthUser>,
    entitlements: Map<String, UserEntitlementRow>,
    onNavigate: (DashboardSection) -> Unit,
    onRefresh: () -> Unit,
) {
    val activeCount = entitlements.values.count { it.status == "active" }
    val customCount = entitlements.values.count { it.status == "active" && (it.allowCustomAddons || it.allowCustomPlugins) }
    val totalSlots = entitlements.values.filter { it.status == "active" }.sumOf { it.maxProfiles }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Overview",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaxStreamColors.TextPrimary,
                    )
                    Text(
                        text = "Manage MaxStream users, subscriptions, profiles, and managed addons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaxStreamColors.TextSecondary,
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
                    subtitle = "Registered Supabase users",
                    accent = MaxStreamColors.Primary,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "Active Paid Plans",
                    value = activeCount.toString(),
                    subtitle = "Active entitlements",
                    accent = MaxStreamColors.Green,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "BYOC / Custom Allowed",
                    value = customCount.toString(),
                    subtitle = "Custom addon/plugin enabled",
                    accent = MaxStreamColors.Gold,
                    modifier = Modifier.weight(1f),
                )
                MaxStatCard(
                    title = "Allocated Profiles",
                    value = totalSlots.toString(),
                    subtitle = "Across active plans",
                    accent = MaxStreamColors.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            MaxSectionLabel("Quick Actions")
            MaxSurfaceCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MaxPrimaryButton(
                        text = "Manage Users & Plans",
                        onClick = { onNavigate(DashboardSection.USERS) },
                    )
                    MaxSecondaryButton(
                        text = "Push Addons to Profiles",
                        onClick = { onNavigate(DashboardSection.PROFILES) },
                    )
                    MaxSecondaryButton(
                        text = "Razorpay & Plan Tiers",
                        onClick = { onNavigate(DashboardSection.BILLING) },
                    )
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
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaxStreamColors.TextPrimary,
            )
            MaxPrimaryButton(text = "+ Create User", onClick = { showCreateDialog = true })
        }

        Spacer(modifier = Modifier.height(12.dp))
        MaxInputField(
            value = search,
            onValueChange = { search = it },
            label = "Search users",
            placeholder = "Filter by email or user UUID...",
        )
        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaxStreamColors.TextPrimary,
                            )
                            Text(
                                text = user.id,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaxStreamColors.TextSecondary,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MaxInfoBadge(
                                text = ent?.planCode ?: "free",
                                containerColor = if (isActive) MaxStreamColors.PrimaryContainer else MaxStreamColors.BackgroundCard,
                                contentColor = if (isActive) MaxStreamColors.Primary else MaxStreamColors.TextSecondary,
                            )
                            MaxInfoBadge(
                                text = "${ent?.maxProfiles ?: 1} profiles",
                            )
                            MaxInfoBadge(
                                text = if (ent?.allowCustomAddons == true) "BYOC ON" else "LOCKED",
                                containerColor = if (ent?.allowCustomAddons == true) MaxStreamColors.GreenBg else MaxStreamColors.GoldBg,
                                contentColor = if (ent?.allowCustomAddons == true) MaxStreamColors.Green else MaxStreamColors.Gold,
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
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaxStreamColors.Red)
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
        containerColor = MaxStreamColors.BackgroundElevated,
        title = {
            Text("Edit Plan: ${user.email ?: user.id}", color = MaxStreamColors.TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Preset", style = MaterialTheme.typography.labelMedium, color = MaxStreamColors.TextSecondary)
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
                            color = if (selected) MaxStreamColors.Primary else MaxStreamColors.BackgroundCard,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = preset.code,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = Color.White,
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
                    Text("Subscription Active", color = MaxStreamColors.TextPrimary)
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
                    Text("Max Profiles: $maxProfiles", color = MaxStreamColors.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxSecondaryButton(text = "-", onClick = { if (maxProfiles > 1) maxProfiles-- })
                        MaxSecondaryButton(text = "+", onClick = { if (maxProfiles < 6) maxProfiles++ })
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowCustomAddons, onCheckedChange = { allowCustomAddons = it })
                    Text("Allow Custom Addons (BYOC)", color = MaxStreamColors.TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowCustomPlugins, onCheckedChange = { allowCustomPlugins = it })
                    Text("Allow Custom Extensions (.cs3 / JS)", color = MaxStreamColors.TextPrimary)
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
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaxStreamColors.BackgroundElevated,
        title = { Text("Create MaxStream Account", color = MaxStreamColors.TextPrimary) },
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
    onStatus: (String, Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedUser by remember { mutableStateOf<AdminAuthUser?>(users.firstOrNull()) }
    var profiles by remember { mutableStateOf<List<ManagedProfileRow>>(emptyList()) }
    var selectedProfileIndex by remember { mutableStateOf(1) }
    var addons by remember { mutableStateOf<List<ManagedAddonRow>>(emptyList()) }
    var plugins by remember { mutableStateOf<List<ManagedPluginRow>>(emptyList()) }
    var newAddonUrl by remember { mutableStateOf("") }
    var newPluginUrl by remember { mutableStateOf("") }
    var loadingDetails by remember { mutableStateOf(false) }

    fun loadUserDetails(user: AdminAuthUser?, profileId: Int = selectedProfileIndex) {
        if (user == null) return
        scope.launch {
            loadingDetails = true
            adminClient.listProfiles(config, user.id).onSuccess { list ->
                profiles = list
                if (list.isNotEmpty() && list.none { it.profileIndex == profileId }) {
                    selectedProfileIndex = list.first().profileIndex
                }
            }
            adminClient.listAddons(config, user.id, selectedProfileIndex).onSuccess { addons = it }
            adminClient.listPlugins(config, user.id, selectedProfileIndex).onSuccess { plugins = it }
            loadingDetails = false
        }
    }

    LaunchedEffect(selectedUser?.id, selectedProfileIndex) {
        loadUserDetails(selectedUser, selectedProfileIndex)
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Left: user list
        Column(modifier = Modifier.width(280.dp).fillMaxHeight()) {
            MaxSectionLabel("Select Account")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(users, key = { it.id }) { user ->
                    val selected = user.id == selectedUser?.id
                    Surface(
                        onClick = { selectedUser = user },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (selected) MaxStreamColors.PrimaryContainer else MaxStreamColors.BackgroundElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) MaxStreamColors.Primary else MaxStreamColors.Border),
                    ) {
                        Text(
                            text = user.email ?: user.id,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp),
                            color = MaxStreamColors.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // Right: profiles, addons, plugins
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedUser?.email ?: "Select a user",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaxStreamColors.TextPrimary,
                    )
                    if (loadingDetails) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            }

            item {
                MaxSectionLabel("Profiles (${profiles.size})")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { profile ->
                        val active = profile.profileIndex == selectedProfileIndex
                        Surface(
                            onClick = { selectedProfileIndex = profile.profileIndex },
                            color = if (active) MaxStreamColors.Primary else MaxStreamColors.BackgroundCard,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "#${profile.profileIndex} ${profile.name}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            item {
                MaxSectionLabel("Managed Addons (${addons.size})")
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
                    Spacer(modifier = Modifier.height(10.dp))
                    addons.forEach { addon ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = addon.url,
                                color = MaxStreamColors.TextPrimary,
                                style = MaterialTheme.typography.bodySmall,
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
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = MaxStreamColors.Red)
                                }
                            }
                        }
                    }
                }
            }

            item {
                MaxSectionLabel("Managed Extensions / Repos (${plugins.size})")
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
                    Spacer(modifier = Modifier.height(10.dp))
                    plugins.forEach { plugin ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = plugin.url,
                                color = MaxStreamColors.TextPrimary,
                                style = MaterialTheme.typography.bodySmall,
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
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = MaxStreamColors.Red)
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
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text(
                text = "Plans & Razorpay Integration",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaxStreamColors.TextPrimary,
            )
            Text(
                text = "GPLv3-compliant cloud profile management plans & automated Razorpay webhook.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaxStreamColors.TextSecondary,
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaxStreamColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaxStreamColors.TextSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxInfoBadge(
                            text = preset.priceLabel,
                            containerColor = MaxStreamColors.PrimaryContainer,
                            contentColor = MaxStreamColors.Primary,
                        )
                        MaxInfoBadge(text = "${preset.maxProfiles} profiles")
                    }
                }
            }
        }

        item {
            MaxSectionLabel("Razorpay Webhook Endpoint")
            MaxSurfaceCard {
                val webhookUrl = "${config.supabaseUrl.trimEnd('/')}/functions/v1/razorpay-webhook"
                Text(
                    text = "Webhook URL: $webhookUrl",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaxStreamColors.Green,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Pass Razorpay notes: user_id=<uuid>, plan_code=base_29|plus_39|family_59, allow_custom_addons=true|false, allow_custom_plugins=true|false",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaxStreamColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    onConfigSaved: (DashboardConfig) -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var supabaseUrl by remember { mutableStateOf(config.supabaseUrl) }
    var serviceRoleKey by remember { mutableStateOf(config.serviceRoleKey) }
    var testing by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Connection Settings",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaxStreamColors.TextPrimary,
        )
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
    }
}
