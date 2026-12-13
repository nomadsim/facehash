import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.vanniktech.mavenPublish)
}

group = "im.nmds.oss"
version = "2.0.0"

kotlin {
    androidTarget {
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

android {
    namespace = "im.nmds.oss.facehash.core"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

mavenPublishing {
    publishToMavenCentral()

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
