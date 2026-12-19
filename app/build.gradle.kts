import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// To sign releases with your own key, put its passwords in keystore.properties beside it. Git ignores both.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "app.kompakt.popgun"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.kompakt.popgun"
        minSdk = 26
        targetSdk = 34
        versionCode = 26
        versionName = "1.3.4"
        // On only in the probe build: the switches and the log that tools/probe measures the panel with.
        buildConfigField("boolean", "PROBE", "false")
    }
    // Signed with the author's own key when it's present (it isn't in the repository); otherwise with the debug key.
    val keystore = rootProject.file("popgun.keystore")
    signingConfigs {
        create("release") {
            storeFile = keystore
            storePassword = signing.getProperty("storePassword")
            keyAlias = "popgun"
            keyPassword = signing.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            // R8 takes the app's code to a fraction of its size, and Compose relies on its inlining for speed.
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (signing.isEmpty) "debug" else "release")
        }
        // The release build under another name, for measuring on the phone: it installs beside the real game
        // (app.kompakt.popgun.test) and runs as fast, without touching the saved scores. See tools/probe.
        create("probe") {
            initWith(getByName("release"))
            applicationIdSuffix = ".test"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("boolean", "PROBE", "true")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true }
    testOptions { unitTests.isReturnDefaultValues = true; unitTests.isIncludeAndroidResources = true }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Drawing the screens and whole levels at the Kompakt's size in tests (nothing here ships in the app).
    testImplementation("org.robolectric:robolectric:4.13")
}
