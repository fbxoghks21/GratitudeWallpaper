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
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lien.gratitudewall"
        minSdk = 29
        targetSdk = 36
        versionCode = 53
        versionName = "3.23"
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
        // Play 스토어에 올리는 출시용(업로드) 키. 키 파일과 비밀번호는 저장소에 넣지 않고
        // GitHub Actions Secret(RELEASE_KEYSTORE_B64, RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD)에서 받아요.
        create("release") {
            val ks = file("release.keystore")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("RELEASE_STORE_PASSWORD") ?: localProps.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS") ?: localProps.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD") ?: localProps.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (file("release.keystore").exists()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.google.android.gms:play-services-ads:23.3.0")
    implementation("androidx.core:core:1.13.1")   // 친구에게 보내기(FileProvider)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-auth")
}
