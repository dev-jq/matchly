plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.nextmatchwidget.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nextmatchwidget.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // ID reklam dostępne w kodzie przez BuildConfig
        buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-9680788994257403~4675591265\"")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-9680788994257403/7579443432\"") // final ID
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-9680788994257403/7694709068\"") // final interstitial
    }

    buildTypes {
        debug {
            // Debug — reklamy testowe włączone automatycznie
            buildConfigField("Boolean", "FORCE_PREMIUM", "false")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/6300978111\"") // test ID
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"") // test interstitial
            applicationIdSuffix = ".debug" // osobna apka na telefonie
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true // włącz ProGuard dla release
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("Boolean", "FORCE_PREMIUM", "false")
            signingConfig = signingConfigs.getByName("debug")
            // ADMOB_BANNER_ID dziedziczy z defaultConfig
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true // wymagane żeby BuildConfig działał
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    // Glance — widgety
    implementation("androidx.glance:glance-appwidget:1.1.0")
    implementation("androidx.glance:glance-material3:1.1.0")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Coil — obrazki
    implementation("io.coil-kt:coil-compose:2.6.0")

    // AdMob
    implementation("com.google.android.gms:play-services-ads:23.1.0")

    // Compose BOM — jeden wpis zarządza wersjami
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation("androidx.appcompat:appcompat:1.7.0")
}