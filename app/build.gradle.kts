plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.apex.primehome"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.apex.primehome"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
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
    implementation(project(":sub01-core-shell-lifecycle"))
    implementation(project(":sub02-desktop-grid-engine"))
    implementation(project(":sub03-dock-search-bar"))
    implementation(project(":sub04-widget-hosting-engine"))
    implementation(project(":sub05-folders-app-drawer"))
    implementation(project(":sub06-backup-theme-iconpack"))
    implementation(project(":sub07-gestures-widgets-integration"))
    implementation(project(":sub08-app-shell-build-release"))
    implementation(project(":sub09-launcher-telemetry-diagnostics"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
