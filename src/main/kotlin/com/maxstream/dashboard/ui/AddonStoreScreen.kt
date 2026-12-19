package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.maxstream.dashboard.data.AddonStoreRepository
import com.maxstream.dashboard.data.AdminAuthUser
import com.maxstream.dashboard.data.DashboardConfig
import com.maxstream.dashboard.data.ManagedAddonRow
import com.maxstream.dashboard.data.ManagedPluginRow
import com.maxstream.dashboard.data.ManagedProfileRow
import com.maxstream.dashboard.data.PLAN_PRESETS
import com.maxstream.dashboard.data.PlanAddonRow
import com.maxstream.dashboard.data.PlanPluginRow
import com.maxstream.dashboard.data.PlanPreset
import com.maxstream.dashboard.data.StoreCatalogItem
import com.maxstream.dashboard.data.StoreLibraryKind
import com.maxstream.dashboard.data.StoreTargetType
import com.maxstream.dashboard.data.SupabaseAdminClient
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AddonStoreScreen(
    config: DashboardConfig,
    adminClient: SupabaseAdminClient,
    users: List<AdminAuthUser>,
    onStatus: (String, Boolean) -> Unit,
) {
    val palette = LocalMaxPalette.current
    val scope = rememberCoroutineScope()

    var storeItems by remember { mutableStateOf(AddonStoreRepository.curatedItems) }
    var selectedLibrary by remember { mutableStateOf(StoreLibraryKind.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var customRepoUrl by remember { mutableStateOf("") }
    var syncingStore by remember { mutableStateOf(false) }
    var expandingRepoId by remember { mutableStateOf<String?>(null) }

    var isPlanMode by remember { mutableStateOf(true) }
    var selectedPlan by remember { mutableStateOf<PlanPreset>(PLAN_PRESETS.first { it.code == "base_29" }) }
    var planAddons by remember { mutableStateOf<List<PlanAddonRow>>(emptyList()) }
    var planPlugins by remember { mutableStateOf<List<PlanPluginRow>>(emptyList()) }

    var selectedUser by remember { mutableStateOf<AdminAuthUser?>(users.firstOrNull()) }
    var profiles by remember { mutableStateOf<List<ManagedProfileRow>>(emptyList()) }
    var selectedProfileIndex by remember { mutableStateOf(1) }
    var activeAddons by remember { mutableStateOf<List<ManagedAddonRow>>(emptyList()) }
    var activePlugins by remember { mutableStateOf<List<ManagedPluginRow>>(emptyList()) }
    var loadingTarget by remember { mutableStateOf(false) }

    // Pointer-based drag-and-drop state
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var dropZoneBounds by remember { mutableStateOf<Rect?>(null) }
    var draggingItem by remember { mutableStateOf<StoreCatalogItem?>(null) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(users) {
        if (selectedUser == null && users.isNotEmpty()) {
            selectedUser = users.first()
        }
    }

    fun refreshTargetUser(user: AdminAuthUser? = selectedUser, profileId: Int = selectedProfileIndex) {
        if (user == null) return
        scope.launch {
            loadingTarget = true
            var targetProfile = profileId
            adminClient.listProfiles(config, user.id).onSuccess { list ->
                profiles = list
                if (list.isNotEmpty() && list.none { it.profileIndex == targetProfile }) {
                    targetProfile = list.first().profileIndex
                    selectedProfileIndex = targetProfile
                }
            }
            adminClient.listAddons(config, user.id, targetProfile).onSuccess { activeAddons = it }
            adminClient.listPlugins(config, user.id, targetProfile).onSuccess { activePlugins = it }
            loadingTarget = false
        }
    }

    fun refreshTargetPlan(planCode: String = selectedPlan.code) {
        scope.launch {
            loadingTarget = true
            runCatching { adminClient.listPlanAddons(config, planCode) }
                .onSuccess { planAddons = it }
            runCatching { adminClient.listPlanPlugins(config, planCode) }
                .onSuccess { planPlugins = it }
            loadingTarget = false
        }
    }

    LaunchedEffect(selectedPlan.code) {
        refreshTargetPlan(selectedPlan.code)
    }

    LaunchedEffect(selectedUser?.id, selectedProfileIndex) {
        refreshTargetUser(selectedUser, selectedProfileIndex)
    }

    fun activateStoreItem(item: StoreCatalogItem) {
        val cleanUrl = item.url.trim()
        if (isPlanMode) {
            val plan = selectedPlan
            scope.launch {
                when (item.targetType) {
                    StoreTargetType.ADDON -> {
                        if (planAddons.any { it.url.equals(cleanUrl, ignoreCase = true) }) {
                            onStatus("${item.name} is already in ${plan.title}", false)
                            return@launch
                        }
                        runCatching {
                            adminClient.upsertPlanAddon(
                                config = config,
                                planCode = plan.code,
                                url = cleanUrl,
                                name = item.name,
                                sortOrder = planAddons.size,
                            )
                        }.onSuccess {
                            refreshTargetPlan(plan.code)
                            onStatus("Added ${item.name} to ${plan.title}. Click Sync Plan to push to active users.", false)
                        }.onFailure {
                            onStatus("Failed to add ${item.name}: ${it.message}", true)
                        }
                    }
                    StoreTargetType.PLUGIN_REPO -> {
                        if (planPlugins.any { it.url.equals(cleanUrl, ignoreCase = true) }) {
                            onStatus("${item.name} is already in ${plan.title}", false)
                            return@launch
                        }
                        runCatching {
                            adminClient.upsertPlanPlugin(
                                config = config,
                                planCode = plan.code,
                                url = cleanUrl,
                                name = item.name,
                                repoType = item.repoType,
                                sortOrder = planPlugins.size,
                            )
                        }.onSuccess {
                            refreshTargetPlan(plan.code)
                            onStatus("Added ${item.name} to ${plan.title}. Click Sync Plan to push to active users.", false)
                        }.onFailure {
                            onStatus("Failed to add ${item.name}: ${it.message}", true)
                        }
                    }
                }
            }
            return
        }

        val user = selectedUser
        if (user == null) {
            onStatus("Select a target user on the right panel first.", true)
            return
        }
        scope.launch {
            when (item.targetType) {
                StoreTargetType.ADDON -> {
                    val existing = activeAddons.firstOrNull { it.url.equals(cleanUrl, ignoreCase = true) }
                    if (existing != null) {
                        if (!existing.enabled && existing.id != null) {
                            adminClient.toggleAddonEnabled(config, existing.id, true)
                                .onSuccess {
                                    refreshTargetUser(user, selectedProfileIndex)
                                    onStatus("Re-enabled ${item.name} on ${user.email ?: user.id} (Profile #$selectedProfileIndex)", false)
                                }
                                .onFailure { onStatus("Failed to enable ${item.name}: ${it.message}", true) }
                        } else {
                            onStatus("${item.name} is already active on Profile #$selectedProfileIndex", false)
                        }
                        return@launch
                    }
                    adminClient.addAddon(
                        config,
                        ManagedAddonRow(
                            userId = user.id,
                            profileId = selectedProfileIndex,
                            url = cleanUrl,
                            name = item.name,
                            enabled = true,
                            sortOrder = activeAddons.size,
                        ),
                    ).onSuccess {
                        refreshTargetUser(user, selectedProfileIndex)
                        onStatus("Activated ${item.name} on ${user.email ?: user.id} (Profile #$selectedProfileIndex)", false)
                    }.onFailure {
                        onStatus("Failed to activate ${item.name}: ${it.message}", true)
                    }
                }
                StoreTargetType.PLUGIN_REPO -> {
                    val existing = activePlugins.firstOrNull { it.url.equals(cleanUrl, ignoreCase = true) }
                    if (existing != null) {
                        if (!existing.enabled && existing.id != null) {
                            adminClient.togglePluginEnabled(config, existing.id, true)
                                .onSuccess {
                                    refreshTargetUser(user, selectedProfileIndex)
                                    onStatus("Re-enabled ${item.name} on ${user.email ?: user.id} (Profile #$selectedProfileIndex)", false)
                                }
                                .onFailure { onStatus("Failed to enable ${item.name}: ${it.message}", true) }
                        } else {
                            onStatus("${item.name} is already active on Profile #$selectedProfileIndex", false)
                        }
                        return@launch
                    }
                    adminClient.addPlugin(
                        config,
                        ManagedPluginRow(
                            userId = user.id,
                            profileId = selectedProfileIndex,
                            url = cleanUrl,
                            name = item.name,
                            enabled = true,
                            sortOrder = activePlugins.size,
                            repoType = item.repoType,
                        ),
                    ).onSuccess {
                        refreshTargetUser(user, selectedProfileIndex)
                        onStatus("Activated ${item.name} on ${user.email ?: user.id} (Profile #$selectedProfileIndex)", false)
                    }.onFailure {
                        onStatus("Failed to activate ${item.name}: ${it.message}", true)
                    }
                }
            }
        }
    }

    val filteredItems = remember(storeItems, selectedLibrary, searchQuery) {
        storeItems.filter { item ->
            val matchesLib = selectedLibrary == StoreLibraryKind.ALL || item.library == selectedLibrary
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                item.name.contains(q, ignoreCase = true) ||
                item.description.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.author.contains(q, ignoreCase = true) ||
                item.url.contains(q, ignoreCase = true)
            matchesLib && matchesQuery
        }
    }

    val activeUrls = remember(isPlanMode, planAddons, planPlugins, activeAddons, activePlugins) {
        if (isPlanMode) {
            (planAddons.filter { it.enabled }.map { it.url.lowercase() } +
                planPlugins.filter { it.enabled }.map { it.url.lowercase() }).toSet()
        } else {
            (activeAddons.filter { it.enabled }.map { it.url.lowercase() } +
                activePlugins.filter { it.enabled }.map { it.url.lowercase() }).toSet()
        }
    }

    val isHoveringDropZone = draggingItem != null && dropZoneBounds?.contains(dragPointerInRoot) == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // ── Left: Unified Store Catalog ──────────────────────────────────
            Column(
                modifier = Modifier.weight(1.45f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Addon & Extension Store",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Drag any Stremio addon, Cloudstream repo, or Nuvio plugin to the user panel to activate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }
                    MaxSecondaryButton(
                        text = if (syncingStore) "Syncing..." else "Sync Live Libraries",
                        enabled = !syncingStore,
                        onClick = {
                            scope.launch {
                                syncingStore = true
                                val merged = LinkedHashMap<String, StoreCatalogItem>()
                                storeItems.forEach { merged[it.url.lowercase()] = it }

                                val csRes = AddonStoreRepository.fetchLiveCloudstreamRepos()
                                csRes.getOrNull()?.forEach { item ->
                                    merged.putIfAbsent(item.url.lowercase(), item)
                                }
                                val stremioRes = AddonStoreRepository.fetchLiveStremioAddons()
                                stremioRes.getOrNull()?.forEach { item ->
                                    merged.putIfAbsent(item.url.lowercase(), item)
                                }
                                storeItems = merged.values.toList()
                                syncingStore = false
                                val csCount = csRes.getOrNull()?.size ?: 0
                                val stCount = stremioRes.getOrNull()?.size ?: 0
                                onStatus("Store synced: $stCount Stremio + $csCount Cloudstream live entries loaded.", false)
                            }
                        },
                    )
                }

                // Library filter tabs
                MaxScrollableRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StoreLibraryKind.entries) { kind ->
                        val count = if (kind == StoreLibraryKind.ALL) {
                            storeItems.size
                        } else {
                            storeItems.count { it.library == kind }
                        }
                        val selected = selectedLibrary == kind
                        Surface(
                            onClick = { selectedLibrary = kind },
                            color = if (selected) palette.accent else palette.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                        ) {
                            Text(
                                text = "${kind.label} ($count)",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = if (selected) palette.onAccent else palette.textPrimary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                // Search + Import Custom Repo row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MaxInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Search Store",
                        placeholder = "Torrentio, MediaFusion, Phisher, Hexated, Nuvio...",
                        modifier = Modifier.weight(1f),
                    )
                    MaxInputField(
                        value = customRepoUrl,
                        onValueChange = { customRepoUrl = it },
                        label = "Import Custom URL",
                        placeholder = "https://.../repo.json or manifest.json",
                        modifier = Modifier.weight(1f),
                    )
                    MaxPrimaryButton(
                        text = "Import",
                        enabled = customRepoUrl.isNotBlank(),
                        onClick = {
                            val urlToLoad = customRepoUrl.trim()
                            scope.launch {
                                AddonStoreRepository.inspectCustomRepoUrl(urlToLoad)
                                    .onSuccess { item ->
                                        storeItems = listOf(item) + storeItems.filterNot {
                                            it.url.equals(item.url, ignoreCase = true)
                                        }
                                        customRepoUrl = ""
                                        onStatus("Imported ${item.name} (${item.library.label}) into Store.", false)
                                    }
                                    .onFailure {
                                        onStatus("Import failed: ${it.message}", true)
                                    }
                            }
                        },
                    )
                }

                // Store Catalog List
                MaxScrollableColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isActive = activeUrls.contains(item.url.lowercase())
                        var cardPositionInRoot by remember { mutableStateOf(Offset.Zero) }
                        val badgeBg = when (item.library) {
                            StoreLibraryKind.STREMIO -> palette.focusBackground
                            StoreLibraryKind.CLOUDSTREAM -> palette.goldBg
                            StoreLibraryKind.NUVIO -> palette.greenBg
                            StoreLibraryKind.ALL -> palette.card
                        }
                        val badgeFg = when (item.library) {
                            StoreLibraryKind.STREMIO -> palette.accent
                            StoreLibraryKind.CLOUDSTREAM -> palette.gold
                            StoreLibraryKind.NUVIO -> palette.green
                            StoreLibraryKind.ALL -> palette.textPrimary
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { cardPositionInRoot = it.positionInRoot() }
                                .pointerInput(item.id) {
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            draggingItem = item
                                            dragPointerInRoot = cardPositionInRoot + startOffset
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragPointerInRoot += dragAmount
                                        },
                                        onDragEnd = {
                                            val droppedItem = draggingItem
                                            val droppedInTarget = dropZoneBounds?.contains(dragPointerInRoot) == true
                                            draggingItem = null
                                            if (droppedItem != null && droppedInTarget) {
                                                activateStoreItem(droppedItem)
                                            }
                                        },
                                        onDragCancel = {
                                            draggingItem = null
                                        },
                                    )
                                },
                            color = palette.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) palette.green else palette.outline,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = "Drag",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        MaxInfoBadge(
                                            text = item.library.label,
                                            containerColor = badgeBg,
                                            contentColor = badgeFg,
                                        )
                                        MaxInfoBadge(
                                            text = item.category,
                                            containerColor = palette.card,
                                            contentColor = palette.textMuted,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (item.library == StoreLibraryKind.CLOUDSTREAM && !item.url.contains("#plugin=")) {
                                        MaxPrimaryButton(
                                            text = if (expandingRepoId == item.id) "..." else "Plugins",
                                            enabled = expandingRepoId == null,
                                            onClick = {
                                                expandingRepoId = item.id
                                                scope.launch {
                                                    runCatching { adminClient.fetchCloudstreamRepoPlugins(item.url) }
                                                        .onSuccess { plugins ->
                                                            expandingRepoId = null
                                                            val pluginCards = plugins.map { plugin ->
                                                                val key = plugin.internalName?.takeIf { it.isNotBlank() } ?: plugin.name
                                                                StoreCatalogItem(
                                                                    id = "cs_plugin_${item.id}_$key",
                                                                    name = plugin.name,
                                                                    description = "From ${item.name} • Lang: ${plugin.language ?: "multi"}",
                                                                    url = "${item.url}#plugin=$key",
                                                                    library = StoreLibraryKind.CLOUDSTREAM,
                                                                    targetType = StoreTargetType.PLUGIN_REPO,
                                                                    category = "Single Plugin",
                                                                    author = item.name,
                                                                    repoType = item.repoType,
                                                                    isLiveFetched = true,
                                                                )
                                                            }
                                                            val existingIds = pluginCards.map { it.id }.toSet()
                                                            val withoutOld = storeItems.filterNot { it.id in existingIds }
                                                            val insertIdx = withoutOld.indexOfFirst { it.id == item.id }.let { if (it >= 0) it + 1 else 0 }
                                                            storeItems = withoutOld.toMutableList().apply { addAll(insertIdx, pluginCards) }
                                                            onStatus("Loaded ${pluginCards.size} individual plugins from ${item.name}. Drag any plugin to a Plan or User.", false)
                                                        }
                                                        .onFailure { err ->
                                                            expandingRepoId = null
                                                            onStatus("Failed to inspect ${item.name}: ${err.message}", true)
                                                        }
                                                }
                                            },
                                        )
                                    }
                                    if (isActive) {
                                        MaxInfoBadge(
                                            text = "Active",
                                            containerColor = palette.greenBg,
                                            contentColor = palette.green,
                                        )
                                    } else {
                                        MaxPrimaryButton(
                                            text = "Activate",
                                            enabled = isPlanMode || selectedUser != null,
                                            onClick = { activateStoreItem(item) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Right: Target Plan / User & Drop Zone ────────────────────────
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                color = if (active) palette.onAccent else palette.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                if (isPlanMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaxSectionLabel("TARGET PLAN")
                        MaxPrimaryButton(
                            text = "Sync Plan",
                            onClick = {
                                scope.launch {
                                    runCatching { adminClient.syncPlanToUsers(config, selectedPlan.code) }
                                        .onSuccess { count ->
                                            onStatus("Synced ${selectedPlan.title} to $count active user(s).", false)
                                        }
                                        .onFailure { err ->
                                            onStatus("Sync failed: ${err.message}", true)
                                        }
                                }
                            },
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(155.dp),
                        color = palette.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, palette.outline),
                    ) {
                        MaxScrollableColumn(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(PLAN_PRESETS, key = { it.code }) { preset ->
                                val selected = preset.code == selectedPlan.code
                                Surface(
                                    onClick = { selectedPlan = preset },
                                    color = if (selected) palette.focusBackground else palette.card,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                                ) {
                                    Text(
                                        text = "${preset.title} (${preset.priceLabel})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    MaxSectionLabel("TARGET USER ACCOUNT")
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(155.dp),
                        color = palette.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, palette.outline),
                    ) {
                        if (users.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No users loaded", color = palette.textMuted)
                            }
                        } else {
                            MaxScrollableColumn(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(users, key = { it.id }) { user ->
                                    val selected = user.id == selectedUser?.id
                                    Surface(
                                        onClick = { selectedUser = user },
                                        color = if (selected) palette.focusBackground else palette.card,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.outline),
                                    ) {
                                        Text(
                                            text = user.email ?: user.id,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            color = palette.textPrimary,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Profile selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaxSectionLabel("TARGET PROFILE")
                        if (loadingTarget) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    }
                    val profileChips = if (profiles.isNotEmpty()) {
                        profiles.map { it.profileIndex to "#${it.profileIndex} ${it.name}" }
                    } else {
                        listOf(1 to "#1 Primary", 2 to "#2 Profile")
                    }
                    MaxScrollableRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profileChips) { (idx, label) ->
                            val active = idx == selectedProfileIndex
                            Surface(
                                onClick = { selectedProfileIndex = idx },
                                color = if (active) palette.accent else palette.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) palette.accent else palette.outline),
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    color = if (active) palette.onAccent else palette.textPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                // Drop Zone
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { dropZoneBounds = it.boundsInRoot() },
                    color = when {
                        isHoveringDropZone -> palette.accent.copy(alpha = 0.16f)
                        draggingItem != null -> palette.focusBackground
                        else -> palette.surface
                    },
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isHoveringDropZone) 2.5.dp else 1.5.dp,
                        color = when {
                            isHoveringDropZone -> palette.accent
                            draggingItem != null -> palette.accent.copy(alpha = 0.6f)
                            else -> palette.outline
                        },
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isHoveringDropZone) Icons.Rounded.CheckCircle else Icons.Rounded.MoveToInbox,
                            contentDescription = "Drop Zone",
                            tint = if (draggingItem != null) palette.accent else palette.textMuted,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = when {
                                isHoveringDropZone -> "Release to Activate ${draggingItem?.name ?: ""}"
                                draggingItem != null && isPlanMode -> "Drop here for ${selectedPlan.title}"
                                draggingItem != null -> "Drop here for ${selectedUser?.email ?: "user"} • Profile #$selectedProfileIndex"
                                else -> "Drag & Drop Addon or Single Plugin Here"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (draggingItem != null) palette.accent else palette.textPrimary,
                        )
                        Text(
                            text = if (isPlanMode) {
                                "Active target: ${selectedPlan.title} (${selectedPlan.code})"
                            } else {
                                selectedUser?.let {
                                    "Active target: ${it.email ?: it.id} (Profile #$selectedProfileIndex)"
                                } ?: "Select a user above to enable activation"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Active Addons & Extensions on Selected Plan or Profile
                MaxSectionLabel(
                    if (isPlanMode) {
                        "ACTIVE ON ${selectedPlan.title.uppercase()} (${planAddons.size} Addons • ${planPlugins.size} Plugins)"
                    } else {
                        "ACTIVE ON PROFILE #$selectedProfileIndex (${activeAddons.size} Addons • ${activePlugins.size} Repos)"
                    }
                )
                Surface(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    color = palette.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, palette.outline),
                ) {
                    if (isPlanMode) {
                        if (planAddons.isEmpty() && planPlugins.isEmpty()) {
                            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No addons or plugins configured for ${selectedPlan.title} yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        } else {
                            MaxScrollableColumn(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (planAddons.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "PLAN STREMIO ADDONS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    items(planAddons, key = { it.id ?: it.url }) { addon ->
                                        ActiveItemRow(
                                            title = addon.name?.takeIf { it.isNotBlank() } ?: addon.url,
                                            subtitle = addon.url,
                                            enabled = addon.enabled,
                                            onToggle = {},
                                            onDelete = {
                                                val id = addon.id ?: return@ActiveItemRow
                                                scope.launch {
                                                    runCatching { adminClient.deletePlanAddon(config, id) }
                                                        .onSuccess { refreshTargetPlan() }
                                                        .onFailure { onStatus("Delete failed: ${it.message}", true) }
                                                }
                                            },
                                        )
                                    }
                                }
                                if (planPlugins.isNotEmpty()) {
                                    item {
                                        if (planAddons.isNotEmpty()) {
                                            HorizontalDivider(color = palette.outline, modifier = Modifier.padding(vertical = 6.dp))
                                        }
                                        Text(
                                            text = "PLAN CLOUDSTREAM & NUVIO PLUGINS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    items(planPlugins, key = { it.id ?: it.url }) { plugin ->
                                        ActiveItemRow(
                                            title = plugin.name?.takeIf { it.isNotBlank() } ?: plugin.url,
                                            subtitle = plugin.url,
                                            enabled = plugin.enabled,
                                            onToggle = {},
                                            onDelete = {
                                                val id = plugin.id ?: return@ActiveItemRow
                                                scope.launch {
                                                    runCatching { adminClient.deletePlanPlugin(config, id) }
                                                        .onSuccess { refreshTargetPlan() }
                                                        .onFailure { onStatus("Delete failed: ${it.message}", true) }
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else if (activeAddons.isEmpty() && activePlugins.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No addons or extensions active on this profile yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                        }
                    } else {
                        MaxScrollableColumn(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (activeAddons.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "STREMIO ADDONS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                items(activeAddons, key = { it.id ?: it.url }) { addon ->
                                    ActiveItemRow(
                                        title = addon.name?.takeIf { it.isNotBlank() } ?: addon.url,
                                        subtitle = addon.url,
                                        enabled = addon.enabled,
                                        onToggle = { next ->
                                            val id = addon.id ?: return@ActiveItemRow
                                            scope.launch {
                                                adminClient.toggleAddonEnabled(config, id, next)
                                                    .onSuccess { refreshTargetUser() }
                                                    .onFailure { onStatus("Toggle failed: ${it.message}", true) }
                                            }
                                        },
                                        onDelete = {
                                            val id = addon.id ?: return@ActiveItemRow
                                            scope.launch {
                                                adminClient.deleteAddon(config, id)
                                                    .onSuccess { refreshTargetUser() }
                                                    .onFailure { onStatus("Delete failed: ${it.message}", true) }
                                            }
                                        },
                                    )
                                }
                            }
                            if (activePlugins.isNotEmpty()) {
                                item {
                                    if (activeAddons.isNotEmpty()) {
                                        HorizontalDivider(color = palette.outline, modifier = Modifier.padding(vertical = 6.dp))
                                    }
                                    Text(
                                        text = "CLOUDSTREAM & NUVIO REPOS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                items(activePlugins, key = { it.id ?: it.url }) { plugin ->
                                    ActiveItemRow(
                                        title = plugin.name?.takeIf { it.isNotBlank() } ?: plugin.url,
                                        subtitle = plugin.url,
                                        enabled = plugin.enabled,
                                        onToggle = { next ->
                                            val id = plugin.id ?: return@ActiveItemRow
                                            scope.launch {
                                                adminClient.togglePluginEnabled(config, id, next)
                                                    .onSuccess { refreshTargetUser() }
                                                    .onFailure { onStatus("Toggle failed: ${it.message}", true) }
                                            }
                                        },
                                        onDelete = {
                                            val id = plugin.id ?: return@ActiveItemRow
                                            scope.launch {
                                                adminClient.deletePlugin(config, id)
                                                    .onSuccess { refreshTargetUser() }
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

        // ── Floating Drag Ghost Overlay ──────────────────────────────────────
        draggingItem?.let { item ->
            val relativeOffset = dragPointerInRoot - rootOrigin
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (relativeOffset.x - 130f).roundToInt(),
                            (relativeOffset.y - 28f).roundToInt(),
                        )
                    }
                    .width(280.dp)
                    .zIndex(100f)
                    .shadow(16.dp, RoundedCornerShape(16.dp)),
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, palette.accent),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.library.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveItemRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMaxPalette.current
    Surface(
        color = palette.card,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.red, modifier = Modifier.size(18.dp))
            }
        }
    }
}
