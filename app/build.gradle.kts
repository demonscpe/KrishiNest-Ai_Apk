import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}

val androidEnv = Properties().apply {
    val envFile = rootProject.file("android.env")
    if (envFile.isFile) {
        envFile.inputStream().use { load(it) }
    }
}

val keystoreProps = Properties().apply {
    val ksFile = rootProject.file("keystore.properties")
    if (ksFile.isFile) {
        ksFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.krishinest_ai"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Matches google-services.json client package_name ("com.krishinest.ai")
        applicationId = "com.krishinest.ai"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?)
            ?.takeIf { it.isNotBlank() }
            ?: androidEnv.getProperty("API_BASE_URL")?.takeIf { it.isNotBlank() }
            ?: "https://krishinest-ai-api.onrender.com"
        val apiBaseUrlDevice = androidEnv.getProperty("API_BASE_URL_DEVICE")
            ?.takeIf { it.isNotBlank() }
            ?: "https://krishinest-ai-api.onrender.com"
        val firebaseProjectId = androidEnv.getProperty("FIREBASE_PROJECT_ID")
            ?.takeIf { it.isNotBlank() }
            ?: "krishinest-ai"
        val apiCertPinSha256 = androidEnv.getProperty("API_CERT_PIN_SHA256")
            ?.takeIf { it.isNotBlank() }
            ?: ""
        val apiCertPinBackupSha256 = androidEnv.getProperty("API_CERT_PIN_BACKUP_SHA256")
            ?.takeIf { it.isNotBlank() }
            ?: ""
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "API_BASE_URL_DEVICE", "\"$apiBaseUrlDevice\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"$firebaseProjectId\"")
        buildConfigField("String", "API_CERT_PIN_SHA256", "\"$apiCertPinSha256\"")
        buildConfigField("String", "API_CERT_PIN_BACKUP_SHA256", "\"$apiCertPinBackupSha256\"")
    }

    signingConfigs {
        val storePath = keystoreProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
        if (storePath != null && rootProject.file(storePath).isFile) {
            create("release") {
                storeFile = rootProject.file(storePath)
                storePassword = keystoreProps.getProperty("storePassword", "")
                keyAlias = keystoreProps.getProperty("keyAlias", "")
                keyPassword = keystoreProps.getProperty("keyPassword", "")
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
