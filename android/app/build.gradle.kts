plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.fyp.artryon"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.fyp.artryon"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // IMPORTANT: change this to where your backend lives.
        //  - Android emulator + XAMPP on the same PC:  http://10.0.2.2/fyp-ar-tryon/backend/
        //  - Real phone on the same Wi-Fi:             http://<your-PC-LAN-IP>/fyp-ar-tryon/backend/
        // Must end with a slash.
        buildConfigField("String", "API_BASE", "\"http://10.0.2.2/fyp-ar-tryon/backend/\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    // The MediaPipe model must not be compressed inside the APK.
    androidResources {
        noCompress.add("task")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")

    // Camera
    val camerax = "1.3.4"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Body tracking (33 pose landmarks)
    implementation("com.google.mediapipe:tasks-vision:0.10.14")

    // Networking + images
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil:2.6.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}

// Downloads the pose model into assets/ automatically on first build.
val poseModel = file("src/main/assets/pose_landmarker_lite.task")
tasks.register("downloadPoseModel") {
    onlyIf { !poseModel.exists() }
    outputs.file(poseModel)
    doLast {
        poseModel.parentFile.mkdirs()
        val url = "https://storage.googleapis.com/mediapipe-models/pose_landmarker/" +
            "pose_landmarker_lite/float16/latest/pose_landmarker_lite.task"
        uri(url).toURL().openStream().use { input ->
            poseModel.outputStream().use { out -> input.copyTo(out) }
        }
    }
}
tasks.named("preBuild") { dependsOn("downloadPoseModel") }
