pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "AppLens"

fun hasAndroidSdk(): Boolean {
    if (providers.gradleProperty("withAndroid").orNull == "true") return true
    val envSdk = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    if (!envSdk.isNullOrBlank() && file(envSdk).isDirectory) return true
    val localProps = file("local.properties")
    if (localProps.isFile) {
        val sdkDir = localProps.readLines()
            .firstOrNull { it.trim().startsWith("sdk.dir=") }
            ?.substringAfter("=", "")
            ?.trim()
            ?.replace("\\:", ":")
        if (!sdkDir.isNullOrBlank() && file(sdkDir).isDirectory) return true
    }
    return false
}

include(":core")
if (hasAndroidSdk()) {
    include(":app")
}
