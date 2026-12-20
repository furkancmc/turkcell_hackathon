plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val robolectricRuntime by configurations.creating {
    isTransitive = false
}

val prepareRobolectricDependencies by tasks.registering(Sync::class) {
    from(robolectricRuntime)
    into(layout.buildDirectory.dir("robolectric-deps"))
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
    }
    buildTypes {
        debug {
            // Include native x86_64 for Android Studio x86_64 emulators (avoids Berberis ARM64
            // translation SIGSEGV in libsherpa-onnx-jni.so static constructors during dlopen).
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    // .onnx dosyalari sikistirilmasin (buyuk model dosyalari assets'ten hizli acilsin)
    androidResources { noCompress += listOf("onnx", "txt", "json") }
    // sherpa "static-link" AAR'inin yalnizca 32-bit x86 kopyasi dinamik libonnxruntime.so getirir;
    // x86_64/arm64-v8a/armeabi-v7a statik gomuludur ve onnxruntime-android ile cakismaz.
    packaging { jniLibs { excludes += listOf("lib/x86/**") } }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Prevents Conscrypt Turkish-locale bug ("Windows".toLowerCase() -> "wındows") in Robolectric
            it.jvmArgs("-Duser.language=en", "-Duser.country=US")
            // Resolve Robolectric Android SDK JAR via Gradle (cached + retried) instead of
            // Robolectric's uncached, zero-retry runtime HttpURLConnection (MavenArtifactFetcher).
            it.dependsOn(prepareRobolectricDependencies)
            it.systemProperty(
                "robolectric.dependency.dir",
                layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath,
            )
            it.systemProperty("robolectric.offline", "true")
        }
    }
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
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ONNX Runtime Mobile (siniflandirici; 1.22.0+ supports Android 15 16 KB ELF page alignment)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")
    // sherpa-onnx: ORT'yi ARM'da STATIK gomen surum. Normal AAR kendi libonnxruntime.so'sunu getirir ve
    // onnxruntime-android ile "duplicate native library" catismasi yapar (x86 icin yukaridaki excludes). fetch_assets.py indirir.
    implementation(files("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"))

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.robolectric:robolectric:4.13")
    robolectricRuntime("org.robolectric:android-all-instrumented:14-robolectric-10818077-i6")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
