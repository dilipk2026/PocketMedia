plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.pocketmedia.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pocketmedia.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.cardview)
    implementation(libs.constraintlayout)
    implementation(libs.gridlayout)
    implementation(libs.legacy.support.v4)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.fragment)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.viewpager2)
    annotationProcessor(libs.room.compiler)

    // Embedded Web Server
    implementation(libs.nanohttpd)

    // Image loading
    implementation(libs.glide)
    annotationProcessor(libs.glide.compiler)

    // Video playback
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)


    // JSON parsing
    implementation(libs.gson)

    // Navigation component
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Architecture components (ViewModel & LiveData)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // DocumentFile for SAF
    implementation(libs.documentfile)

    // QR Code Encoding
    implementation(libs.zxing)

    testImplementation(libs.junit)
    testImplementation("org.mockito:mockito-core:5.7.0")
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
