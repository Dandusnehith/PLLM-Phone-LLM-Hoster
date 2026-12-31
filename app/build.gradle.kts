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

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
            matchingFallbacks = ["release"]
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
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

    // External Native Build for llama.cpp
    externalNativeBuild {
        cmake {
            path = file("../inference/native/CMakeLists.txt")
            version = providers.gradleProperty("android.cmakeVersion").get()
        }
    }

    // Signing configs (configured via local.properties)
    signingConfigs {
        create("release") {
            storeFile = file(providers.gradleProperty("signing.storeFile").getOrNull() ?: "")
            storePassword = providers.gradleProperty("signing.storePassword").getOrNull()
            keyAlias = providers.gradleProperty("signing.keyAlias").getOrNull()
            keyPassword = providers.gradleProperty("signing.keyPassword").getOrNull()
        }
    }
}

dependencies {
    // Core modules
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:database"))
    implementation(project(":core:network"))
    implementation(project(":core:security"))
    implementation(project(":core:device"))
    implementation(project(":core:monitoring"))

    // Feature modules
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:models"))
    implementation(project(":feature:studio"))
    implementation(project(":feature:server"))
    implementation(project(":feature:connections"))
    implementation(project(":feature:performance"))
    implementation(project(":feature:automations"))
    implementation(project(":feature:settings"))

    // Inference modules
    implementation(project(":inference:api"))
    implementation(project(":inference:llama"))
    implementation(project(":inference:native"))

    // Server modules
    implementation(project(":server:api"))
    implementation(project(":server:runtime"))

    // Model Manager & Data
    implementation(project(":modelmanager"))
    implementation(project(":data"))

    // Android & Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.window)
    implementation(libs.androidx.window.java)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.adaptive)
    implementation(libs.compose.material3.adaptive.navigation.suite)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)

    implementation(libs.navigation.compose)
    implementation(libs.navigation.runtime.ktx)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    kapt(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.datastore.core)

    implementation(libs.workmanager.runtime)

    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.serialization)
    implementation(libs.ktor.client.logging)

    implementation(libs.serialization.json)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    implementation(libs.coil.compose)

    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)

    // Logging
    implementation(libs.logback.classic)
    implementation(libs.slf4j.api)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.truth)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.test.espresso)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.tooling)
    androidTestImplementation(libs.compose.ui.tooling.preview)
}

kapt {
    correctErrorTypes = true
    javacOptions {
        option("-Xlint:unchecked")
    }
}