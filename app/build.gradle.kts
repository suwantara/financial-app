import java.util.Properties

// Kunci tanda tangan release: file keystore.properties di root (di-gitignore)
// menunjuk keystore di luar repo. Bila file tidak ada (misalnya clone baru),
// release memakai keystore debug agar build tetap jalan.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// Null bila keystore.properties belum ada: release akan jatuh ke keystore debug.
val releaseStorePath: String? = keystoreProperties["storeFile"] as String?

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "id.pribadi.keuanganv2"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "id.pribadi.keuanganv2"
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "0.16.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        // BuildConfig.VERSION_NAME dipakai footer Lainnya agar penguji
        // bisa melaporkan versi aplikasi yang dipakainya.
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            if (releaseStorePath != null) {
                // rootProject.file: path "release-key.jks" di keystore.properties
                // dihitung dari root proyek, bukan folder modul app/.
                storeFile = rootProject.file(releaseStorePath)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            // Bertanda tangan keystore release pribadi (keystore.properties).
            // Keystore ini HARUS tetap dipertahankan: update APK hanya akan
            // diterima bila tanda tangannya sama.
            signingConfig = if (releaseStorePath != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            optimization {
                enable = true
                // packageScope (repackaging androidx/kotlin) sengaja tidak
                // dipakai: memicu IllegalAccessError di Room/WorkManager.
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    sourceSets.getByName("androidTest").assets.srcDir("schemas")
}

// Skema Room diekspor untuk jejak migrasi di masa depan.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.biometric)
    implementation(libs.coil.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.sqlcipher)
    implementation(libs.vico.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.mlkit.text)
    implementation(libs.camera.camera2)
    implementation(libs.camera.view)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Salin APK release ke nama berisi versi + arsitektur, siap diunggah ke
// GitHub Releases. APK memuat 4 ABI (arm64-v8a, armeabi-v7a, x86, x86_64),
// jadi dilabeli universal.
val releaseVersionName = android.defaultConfig.versionName
tasks.register("nameReleaseApk") {
    dependsOn("assembleRelease")
    val apk = layout.buildDirectory.file("outputs/apk/release/app-release.apk")
    val named = layout.buildDirectory.file("outputs/apk/release/Kendali-v$releaseVersionName-universal.apk")
    outputs.file(named)
    doLast {
        apk.get().asFile.copyTo(named.get().asFile, overwrite = true)
    }
}