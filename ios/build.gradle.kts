plugins {
    kotlin("multiplatform") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.9.3"
}

val sharedSources = tasks.register<Sync>("syncSharedAriaSources") {
    from("../app/src/main/kotlin") {
        include(
            "ru/muz/auth/TokenInput.kt",
            "ru/muz/lyrics/LrcParser.kt",
            "ru/muz/lyrics/Lyrics.kt",
            "ru/muz/theme/AppPalette.kt",
            "ru/muz/theme/ColorMath.kt",
            "ru/muz/text/RussianPlural.kt",
        )
    }
    into(layout.buildDirectory.dir("generated/aria"))
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "AriaKit"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(sharedSources)
            dependencies {
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
                implementation(compose.ui)
                implementation("io.ktor:ktor-client-core:3.3.2")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            }
        }
        iosMain.dependencies {
            implementation("io.ktor:ktor-client-darwin:3.3.2")
        }
    }
}
