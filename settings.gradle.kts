pluginManagement {
    repositories {
        google()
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

rootProject.name = "apex-primehome"

include(
    ":app",
    ":sub01-core-shell-lifecycle",
    ":sub02-desktop-grid-engine",
    ":sub03-dock-search-bar",
    ":sub04-widget-hosting-engine",
    ":sub05-folders-app-drawer",
    ":sub06-backup-theme-iconpack",
    ":sub07-gestures-widgets-integration",
    ":sub08-app-shell-build-release",
    ":sub09-launcher-telemetry-diagnostics"
)
