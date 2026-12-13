import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.vanniktech.mavenPublish)
}

group = "im.nmds.oss"
version = "2.0.0"

kotlin {
    androidLibrary {
        namespace = "im.nmds.oss.facehash"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "FacehashUI"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.facehashCore)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
    }
}

mavenPublishing {
    publishToMavenCentral()

    signAllPublications()

    coordinates(group.toString(), "facehash", version.toString())

    pom {
        name = "Facehash"
        description = "Deterministic avatar generation for Kotlin Multiplatform"
        inceptionYear = "2026"
        url = "https://github.com/nomadsim/facehash"
        licenses {
            license {
                name = "MIT"
                url = "https://mit-license.org/"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "nomadsim"
                name = "Nomad Communications LLC"
                url = "https://nmds.im"
            }
        }
        scm {
            url = "https://github.com/nomadsim/facehash"
            connection = "scm:git:https://github.com/nomadsim/facehash.git"
            developerConnection = "scm:git:ssh://git@github.com:nomadsim/facehash.git"
        }
    }
}

// Compose 1.13 fails JS/Wasm builds whose test compilations lack an executable binary (CMP-4906).
// This library has no JS/Wasm UI tests, so the check does not apply.
tasks.matching { it.name.startsWith("checkComposeUiTestConfigurationFor") }.configureEach {
    enabled = false
}
