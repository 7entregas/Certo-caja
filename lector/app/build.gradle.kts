plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "pe.sieteentregas.certo.lector"
    compileSdk = 34
    defaultConfig {
        applicationId = "pe.sieteentregas.certo.lector"
        minSdk = 26
        targetSdk = 34
        versionCode = build
        versionName = "1.0.$build"
    }
    // Firma fija: la llave vive en los secretos de GitHub (LECTOR_FIRMA y LECTOR_CLAVE),
    // nunca en este repositorio. Actions la escribe en un archivo temporal al compilar.
    val llave = System.getenv("LECTOR_FIRMA_ARCHIVO")
    signingConfigs {
        if (llave != null) create("fija") {
            storeFile = file(llave)
            storeType = "pkcs12"
            storePassword = System.getenv("LECTOR_CLAVE")?.trim()
            keyAlias = "certo"
            keyPassword = System.getenv("LECTOR_CLAVE")?.trim()
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (llave != null) signingConfig = signingConfigs.getByName("fija")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
