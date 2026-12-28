plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {

    namespace = "com.tractebel.feattendance"

    compileSdk = 35

    defaultConfig {

        applicationId = "com.tractebel.feattendance"

        minSdk = 26

        targetSdk = 35

        versionCode = 1

        versionName = "1.0"
    }

    compileOptions {

        sourceCompatibility = JavaVersion.VERSION_17

        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {

        jvmTarget = "17"
    }
}

dependencies {

    // =====================================
    // ANDROID CORE
    // =====================================

    implementation(
        "androidx.core:core-ktx:1.13.1"
    )

    implementation(
        "androidx.activity:activity-ktx:1.9.2"
    )

    // =====================================
    // GPS LOCATION TRACKING
    // =====================================

    implementation(
        "com.google.android.gms:play-services-location:21.3.0"
    )

    // =====================================
    // CAMERAX - LIVE SELFIE CAPTURE
    // =====================================

    val cameraxVersion = "1.4.2"

    implementation(
        "androidx.camera:camera-core:$cameraxVersion"
    )

    implementation(
        "androidx.camera:camera-camera2:$cameraxVersion"
    )

    implementation(
        "androidx.camera:camera-lifecycle:$cameraxVersion"
    )

    implementation(
        "androidx.camera:camera-view:$cameraxVersion"
    )

    // =====================================
    // ROOM DATABASE - OFFLINE STORAGE
    // =====================================

    val roomVersion = "2.6.1"

    implementation(
        "androidx.room:room-runtime:$roomVersion"
    )

    implementation(
        "androidx.room:room-ktx:$roomVersion"
    )

    kapt(
        "androidx.room:room-compiler:$roomVersion"
    )

    // =====================================
    // WORKMANAGER - OFFLINE SYNC
    // =====================================

    val workVersion = "2.9.1"

    implementation(
        "androidx.work:work-runtime-ktx:$workVersion"
    )
}