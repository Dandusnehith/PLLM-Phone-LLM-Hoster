plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.dsdexdev.pllm"
    compileSdk = providers.gradleProperty("android.compileSdk").get().toInt()
    ndkVersion = providers.gradleProperty("android.ndkVersion").get()

    defaultConfig {
        applicationId = "com.dsdexdev.pllm"
        minSdk = providers.gradleProperty("android.minSdk").get().toInt()
        targetSdk = providers.gradleProperty("android.targetSdk").get().toInt()
        versionCode = providers.gradleProperty("android.versionCode").get().toInt()
        versionName = providers.gradleProperty("android.versionName").get()
        vectorDrawables.useSupportLibrary = true

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters = providers.gradleProperty("android.abiFilters").get().split(",")
        }

        // Hilt
        javaCompileOptions {
            annotationProcessorOptions {
                arguments += mapOf("hiltAggregatedComponentNames" to "com.dsdexdev.pllm.PLLMApplication")
            }
        }
    }

    // Build types: debug + unsigned release (no Google Play Store needed)
    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
            matchingFallbacks = ["release"]
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")

            // Unsigned release (for direct install, no Play Store)
            // Signing is optional - if keystore provided, it signs; if not, builds unsigned
            val storeFile = providers.gradleProperty("signing.storeFile").getOrNull()?.let { File(it) }
            if (storeFile != null && storeFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // If no keystore, builds UNSIGNED APK (installable with adb install -t)
        }
    }

    // Build variant: unsignedRelease (for free distribution without Play Store)
    buildTypes {
        create("unsignedRelease") {
            initWith(getByName("release"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Always unsigned - for direct install via adb/APK
            signingConfig = null
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-Xopt-in=kotlin.RequiresOptIn",
            "-Xopt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-Xopt-in=androidx.compose.material.ExperimentalMaterialApi",
            "-Xopt-in=androidx.window.ExperimentalWindowApi"
        )
    }

    composeOptions {
        kotlinCompilerExtensionVersion = providers.gradleProperty("compose.compiler.version").get()
    }

    packagingOptions {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE,NOTICE}/*"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }

    buildFeatures {
        compose = true
        viewBinding = true
        dataBinding = false
    }

    externalNativeBuild {
        cmake {
            path = file("../inference/native/CMakeLists.txt")
            version = providers.gradleProperty("android.cmakeVersion").get()
        }
    }

    // Signing configs (optional - only if keystore provided)
    signingConfigs {
        create("release")
    }

    // APK splits for smaller downloads
    splits {
        abi {
            enable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            universalApk = true
        }
    }

    // Bundle config (for potential future Play Store use)
    bundle {
        language {
            enableSplit = true
        }
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }
    }
}

// Apply signing configuration (if keystore provided)
apply(from = "signing.gradle.kts")