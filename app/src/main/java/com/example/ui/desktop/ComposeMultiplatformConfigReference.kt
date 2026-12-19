// Root build configuration for Compose Multiplatform Desktop & Android
// Gradle Kotlin DSL (settings.gradle.kts / build.gradle.kts)

/**
 * 1. settings.gradle.kts:
 *
 * pluginManagement {
 *   repositories {
 *     google()
 *     mavenCentral()
 *     gradlePluginPortal()
 *   }
 * }
 *
 * plugins {
 *   id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
 * }
 *
 * rootProject.name = "Aura"
 * include(":composeApp")
 * include(":shared")
 * include(":desktopApp")
 */

/**
 * 2. Shared Multiplatform Build Configuration (:shared/build.gradle.kts):
 */
/*
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(libs.kotlinx.coroutines.android)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
    }
}

android {
    namespace = "com.example.shared"
    compileSdk = 36
    defaultConfig {
        minSdk = 24
    }
}
*/

/**
 * 3. Windows Desktop Application (:desktopApp/build.gradle.kts):
 */
/*
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm("desktop")
    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.desktop.currentOs)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.example.desktop.MainKt"
        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe
            )
            packageName = "AuraWorkstation"
            packageVersion = "1.1.0"
            windows {
                menuGroup = "Aura"
                upgradeUuid = "6f5218d8-7440-4bd5-9df0-7d72861c8f1a"
                iconFile.set(project.file("src/desktopMain/resources/aura_icon.ico"))
            }
        }
    }
}
*/
