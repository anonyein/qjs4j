pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "qjs4j"

if (providers.gradleProperty("androidSmoke").orNull == "true") {
    include(":android-smoke")
}
