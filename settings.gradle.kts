pluginManagement {
    repositories {
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }
        google()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal()
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }
        google()
        maven { url = uri("https://plugins.gradle.org/m2/") }
        maven {
            url = uri("https://jitpack.io")
            content { includeGroup("com.github.h1s97x") }
        }
    }
}

rootProject.name = "ZenKit Weather"
include(":app")

val zenkitCommonPath = providers.gradleProperty("zenkitCommonPath")
if (zenkitCommonPath.isPresent) {
    includeBuild(zenkitCommonPath.get()) {
        dependencySubstitution {
            substitute(module("com.github.h1s97x:common")).using(project(":common"))
        }
    }
}
