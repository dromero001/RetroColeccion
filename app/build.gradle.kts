import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Firma propia para poder instalar actualizaciones encima sin perder los datos.
// Guarda el fichero keystore/firma.jks: sin él, una versión nueva no se podrá instalar encima de la anterior.
val firmaProps = Properties().apply {
    val f = rootProject.file("keystore/firma.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "es.retrocoleccion"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "es.retrocoleccion"
        minSdk = 26
        targetSdk = 37
        versionCode = 20
        versionName = "3.6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Sabor «publica»: sin fuente automática de precios; valor de mercado a mano y botones «Consultar precio en…».
    flavorDimensions += "fuente"
    productFlavors {
        create("publica") {
            dimension = "fuente"
            isDefault = true
        }
    }

    signingConfigs {
        if (firmaProps.isNotEmpty()) {
            create("propia") {
                storeFile = rootProject.file(firmaProps.getProperty("storeFile"))
                storePassword = firmaProps.getProperty("storePassword")
                keyAlias = firmaProps.getProperty("keyAlias")
                keyPassword = firmaProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Solo procesadores de móvil (ARM): las librerías x86 solo sirven para emuladores.
            ndk { abiFilters += setOf("arm64-v8a", "armeabi-v7a") }
            signingConfig = signingConfigs.findByName("propia") ?: signingConfigs.getByName("debug")
        }
        // Variante de demostración: otra app («.demo»), firmada con la clave de depuración,
        // que con la base vacía carga datos de ejemplo inventados (src/demo/). Sirve para las capturas del README.
        create("demo") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".demo"
            ndk { abiFilters += setOf("arm64-v8a", "armeabi-v7a") }
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/INDEX.LIST",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.exifinterface:exifinterface:1.4.1")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    implementation("io.coil-kt.coil3:coil-compose:3.6.3")
    // Escáner de Google que detecta los bordes de la caja o el cartucho y recorta la foto (sin permiso de cámara)
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0")
    // Escáner de códigos de barras de Google (no necesita permiso de cámara)
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    // Tarea nocturna de actualización de precios
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    // Editor para girar y recortar fotos
    implementation("com.vanniktech:android-image-cropper:4.7.0")
    // Lectura de códigos de barras en las fotos (en el móvil, sin internet). Misma API en las dos variantes:
    // en la app para el móvil el modelo lo da Google Play (APK más ligera); en la de pruebas va incluido,
    // porque el emulador de desarrollo no tiene Google Play.
    releaseImplementation("com.google.android.gms:play-services-mlkit-barcode-scanning:18.3.1")
    debugImplementation("com.google.mlkit:barcode-scanning:17.3.0")
    "demoImplementation"("com.google.mlkit:barcode-scanning:17.3.0")
    // Reconocimiento de texto en el propio móvil (modelo incluido en la app, sin internet)
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.json:json:20260814")
}
