pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // ReVanced's own Maven registry needs a GitHub token. Its CLI release contains the same patcher.
        ivy("https://github.com/ReVanced/revanced-cli/releases/download") {
            patternLayout { artifact("v[revision]/[module]-[revision]-[classifier].[ext]") }
            metadataSources { artifact() }
            content { includeModule("app.revanced", "revanced-cli") }
        }
    }
}
rootProject.name = "matcha"
include(":app", ":config", ":hooks", ":patches", ":fixture")
