plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kimwansu.pipespec"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kimwansu.pipespec"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.0.4"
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
    // 1.0.4: 앱 안에서 한국어·English·हिन्दी 를 바로 바꾸므로 Play App Bundle 언어 분할을 끈다.
    // (분할을 켜면 기기 언어 리소스만 내려받아 수동 전환 시 다른 언어가 빠진다)
    bundle {
        language {
            enableSplit = false
        }
    }
}

// CI 가 `gradle bundleRelease assembleDebug` 를 실행할 때도 lintRelease 가 먼저 돌아
// lint 오류가 있으면 빌드가 실패하도록 연결한다.
tasks.matching { it.name == "bundleRelease" }.configureEach {
    dependsOn("lintRelease")
}

tasks.matching { it.name == "lintRelease" }.configureEach {
    doLast {
        val xml = layout.buildDirectory.file("reports/lint-results-release.xml").get().asFile
        if (xml.exists()) {
            val text = xml.readText()
            val issues = Regex("<issue\\b[^>]*>").findAll(text).toList()
            val errors = issues.count { it.value.contains("severity=\"Error\"") || it.value.contains("severity=\"Fatal\"") }
            val warnings = issues.count { it.value.contains("severity=\"Warning\"") }
            println("LINT_SUMMARY errors=$errors warnings=$warnings")
            issues.take(40).forEach { m ->
                val id = Regex("id=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1) ?: "?"
                val sev = Regex("severity=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1) ?: "?"
                println("LINT_ISSUE $sev $id")
            }
        }
    }
}

dependencies {
    // kotlin-stdlib 버전 정렬: appcompat 1.7.0 과 광고 SDK 가 끌어오는 kotlin-stdlib 버전을 맞춘다.
    implementation(platform("org.jetbrains.kotlin:kotlin-bom:1.9.24"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Google AdMob 배너 광고 SDK (광고 전용 — Billing 라이브러리 없음)
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}
