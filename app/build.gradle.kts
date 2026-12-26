plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "dev.tachyon.sentinel"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.tachyon.sentinel"
        minSdk = 31
        targetSdk = 36
        // every CI build gets a higher version, so Android installs it as an update
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = build
        // CI sets this: "1.0.0" for a tagged release, "1.0.0-preview.N" for every other build
        versionName = System.getenv("SENTINEL_VERSION") ?: "dev.$build"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release key never lives in the repo: CI writes it from Actions secrets, and on your own machine you point
    // SENTINEL_KEYSTORE at the .jks. Without it the release build falls back to the debug key, and CI won't publish it.
    val releaseKey = System.getenv("SENTINEL_KEYSTORE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKey != null) create("release") {
            storeFile = releaseKey; storePassword = System.getenv("SENTINEL_KEYSTORE_PASSWORD")
            keyAlias = "sentinel"; keyPassword = System.getenv("SENTINEL_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (releaseKey != null) "release" else "debug")
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.datastore.preferences)
    implementation(libs.serialization.json)
    implementation(libs.zxing.core)
    // installs the baseline profile on APKs that don't come from Play (GitHub, Orion), so their first start is quick too
    implementation(libs.profileinstaller)
    // the profile comes from :baselineprofile walking through the app on an emulator (the "profile" workflow)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

// The "profile" workflow records it and the result is committed; builds just pick up src/release/generated/baselineProfiles.
// The startup part also orders the dex files, so the code the first frame needs is read first.
baselineProfile { automaticGenerationDuringBuild = false; dexLayoutOptimization = true }

tasks.withType<Test> { testLogging { events("passed", "failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
