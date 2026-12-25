// Google's copy of Maven Central comes before Maven Central itself: Maven Central limits how
// often one address may download, and the CI runners share addresses, so builds stopped with
// "429 Too Many Requests" before compiling. Anything the copy doesn't have yet (a version
// published minutes ago) is still looked up in Maven Central. (pluginManagement runs before the
// rest of this file, so the address is written out in both blocks.)

pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralGoogleMirror" }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralGoogleMirror" }
        mavenCentral()
    }
}
rootProject.name = "MiliGames"
include(":app")
