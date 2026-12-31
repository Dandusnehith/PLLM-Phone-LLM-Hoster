plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
}

android {
    namespace = "com.dsdexdev.pllm.inference.native"
    compileSdk = providers.gradleProperty("android.compileSdk").get().toInt()

    defaultConfig {
        minSdk = providers.gradleProperty("android.minSdk").get().toInt()
        targetSdk = providers.gradleProperty("android.targetSdk").get().toInt()
        versionCode = providers.gradleProperty("android.versionCode").get().toInt()
        versionName = providers.gradleProperty("android.versionName").get()

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17 -O3 -DNDEBUG"
                arguments += "-DANDROID_STL=c++_shared"
                abiFilters = providers.gradleProperty("android.abiFilters").get().split(",")
            }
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
        compose = false
    }

    externalNativeBuild {
        cmake {
            path = file("CMakeLists.txt")
            version = providers.gradleProperty("android.cmakeVersion").get()
        }
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":inference:api"))

    testImplementation(libs.junit)
}