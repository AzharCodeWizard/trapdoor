import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "io.github.azharcodewizard.trapdoor.sample.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
        androidResources {
            enable = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            api(project(":trapdoor-core"))
            api(project(":trapdoor-ktor"))
            api(project(":trapdoor-ui"))
            implementation(libs.ktor.client.mock)
            implementation(compose.components.resources)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "io.github.azharcodewizard.trapdoor.sample.resources"
    generateResClass = auto
}
