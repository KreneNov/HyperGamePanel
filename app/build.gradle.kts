import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use(::load)
}

android {
    namespace = "com.gtpanel.module"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.krenenov.hypergamepanel"
        minSdk = 31 // RenderEffect
        targetSdk = 36
        versionCode = 7
        versionName = "1.0.1"
    }

    signingConfigs {
        create("release") {
            storeFile = keystore.getProperty("storeFile")?.let(rootProject::file)
            storePassword = keystore.getProperty("storePassword")
            keyAlias = keystore.getProperty("keyAlias")
            keyPassword = keystore.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs["release"]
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

// HyperGamePanel-v1.0.1-release.apk
base.archivesName = "HyperGamePanel-v${android.defaultConfig.versionName}"

// Debug builds work without the release key; release builds stop early with a clear message.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        if (!keystoreFile.exists()) throw GradleException("Release signing needs keystore.properties, see README.md")
    }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
    implementation("androidx.activity:activity:1.10.1") // Photo picker contract
    testImplementation("junit:junit:4.13.2")
}
