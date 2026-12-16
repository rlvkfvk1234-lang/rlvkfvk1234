plugins {
    id("com.android.application")
}

android {
    namespace = "com.kimwansu.dolseonggu"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kimwansu.dolseonggu"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "1.0.10"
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
    // kotlin-stdlib 버전 정렬: appcompat 1.7.0 은 kotlin-stdlib 1.8.22 를,
    // fragment 1.5.4 는 kotlin-stdlib-jdk7/jdk8 1.6.21 을 끌어와 같은 클래스가 중복되던 문제를 막는다.
    implementation(platform("org.jetbrains.kotlin:kotlin-bom:1.8.22"))
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Google AdMob 전면 광고 SDK
    // 25.5.0: 2026-09 배포된 최신 안정판. minSdk 24, compileSdk 36 / Java 17 과 호환된다.
    implementation("com.google.android.gms:play-services-ads:25.5.0")
}
