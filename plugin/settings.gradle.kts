pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "botMaster-plugin"
include("botMaster", "botMaster-api", "botMaster-common", "pluginExample")
