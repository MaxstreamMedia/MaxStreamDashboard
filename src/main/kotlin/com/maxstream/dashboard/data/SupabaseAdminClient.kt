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
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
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
}
