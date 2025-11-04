plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services) // Google Services Gradle Plugin
}

android {
    namespace = "com.example.vitaly"
    compileSdk = 34 // Mantenemos la versión 34

    defaultConfig {
        applicationId = "com.example.vitaly"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // Asegúrate de que tu JDK sea compatible con Java 11 en tu entorno de desarrollo
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // AndroidX Libraries (Android Jetpack) - Consolidado
    implementation(libs.appcompat) // androidx.appcompat:appcompat
    implementation(libs.material) // com.google.android.material:material (versión consolidada más reciente abajo)
    implementation(libs.activity) // androidx.activity:activity
    implementation(libs.constraintlayout) // androidx.constraintlayout:constraintlayout
    implementation(libs.cardview) // androidx.cardview:cardview
    implementation("androidx.recyclerview:recyclerview:1.3.2") // RecyclerView (versión más reciente)

    // Firebase Platform BOM - IMPORTANTE para manejar versiones de Firebase
    // Todas las dependencias de Firebase deben usar esta plataforma.
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))

    // Firebase Libraries (usando BOM para gestionar versiones) - Consolidado
    implementation("com.google.firebase:firebase-database") // Firebase Realtime Database
    implementation("com.google.firebase:firebase-auth")     // Firebase Authentication
    implementation("com.google.firebase:firebase-storage")   // Firebase Storage
    implementation("com.google.firebase:firebase-messaging") // Firebase Cloud Messaging (FCM)
    implementation("com.google.firebase:firebase-functions") // Firebase Functions

    // Google Play Services
    implementation("com.google.android.gms:play-services-maps:18.2.0") // Google Maps

    // ImagePicker Library
    implementation("com.github.dhaval2404:imagepicker:2.1")

    // Glide Library (para cargar imágenes)
    implementation("com.github.bumptech.glide:glide:4.16.0") // Última versión de Glide
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    // Gson Library (para JSON, usado en EmergencyContactsActivity)
    implementation("com.google.code.gson:gson:2.10.1") // Última versión de Gson

    // MPAndroidChart Library (para gráficos)
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Testing Libraries
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}