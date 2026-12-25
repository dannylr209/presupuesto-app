plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.dannylr.presupuesto"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dannylr.presupuesto"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "1.5"
    }

    signingConfigs {
        // Firma de debug FIJA y compartida (commiteada en /keystore). Sin esto, cada
        // corrida de GitHub Actions genera su propia keystore de debug al vuelo, y cada
        // APK queda firmado con una llave distinta -> Android rechaza instalar la
        // actualización con "conflicto con un paquete" porque la firma no coincide con
        // la ya instalada. Con una llave fija, todas las versiones futuras se instalan
        // una sobre otra sin problema.
        getByName("debug") {
            storeFile = file("../keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Entidades, DAOs, Room y toda la lógica de negocio (compartidos con la app de iOS).
    implementation(project(":shared"))

    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.core:core-ktx:1.13.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    // Recordatorios de pago en segundo plano
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Bloqueo con huella/PIN al abrir la app
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.6.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
