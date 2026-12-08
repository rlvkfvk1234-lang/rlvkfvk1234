# 장기 노(로)가다 — Android 앱

`mini-apps/janggi/index.html` 게임을 WebView 로 감싼 안드로이드 앱입니다.

- 패키지: `com.kimwansu.jangginorogada`
- 버전: versionCode `1` / versionName `1.0.0`
- minSdk 24 / targetSdk 36 / compileSdk 36
- 광고: AdMob 전면 광고 (`AndroidAds.showInterstitial()`), 앱 ID `ca-app-pub-8350312636758479~6208349848`
- 결제: Google Play 인앱결제 (`AndroidBilling.purchase(sku)`) — `janggi_moon_50` ~ `janggi_moon_1000`, 소비(consume) 후 `window.onBillingSuccess(sku)` 호출
- 게임 원본: `app/src/main/assets/index.html` (웹 소스를 그대로 복사)

## 빌드

`.github/workflows/build-janggi.yml` 이 `janggi-android` 브랜치 push 또는 수동 실행 시
`gradle bundleRelease assembleDebug assembleRelease` 를 돌리고 artifact `janggi-build` 를 올립니다.

로컬에서 빌드하려면:

```
cd janggi-android
gradle bundleRelease assembleDebug assembleRelease
```

## 서명

업로드용 AAB 는 빌드 후 업로드 키스토어(`CN=Kim Wansu`, alias `dolseonggu`)로 `jarsigner` 서명합니다.
