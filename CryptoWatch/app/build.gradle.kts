import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val coinCapApiKey = providers.fileContents(rootProject.layout.projectDirectory.file("secrets.properties"))
    .asText.map { contents ->
        Properties().apply { load(contents.reader()) }.getProperty("COINCAP_API_KEY", "").trim()
    }.orElse("")

android {
    namespace = "com.example.cryptowatch"
    compileSdk {
        version = release(37)
    }

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        val escapedKey = coinCapApiKey.get().replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "COINCAP_API_KEY", "\"$escapedKey\"")
        applicationId = "com.example.cryptowatch"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}