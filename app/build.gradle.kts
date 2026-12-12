import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Firebase API 키는 코드에 넣지 않고 local.properties(내 컴퓨터) 또는
// 환경 변수 FIREBASE_API_KEY(GitHub Actions Secret)에서 읽어요.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val firebaseApiKey: String =
    localProps.getProperty("FIREBASE_API_KEY") ?: System.getenv("FIREBASE_API_KEY") ?: ""

android {
    namespace = "com.lien.gratitudewall"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lien.gratitudewall"
        minSdk = 29
        targetSdk = 34
        versionCode = 21
        versionName = "2.1"
        buildConfigField("String", "FIREBASE_API_KEY", "\"$firebaseApiKey\"")
    }
    buildFeatures { buildConfig = true }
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
