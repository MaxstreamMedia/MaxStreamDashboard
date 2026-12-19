package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxstream.dashboard.data.AdminAuthUser
import com.maxstream.dashboard.data.DashboardConfig
import com.maxstream.dashboard.data.MaxStreamServerConfigRow
import com.maxstream.dashboard.data.SupabaseAdminClient
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private enum class SupabaseControlTab(val label: String) {
    SERVER_CONFIG("Server & Feature Flags"),
    AUTH_ADMIN("Auth & Accounts"),
    COLLECTIONS("Collections Template"),
    TABLE_INSPECTOR("Raw Table Inspector"),
}

private val MANAGED_SUPABASE_TABLES = listOf(
    "user_entitlements" to "user_id",
    "profiles" to "id",
    "addons" to "id",
    "plugins" to "id",
    "plan_addons" to "id",
    "plan_plugins" to "id",
    "omni_source_overrides" to "source_key",
    "collections" to "user_id",
    "library_items" to "content_id",
    "watch_progress" to "progress_key",
    "watched_items" to "content_id",
    "tv_login_sessions" to "code",
    "maxstream_server_config" to "id",
)

@Composable
fun SupabaseControlScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    onRefreshAll: () -> Unit,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(SupabaseControlTab.SERVER_CONFIG) }

    // Server Config state
    var serverConfig by remember { mutableStateOf(MaxStreamServerConfigRow()) }
    var loadingConfig by remember { mutableStateOf(false) }

    // Auth Admin state
    var newEmail by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var resetTargetUser by remember { mutableStateOf<AdminAuthUser?>(null) }
    var resetPasswordText by remember { mutableStateOf("") }

    // Collections Template state
    var collectionsJson by remember { mutableStateOf("[]") }
    var loadingCollections by remember { mutableStateOf(false) }

    // Table Inspector state
    var selectedTable by remember { mutableStateOf(MANAGED_SUPABASE_TABLES.first()) }
    var tableRows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loadingTable by remember { mutableStateOf(false) }
    var tableFilter by remember { mutableStateOf("") }

    fun loadServerConfig() {
        if (config.serviceRoleKey.isBlank()) return
        scope.launch {
            loadingConfig = true
            runCatching { adminClient.getMaxStreamServerConfig(config) }
                .onSuccess { serverConfig = it }
                .onFailure { onStatus("Failed to load server config: ${it.message}", true) }
            loadingConfig = false
        }
    }

    fun loadCollectionsTemplate() {
        if (config.serviceRoleKey.isBlank()) return
        scope.launch {
            loadingCollections = true
            runCatching { adminClient.getDefaultCollectionsJson(config) }
                .onSuccess { collectionsJson = it }
                .onFailure { onStatus("Failed to load default collections: ${it.message}", true) }
            loadingCollections = false
        }
    }

    fun loadTable(tablePair: Pair<String, String>) {
        if (config.serviceRoleKey.isBlank()) return
        scope.launch {
            loadingTable = true
            runCatching { adminClient.queryRawTable(config, tablePair.first, limit = 80) }
                .onSuccess { tableRows = it }
                .onFailure {
                    tableRows = emptyList()
                    onStatus("Failed to query ${tablePair.first}: ${it.message}", true)
                }
            loadingTable = false
        }
    }

    LaunchedEffect(activeTab, config.supabaseUrl, config.serviceRoleKey) {
        when (activeTab) {
            SupabaseControlTab.SERVER_CONFIG -> loadServerConfig()
            SupabaseControlTab.COLLECTIONS -> loadCollectionsTemplate()
            SupabaseControlTab.TABLE_INSPECTOR -> loadTable(selectedTable)
            SupabaseControlTab.AUTH_ADMIN -> Unit
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Supabase Control Center",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Full administrative control over Auth, Server Config, Collections, and live Supabase tables.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            }
            MaxPrimaryButton(
                text = "Sync All",
                onClick = {
                    onRefreshAll()
                    when (activeTab) {
                        SupabaseControlTab.SERVER_CONFIG -> loadServerConfig()
                        SupabaseControlTab.COLLECTIONS -> loadCollectionsTemplate()
                        SupabaseControlTab.TABLE_INSPECTOR -> loadTable(selectedTable)
                        SupabaseControlTab.AUTH_ADMIN -> Unit
                    }
                },
            )
        }

        MaxScrollableRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SupabaseControlTab.entries) { tab ->
                val selected = activeTab == tab
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accent else palette.card,
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                    modifier = Modifier.clickable { activeTab = tab },
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) palette.onAccent else palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        when (activeTab) {
            SupabaseControlTab.SERVER_CONFIG -> {
                MaxScrollableColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "Global App Capabilities (maxstream_server_config)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                )
                                OutlinedTextField(
                                    value = serverConfig.brandName,
                                    onValueChange = { serverConfig = serverConfig.copy(brandName = it) },
                                    label = { Text("Brand Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = serverConfig.defaultCatalogUrl,
                                    onValueChange = { serverConfig = serverConfig.copy(defaultCatalogUrl = it) },
                                    label = { Text("Default Catalog Addon URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Email + Password Auth Enabled", color = palette.textPrimary)
                                    Switch(
                                        checked = serverConfig.emailPasswordAuth,
                                        onCheckedChange = { serverConfig = serverConfig.copy(emailPasswordAuth = it) },
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Watch Party Sync Enabled", color = palette.textPrimary)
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
                                    Text("Collections Sync Enabled", color = palette.textPrimary)
                                    Switch(
                                        checked = serverConfig.collectionsSyncEnabled,
                                        onCheckedChange = { serverConfig = serverConfig.copy(collectionsSyncEnabled = it) },
                                    )
                                }
                                MaxPrimaryButton(
                                    text = if (loadingConfig) "Saving..." else "Save Server Config",
                                    enabled = !loadingConfig,
                                    onClick = {
                                        scope.launch {
                                            loadingConfig = true
                                            runCatching { adminClient.saveMaxStreamServerConfig(config, serverConfig) }
                                                .onSuccess { onStatus("Saved maxstream_server_config to Supabase.", false) }
                                                .onFailure { onStatus("Save failed: ${it.message}", true) }
                                            loadingConfig = false
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            SupabaseControlTab.AUTH_ADMIN -> {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Create Pre-Confirmed User Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = newEmail,
                                    onValueChange = { newEmail = it },
                                    label = { Text("Email") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = newPassword,
                                    onValueChange = { newPassword = it },
                                    label = { Text("Password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                MaxPrimaryButton(
                                    text = "Create User",
                                    enabled = newEmail.isNotBlank() && newPassword.length >= 6,
                                    onClick = {
                                        scope.launch {
                                            adminClient.createUserAccount(config, newEmail, newPassword)
                                                .onSuccess {
                                                    newEmail = ""
                                                    newPassword = ""
                                                    onStatus("Created user ${it.email}", false)
                                                    onRefreshAll()
                                                }
                                                .onFailure { onStatus("Create user failed: ${it.message}", true) }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    resetTargetUser?.let { target ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = resetPasswordText,
                                    onValueChange = { resetPasswordText = it },
                                    label = { Text("New password for ${target.email}") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                MaxPrimaryButton(
                                    text = "Apply Password",
                                    enabled = resetPasswordText.length >= 6,
                                    onClick = {
                                        scope.launch {
                                            adminClient.resetUserPassword(config, target.id, resetPasswordText)
                                                .onSuccess {
                                                    resetTargetUser = null
                                                    resetPasswordText = ""
                                                    onStatus("Password updated for ${target.email}", false)
                                                }
                                                .onFailure { onStatus("Password reset failed: ${it.message}", true) }
                                        }
                                    },
                                )
                                MaxSecondaryButton(
                                    text = "Cancel",
                                    onClick = {
                                        resetTargetUser = null
                                        resetPasswordText = ""
                                    },
                                )
                            }
                        }
                    }

                    MaxScrollableColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(users, key = { it.id }) { user ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.email ?: user.id,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = "ID: ${user.id} • Last sign-in: ${user.lastSignInAt ?: "Never"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MaxSecondaryButton(
                                            text = "Reset Password",
                                            onClick = { resetTargetUser = user },
                                        )
                                        MaxSecondaryButton(
                                            text = "Delete",
                                            onClick = {
                                                scope.launch {
                                                    adminClient.deleteUserAccount(config, user.id)
                                                        .onSuccess {
                                                            onStatus("Deleted account ${user.email ?: user.id}", false)
                                                            onRefreshAll()
                                                        }
                                                        .onFailure { onStatus("Delete failed: ${it.message}", true) }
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

            SupabaseControlTab.COLLECTIONS -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp).fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Default Collections Template (default_collections_template)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MaxSecondaryButton(
                                    text = "Save Template",
                                    enabled = !loadingCollections,
                                    onClick = {
                                        scope.launch {
                                            loadingCollections = true
                                            runCatching { adminClient.saveDefaultCollectionsJson(config, collectionsJson) }
                                                .onSuccess { onStatus("Saved default collections template.", false) }
                                                .onFailure { onStatus("Save failed: ${it.message}", true) }
                                            loadingCollections = false
                                        }
                                    },
                                )
                                MaxPrimaryButton(
                                    text = "Push to All Users",
                                    enabled = !loadingCollections && users.isNotEmpty(),
                                    onClick = {
                                        scope.launch {
                                            loadingCollections = true
                                            var count = 0
                                            users.forEach { u ->
                                                runCatching { adminClient.pushDefaultCollectionsToUser(config, u.id, 1) }
                                                    .onSuccess { count++ }
                                            }
                                            onStatus("Pushed default collections to $count/${users.size} users.", false)
                                            loadingCollections = false
                                        }
                                    },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = collectionsJson,
                            onValueChange = { collectionsJson = it },
                            label = { Text("collections_json") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
                }
            }

            SupabaseControlTab.TABLE_INSPECTOR -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MaxScrollableRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MANAGED_SUPABASE_TABLES) { tablePair ->
                            val selected = selectedTable == tablePair
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) palette.accent else palette.card,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                                modifier = Modifier.clickable {
                                    selectedTable = tablePair
                                    loadTable(tablePair)
                                },
                            ) {
                                Text(
                                    text = tablePair.first,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = tableFilter,
                            onValueChange = { tableFilter = it },
                            label = { Text("Filter rows in ${selectedTable.first}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        MaxPrimaryButton(
                            text = if (loadingTable) "Loading..." else "Reload",
                            enabled = !loadingTable,
                            onClick = { loadTable(selectedTable) },
                        )
                    }

                    if (loadingTable) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    } else {
                        val filteredRows = remember(tableRows, tableFilter) {
                            val q = tableFilter.trim()
                            if (q.isBlank()) tableRows
                            else tableRows.filter { it.toString().contains(q, ignoreCase = true) }
                        }
                        MaxScrollableColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filteredRows) { row ->
                                val pkCol = selectedTable.second
                                val pkVal = row[pkCol]?.jsonPrimitive?.contentOrNull
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.card,
                                    border = BorderStroke(1.dp, palette.outline),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = row.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = palette.textPrimary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (!pkVal.isNullOrBlank()) {
                                            Spacer(Modifier.width(10.dp))
                                            MaxSecondaryButton(
                                                text = "Delete",
                                                onClick = {
                                                    scope.launch {
                                                        runCatching {
                                                            adminClient.deleteRawTableRow(config, selectedTable.first, pkCol, pkVal)
                                                        }.onSuccess {
                                                            onStatus("Deleted $pkCol=$pkVal from ${selectedTable.first}", false)
                                                            loadTable(selectedTable)
                                                        }.onFailure {
                                                            onStatus("Delete failed: ${it.message}", true)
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
            }
        }
    }
}
