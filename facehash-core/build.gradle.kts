import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.vanniktech.mavenPublish)
}

group = "im.nmds.oss"
version = "2.1.0"

kotlin {
    androidLibrary {
        namespace = "im.nmds.oss.facehash.core"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        // AGP 9 defaults minCompileSdk to compileSdk; this module uses no Android APIs, so don't force consumers onto 37.1.
        aarMetadata {
            minCompileSdk = 1
        }

        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    val xcFramework = XCFramework("FacehashCore")
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "FacehashCore"
            isStatic = true
            xcFramework.add(this)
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
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)

    signAllPublications()

    coordinates(group.toString(), "facehash-core", version.toString())

    pom {
        name = "Facehash Core"
        description = "Pure, platform-agnostic Facehash avatar logic (hashing, scene and projection maths, face geometry)"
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
