plugins {
    id("com.android.application")
}

android {
    namespace = "com.kimwansu.jangginorogada"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kimwansu.jangginorogada"
        minSdk = 24
        targetSdk = 36
        versionCode = 15
        versionName = "1.0.14"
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
}

dependencies {
    // kotlin-stdlib 버전 정렬: appcompat 1.7.0 과 광고·결제 SDK 가 끌어오는 kotlin-stdlib 버전이
    // 달라 같은 클래스가 중복되는 문제를 막는다.
    implementation(platform("org.jetbrains.kotlin:kotlin-bom:1.8.22"))
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Google AdMob 전면 광고 SDK
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    // Google Play 인앱결제 (달 충전)
    implementation("com.android.billingclient:billing:7.1.1")
}
