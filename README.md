# 딱깨움 알람 — Android (1.0.0)

`alarm-android` 브랜치 루트의 Kotlin/Gradle 네이티브 알람 앱입니다. (`main`의 돌성구, `janggi-android`의 장기 노(로)가다와 분리)

- **앱 이름**: 딱깨움 알람
- **패키지**: `com.kimwansu.alarmapp`
- **버전**: versionCode `1` / versionName `1.0.0`
- **minSdk 24 / targetSdk 36 / compileSdk 36** (Android 16 요구 충족)
- **광고 전용**: Google AdMob 전면 광고만 사용. **인앱결제(Billing) 라이브러리·`com.android.vending.BILLING` 권한 없음.**
- **UI**: 밝은 크림 배경(#FFFBF2) + 코랄 포인트(#FF5A3C)의 밝고 또렷한 한국어 화면.

## 핵심 요구: "알람 끌 때 광고"

1. 앱을 열 때 · 울림 화면이 열릴 때 AdMob **전면 광고(InterstitialAd)** 를 미리 받아 둡니다.
2. 사용자가 **`알람 끄기`** 를 누르면:
   - **소리·진동을 즉시 정지** (`AlarmRingService.stopNow()` — 같은 프로세스에서 동기적으로 미디어 정지·진동 취소·알림 제거)
   - 준비된 **전면 광고를 1회 표시**
   - 광고가 닫히거나, 실패하거나, 준비된 광고가 없거나(오프라인) → **바로 울림 화면을 닫습니다** (광고가 알람 끄기를 막지 않음)
3. **스누즈(`N분 뒤 다시 울림`)에서는 광고를 보여 주지 않습니다.** 앱을 여는 것만으로도 광고가 나오지 않습니다.
4. 광고를 닫은 뒤가 아니라 "끄는 순간" 소리가 멈추므로 광고 중에 알람이 계속 울리는 일이 없습니다.

### AdMob ID (지금은 Google 공식 테스트 ID)

`app/src/main/res/values/strings.xml` 의 두 줄만 바꾸면 실제 ID로 교체됩니다.

```xml
<string name="admob_app_id">ca-app-pub-3940256099942544~3347511713</string>          <!-- 테스트 앱 ID -->
<string name="admob_interstitial_id">ca-app-pub-3940256099942544/1033173712</string> <!-- 테스트 전면 광고 단위 -->
```

매니페스트의 `com.google.android.gms.ads.APPLICATION_ID` 메타데이터는 `@string/admob_app_id` 를 참조합니다.

## 알람 소리 (밝고 듣기 좋은 3종 내장 + 기기 기본음)

`app/src/main/res/raw/` — 직접 합성한 잔향·부드러운 감쇠의 따뜻한 음색(고역을 억제해 전자음처럼 날카롭지 않음), 끝과 시작이 이어지는 **원형 루프**입니다.

| 선택지 | 파일 | 길이 | 음색 |
|---|---|---|---|
| **아침 햇살 (부드러운 벨)** — 기본값 | `alarm_morning_sun.ogg` | 12.8초 | C장조 Cmaj7–Am7–Fmaj7–G6 위의 부드러운 벨 멜로디 + 따뜻한 패드 |
| **맑은 피아노 (잔잔한 멜로디)** | `alarm_clear_piano.ogg` | 22.3초 | 86 BPM, 왼손 아르페지오 + 오른손 멜로디의 어쿠스틱 피아노 |
| **산뜻한 마림바 (통통 튀는 아침)** | `alarm_marimba.ogg` | 17.1초 | 112 BPM, 통통 튀는 8분음표 마림바 멜로디 |
| **휴대폰 기본 알람음** | (기기) | — | `RingtoneManager.TYPE_ALARM` 기본음 |

- 추가/수정 화면에서 **소리 선택 목록 + `▶ 미리듣기`** 버튼으로 바로 들어볼 수 있습니다.
- 울릴 때 볼륨은 **약 8초에 걸쳐 6% → 100%로 서서히 올라갑니다(페이드인)**. `알람 끄기`·스누즈를 누르면 즉시 정지합니다.
- 소리 켜기/끄기(무음 알람 = 진동만) 스위치가 따로 있습니다.
- 소리 파일을 바꾸려면 `work/alarm-audio/make_sounds.py` → `ffmpeg -c:a libvorbis -q:a 6` 로 다시 만들면 됩니다.

## 주요 기능

- **알람 목록**: 큰 시간(`오전 07:00`), 반복 요일(`월 화 수 목 금`), 이름, 켜기/끄기 스위치, 삭제 버튼, 다음 알람 요약, 오른쪽 아래 `+` 추가 버튼
- **알람 추가/수정**: 시간 선택(오전/오후), 요일 7개 토글 + `매일·평일·주말·한 번만` 빠른 선택, 이름 입력, 소리 선택 + 미리듣기, 소리/진동 스위치, 스누즈(`없음·5분·10분`)
- **울림 화면(`RingActivity`)**: 잠금화면 위 전체 화면(`showWhenLocked`/`turnScreenOn` + 알림 `setFullScreenIntent`), 큰 시계, 이름, 큰 **`알람 끄기`** 버튼, **`N분 뒤 다시 울림 (스누즈)`** 버튼. 뒤로가기로는 닫히지 않음.
- **울림 서비스(`AlarmRingService`)**: 전경 서비스(`mediaPlayback`) + `MediaPlayer`(USAGE_ALARM, 루프, 8초 페이드인) + 진동 패턴 + `PARTIAL_WAKE_LOCK`(10분 타임아웃, 정지 시 즉시 해제) + `IMPORTANCE_HIGH` 알림 채널
- **정확한 알람**: `AlarmManager.setAlarmClock` (Android 12~12L `SCHEDULE_EXACT_ALARM`, Android 13+ `USE_EXACT_ALARM`). 권한이 회수돼 `SecurityException` 이 나면 `setAndAllowWhileIdle` 로 대체하고, 목록 화면 배너로 설정을 안내.
- **부팅 복원**: `BOOT_COMPLETED`·`TIME_SET`·`TIMEZONE_CHANGED`·`MY_PACKAGE_REPLACED` 시 켜져 있는 알람을 모두 다시 예약
- **권한 안내 배너**: 알림 권한(Android 13+) · 정확한 알람 · 전체 화면 인텐트(Android 14+)가 없으면 목록 화면 위에 배너 표시
- **한 번만 알람**: 반복 요일을 고르지 않으면 다음 한 번만 울리고, 울리면 자동으로 꺼짐. 스누즈하면 다시 울림.

## 빌드 (GitHub Actions)

브랜치의 `.github/workflows/main.yml` 은 main 의 `Build AAB` 워크플로와 같은 내용(`gradle bundleRelease assembleDebug`, artifact `dolseonggu-build`)입니다. `push` 트리거는 main 전용이라 `alarm-android` 는 수동 실행합니다.

```
gh workflow run main.yml -R rlvkfvk1234-lang/rlvkfvk1234 --ref alarm-android
```

`app/build.gradle.kts` 에서 `bundleRelease` 가 `lintRelease` 에 의존하도록 해 두어, CI 빌드가 린트까지 돌리고 오류가 있으면 멈춥니다. 로그 끝에 `LINT_SUMMARY errors=… warnings=…` 와 상위 `LINT_ISSUE …` 가 찍힙니다.
로컬: `gradle bundleRelease assembleDebug lintRelease`

CI 산출물은 unsigned AAB · debug APK 이고, 업로드 키 서명은 로컬에서 합니다.

## 서명

- 업로드 키스토어: `downloads/alarm-signing/alarm-upload.jks` (alias `alarm`, RSA 4096, 새로 생성한 딱깨움 알람 전용 키)
- 비밀번호: `downloads/alarm-signing/keystore-password.txt`
- AAB: `jarsigner -sigalg SHA256withRSA -digestalg SHA-256` → `alarm-1.0.0-release-signed.aab`
- APK: AAB → `bundletool build-apks --mode=universal` → `apksigner sign` → `alarm-1.0.0-release-signed.apk`

## 폴더 구조

```
alarm-android/
├── .github/workflows/main.yml      # Build AAB (main 과 동일 — workflow_dispatch --ref alarm-android)
├── README.md
├── ALARM_PRIVACY.md                # 광고(AdMob) 포함 개인정보처리방침 초안
├── settings.gradle.kts · build.gradle.kts · gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/kimwansu/alarmapp/
        │   ├── AlarmApp.kt          # Application (MobileAds 초기화)
        │   ├── Alarm.kt             # Alarm 데이터 + AlarmStore(SharedPreferences JSON)
        │   ├── AlarmTime.kt         # 다음 울림 시각 계산·표시 문자열
        │   ├── AlarmScheduler.kt    # setAlarmClock 예약/취소/스누즈
        │   ├── AlarmReceiver.kt     # 예약 도착 → 울림 서비스 시작
        │   ├── BootReceiver.kt      # 부팅/시간변경/업데이트 후 재예약
        │   ├── AlarmRingService.kt  # 소리(8초 페이드인)·진동·전경 알림
        │   ├── RingActivity.kt      # 잠금화면 위 울림 화면 (끄기→광고, 스누즈→광고없음)
        │   ├── MainActivity.kt      # 알람 목록
        │   ├── EditActivity.kt      # 알람 추가/수정 + 소리 선택·미리듣기
        │   ├── AdManager.kt         # 전면 광고 미리받기/표시
        │   ├── SoundOption.kt       # 소리 선택지 정의
        │   └── Ui.kt                # 팔레트·dp·둥근 배경·엣지투엣지 도우미
        └── res/
            ├── raw/alarm_morning_sun.ogg · alarm_clear_piano.ogg · alarm_marimba.ogg
            ├── drawable/ic_stat_alarm.xml · ic_launcher_background.xml
            ├── mipmap-*/ic_launcher*.png
            └── values/{strings,colors,styles}.xml
```

## 폰에서 확인하는 방법

1. `alarm-1.0.0-release-signed.apk` 설치 (기존 알람 앱이 있으면 서명이 달라 덮어 설치가 안 되니 삭제 후 설치)
2. `+` → 지금보다 1~2분 뒤로 시간을 맞추고, 소리를 `아침 햇살` 등으로 고른 뒤 `▶ 미리듣기` 로 들어보고 `저장`
3. 알람이 울리면: 화면이 뜨고 소리가 **작게 시작해 8초 동안 커지는지** 확인
4. **`알람 끄기`** 클릭 → **소리가 즉시 꺼지고** 바로 **테스트 전면 광고**가 뜨는지 → 광고를 닫으면 화면이 닫히는지 확인
5. 다시 알람을 2분 뒤로 맞춰 울린 뒤 **`스누즈`** 클릭 → 소리가 즉시 꺼지고 **광고 없이** 닫히며 N분 뒤에 다시 울리는지 확인
6. (선택) 화면을 꺼 둔 채 알람이 울릴 때 잠금화면 위로 울림 화면이 뜨는지 확인
