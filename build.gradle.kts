plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.vietnamultra.hub"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vietnamultra.hub"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    // Khoá ký cố định: mọi bản build đều cùng chữ ký nên cài đè lên bản cũ được
    signingConfigs {
        create("vnultra") {
            storeFile = file("vnultra.jks")
            storePassword = "vnultra123"
            keyAlias = "vnultra"
            keyPassword = "vnultra123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("vnultra")
        }
        debug {
            signingConfig = signingConfigs.getByName("vnultra")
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
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
}
