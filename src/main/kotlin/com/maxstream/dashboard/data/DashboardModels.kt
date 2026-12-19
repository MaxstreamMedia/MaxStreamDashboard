package com.maxstream.dashboard.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DashboardConfig(
    val supabaseUrl: String = "https://ypdlhmvuotptyjiredjl.supabase.co",
    val serviceRoleKey: String = "",
    val defaultManagedAddons: List<String> = emptyList(),
    val defaultManagedPlugins: List<String> = emptyList(),
)

@Serializable
data class AdminUsersResponse(
    val users: List<AdminAuthUser> = emptyList(),
)

@Serializable
data class AdminAuthUser(
    val id: String,
    val email: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_sign_in_at") val lastSignInAt: String? = null,
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
)

@Serializable
data class UserEntitlementRow(
    @SerialName("user_id") val userId: String,
    @SerialName("plan_code") val planCode: String = "free",
    @SerialName("status") val status: String = "inactive",
    @SerialName("max_profiles") val maxProfiles: Int = 1,
    @SerialName("allow_custom_addons") val allowCustomAddons: Boolean = false,
    @SerialName("allow_custom_plugins") val allowCustomPlugins: Boolean = false,
    @SerialName("payment_provider") val paymentProvider: String? = null,
    @SerialName("current_period_end") val currentPeriodEnd: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("addon_mode") val addonMode: String = "plan",
)

@Serializable
data class ManagedProfileRow(
    @SerialName("user_id") val userId: String,
    @SerialName("profile_index") val profileIndex: Int,
    @SerialName("name") val name: String = "Profile",
    @SerialName("avatar_color_hex") val avatarColorHex: String = "#1E88E5",
    @SerialName("uses_primary_addons") val usesPrimaryAddons: Boolean = false,
    @SerialName("uses_primary_plugins") val usesPrimaryPlugins: Boolean = false,
)

@Serializable
data class ManagedAddonRow(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("profile_id") val profileId: Int,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class ManagedPluginRow(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("profile_id") val profileId: Int,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("repo_type") val repoType: String? = null,
)

@Serializable
data class PlanAddonRow(
    @SerialName("id") val id: String? = null,
    @SerialName("plan_code") val planCode: String,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class PlanPluginRow(
    @SerialName("id") val id: String? = null,
    @SerialName("plan_code") val planCode: String,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String? = null,
    @SerialName("repo_type") val repoType: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class OmniSourceOverrideRow(
    @SerialName("source_key") val sourceKey: String,
    @SerialName("repo_url") val repoUrl: String? = null,
    @SerialName("display_alias") val displayAlias: String? = null,
    @SerialName("tags") val tags: String? = null,
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RepoManifestDto(
    val name: String = "",
    val pluginLists: List<String> = emptyList(),
)

@Serializable
data class RepoPluginEntryDto(
    val name: String = "",
    val internalName: String = "",
    val description: String? = null,
    val tvTypes: List<String>? = null,
    val iconUrl: String? = null,
    val url: String = "",
    val language: String? = null,
    val status: Int = 1,
)

@Serializable
data class TvLoginSessionRow(
    @SerialName("code") val code: String,
    @SerialName("user_code") val userCode: String? = null,
    @SerialName("device_name") val deviceName: String? = null,
    @SerialName("status") val status: String = "pending",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
)

enum class StoreLibraryKind(val label: String) {
    ALL("All Libraries"),
    STREMIO("Stremio Addons"),
    CLOUDSTREAM("Cloudstream Library"),
    NUVIO("Nuvio Extensions"),
}

enum class StoreTargetType {
    ADDON,
    PLUGIN_REPO,
}

data class StoreCatalogItem(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val library: StoreLibraryKind,
    val targetType: StoreTargetType,
    val category: String = "General",
    val author: String = "Community",
    val repoType: String? = null,
    val isLiveFetched: Boolean = false,
)

data class PlanPreset(
    val code: String,
    val title: String,
    val priceLabel: String,
    val maxProfiles: Int,
    val allowCustomAddons: Boolean,
    val allowCustomPlugins: Boolean,
    val description: String,
)

val PLAN_PRESETS = listOf(
    PlanPreset(
        code = "free",
        title = "Free",
        priceLabel = "₹0 / mo",
        maxProfiles = 1,
        allowCustomAddons = false,
        allowCustomPlugins = false,
        description = "1 profile, managed addons only, no custom URLs.",
    ),
    PlanPreset(
        code = "base_29",
        title = "Base Managed",
        priceLabel = "₹29 / mo",
        maxProfiles = 1,
        allowCustomAddons = false,
        allowCustomPlugins = false,
        description = "1 managed cloud profile with curated addons & extensions synced across Mobile, TV & Desktop.",
    ),
    PlanPreset(
        code = "plus_39",
        title = "Plus (+1 Profile / BYOC)",
        priceLabel = "₹39 / mo",
        maxProfiles = 2,
        allowCustomAddons = true,
        allowCustomPlugins = true,
        description = "Base ₹29 + ₹10 extra profile/BYOC slot. Supports custom addon & extension URLs.",
    ),
    PlanPreset(
        code = "family_59",
        title = "Family (4 Profiles)",
        priceLabel = "₹59 / mo",
        maxProfiles = 4,
        allowCustomAddons = true,
        allowCustomPlugins = true,
        description = "Up to 4 synced cloud profiles across all devices with full BYOC access.",
    ),
    PlanPreset(
        code = "admin",
        title = "Admin / Full Access",
        priceLabel = "Internal",
        maxProfiles = 6,
        allowCustomAddons = true,
        allowCustomPlugins = true,
        description = "Maximum 6 profiles and full custom addon/extension access.",
    ),
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    @SerialName("size") val size: Long = 0L,
)

@Serializable
data class MaxStreamServerConfigRow(
    @SerialName("id") val id: String = "default",
    @SerialName("brand_name") val brandName: String = "MaxStream",
    @SerialName("default_catalog_url") val defaultCatalogUrl: String = "https://v3-cinemeta.strem.io/manifest.json",
    @SerialName("email_password_auth") val emailPasswordAuth: Boolean = true,
    @SerialName("watch_party_enabled") val watchPartyEnabled: Boolean = true,
    @SerialName("collections_sync_enabled") val collectionsSyncEnabled: Boolean = true,
)

@Serializable
data class UserLibraryItemRow(
    @SerialName("user_id") val userId: String = "",
    @SerialName("profile_id") val profileId: Int = 1,
    @SerialName("content_id") val contentId: String = "",
    @SerialName("content_type") val contentType: String = "movie",
    @SerialName("name") val name: String = "",
    @SerialName("poster") val poster: String? = null,
    @SerialName("release_info") val releaseInfo: String? = null,
    @SerialName("imdb_rating") val imdbRating: Float? = null,
    @SerialName("added_at") val addedAt: Long = 0L,
)

@Serializable
data class UserWatchProgressRow(
    @SerialName("user_id") val userId: String = "",
    @SerialName("profile_id") val profileId: Int = 1,
    @SerialName("content_id") val contentId: String = "",
    @SerialName("content_type") val contentType: String = "movie",
    @SerialName("video_id") val videoId: String = "",
    @SerialName("season") val season: Int? = null,
    @SerialName("episode") val episode: Int? = null,
    @SerialName("position") val position: Long = 0L,
    @SerialName("duration") val duration: Long = 0L,
    @SerialName("last_watched") val lastWatched: Long = 0L,
    @SerialName("title") val title: String? = null,
)

@Serializable
data class UserWatchedItemRow(
    @SerialName("user_id") val userId: String = "",
    @SerialName("profile_id") val profileId: Int = 1,
    @SerialName("content_id") val contentId: String = "",
    @SerialName("content_type") val contentType: String = "movie",
    @SerialName("season") val season: Int? = null,
    @SerialName("episode") val episode: Int? = null,
    @SerialName("watched_at") val watchedAt: Long = 0L,
)
