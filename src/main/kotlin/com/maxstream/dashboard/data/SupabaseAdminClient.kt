package com.maxstream.dashboard.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID

class SupabaseAdminClient {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
    }

    private fun baseUrl(config: DashboardConfig): String =
        config.supabaseUrl.trim().trimEnd('/')

    private fun validate(config: DashboardConfig) {
        require(config.supabaseUrl.isNotBlank()) { "Supabase URL is required" }
        require(config.serviceRoleKey.isNotBlank()) { "Supabase Service Role Key is required in Settings" }
    }

    suspend fun testConnection(config: DashboardConfig): Result<Int> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/auth/v1/admin/users") {
            parameter("per_page", 1)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) {
            error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        }
        resp.body<AdminUsersResponse>().users.size
    }

    suspend fun listUsers(config: DashboardConfig): Result<List<AdminAuthUser>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/auth/v1/admin/users") {
            parameter("per_page", 200)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<AdminUsersResponse>().users
    }

    suspend fun createUser(config: DashboardConfig, email: String, password: String): Result<AdminAuthUser> = runCatching {
        validate(config)
        val resp = client.post("${baseUrl(config)}/auth/v1/admin/users") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("email", email.trim())
                    put("password", password)
                    put("email_confirm", true)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<AdminAuthUser>()
    }

    suspend fun deleteUser(config: DashboardConfig, userId: String): Result<Unit> = runCatching {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/auth/v1/admin/users/$userId") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listEntitlements(config: DashboardConfig): Result<List<UserEntitlementRow>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/user_entitlements") {
            parameter("select", "*")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<List<UserEntitlementRow>>()
    }

    suspend fun upsertEntitlement(config: DashboardConfig, row: UserEntitlementRow): Result<Unit> = runCatching {
        validate(config)
        val now = Instant.now().toString()
        val resp = client.post("${baseUrl(config)}/rest/v1/user_entitlements") {
            parameter("on_conflict", "user_id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("user_id", row.userId)
                    put("plan_code", row.planCode)
                    put("status", row.status)
                    put("max_profiles", row.maxProfiles.coerceIn(1, 6))
                    put("allow_custom_addons", row.allowCustomAddons)
                    put("allow_custom_plugins", row.allowCustomPlugins)
                    put("addon_mode", row.addonMode)
                    row.paymentProvider?.let { put("payment_provider", it) }
                    row.currentPeriodEnd?.let { put("current_period_end", it) }
                    put("updated_at", now)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listProfiles(config: DashboardConfig, userId: String): Result<List<ManagedProfileRow>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/profiles") {
            parameter("user_id", "eq.$userId")
            parameter("order", "profile_index.asc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<List<ManagedProfileRow>>()
    }

    suspend fun listAddons(config: DashboardConfig, userId: String, profileId: Int): Result<List<ManagedAddonRow>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/addons") {
            parameter("user_id", "eq.$userId")
            parameter("profile_id", "eq.$profileId")
            parameter("order", "sort_order.asc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<List<ManagedAddonRow>>()
    }

    suspend fun addAddon(config: DashboardConfig, row: ManagedAddonRow): Result<Unit> = runCatching {
        validate(config)
        val now = Instant.now().toString()
        val id = row.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val resp = client.post("${baseUrl(config)}/rest/v1/addons") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("id", id)
                    put("user_id", row.userId)
                    put("profile_id", row.profileId)
                    put("url", row.url)
                    row.name?.let { put("name", it) }
                    put("enabled", row.enabled)
                    put("sort_order", row.sortOrder)
                    put("created_at", now)
                    put("updated_at", now)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun toggleAddonEnabled(config: DashboardConfig, id: String, enabled: Boolean): Result<Unit> = runCatching {
        validate(config)
        val resp = client.patch("${baseUrl(config)}/rest/v1/addons") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("enabled", enabled)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deleteAddon(config: DashboardConfig, id: String): Result<Unit> = runCatching {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/addons") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listPlugins(config: DashboardConfig, userId: String, profileId: Int): Result<List<ManagedPluginRow>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/plugins") {
            parameter("user_id", "eq.$userId")
            parameter("profile_id", "eq.$profileId")
            parameter("order", "sort_order.asc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<List<ManagedPluginRow>>()
    }

    suspend fun addPlugin(config: DashboardConfig, row: ManagedPluginRow): Result<Unit> = runCatching {
        validate(config)
        val now = Instant.now().toString()
        val id = row.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val resp = client.post("${baseUrl(config)}/rest/v1/plugins") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("id", id)
                    put("user_id", row.userId)
                    put("profile_id", row.profileId)
                    put("url", row.url)
                    row.name?.let { put("name", it) }
                    put("enabled", row.enabled)
                    put("sort_order", row.sortOrder)
                    row.repoType?.let { put("repo_type", it) }
                    put("created_at", now)
                    put("updated_at", now)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun togglePluginEnabled(config: DashboardConfig, id: String, enabled: Boolean): Result<Unit> = runCatching {
        validate(config)
        val resp = client.patch("${baseUrl(config)}/rest/v1/plugins") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("enabled", enabled)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deletePlugin(config: DashboardConfig, id: String): Result<Unit> = runCatching {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/plugins") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listTvLoginSessions(config: DashboardConfig): Result<List<TvLoginSessionRow>> = runCatching {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/tv_login_sessions") {
            parameter("select", "code,user_code,device_name,status,created_at,expires_at")
            parameter("status", "eq.pending")
            parameter("order", "created_at.desc")
            parameter("limit", 10)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        resp.body<List<TvLoginSessionRow>>()
    }

    suspend fun approveTvLoginSession(
        config: DashboardConfig,
        userId: String,
        codeOrUserCode: String? = null,
    ): Result<Unit> = runCatching {
        validate(config)
        val now = Instant.now()
        val expires = now.plusSeconds(300)
        val cleaned = codeOrUserCode?.trim()?.uppercase()?.replace("-", "")?.takeIf { it.isNotBlank() }
        val resp = client.patch("${baseUrl(config)}/rest/v1/tv_login_sessions") {
            parameter("status", "eq.pending")
            if (cleaned != null) {
                if (cleaned.length <= 8) {
                    parameter("user_code", "eq.$cleaned")
                } else {
                    parameter("code", "eq.${codeOrUserCode!!.trim()}")
                }
            }
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("status", "approved")
                    put("approved_user_id", userId)
                    put("approved_at", now.toString())
                    put("expires_at", expires.toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listOmniSourceOverrides(config: DashboardConfig): List<OmniSourceOverrideRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/omni_source_overrides") {
            parameter("select", "source_key,repo_url,display_alias,tags,icon_url,enabled,updated_at")
            parameter("order", "updated_at.desc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        return jsonConfig.decodeFromString(resp.bodyAsText())
    }

    suspend fun upsertOmniSourceOverride(
        config: DashboardConfig,
        sourceKey: String,
        repoUrl: String? = null,
        displayAlias: String? = null,
        tags: String? = null,
        iconUrl: String? = null,
        enabled: Boolean = true,
    ) {
        validate(config)
        val resp = client.post("${baseUrl(config)}/rest/v1/omni_source_overrides") {
            parameter("on_conflict", "source_key")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("source_key", sourceKey.trim())
                    repoUrl?.trim()?.takeIf { it.isNotBlank() }?.let { put("repo_url", it) }
                    put("display_alias", displayAlias?.trim().orEmpty())
                    put("tags", tags?.trim().orEmpty())
                    put("icon_url", iconUrl?.trim().orEmpty())
                    put("enabled", enabled)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun toggleOmniSourceEnabled(
        config: DashboardConfig,
        sourceKey: String,
        enabled: Boolean,
    ) {
        validate(config)
        val resp = client.patch("${baseUrl(config)}/rest/v1/omni_source_overrides") {
            parameter("source_key", "eq.${sourceKey.trim()}")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("enabled", enabled)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deleteOmniSourceOverride(
        config: DashboardConfig,
        sourceKey: String,
    ) {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/omni_source_overrides") {
            parameter("source_key", "eq.${sourceKey.trim()}")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun fetchCloudstreamRepoPlugins(repoUrl: String): List<RepoPluginEntryDto> {
        val cleanUrl = repoUrl.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Repo URL must start with http:// or https://"
        }
        val body = client.get(cleanUrl).bodyAsText().trim()
        if (body.startsWith("[")) {
            return jsonConfig.decodeFromString(body)
        }
        val manifest = jsonConfig.decodeFromString<RepoManifestDto>(body)
        val base = cleanUrl.substringBeforeLast("/", cleanUrl)
        val allPlugins = mutableListOf<RepoPluginEntryDto>()
        for (listUrl in manifest.pluginLists) {
            val resolvedUrl = when {
                listUrl.startsWith("http://") || listUrl.startsWith("https://") -> listUrl
                listUrl.startsWith("/") -> {
                    val schemeEnd = cleanUrl.indexOf("://")
                    val hostEnd = if (schemeEnd >= 0) cleanUrl.indexOf("/", schemeEnd + 3) else -1
                    val origin = if (hostEnd >= 0) cleanUrl.substring(0, hostEnd) else cleanUrl
                    "$origin$listUrl"
                }
                else -> "$base/$listUrl"
            }
            val listBody = runCatching { client.get(resolvedUrl).bodyAsText().trim() }.getOrNull() ?: continue
            if (listBody.startsWith("[")) {
                runCatching { jsonConfig.decodeFromString<List<RepoPluginEntryDto>>(listBody) }
                    .getOrNull()
                    ?.let { allPlugins.addAll(it) }
            }
        }
        return allPlugins
    }

    suspend fun updateUserAddonMode(
        config: DashboardConfig,
        userId: String,
        addonMode: String,
    ) {
        validate(config)
        val resp = client.patch("${baseUrl(config)}/rest/v1/user_entitlements") {
            parameter("user_id", "eq.$userId")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("addon_mode", addonMode)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listPlanAddons(config: DashboardConfig, planCode: String): List<PlanAddonRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/plan_addons") {
            parameter("plan_code", "eq.$planCode")
            parameter("order", "sort_order.asc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        return jsonConfig.decodeFromString(resp.bodyAsText())
    }

    suspend fun upsertPlanAddon(
        config: DashboardConfig,
        planCode: String,
        url: String,
        name: String? = null,
        sortOrder: Int = 0,
    ) {
        validate(config)
        val cleanUrl = url.trim()
        val resp = client.post("${baseUrl(config)}/rest/v1/plan_addons") {
            parameter("on_conflict", "plan_code,url")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("plan_code", planCode)
                    put("url", cleanUrl)
                    put("name", name?.trim()?.takeIf { it.isNotBlank() } ?: cleanUrl)
                    put("enabled", true)
                    put("sort_order", sortOrder)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deletePlanAddon(config: DashboardConfig, id: String) {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/plan_addons") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun listPlanPlugins(config: DashboardConfig, planCode: String): List<PlanPluginRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/plan_plugins") {
            parameter("plan_code", "eq.$planCode")
            parameter("order", "sort_order.asc")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        return jsonConfig.decodeFromString(resp.bodyAsText())
    }

    suspend fun upsertPlanPlugin(
        config: DashboardConfig,
        planCode: String,
        url: String,
        name: String? = null,
        repoType: String? = null,
        sortOrder: Int = 0,
    ) {
        validate(config)
        val cleanUrl = url.trim()
        val resp = client.post("${baseUrl(config)}/rest/v1/plan_plugins") {
            parameter("on_conflict", "plan_code,url")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("plan_code", planCode)
                    put("url", cleanUrl)
                    put("name", name?.trim()?.takeIf { it.isNotBlank() } ?: cleanUrl)
                    repoType?.trim()?.takeIf { it.isNotBlank() }?.let { put("repo_type", it) }
                    put("enabled", true)
                    put("sort_order", sortOrder)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deletePlanPlugin(config: DashboardConfig, id: String) {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/plan_plugins") {
            parameter("id", "eq.$id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun syncPlanToUsers(config: DashboardConfig, planCode: String): Int {
        validate(config)
        val resp = client.post("${baseUrl(config)}/rest/v1/rpc/sync_plan_to_users") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("target_plan_code", planCode)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        return resp.bodyAsText().trim().toIntOrNull() ?: 0
    }

    fun getCurrentDashboardVersion(): String =
        System.getProperty("maxstream.dashboard.version")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: System.getProperty("jpackage.app-version")?.trim()?.takeIf { it.isNotBlank() }
            ?: "1.0.0"

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val a = latestTag.trim().removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
        val b = currentVersion.trim().removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
        val len = maxOf(a.size, b.size)
        for (i in 0 until len) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }

    suspend fun checkLatestDashboardRelease(): Result<GitHubReleaseDto?> = runCatching {
        val resp = client.get("https://api.github.com/repos/MaxstreamMedia/MaxStreamDashboard/releases/latest") {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header(HttpHeaders.UserAgent, "MaxStreamDashboard")
        }
        if (resp.status.value == 404) return@runCatching null
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        jsonConfig.decodeFromString<GitHubReleaseDto>(resp.bodyAsText())
    }

    suspend fun downloadAndLaunchMsiUpdate(downloadUrl: String, fileName: String): Result<Unit> = runCatching {
        val resp = client.get(downloadUrl) {
            header(HttpHeaders.UserAgent, "MaxStreamDashboard")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}")
        val tempDir = java.io.File(System.getProperty("java.io.tmpdir"), "MaxStreamDashboardUpdates").apply { mkdirs() }
        val msiFile = java.io.File(tempDir, fileName.ifBlank { "MaxStreamDashboard-Update.msi" })
        msiFile.writeBytes(resp.readBytes())
        ProcessBuilder("msiexec", "/i", msiFile.absolutePath).start()
    }

    suspend fun getMaxStreamServerConfig(config: DashboardConfig): MaxStreamServerConfigRow {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/maxstream_server_config") {
            parameter("id", "eq.default")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        return jsonConfig.decodeFromString<List<MaxStreamServerConfigRow>>(resp.bodyAsText()).firstOrNull()
            ?: MaxStreamServerConfigRow()
    }

    suspend fun saveMaxStreamServerConfig(config: DashboardConfig, row: MaxStreamServerConfigRow) {
        validate(config)
        val resp = client.post("${baseUrl(config)}/rest/v1/maxstream_server_config") {
            parameter("on_conflict", "id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("id", "default")
                    put("brand_name", row.brandName.trim().ifBlank { "MaxStream" })
                    put("default_catalog_url", row.defaultCatalogUrl.trim())
                    put("email_password_auth", row.emailPasswordAuth)
                    put("watch_party_enabled", row.watchPartyEnabled)
                    put("collections_sync_enabled", row.collectionsSyncEnabled)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun pushDefaultCollectionsToUser(config: DashboardConfig, userId: String, profileId: Int = 1) {
        validate(config)
        val tplResp = client.get("${baseUrl(config)}/rest/v1/default_collections_template") {
            parameter("id", "eq.default")
            parameter("select", "collections_json")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!tplResp.status.isSuccess()) error("HTTP ${tplResp.status.value}: ${tplResp.bodyAsText()}")
        val arr = jsonConfig.parseToJsonElement(tplResp.bodyAsText())
        val firstObj = (arr as? kotlinx.serialization.json.JsonArray)?.firstOrNull() as? kotlinx.serialization.json.JsonObject
        val collectionsJson = firstObj?.get("collections_json") ?: error("Default collections template is empty")
        val pushResp = client.post("${baseUrl(config)}/rest/v1/collections") {
            parameter("on_conflict", "user_id,profile_id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("user_id", userId)
                    put("profile_id", profileId)
                    put("collections_json", collectionsJson)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!pushResp.status.isSuccess()) error("HTTP ${pushResp.status.value}: ${pushResp.bodyAsText()}")
    }

    suspend fun listUserLibraryItems(
        config: DashboardConfig,
        userId: String? = null,
        limit: Int = 100,
    ): List<UserLibraryItemRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/library_items") {
            parameter("select", "user_id,profile_id,content_id,content_type,name,poster,release_info,imdb_rating,added_at")
            if (!userId.isNullOrBlank()) parameter("user_id", "eq.$userId")
            parameter("order", "added_at.desc")
            parameter("limit", limit)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) return emptyList()
        return runCatching { jsonConfig.decodeFromString<List<UserLibraryItemRow>>(resp.bodyAsText()) }
            .getOrDefault(emptyList())
    }

    suspend fun listUserWatchProgress(
        config: DashboardConfig,
        userId: String? = null,
        limit: Int = 100,
    ): List<UserWatchProgressRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/watch_progress") {
            parameter("select", "user_id,profile_id,content_id,content_type,video_id,season,episode,position,duration,last_watched,title")
            if (!userId.isNullOrBlank()) parameter("user_id", "eq.$userId")
            parameter("order", "last_watched.desc")
            parameter("limit", limit)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) return emptyList()
        return runCatching { jsonConfig.decodeFromString<List<UserWatchProgressRow>>(resp.bodyAsText()) }
            .getOrDefault(emptyList())
    }

    suspend fun listUserWatchedItems(
        config: DashboardConfig,
        userId: String? = null,
        limit: Int = 100,
    ): List<UserWatchedItemRow> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/watched_items") {
            parameter("select", "user_id,profile_id,content_id,content_type,season,episode,watched_at")
            if (!userId.isNullOrBlank()) parameter("user_id", "eq.$userId")
            parameter("order", "watched_at.desc")
            parameter("limit", limit)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) return emptyList()
        return runCatching { jsonConfig.decodeFromString<List<UserWatchedItemRow>>(resp.bodyAsText()) }
            .getOrDefault(emptyList())
    }

    suspend fun createUserAccount(
        config: DashboardConfig,
        email: String,
        password: String,
    ): Result<AdminAuthUser> = runCatching {
        validate(config)
        val resp = client.post("${baseUrl(config)}/auth/v1/admin/users") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("email", email.trim())
                    put("password", password)
                    put("email_confirm", true)
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        jsonConfig.decodeFromString(resp.bodyAsText())
    }

    suspend fun resetUserPassword(
        config: DashboardConfig,
        userId: String,
        newPassword: String,
    ): Result<Unit> = runCatching {
        validate(config)
        val resp = client.put("${baseUrl(config)}/auth/v1/admin/users/$userId") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("password", newPassword) })
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun deleteUserAccount(
        config: DashboardConfig,
        userId: String,
    ): Result<Unit> = runCatching {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/auth/v1/admin/users/$userId") {
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun getDefaultCollectionsJson(config: DashboardConfig): String {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/default_collections_template") {
            parameter("id", "eq.default")
            parameter("select", "collections_json")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        val arr = jsonConfig.parseToJsonElement(resp.bodyAsText())
        val firstObj = (arr as? kotlinx.serialization.json.JsonArray)?.firstOrNull() as? kotlinx.serialization.json.JsonObject
        return firstObj?.get("collections_json")?.toString() ?: "[]"
    }

    suspend fun saveDefaultCollectionsJson(config: DashboardConfig, rawJson: String) {
        validate(config)
        val parsed = jsonConfig.parseToJsonElement(rawJson)
        val resp = client.post("${baseUrl(config)}/rest/v1/default_collections_template") {
            parameter("on_conflict", "id")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("id", "default")
                    put("collections_json", parsed)
                    put("updated_at", Instant.now().toString())
                },
            )
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }

    suspend fun queryRawTable(
        config: DashboardConfig,
        tableName: String,
        limit: Int = 60,
    ): List<kotlinx.serialization.json.JsonObject> {
        validate(config)
        val resp = client.get("${baseUrl(config)}/rest/v1/$tableName") {
            parameter("select", "*")
            parameter("limit", limit)
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
        val arr = jsonConfig.parseToJsonElement(resp.bodyAsText()) as? kotlinx.serialization.json.JsonArray
            ?: return emptyList()
        return arr.mapNotNull { it as? kotlinx.serialization.json.JsonObject }
    }

    suspend fun deleteRawTableRow(
        config: DashboardConfig,
        tableName: String,
        column: String,
        value: String,
    ) {
        validate(config)
        val resp = client.delete("${baseUrl(config)}/rest/v1/$tableName") {
            parameter(column, "eq.$value")
            header("apikey", config.serviceRoleKey)
            header(HttpHeaders.Authorization, "Bearer ${config.serviceRoleKey}")
        }
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}: ${resp.bodyAsText()}")
    }
}
