dependencyResolutionManagement {
    repositories {
        google()
        // Google's official mirror of Maven Central. Central answers 429 (Too Many Requests) to CI runners;
        // what the mirror lacks still comes from mavenCentral().
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
    @Suppress("UnstableApiUsage")
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
