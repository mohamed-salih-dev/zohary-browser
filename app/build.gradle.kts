import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mohamed.salih.zoharybrowser"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mohamed.salih.vexora"
        minSdk = 24
        targetSdk = 36
        versionCode = 33
        versionName = "1.0"
        // diagnostics are compiled out for the store build: -PzoharyDiag=false
        // The number he publishes in the dashboard uses this same scheme: 1, 2, 3...
        buildConfigField("int", "RELEASE_NUMBER", "33")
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
            // Two ways in, in this order: the CI environment variables, then keystore.properties
            // next to the project. With neither filled the release still builds, just unsigned.
            val propsFile = rootProject.file("keystore.properties")
            val props = Properties()
            if (propsFile.exists()) {
                runCatching { propsFile.inputStream().use { props.load(it) } }
            }
            val ksPath = System.getenv("ZOHARY_KEYSTORE")
                ?: props.getProperty("storeFile")
                ?: "${rootDir}/keystore.jks"
            val ks = file(ksPath)
            val storePass = System.getenv("ZOHARY_STORE_PASSWORD")
                ?: props.getProperty("storePassword")
            val keyPass = System.getenv("ZOHARY_KEY_PASSWORD")
                ?: props.getProperty("keyPassword")
            if (ks.exists() && !storePass.isNullOrBlank() && !keyPass.isNullOrBlank()) {
                storeFile = ks
                storePassword = storePass
                val alias = System.getenv("ZOHARY_KEY_ALIAS")
                    ?: props.getProperty("keyAlias")?.takeIf { a -> a.isNotBlank() }
                    ?: "zohary"
                keyAlias = alias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // set only when the keystore and its password were found; otherwise unsigned, no failure
            signingConfig = if (signingConfigs.getByName("release").storePassword != null) {
                signingConfigs.getByName("release")
            } else {
                null
            }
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
