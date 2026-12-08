pluginManagement {
    repositories {
        google()
        maven {
            name = "googleMavenCentralMirrorAsia"
            url = uri("https://maven-central-asia.storage-download.googleapis.com/maven2")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven {
            name = "googleMavenCentralMirrorAsia"
            url = uri("https://maven-central-asia.storage-download.googleapis.com/maven2")
        }
        mavenCentral()
        exclusiveContent {
            forRepository {
                ivy {
                    name = "flowvidMedia3Ffmpeg"
                    url = uri("https://github.com/flow-vid/flowvid-ffmpeg-android/releases/download")
                    patternLayout {
                        artifact("v[revision]/[artifact]-v[revision].[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeGroup("io.github.flowvid") }
        }
    }
}
rootProject.name = "Rain"

include(":app")
include(":core:contracts")
include(":core:hub")
