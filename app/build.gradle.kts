import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The owner's own free TMDB and OMDb keys. They live in local.properties, which
// git ignores, and never in the repo. Without them the app shows sample titles.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String, env: String): String =
    (localProps.getProperty(name) ?: System.getenv(env) ?: "").trim().replace("\"", "")

android {
    namespace = "com.sampraneeth.tvmakeover"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sampraneeth.tvmakeover"
        minSdk = 28
        targetSdk = 34
        versionCode = 2
        versionName = "0.4.0"
        buildConfigField("String", "TMDB_API_KEY", "\"${secret("tmdb.apiKey", "TMDB_API_KEY")}\"")
        buildConfigField("String", "OMDB_API_KEY", "\"${secret("omdb.apiKey", "OMDB_API_KEY")}\"")
        // Optional: opens a title inside its app (Streaming Availability API).
        buildConfigField("String", "STREAMING_API_KEY", "\"${secret("streaming.apiKey", "STREAMING_API_KEY")}\"")
    }

    buildTypes {
        release {
            // Compose runs much faster in a minified release build, so that is
            // the one to put on the TV. It is signed with this Mac's own debug
            // key, which is enough for installing over adb. No keys are in the repo.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        // This app is installed over adb, not through Google Play, so Play's
        // target SDK deadline shouldn't stop a release build.
        disable += "ExpiredTargetSdkVersion"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
    // The real org.json for unit tests (Android's copy only works on a device).
    testImplementation("org.json:json:20240303")
}
