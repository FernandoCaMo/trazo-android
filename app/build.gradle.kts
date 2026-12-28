import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Firma de producción: los datos de la clave van en keystore.properties (fuera de git, ver README).
// Si no existe, assembleRelease genera un APK sin firmar.
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "io.github.fernandocamo.trazo"
    // compileSdk 36 porque es la plataforma instalada; el comportamiento lo fija targetSdk 35.
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.fernandocamo.trazo"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!propiedadesFirma.isEmpty) {
            create("produccion") {
                storeFile = rootProject.file(propiedadesFirma.getProperty("storeFile"))
                storePassword = propiedadesFirma.getProperty("storePassword")
                keyAlias = propiedadesFirma.getProperty("keyAlias")
                keyPassword = propiedadesFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // RNF-11: R8 reduce, optimiza y ofusca el código; shrinkResources quita los recursos que no se usan.
            isMinifyEnabled = true
            isShrinkResources = true
            if (!propiedadesFirma.isEmpty) signingConfig = signingConfigs.getByName("produccion")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true // BuildConfig.APPLICATION_ID (OSMDroid) y BuildConfig.DEBUG (logs)
    }
}

dependencies {
    // Interfaz: vistas XML + Material 3 + Navigation
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.androidx.swiperefreshlayout) // «Deslizar para actualizar» el catálogo (fase 4)
    // MVVM
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    // Red
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
    // Mapa y ubicación
    implementation(libs.osmdroid)
    implementation(libs.play.services.location)
    // Multimedia (fase 8): vídeo local y en streaming, controles y conversión a 720p H.264
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    // Fugas de memoria de reproductores, Bitmap y fragments (solo en debug, RM-18)
    debugImplementation(libs.leakcanary)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
