pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        // COUI with the menu checkbox moved, built by the workflow
        mavenLocal { content { includeVersion("io.github.itoseo", "coui", "17.0.2.1") } }
        google(); mavenCentral()
    }
}
rootProject.name = "Swiftlet"
include(":app")
