plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val versionCodeFromEnv: Int = System.getenv("PITTO_VERSION_CODE")?.toIntOrNull() ?: 1
val versionNameFromEnv: String = System.getenv("PITTO_VERSION_NAME")
    ?: if (versionCodeFromEnv > 1) "1.0.$versionCodeFromEnv" else "1.0.0"

android {
    namespace = "app.pitto"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.pitto"
        minSdk = 31
        targetSdk = 35
        versionCode = versionCodeFromEnv
        versionName = versionNameFromEnv

        // Adres bazowy danych (GitHub Pages tego repo). Jedyne miejsce w kodzie.
        buildConfigField("String", "DATA_BASE_URL", "\"https://cooreo.github.io/Pittro/data/\"")
    }

    signingConfigs {
        create("release") {
            val path = System.getenv("PITTO_KEYSTORE_PATH")
            if (!path.isNullOrBlank()) {
                val store = file(path)
                if (store.exists()) {
                    storeFile = store
                    val password = System.getenv("PITTO_KEYSTORE_PASSWORD") ?: "pitto-release"
                    storePassword = password
                    keyAlias = System.getenv("PITTO_KEY_ALIAS") ?: "pitto"
                    keyPassword = System.getenv("PITTO_KEY_PASSWORD") ?: password
                }
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (signingConfigs.getByName("release").storeFile != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("androidx.work:work-runtime-ktx:2.9.1")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
