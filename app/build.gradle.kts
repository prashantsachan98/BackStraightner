
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.tiltsensor"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        debug {
            // Enable code minification
            isMinifyEnabled = true


        }
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    kotlin {
        jvmToolchain(17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.01.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(libs.androidx.monitor)
    // JUnit for unit testing
    testImplementation("junit:junit:4.13.2")
    // AndroidX Test libraries for instrumentation testing
    androidTestImplementation("androidx.test.ext:junit:1.1.5") // For Android instrumentation tests
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1") // For UI testing

}

// Rest of the application code remains the same...