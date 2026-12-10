plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.uyanik.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.uyanik.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    // .onnx dosyalari sikistirilmasin (buyuk model dosyalari assets'ten hizli acilsin)
    androidResources { noCompress += listOf("onnx", "txt", "json") }
    // Yalnizca ARM hedefleniyor (abiFilters). sherpa "static-link" AAR'inin x86 kopyasi yine de dinamik
    // libonnxruntime.so getiriyor ve onnxruntime-android ile cakisiyor; x86/x86_64'u paketlemeden cikar.
    packaging { jniLibs { excludes += listOf("lib/x86/**", "lib/x86_64/**") } }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ONNX Runtime Mobile (siniflandirici)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
    // sherpa-onnx: ORT'yi ARM'da STATIK gomen surum. Normal AAR kendi libonnxruntime.so'sunu getirir ve
    // onnxruntime-android ile "duplicate native library" catismasi yapar (x86 icin yukaridaki excludes). fetch_assets.py indirir.
    implementation(files("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"))

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
