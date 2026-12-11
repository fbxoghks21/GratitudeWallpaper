plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.lien.gratitudewall"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lien.gratitudewall"
        minSdk = 29
        targetSdk = 34
        versionCode = 12
        versionName = "1.2"
    }
    signingConfigs {
        getByName("debug") {
            // 항상 같은 키로 서명 → 새 버전을 덮어서 설치(업데이트)할 수 있어요
            val ks = file("debug.keystore")
            if (ks.exists()) {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.google.android.gms:play-services-ads:23.3.0")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-auth")
}
