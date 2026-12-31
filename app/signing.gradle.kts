/**
 * PLLM Release Signing Configuration
 *
 * This file configures release signing for the PLLM Android application.
 *
 * IMPORTANT: Never commit actual keystore files or passwords to version control!
 *
 * Setup Instructions:
 * 1. Create a keystore:
 *    keytool -genkey -v -keystore pllm-release.keystore -alias pllm -keyalg RSA -keysize 2048 -validity 10000
 *
 * 2. Store the keystore file securely (NOT in this repository):
 *    - Place it at: ~/pllm-release.keystore (or your preferred secure location)
 *    - Or configure via environment variables / CI secrets
 *
 * 3. Create local.properties (copy from local.properties.template):
 *    signing.storeFile=../pllm-release.keystore
 *    signing.storePassword=YOUR_STORE_PASSWORD
 *    signing.keyAlias=pllm
 *    signing.keyPassword=YOUR_KEY_PASSWORD
 *
 * 4. For CI/CD (GitHub Actions), add these as repository secrets:
 *    - ANDROID_KEYSTORE_BASE64 (base64 encoded keystore)
 *    - ANDROID_KEYSTORE_PASSWORD
 *    - ANDROID_KEY_ALIAS
 *    - ANDROID_KEY_PASSWORD
 */

import java.io.File
import java.nio.file.Files

// Signing configuration for release builds
android {
    signingConfigs {
        create("release") {
            val storeFile = providers.gradleProperty("signing.storeFile").getOrNull()?.let { File(it) }
            val storePassword = providers.gradleProperty("signing.storePassword").getOrNull()
            val keyAlias = providers.gradleProperty("signing.keyAlias").getOrNull()
            val keyPassword = providers.gradleProperty("signing.keyPassword").getOrNull()

            // Only configure signing if all properties are provided
            if (storeFile != null && storeFile.exists() && storePassword != null && keyAlias != null && keyPassword != null) {
                this.storeFile = storeFile
                this.storePassword = storePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            // Apply signing if configured
            val storeFile = providers.gradleProperty("signing.storeFile").getOrNull()?.let { File(it) }
            if (storeFile != null && storeFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }

            // ProGuard/R8 optimization
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

// Task to verify APK signing
tasks.register("verifyReleaseApk") {
    group = "verification"
    description = "Verifies that the release APK is properly signed"

    doLast {
        val apkFile = File("app/build/outputs/apk/release/app-release.apk")
        if (!apkFile.exists()) {
            throw IllegalStateException("Release APK not found at ${apkFile.absolutePath}")
        }

        // Verify APK signature using apksigner
        val process = ProcessBuilder("apksigner", "verify", "--verbose", apkFile.absolutePath).start()
        val output = process.inputStream.readText()
        val error = process.errorStream.readText()
        val exitCode = process.waitFor()

        if (exitCode != 0) {
            throw IllegalStateException("APK verification failed:\n$error")
        }

        println("✅ APK verification successful:")
        println(output)
    }
}

// Task to generate SHA-256 checksum for release artifacts
tasks.register("generateReleaseChecksums") {
    group = "verification"
    description = "Generates SHA-256 checksums for release artifacts"

    doLast {
        val artifacts = listOf(
            File("app/build/outputs/apk/release/app-release.apk"),
            File("app/build/outputs/bundle/release/app-release.aab")
        )

        for (artifact in artifacts) {
            if (artifact.exists()) {
                val checksum = generateSHA256(artifact)
                val checksumFile = File("${artifact.parent}/${artifact.name}.sha256")
                checksumFile.writeText("$checksum  ${artifact.name}")
                println("✅ Generated checksum for ${artifact.name}: $checksum")
            }
        }
    }
}

private fun generateSHA256(file: File): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    file.inputStream().use { input ->
        var bytesRead = input.read(buffer)
        while (bytesRead != -1) {
            digest.update(buffer, 0, bytesRead)
            bytesRead = input.read(buffer)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}