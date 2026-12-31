buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        val agp = libs.plugins.androidApplication.get()
        val kotlin = libs.plugins.kotlinAndroid.get()
        val compose = libs.plugins.kotlinCompose.get()
        val serialization = libs.plugins.kotlinSerialization.get()
        val hilt = libs.plugins.hilt.get()
        classpath(agp)
        classpath(kotlin)
        classpath(compose)
        classpath(serialization)
        classpath(hilt)
    }
}

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinCompose) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.hilt) apply false
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://maven.pkg.jetbrains.space/public/p/compose/dev") }
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}