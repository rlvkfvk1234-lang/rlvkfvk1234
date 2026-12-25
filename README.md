# 딱켜짐 후레쉬 — Android (1.0.3)

`flashlight-android` 브랜치입니다. 브랜치 루트가 곧 안드로이드 프로젝트입니다.

- **앱 이름**: 딱켜짐 후레쉬
- **패키지**: `com.kimwansu.flashlightapp`
- **버전**: versionCode `4` / versionName `1.0.3`
- **minSdk 24 / targetSdk 36 / compileSdk 36** (Kotlin 1.9.24 + AGP 8.5.2 + Gradle 8.7)
- **광고 전용(AdMob)** — Billing 라이브러리 없음, `BILLING` 권한 없음
- **광고 타이밍**: 사용자 요구 `"후레쉬는 들어갈때 광고뜨는거로"`
  - 앱을 **새로 시작할 때**(콜드 스타트) 스플래시(최대 2.5초) 뒤 AdMob **전면 광고(InterstitialAd)** 를 띄운다.
  - 광고가 닫히거나 / 2.5초가 지나거나 / 오프라인·로드 실패면 **바로 플래시 화면**을 보여 준다(로딩 화면에 갇히지 않음).
  - 백그라운드에 갔다가 **30초 이상** 지난 뒤 돌아올 때만 다시 진입 광고를 시도한다(짧은 전환에는 광고 없음 → 방해광고 정책 대응).
  - 화면 조명 화면에서 돌아오는 것은 앱 재진입으로 치지 않는다.

## 기능

- **전원 버튼**: 큰 중앙 원형 버튼(`PowerButtonView`, 직접 그린 커스텀 뷰) — 누르면 즉시 `CameraManager` 로 플래시를 켜고 끈다.
  - 꺼짐: 짙은 네이비 원판 + 흰 전원 아이콘(고대비), 켜짐: 순백색 원판 + 짙은 아이콘 + 밝은 백색 빛무리 + 화면 전체가 순백색으로 번지는 `onTint`.
- **밝기(최대 기본값)**: Android 13(API 33)+ 에서 `FLASH_INFO_STRENGTH_MAXIMUM_LEVEL` 을 읽어 최대 단계(`maxLevel`)를 확인하고,
  - **기본 밝기는 항상 최대(`maxLevel`)** — 전원 ON 시 `turnOnTorchWithStrengthLevel(cameraId, maxLevel)` 로 켠다. 슬라이더도 기본 100%(최대).
  - 슬라이더로 1..`maxLevel` 조절(켜진 상태에서도 즉시 반영), 마지막 밝기는 `SharedPreferences` 에 저장.
  - 기기가 밝기 조절을 지원하지 않으면(API < 33 또는 최대 단계 1) 슬라이더를 숨기고 "이 기기는 플래시 밝기 조절을 지원하지 않아요." 안내 후 `setTorchMode` 로 켠다.
  - `turnOnTorchWithStrengthLevel` 이 `IllegalArgumentException` 을 던지는 기기에서는 `setTorchMode` 로 자동 폴백.
- **깜빡임 모드**: 끔 / 느리게(500ms) / 보통(260ms) / 빠르게(120ms) / SOS 모스부호(··· ——— ···).
  - 켜져 있을 때 깜빡임 모드를 고르면 즉시 그 패턴으로 깜빡이고, "끔"을 고르면 깜빡임을 멈추고 계속 켜 둔다.
  - 전원 OFF 또는 앱이 백그라운드로 가거나(`onStop`) 액티비티가 파괴될 때(`onDestroy`) 깜빡임을 반드시 멈춘다(멈춘 플래시·핸들러 누수 없음).
- **화면 조명**: 플래시가 없거나 침대 옆 은은한 조명이 필요할 때.
  - 창 밝기를 **100% (`screenBrightness = 1.0f`)** 로 올리고 화면 전체를 **순백색(`#FFFFFF`)** 으로만 채운다(백색 고정).
  - 시스템 밝기 설정은 건드리지 않으며, 화면을 나가면 창 밝기·`FLAG_KEEP_SCREEN_ON` 을 원래 값으로 되돌린다.
  - 화면을 탭하면 하단 조절 버튼(백색 / 종료)이 나타나고 4초 뒤 자동으로 숨는다. 뒤로 가기로도 종료.
- **권한 최소화**:
  - `INTERNET`, `ACCESS_NETWORK_STATE`, `com.google.android.gms.permission.AD_ID` 만 선언.
  - **`CAMERA` 권한 없음** — `CameraManager.setTorchMode` / `turnOnTorchWithStrengthLevel` 은 Android 6(API 23)+ 에서 `CAMERA` 권한 없이 동작한다. 따라서 권한 팝업이 뜨지 않는다.
  - **`BILLING` 권한·결제 라이브러리 없음**.
  - 플래시 없는 기기에서도 설치되도록 `android.hardware.camera.flash` / `android.hardware.camera` 를 `required="false"` 로 선언.
- **오류 처리(한국어 안내)**:
  - 플래시 없는 기기: "이 기기에는 카메라 플래시가 없어요. 아래 화면 조명을 사용해 보세요."
  - 다른 앱이 카메라 사용 중(`CameraAccessException.CAMERA_IN_USE` / `MAX_CAMERAS_IN_USE` / `onTorchModeUnavailable`): "다른 앱이 카메라를 사용 중이라 플래시를 켤 수 없어요. 잠시 후 다시 시도해 주세요."
  - 카메라 비활성/차단/기타 오류도 각각 한국어 문구로 표시.

## 변경 이력

- **1.0.3 (versionCode 4)**: 주광색/따뜻한 노란기 제거 — 전체 UI를 백색(순백·쿨화이트) 테마로 교체.
  - `colors.xml`: `bg_top` `#FFFFFCF3`→`#FFFFFFFF`, `bg_bottom` `#FFFFEBC2`→`#FFDDE6F1`, `accent` `#FFFFB300`→`#FF334155`, `status_on` `#FFB45309`→`#FF2563EB`, `card_stroke` `#FFF3E2BF`→`#FFDDE4EE`, `chip_bg` `#FFFFF8E8`→`#FFF3F6FA`, `chip_stroke` `#FFE9D9B5`→`#FFD7DFEA`, `on_tint` `#FFFFD27A`→`#FFFFFFFF`, `light_pill_selected` `#FFFFC233`→`#FFFFFFFF`.
  - `ScreenLightActivity`: 따뜻한 흰색(`#FFF4DC`) 모드·버튼 제거, 화면 조명은 항상 순백색(`#FFFFFF`).
  - `PowerButtonView`: 켜짐 앰버(`#FFE066`/`#FF9500`)·노란 빛무리 → 순백색 원판(`#FFFFFF`/`#E2EAF4`) + 짙은 아이콘 + 쿨화이트 빛무리.
  - 아이콘·스플래시(`ic_header_flashlight`, `ic_launcher_background/foreground`, `bg_icon_circle`), 밝기 슬라이더 트랙, 선택 칩 글자색을 흰색/쿨그레이 톤으로 교체. 레거시 런처 PNG도 같은 디자인으로 재생성.
  - 광고 ID·권한(`CAMERA`/`BILLING` 없음)·인셋 여백·최대 밝기 기본 동작은 변경 없음.

- **1.0.2 (versionCode 3)**: 상단 상태바·디스플레이 컷아웃, 하단 내비게이션 바 인셋 수정.
  - 원인: targetSdk 36(Android 15/16) edge-to-edge 강제 환경에서 `MainActivity`에 시스템 인셋 패딩이 없어 헤더(아이콘·제목)가 상태바와, 하단 문구가 내비게이션 바와 겹쳤음.
  - `MainActivity`: `WindowCompat.setDecorFitsSystemWindows(window, false)` + `ViewCompat.setOnApplyWindowInsetsListener` 로 스크롤 영역(`mainScroll`)에 `systemBars() or displayCutout()` 인셋 패딩 적용(좌/상/우/하), 상태바·내비게이션 바 투명 + 어두운 아이콘(`isAppearanceLightStatusBars`/`isAppearanceLightNavigationBars = true`).
  - `ScreenLightActivity`: 같은 인셋 리스너를 루트에 적용해 시스템 바가 잠깐 나타날 때도 하단 버튼이 가리지 않게 함.
  - 광고 ID·권한·최대 밝기 기본 동작은 변경 없음.
- 1.0.1 (versionCode 2): 실제 AdMob ID 교체.
- 1.0.0 (versionCode 1): 최초 빌드.

## AdMob 광고 ID (실제 ID, 1.0.1부터 적용)

`app/src/main/res/values/strings.xml` 상단에 있습니다.

```xml
<string name="admob_app_id" translatable="false">ca-app-pub-8350312636758479~7570529796</string>
<string name="admob_interstitial_id" translatable="false">ca-app-pub-8350312636758479/4500504166</string>
```

실제 AdMob 앱 ID(`ca-app-pub-…~…`)와 전면 광고 단위 ID(`ca-app-pub-…/…`)입니다.
매니페스트의 `com.google.android.gms.ads.APPLICATION_ID` 메타데이터도 `@string/admob_app_id` 를 그대로 참조합니다.

## 빌드

GitHub Actions `Build AAB` (`.github/workflows/main.yml`, main 브랜치의 워크플로를 `--ref flashlight-android` 로 실행)
   - `gradle bundleRelease assembleDebug` — `bundleRelease` 가 `lintRelease` 에 의존하도록 `app/build.gradle.kts` 에 연결되어 **lint 오류가 있으면 빌드가 실패**한다.
   - 아티팩트: `dolseonggu-build` (unsigned `app-release.aab`, `app-debug.apk`)

수동 실행:

```
gh workflow run main.yml -R rlvkfvk1234-lang/rlvkfvk1234 --ref flashlight-android
```

(워크플로 파일은 main 브랜치의 것을 그대로 쓴다. 브랜치에 push 해도 자동 실행되지는 않으므로 위 명령으로 수동 실행한다.)

## 서명 (로컬)

업로드 키: `downloads/flashlight-signing/flashlight-upload.jks` (alias `flashlight`, RSA 4096, PKCS12, 만료 2054-05-09)
비밀번호: 같은 폴더의 `keystore-password.txt`

```
# 1) AAB 서명
jarsigner -keystore flashlight-upload.jks -storepass "$(cat keystore-password.txt)" \
  -digestalg SHA-256 -sigalg SHA256withRSA \
  -signedjar flashlight-1.0.0-release-signed.aab app-release.aab flashlight

# 2) 서명된 AAB → universal APK
bundletool build-apks --bundle=flashlight-1.0.0-release-signed.aab --output=flashlight.apks --mode=universal --overwrite
unzip -o flashlight.apks universal.apk

# 3) universal APK 서명
apksigner sign --ks flashlight-upload.jks --ks-key-alias flashlight \
  --ks-pass pass:"$(cat keystore-password.txt)" \
  --out flashlight-1.0.0-release-signed.apk universal.apk

# 4) 검증
jarsigner -verify -verbose -certs flashlight-1.0.0-release-signed.aab
bundletool validate --bundle=flashlight-1.0.0-release-signed.aab
apksigner verify --verbose --print-certs flashlight-1.0.0-release-signed.apk
```

## 폰에서 확인할 것

1. 앱을 처음 열면 스플래시 뒤 **테스트 전면 광고**가 뜨고, 닫으면 바로 플래시 화면이 나오는지 (오프라인에서도 2.5초 안에 화면이 나오는지)
2. 중앙 전원 버튼을 누르면 **최대 밝기**로 즉시 켜지고, 밝기 슬라이더가 `최대 (N / N)` 로 100% 에 있는지
3. 깜빡임(느리게/보통/빠르게/SOS)과 끔 전환, 전원 OFF, 앱을 백그라운드로 보낼 때 깜빡임이 깔끔히 멈추는지
4. 화면 조명 진입 시 화면이 최대 밝기 순백색(또는 따뜻한 흰색)으로 바뀌고, 종료 후 원래 밝기로 돌아오는지
5. 어떤 화면에서도 **권한 팝업이 뜨지 않는지** (카메라 권한 없음)
6. 앱을 백그라운드에 30초 이상 두었다가 돌아오면 다시 진입 광고가 시도되는지 (30초 이내는 광고 없음)
