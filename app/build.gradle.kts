// AGP 9 sudah membawa dukungan Kotlin, jadi plugin kotlin-android tidak perlu dipasang.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.zaknis.courthub"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.zaknis.courthub"
        minSdk = 26
        // Tetap 36: mulai targetSdk 37 (Android 17), akses ke server di jaringan lokal diblokir
        // sampai pengguna memberi izin runtime ACCESS_LOCAL_NETWORK.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Penyimpanan token & pengaturan
    implementation(libs.androidx.datastore.preferences)

    // Sinkronisasi notifikasi dan pengingat latihan di latar
    implementation(libs.androidx.work.runtime.ktx)

    // Jaringan
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // Foto profil: menampilkan (Coil) dan membaca orientasi sebelum upload (EXIF)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.exifinterface)

    // Presensi: memindai QR (CameraX + ML Kit) dan membuat gambar QR (ZXing)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
}
