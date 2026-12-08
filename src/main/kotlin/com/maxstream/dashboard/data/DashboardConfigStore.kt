package com.maxstream.dashboard.data

import kotlinx.serialization.json.Json
import java.io.File

object DashboardConfigStore {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configDir = File(System.getProperty("user.home"), ".maxstream-dashboard")
    private val configFile = File(configDir, "config.json")

    fun load(): DashboardConfig {
        return runCatching {
            if (!configFile.exists()) return DashboardConfig()
            json.decodeFromString<DashboardConfig>(configFile.readText())
        }.getOrDefault(DashboardConfig())
    }

    fun save(config: DashboardConfig) {
        configDir.mkdirs()
        configFile.writeText(json.encodeToString(config))
    }
}
