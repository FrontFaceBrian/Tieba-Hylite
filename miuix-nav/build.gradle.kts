// Phase 792: vendored fork of miuix-nav 0.9.5-rc07 (commonMain + androidMain
// only, merged into one Android source set). See README.md in this directory
// for why, what is patched, and how to re-vendor on a Miuix upgrade.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose.compiler)
}

android {
    namespace = "top.yukonga.miuix.kmp.nav"
    compileSdk = 37
    defaultConfig {
        minSdk = 33
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        // Upstream ships JVM 21 bytecode; the app and CI are JVM 17, which is
        // why TiebaNavHost cannot call miuix-nav's public inline functions
        // from the published AAR (phase 764). Compiling the fork at 17 also
        // removes that constraint, though the existing workarounds stay.
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    // Upstream miuix-nav depends on miuix-squircle (which api-exposes
    // miuix-material); keep the published artifact for everything else.
    api(libs.miuix.squircle.android)
}
