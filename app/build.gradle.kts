plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.nextmatchwidget.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.matchly.nextMatchWidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "2.3.0"

        // AdMob IDs (test IDs — override w buildTypes)
        buildConfigField("String", "ADMOB_APP_ID",
            "\"ca-app-pub-9680788994257403~4675591265\"")
        buildConfigField("String", "ADMOB_BANNER_ID",
            "\"ca-app-pub-3940256099942544/6300978111\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID",
            "\"ca-app-pub-3940256099942544/1033173712\"")

        // API key football-data.org
        buildConfigField("String", "FOOTBALL_API_KEY",
            "\"663a4e3dfc984989bb125c9b08ae888b\"")
    }

    signingConfigs {
        // Wspólny klucz debug (repo + CI) — kolejne APK z GitHub Actions
        // instalują się jako aktualizacja, bez utraty danych testowych.
        getByName("debug") {
            storeFile = file("keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            // Dev mode — premium włączone, reklamy testowe, osobne App ID
            buildConfigField("Boolean", "FORCE_PREMIUM", "true")
            buildConfigField("String", "ADMOB_BANNER_ID",
                "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID",
                "\"ca-app-pub-3940256099942544/1033173712\"")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isDebuggable = true
        }
        release {
            // Produkcja — premium tylko po zakupie, prawdziwe ID reklam
            buildConfigField("Boolean", "FORCE_PREMIUM", "false")
            buildConfigField("String", "ADMOB_BANNER_ID",
                "\"ca-app-pub-9680788994257403/7579443432\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID",
                "\"ca-app-pub-9680788994257403/7694709068\"")

            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isDebuggable = false
        }
        // Do użytku własnego: release z R8 (mniejszy i szybszy APK), Premium włączone,
        // podpisany kluczem debug i z tym samym App ID co debug — instaluje się jako aktualizacja.
        create("personal") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("Boolean", "FORCE_PREMIUM", "true")
            buildConfigField("String", "ADMOB_BANNER_ID",
                "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID",
                "\"ca-app-pub-3940256099942544/1033173712\"")
            applicationIdSuffix = ".debug"
            matchingFallbacks += listOf("release")
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // ./gradlew testDebugUnitTest -Pscreenshots=true  → zapis zrzutów do docs/screenshots
                it.systemProperty("matchly.screenshots", project.findProperty("screenshots") ?: "false")
                it.systemProperty("matchly.screenshotDir", rootProject.file("docs/screenshots").absolutePath)
                // Zwykły build pomija test zrzutów (Robolectric pobiera duży plik z Mavena — wolno i bywa zawodne)
                if (project.findProperty("screenshots") != "true") it.exclude("**/ScreenshotTest*")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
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
    // Glance — widgety Compose
    implementation("androidx.glance:glance-appwidget:1.1.0")
    implementation("androidx.glance:glance-material3:1.1.0")

    // Retrofit — API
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

    // Google Play Billing
    implementation("com.android.billingclient:billing-ktx:7.0.0")

    // Compose BOM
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

    // Testy jednostkowe (wymagane przez ExampleUnitTest.kt)
    testImplementation("junit:junit:4.13.2")
    // Zrzuty ekranu do README (Robolectric + Compose, tylko testy — nie trafia do APK)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.09.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}