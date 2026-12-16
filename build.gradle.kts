import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val runNumber = System.getenv("DASHBOARD_BUILD_NUMBER")?.toIntOrNull()
    ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
val dashboardVersion = if (runNumber != null && runNumber > 0) {
    val minor = (runNumber / 65536).coerceAtMost(255)
    val build = runNumber % 65536
    "1.$minor.$build"
} else {
    "1.0.0"
}

group = "com.maxstream.dashboard"
version = dashboardVersion

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
}

compose.desktop {
    application {
        mainClass = "com.maxstream.dashboard.MainKt"

        jvmArgs += listOf(
            "-Dapple.awt.application.appearance=NSAppearanceNameDarkAqua",
            "-Dmaxstream.dashboard.version=$dashboardVersion",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "MaxStream Dashboard"
            packageVersion = dashboardVersion
            vendor = "MaxStream Media"
            description = "MaxStream Operations & Subscription Management Dashboard"

            modules(
                "java.instrument",
                "java.management",
                "java.net.http",
                "java.naming",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )

            windows {
                iconFile.set(project.file("src/main/resources/icons/maxstream-dashboard.ico"))
                upgradeUuid = "9B7E4A32-6D1C-4B2A-9F11-8A4D2C7E1001"
                shortcut = true
                menu = true
                menuGroup = "MaxStream"
            }
        }
    }
}
