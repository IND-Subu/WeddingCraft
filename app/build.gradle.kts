plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.subu.weddingcraft"
    compileSdk = 37

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.subu.weddingcraft"
        minSdk = 26
        targetSdk = 37
        versionCode = 50801
        versionName = "5.8.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../StudioKeys/wedcardkey.jks")
            storePassword = "Rootfs@12"
            keyAlias = "key0"
            keyPassword = "Rootfs@12"
        }
    }
    buildTypes {

        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            signingConfig = signingConfigs.getByName("release")
        }

        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt"
            )
        }
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.swiperefreshlayout)
    implementation(libs.documentfile)
    implementation(libs.cardview)
    implementation(libs.gson)
    implementation(libs.pdfbox.android)


    // Room
    implementation(libs.room.runtime)
    implementation(libs.work.runtime)
    implementation(libs.preference)
    annotationProcessor(libs.room.compiler)

    // ML Kit
    implementation(libs.segmentation.selfie)
    implementation(libs.play.services.mlkit.subject.segmentation)

    // Google Drive API
    implementation(libs.google.api.client.android)
    implementation(libs.google.api.services.drive)
    implementation(libs.google.http.client.gson)

    // Play Integrity
    implementation(libs.integrity)

    // ✅ Credential Manager (STABLE)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)

    // ✅ Google Identity
    implementation(libs.googleid)

    implementation(libs.google.http.client.android)
    implementation(libs.play.services.auth)

    // Firebase BoM & Crashlytics
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}