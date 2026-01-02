plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

android {
    namespace = "com.bazrkar.perpwalletapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bazrkar.perpwalletapp"
        minSdk = 26
        targetSdk = 36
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

    // Java / Kotlin 17
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // اگر خواستی بعداً از کتابخانه‌های جدید جاوا استفاده کنی:
        // isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    // با Kotlin 2.0.21 باید نسخه کامپایلر Compose = 1.7.2 باشد
    composeOptions {
        kotlinCompilerExtensionVersion = "1.7.2"
    }

    packaging {
        resources {
            excludes += "META-INF/AL2.0"
            excludes += "META-INF/LGPL2.1"
        }
    }
}

dependencies {
    // --- AndroidX / Compose ---
    implementation("androidx.media3:media3-exoplayer:1.2.0")
    implementation("androidx.media3:media3-ui:1.2.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation ("com.google.zxing:core:3.5.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // --- Coroutines (سازگار با Kotlin 2.x) ---
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // --- Web3 / Network ---
    implementation("org.web3j:core:4.9.7") {
        // حذف bcprov قدیمی برای جلوگیری از duplicate class
        exclude(group = "org.bouncycastle", module = "bcprov-jdk15on")
    }
    // نسخه جدید BouncyCastle برای Crypto
    implementation("org.bouncycastle:bcprov-jdk18on:1.78.1")

    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    // --- JSON ---
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.15.2")

    // --- ذخیره‌سازی امن ---
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // (اختیاری اگر desugaring فعال کردی)
    // coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // --- تست ---
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
