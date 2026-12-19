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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maxstream.dashboard.data.AdminAuthUser
import com.maxstream.dashboard.data.DashboardConfig
import com.maxstream.dashboard.data.SupabaseAdminClient
import com.maxstream.dashboard.data.UserEntitlementRow
import com.maxstream.dashboard.data.UserLibraryItemRow
import com.maxstream.dashboard.data.UserWatchProgressRow
import com.maxstream.dashboard.data.UserWatchedItemRow
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class ActivitySubTab(val label: String) {
    WATCHING("Currently Watching"),
    WATCHLIST("Saved Watchlist / Likes"),
    COMPLETED("Completed History"),
}

@Composable
fun WatchlistActivityScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    entitlementsByUser: Map<String, UserEntitlementRow>,
    onNotify: (String) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()

    var selectedUserId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(ActivitySubTab.WATCHING) }
    var isLoading by remember { mutableStateOf(false) }

    var libraryItems by remember { mutableStateOf<List<UserLibraryItemRow>>(emptyList()) }
    var watchProgress by remember { mutableStateOf<List<UserWatchProgressRow>>(emptyList()) }
    var watchedItems by remember { mutableStateOf<List<UserWatchedItemRow>>(emptyList()) }

    val usersById = remember(users) { users.associateBy { it.id } }

    fun reload(targetUserId: String?) {
        if (config.serviceRoleKey.isBlank()) return
        scope.launch {
            isLoading = true
            runCatching {
                val libDeferred = async { adminClient.listUserLibraryItems(config, targetUserId, limit = 150) }
                val progDeferred = async { adminClient.listUserWatchProgress(config, targetUserId, limit = 150) }
                val watchedDeferred = async { adminClient.listUserWatchedItems(config, targetUserId, limit = 150) }
                libraryItems = libDeferred.await()
                watchProgress = progDeferred.await()
                watchedItems = watchedDeferred.await()
            }.onFailure { error ->
                onNotify("Failed to load user activity: ${error.message}")
            }
            isLoading = false
        }
    }

    LaunchedEffect(config.supabaseUrl, config.serviceRoleKey, selectedUserId) {
        reload(selectedUserId)
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredProgress = remember(watchProgress, normalizedQuery, usersById) {
        if (normalizedQuery.isBlank()) watchProgress
        else watchProgress.filter { row ->
            val email = usersById[row.userId]?.email.orEmpty()
            (row.title ?: row.contentId).contains(normalizedQuery, ignoreCase = true) ||
                email.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val filteredLibrary = remember(libraryItems, normalizedQuery, usersById) {
        if (normalizedQuery.isBlank()) libraryItems
        else libraryItems.filter { row ->
            val email = usersById[row.userId]?.email.orEmpty()
            row.name.contains(normalizedQuery, ignoreCase = true) ||
                row.contentId.contains(normalizedQuery, ignoreCase = true) ||
                email.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val filteredWatched = remember(watchedItems, normalizedQuery, usersById) {
        if (normalizedQuery.isBlank()) watchedItems
        else watchedItems.filter { row ->
            val email = usersById[row.userId]?.email.orEmpty()
            row.contentId.contains(normalizedQuery, ignoreCase = true) ||
                email.contains(normalizedQuery, ignoreCase = true)
        }
    }

    val selectedEntitlement = selectedUserId?.let { entitlementsByUser[it] }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Watchlist & Viewing Activity",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (selectedUserId == null) {
                        "Live poster feed across all users — drag or scroll to inspect what customers watch & save."
                    } else {
                        val userEmail = usersById[selectedUserId]?.email ?: selectedUserId.orEmpty()
                        val plan = selectedEntitlement?.planCode ?: "free"
                        "Inspecting $userEmail • Plan: $plan (${selectedEntitlement?.status ?: "active"})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            }
            MaxPrimaryButton(
                text = if (isLoading) "Refreshing..." else "Refresh Feed",
                enabled = !isLoading,
                onClick = { reload(selectedUserId) },
            )
        }

        // KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ActivityKpiCard(
                title = "In Progress",
                value = filteredProgress.size.toString(),
                subtitle = "Active resume items",
                modifier = Modifier.weight(1f),
            )
            ActivityKpiCard(
                title = "Saved Watchlist",
                value = filteredLibrary.size.toString(),
                subtitle = "Liked / Library titles",
                modifier = Modifier.weight(1f),
            )
            ActivityKpiCard(
                title = "Completed",
                value = filteredWatched.size.toString(),
                subtitle = "Finished episodes/movies",
                modifier = Modifier.weight(1f),
            )
            ActivityKpiCard(
                title = "Active Viewers",
                value = (filteredProgress.map { it.userId } + filteredLibrary.map { it.userId }).distinct().size.toString(),
                subtitle = "Distinct users in feed",
                modifier = Modifier.weight(1f),
            )
        }

        // User Filter Chips (touch + horizontal scrollbar)
        MaxScrollableRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                UserFilterPill(
                    label = "All Users (${users.size})",
                    selected = selectedUserId == null,
                    onClick = { selectedUserId = null },
                )
            }
            items(users, key = { it.id }) { user ->
                val plan = entitlementsByUser[user.id]?.planCode ?: "free"
                UserFilterPill(
                    label = "${user.email ?: user.id.take(8)} • $plan",
                    selected = selectedUserId == user.id,
                    onClick = { selectedUserId = user.id },
                )
            }
        }

        // Search + Subtabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by title, IMDb/TMDb ID, or user email") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivitySubTab.entries.forEach { tab ->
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
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
        } else {
            when (activeTab) {
                ActivitySubTab.WATCHING -> {
                    if (filteredProgress.isEmpty()) {
                        EmptyActivityCard("No active playback progress found.")
                    } else {
                        MaxScrollableGrid(
                            columns = GridCells.Adaptive(minSize = 165.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredProgress) { row ->
                                val pct = if (row.duration > 0L) {
                                    (row.position.toFloat() / row.duration.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                val userLabel = usersById[row.userId]?.email?.substringBefore("@") ?: row.userId.take(8)
                                val epBadge = if (row.season != null && row.episode != null) {
                                    "S${row.season}E${row.episode}"
                                } else {
                                    row.contentType.uppercase()
                                }
                                MaxStreamPosterCard(
                                    contentId = row.contentId,
                                    contentType = row.contentType,
                                    knownTitle = row.title,
                                    subtitle = "$userLabel • ${formatEpochTime(row.lastWatched)}",
                                    badgeTopLeft = epBadge,
                                    progressFraction = pct,
                                )
                            }
                        }
                    }
                }

                ActivitySubTab.WATCHLIST -> {
                    if (filteredLibrary.isEmpty()) {
                        EmptyActivityCard("No saved watchlist items found.")
                    } else {
                        MaxScrollableGrid(
                            columns = GridCells.Adaptive(minSize = 165.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredLibrary) { row ->
                                val userLabel = usersById[row.userId]?.email?.substringBefore("@") ?: row.userId.take(8)
                                MaxStreamPosterCard(
                                    contentId = row.contentId,
                                    contentType = row.contentType,
                                    knownTitle = row.name,
                                    knownPoster = row.poster,
                                    knownRelease = row.releaseInfo,
                                    knownRating = row.imdbRating?.let { String.format("%.1f", it) },
                                    subtitle = "$userLabel • ${formatEpochTime(row.addedAt)}",
                                    badgeTopLeft = row.contentType.uppercase(),
                                )
                            }
                        }
                    }
                }

                ActivitySubTab.COMPLETED -> {
                    if (filteredWatched.isEmpty()) {
                        EmptyActivityCard("No completed watched records found.")
                    } else {
                        MaxScrollableGrid(
                            columns = GridCells.Adaptive(minSize = 165.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredWatched) { row ->
                                val userLabel = usersById[row.userId]?.email?.substringBefore("@") ?: row.userId.take(8)
                                val epBadge = if (row.season != null && row.episode != null) {
                                    "✓ S${row.season}E${row.episode}"
                                } else {
                                    "✓ ${row.contentType.uppercase()}"
                                }
                                MaxStreamPosterCard(
                                    contentId = row.contentId,
                                    contentType = row.contentType,
                                    subtitle = "$userLabel • ${formatEpochTime(row.watchedAt)}",
                                    badgeTopLeft = epBadge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityKpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaxPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.outline),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
    }
}

@Composable
private fun UserFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalMaxPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) palette.accent else palette.card,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.onAccent else palette.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun EmptyActivityCard(message: String) {
    val palette = LocalMaxPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted,
            modifier = Modifier.padding(20.dp),
        )
    }
}

private val activityDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())

private fun formatEpochTime(epoch: Long): String {
    if (epoch <= 0L) return "—"
    val ms = if (epoch < 10_000_000_000L) epoch * 1000L else epoch
    return runCatching { activityDateFormatter.format(Instant.ofEpochMilli(ms)) }.getOrDefault("—")
}
