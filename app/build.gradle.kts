plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.airctl"
    // Compose 1.13 requires compiling against 37.1
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "app.airctl"
        // Android 12+: one permission model (BLUETOOTH_CONNECT), the target phone runs Android 17
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    // Per-app language in Android settings (English default, German); see res/resources.properties
    androidResources { generateLocaleConfig = true }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Optional, gitignored: manufacturer product images for private builds (see .gitignore).
    // On the build types (not main) so they may override main resources, e.g. the launcher icon.
    for (type in listOf("debug", "release")) sourceSets[type].res.directories.add("src/vendor/res")
    // Optional, gitignored: earbud frames recorded on a phone, played back in the emulator (debug only)
    sourceSets["debug"].assets.directories.add("src/vendor/assets")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.vico.compose)
    implementation(libs.material.kolor)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
