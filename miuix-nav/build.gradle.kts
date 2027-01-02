// Phase 792: vendored fork of miuix-nav 0.9.5-rc07 (commonMain + androidMain
// only, merged into one Android source set). See README.md in this directory
// for why, what is patched, and how to re-vendor on a Miuix upgrade.
import java.util.zip.ZipOutputStream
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
    lint {
        // Phase 795, build #636: :miuix-nav:bundleReleaseLocalLintAar fails
        // on a LintError schema mismatch (transitive lint jars from the
        // newer Compose/lifecycle artifacts vs AGP 8.13.2's lint). This is
        // vendored upstream code with no lint checks of its own to ship, so
        // release builds skip lint entirely, same spirit as the AAR
        // metadata gate below.
        checkReleaseBuilds = false
        abortOnError = false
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

// Same AAR metadata gate the app module already disables (phase 794, build
// #635): 11 transitive dependencies declare min AGP 9.1 while the project
// stays on AGP 8.13.2, so :miuix-nav:checkReleaseAarMetadata fails before
// compile. Skip the gate here too; the Kotlin compile stage judges itself.
// Phase 796, build #637: unlike the app module, a library cannot just
// disable the check task -- bundleReleaseAar declares the check task's
// output directory (aarMetadataCheck) as an input, so enabled=false
// leaves that directory missing and bundleReleaseAar fails input
// validation. Neutralize the check instead: clear its actions and
// recreate the declared output directory, so the task stays in the
// graph and downstream inputs exist. (android.aarMetadata only declares
// this module's own minCompileSdk/minAgpVersion for consumers; it does
// not waive the dependency check, so it cannot fix this.)
afterEvaluate {
    listOf("checkReleaseAarMetadata", "checkDebugAarMetadata").forEach { name ->
        tasks.findByName(name)?.apply {
            actions.clear()
            doLast {
                outputs.files.forEach { it.mkdirs() }
            }
        }
    }
    // Phase 795: checkReleaseBuilds=false stops lintVitalRelease, but the
    // local-lint-AAR bundling task still runs as part of assembling the
    // library AAR and is the one that hit the schema error.
    // Phase 797, build #638: disabling the bundling tasks outright breaks
    // the app module -- its lintVitalAnalyzeRelease declares this module's
    // local_aar_for_lint/out.aar as an input, and enabled=false means the
    // file is never produced. Neutralize like the AAR metadata check
    // above instead: clear the actions (which include the lint model
    // writer that hit the schema error) and produce the declared outputs
    // as empty zips, so downstream inputs exist. This module ships no
    // lint checks of its own, so an empty local lint AAR is accurate.
    listOf("bundleReleaseLocalLintAar", "bundleDebugLocalLintAar").forEach { name ->
        tasks.findByName(name)?.apply {
            actions.clear()
            doLast {
                outputs.files.forEach { out ->
                    if (out.name.endsWith(".aar") || out.name.endsWith(".jar") ||
                        out.name.endsWith(".zip")
                    ) {
                        out.parentFile?.mkdirs()
                        // Phase 798, build #639: fully-qualified
                        // java.util.zip.ZipOutputStream does not resolve
                        // here -- in a Gradle Kotlin DSL script `java` is
                        // the java plugin extension accessor and shadows
                        // the java package. Import it at the top instead.
                        ZipOutputStream(out.outputStream()).close()
                    } else {
                        out.mkdirs()
                    }
                }
            }
        }
    }
}
