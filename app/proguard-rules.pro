# PLLM ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class * extends dagger.hilt.android.HiltApplication

# Keep Room entities and DAOs
-keep class com.dsdexdev.pllm.core.database.** { *; }

# Keep Kotlin serialization
-keep class kotlinx.serialization.** { *; }
-keep class com.dsdexdev.pllm.core.common.** { *; }

# Keep Ktor classes
-keep class io.ktor.** { *; }
-keep class kotlinx.coroutines.** { *; }

# Keep native library
-keep class com.dsdexdev.pllm.inference.llama.LlamaCppEngine { *; }

# Keep PLLM application and main classes
-keep class com.dsdexdev.pllm.PLLMApplication { *; }
-keep class com.dsdexdev.pllm.MainActivity { *; }
-keep class com.dsdexdev.pllm.server.runtime.PLLMServer { *; }

# Keep ViewModels
-keep class com.dsdexdev.pllm.MainViewModel { *; }

# Keep Compose
-keep class androidx.compose.** { *; }
-keep class androidx.lifecycle.** { *; }

# Keep OkHttp
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Keep Coil
-keep class coil3.** { *; }
-keep class io.coilkt.** { *; }

# Don't warn about missing classes
-dontwarn kotlinx.coroutines.**
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil3.**
-dontwarn kotlinx.serialization.**

# Don't warn about Netty optional dependencies (SSL/native transport, logging)
-dontwarn io.netty.internal.tcnative.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.eclipse.jetty.npn.**
-dontwarn reactor.blockhound.integration.**

# Optimize
-optimizationpasses 5
-allowaccessmodification