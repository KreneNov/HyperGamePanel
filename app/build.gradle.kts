plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gtpanel.module"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gtpanel.module"
        minSdk = 31 // RenderEffect
        targetSdk = 36
        versionCode = 5
        versionName = "0.3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        viewBinding = true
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
    compileOnly("de.robv.android.xposed:api:82")
    implementation("androidx.activity:activity:1.10.1") // Photo picker contract
    testImplementation("junit:junit:4.13.2")
}
