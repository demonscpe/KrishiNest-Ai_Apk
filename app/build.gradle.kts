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
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?)
            ?.takeIf { it.isNotBlank() }
            ?: androidEnv.getProperty("API_BASE_URL")?.takeIf { it.isNotBlank() }
            ?: "http://10.0.2.2:8001"
        val apiBaseUrlDevice = androidEnv.getProperty("API_BASE_URL_DEVICE")
            ?.takeIf { it.isNotBlank() }
            ?: apiBaseUrl
        val firebaseProjectId = androidEnv.getProperty("FIREBASE_PROJECT_ID")
            ?.takeIf { it.isNotBlank() }
            ?: "krishinest-ai"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "API_BASE_URL_DEVICE", "\"$apiBaseUrlDevice\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"$firebaseProjectId\"")
    }

    buildTypes {
        release {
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
