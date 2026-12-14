pluginManagement {
    repositories {
        // Maven Central must be first: the local mirror returns 502 for plugin markers.
        maven("https://repo.maven.apache.org/maven2")
        maven("https://maven.aliyun.com/repository/google")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://repo.maven.apache.org/maven2")
    }
}

rootProject.name = "SchoolSchedule"

include(
    ":app",
    ":core:designsystem",
    ":core:domain",
    ":core:data",
    ":core:widget",
    ":feature:today",
    ":feature:schedule",
    ":feature:settings",
)
