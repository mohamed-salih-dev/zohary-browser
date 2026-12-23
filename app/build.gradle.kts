plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mohamed.salih.zoharybrowser"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mohamed.salih.zoharybrowser"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "2.0"
        // diagnostics are compiled out for the store build: -PzoharyDiag=false
        // The number he publishes in the dashboard uses this same scheme: 1, 2, 3...
        buildConfigField("int", "RELEASE_NUMBER", "11")
        buildConfigField(
            "boolean",
            "DIAGNOSTICS",
            (project.findProperty("zoharyDiag") ?: "true").toString()
        )
        vectorDrawables { useSupportLibrary = true }
        // only the languages the app actually ships in: drops the other locales bundled by
        // androidx and the SDKs, which is pure dead weight in resources.arsc
        resourceConfigurations += listOf("ar", "en", "fr")
        // Unity ships native code for four ABIs; phones are ARM, so the two x86 copies (1.4 MB
        // of the APK) buy nothing on a real device. Emulators and x86 Chromebooks lose out.
        ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
    }

    signingConfigs {
        create("release") {
            val ks = file(System.getenv("ZOHARY_KEYSTORE") ?: "${rootDir}/keystore.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("ZOHARY_STORE_PASSWORD")
                keyAlias = System.getenv("ZOHARY_KEY_ALIAS") ?: "zohary"
                keyPassword = System.getenv("ZOHARY_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // SAF trees (the folder he picks for downloads) are written through DocumentFile
    implementation("androidx.documentfile:documentfile:1.0.1")
    // Unity Ads from Maven so its own dependencies (protobuf, cronet, datastore) come with it
    implementation("com.unity3d.ads:unity-ads:4.22.0")
    // ML Kit text recognition, unbundled: the models come from Play services on first use,
    // so the APK stays small. Latin + Arabic.
    // Unbundled on purpose: the model comes from Google Play services on first use, so the
    // installed app stays small. The bundled model added ~43 MB.
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
