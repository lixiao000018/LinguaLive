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

rootProject.name = "LinguaLive"

include(":app")
include(":core:ui")
include(":core:common")
include(":core:data")
include(":core:model")
include(":feature:voice")
include(":feature:text")
include(":feature:camera")
include(":feature:history")
include(":feature:settings")
include(":feature:langpack")
include(":engine:translator")
include(":engine:asr")
include(":engine:tts")
include(":engine:ocr")
