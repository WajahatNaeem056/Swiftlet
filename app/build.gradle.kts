plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.chaquo.python")
}

android {
    namespace = "com.wajahatnaeem.Swiftlet"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.wajahatnaeem.Swiftlet"
        minSdk = 31
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.0"
        ndk { abiFilters += "arm64-v8a" }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")?.ifEmpty { null } ?: "android"
            keyAlias = System.getenv("KEY_ALIAS")?.ifEmpty { null } ?: "AndroidDebugKey"
            keyPassword = System.getenv("KEY_PASSWORD")?.ifEmpty { null } ?: "android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }
    flavorDimensions += "store"
    productFlavors {
        create("github") { dimension = "store" }
        create("play") { dimension = "store" }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    packaging { jniLibs { useLegacyPackaging = true } }
}

kotlin { jvmToolchain(17) }

chaquopy {
    defaultConfig {
        version = "3.12"
        pip {
            options("--find-links", file("wheels").absolutePath)
            install("telethon==1.46.0")
            install("yt-dlp==2026.12.12")
            install("yt-dlp-ejs==0.9.0")       // the version this yt-dlp expects
        }
    }
}

dependencies {
    implementation("io.github.itoseo:coui:17.0.2.1")
    implementation("io.github.itoseo:coui-icons:17.0.2")
    implementation("androidx.compose.foundation:foundation:1.13.0")
    implementation("androidx.activity:activity-compose:1.13.0")
}
