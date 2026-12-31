pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.android.application" || requested.id.id == "com.android.library" || requested.id.id == "org.jetbrains.kotlin.android") {
                useModule("com.android.tools.build:gradle:8.5.0")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://maven.pkg.jetbrains.space/public/p/compose/dev") }
    }
    versionCatalogs {
        create("libs") {
            from(files("gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "PLLM"

include(":app")
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:network")
include(":core:security")
include(":core:device")
include(":core:monitoring")
include(":feature:dashboard")
include(":feature:models")
include(":feature:studio")
include(":feature:server")
include(":feature:connections")
include(":feature:performance")
include(":feature:automations")
include(":feature:settings")
include(":inference:api")
include(":inference:llama")
include(":inference:native")
include(":server:api")
include(":server:runtime")
include(":modelmanager")
include(":data")