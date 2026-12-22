plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kimwansu.alarmapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kimwansu.alarmapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"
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
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
}

dependencies {
    // kotlin-stdlib 버전 정렬: appcompat 1.7.0 과 광고 SDK 가 끌어오는 kotlin-stdlib 버전이
    // 달라 같은 클래스가 중복되는 문제를 막는다.
    implementation(platform("org.jetbrains.kotlin:kotlin-bom:1.9.24"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Google AdMob 전면 광고 SDK (지금은 테스트 ID로 동작)
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}

// 릴리스 번들 빌드 시 lintRelease 도 함께 실행한다.
// (CI 워크플로가 `gradle bundleRelease assembleDebug` 를 돌려도 린트 오류가 있으면 빌드가 멈춘다)
tasks.matching { it.name == "bundleRelease" }.configureEach {
    dependsOn("lintRelease")
}

// CI 로그에서 린트 결과 요약을 볼 수 있게 출력한다.
tasks.matching { it.name == "lintRelease" }.configureEach {
    doLast {
        val xml = layout.buildDirectory.file("reports/lint-results-release.xml").get().asFile
        if (xml.exists()) {
            val text = xml.readText()
            val issues = Regex("<issue\\b[^>]*>").findAll(text).toList()
            val errors = issues.count { it.value.contains("severity=\"Error\"") || it.value.contains("severity=\"Fatal\"") }
            val warnings = issues.count { it.value.contains("severity=\"Warning\"") }
            println("LINT_SUMMARY errors=$errors warnings=$warnings")
            issues.take(60).forEach { m ->
                val id = Regex("id=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1) ?: "?"
                val sev = Regex("severity=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1) ?: "?"
                val msg = Regex("message=\"([^\"]*)\"").find(m.value)?.groupValues?.get(1) ?: ""
                println("LINT_ISSUE $sev $id: $msg")
            }
        }
    }
}
