import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    kotlin("multiplatform")
    id("com.android.library")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Nombre del framework que consume el proyecto de Xcode (ver iosApp/project.yml).
val xcfName = "shared"
val xcFramework = XCFramework(xcfName)

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = xcfName
            isStatic = true
            xcFramework.add(this)
        }
    }

    sourceSets {
        commonMain.dependencies {
            // `api`, no `implementation`: el módulo `app` (Android) consume directamente
            // los tipos de Room y de coroutines a través de las clases de `:shared`
            // (AppDatabase/DAOs/StateFlow), así que necesitan quedar en su classpath.
            api("androidx.room:room-runtime:2.8.4")
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
            implementation("androidx.sqlite:sqlite-bundled:2.6.2")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        androidMain.dependencies {
            implementation("androidx.core:core-ktx:1.13.1")
        }

        // kotlinx-datetime 0.7.x reexpone Clock/Instant desde kotlin.time (todavía
        // @ExperimentalTime ahí). Usamos Clock.System en varios puntos (Time.kt,
        // SettingsRepository.kt, CsvBuilder.kt) — más simple optar por el módulo
        // entero que andar anotando cada sitio con @OptIn.
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }
    }
}

android {
    namespace = "com.dannylr.presupuesto.shared"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", "androidx.room:room-compiler:2.8.4")
    add("kspIosX64", "androidx.room:room-compiler:2.8.4")
    add("kspIosArm64", "androidx.room:room-compiler:2.8.4")
    add("kspIosSimulatorArm64", "androidx.room:room-compiler:2.8.4")
}
