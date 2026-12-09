# 장기 노(로)가다 — Android

`janggi-android` 브랜치입니다. `main`(돌성구)은 그대로 두고, 이 브랜치 루트에 '장기 노(로)가다' 안드로이드 프로젝트를 올려 빌드합니다.

- 패키지: `com.kimwansu.jangginorogada`
- 버전: versionCode `14` / versionName `1.0.13`
- minSdk 24 / targetSdk 36 / compileSdk 36
- 광고: AdMob 전면 광고 (`AndroidAds.showInterstitial()`, 앱 ID `ca-app-pub-8350312636758479~1070190349`, 단위 `.../5169217450` (돌성구와 분리된 전용 AdMob 앱))
- 결제: Google Play 인앱결제 (`AndroidBilling.purchase(sku)`, `janggi_moon_50/100/300/500/1000`, 소비 후 `window.onBillingSuccess(sku)`)
- 음성: 네이티브 한국어 TTS (`AndroidTTS.speak(text, pitch, rate)`, `android.speech.tts.TextToSpeech` + `Locale.KOREAN`). WebView 의 `speechSynthesis` 가 안드로이드에서 무음이라 네이티브로 읽는다. Android 11+ TTS 엔진 탐색을 위해 매니페스트에 `<queries>` `TTS_SERVICE` 선언. 엔진이 0.25 미만 / 2.0 초과를 무음 처리하는 경우가 있어 1.0.4 에서 검증된 안전 범위(pitch `0.25`~`2.0`, rate `0.3`~`2.0`)로 자른다.
  - 1.0.13: `initTts()` 가 `setLanguage(Locale.KOREAN)` 뒤 `getVoices()` 를 훑어 **한국어 남성 보이스**(구글 TTS `ko-kr-x-ism-*` / `ko-kr-x-kod-*`, 그 외 이름·feature 의 `male`·`man`·`kor-m`, `female` 은 제외)를 골라 `setVoice()` 로 고정한다. 음성 데이터 미설치(`notInstalled`) 보이스는 감점하고 로컬 음성을 통신 음성보다 먼저 고른다. 남성 보이스가 없으면 기본 한국어 보이스를 그대로 쓴다. 게임은 pitch `0.36` / rate `1.18` 전송(`'영차, 장군!'`·`'영차, 멍군!'`·`'영차, 한 수 쉼!'`·`'이동 불가!'`).
- 효과음: 네이티브 `AndroidAudio` (`@JavascriptInterface`) — `AudioTrack`(44100Hz/16bit/mono, `USAGE_MEDIA`/`CONTENT_TYPE_MUSIC`, `MODE_STREAM` 스트리밍)으로 파형을 직접 합성해 재생한다. Web Audio 가 WebView 에서 무음이던 문제와, 삼성 게임 부스터 등이 `USAGE_GAME` 을 무음 처리하던 문제를 함께 피한다.
  - `playEnter()`: **가야금·어쿠스틱 현악 화음**(Karplus-Strong 발현 모델, D4·F#4·D5·E5 를 0.11초 간격으로, 약 1.45초). 딜레이 버퍼 길이 N = SR/freq 를 저역 통과 노이즈(DC 제거)로 채우고 `0.996` 감쇠 + 인접 샘플 평균으로 울린다. 삼각파 오실레이터 아르페지오(1.0.7 이전)는 전자음이라 걷어냈다. `enterSoundPlayed` 가드로 앱 실행 중 1회만 울리고, `WebViewClient.onPageFinished` 에서도 자동 호출한다.
  - `playSlidingDoor()`: 대국실 입장 한옥 나무 미닫이문 "드르르륵- 탁!" (0~0.42초 레일 마찰 노이즈 밴드패스 640→320Hz + 0.42초 지점 문설주 타격 185→62Hz).
  - 1.0.13 추가: `playClack(pieceType)` — 기물별 **리얼 나무 착수음**을 네이티브에서 합성한다(사인·삼각파 없음, 짧은 노이즈 임펄스 + 2차 목재 공명 + DC 제거).
    - 졸(S)·사(G)·왕(K): 나무판 위를 스윽 미끄러져 작게 '톡' (0.16초, 700~1200Hz 나뭇결 마찰 + 원목 안착)
    - 상(E): 묵직한 나무알을 콱 (0.14초, 120~300Hz 판 울림 + 목재 크랙)
    - 마(H): 스윽 끌다 탁 (0.15초, 0~0.07초 마찰 뒤 0.06초 타격)
    - 차(R)·포(P): 경질 원목 '딱!' (0.10초, 280~900Hz 공명)
  - 1.0.13 추가: `playBomb()` — 장군·멍군 손 타격 "쾅!!" (0.42초, 350~900Hz 북·나무판 바디 + 90~130Hz 초저음 + 폭발 공기압 노이즈).
- 착수음(Web Audio 대체 경로, 1.0.13): `playClack(heavy, pieceType)` 와 `playBombImpact()` 는 `window.AndroidAudio.playClack(pt)` / `playBomb()` 이 있으면 그것만 쓰고, 없는 환경(브라우저 미리보기)에서만 Web Audio 로 같은 소리를 흉내 낸다.
- 음성 문구(1.0.9 → 1.0.13): `'영차, 장군!'`, `'영차, 멍군!'`, `'영차, 한 수 쉼!'`, `'이동 불가!'` 모두 pitch `0.36` / rate `1.18`. 1.0.13 은 기본 여성 보이스 대신 **한국어 남성 보이스**를 골라 쓰므로 같은 pitch 에서도 톤이 굵게 들린다.
- 전자음 제거(1.0.8): 장군(`playAlert('check')`)·멍군(`playAlert('meong')`)·한 수 쉼(`playYoungCha()`)·이동 불가(`playInvalidMove()`)에서 음성 앞에 나던 오실레이터 효과음을 모두 빼고 음성만 남겼다. 장군·멍군 손 타격의 폭탄음(`playBombImpact()`)은 `triggerPieceAnim` 경로에서 그대로 유지.
- 로비·인게임 제목(1.0.8): `.lob-brand` / `.brand` 를 Pretendard·Noto Sans KR 900 굵기로. 로비는 `#2b1405` 20px, 인게임은 흰색 + 진한 그림자 16.5px.
- 로비 포진 버튼(1.0.8): 팔각 장기알(`.mini-oct`) 33px(`max-width: 22%`), 테두리·한자를 더 진하고 굵게.
- 인트로 스플래시(1.0.10부터): `#splashScreen` — `GAME STUDIO NGDJG` 엠블럼(將)·타이틀을 2.1초 보여주고 0.45초 페이드로 로비 전환. 터치하면 바로 건너뛴다.
- 클랜 시스템(1.0.11부터): `#clanModal` + 로비 하단 `🛡️ 클랜` 탭. 클랜 창설(엠블럼 **11종 현장 공구·장비** — 🔧 스패너, 🔨 망치, 🪛 몽키, 🗜️ 파이프렌치, 🧤 목장갑, ⛑️ 화이바, 🦺 조끼, 🥾 각반, 🧦 발토시, 🪚 그라인더, ⚙️ 초크그라인더 / 클랜명 2~10자 / 한줄 소개 24자), 클랜명·소개 검색, 가입·탈퇴, 내 정보란 `[엠블럼클랜명]` 배지. 기본 클랜 4개는 노가다연합(⛑️)·강남현장(🔧)·서초배관(🗜️)·해운대공구(🔨). 목록은 `localStorage` `jg_clans_list`, 내 소속은 `jg_my_clan`.
- 등급 확장(1.0.11): `rankIndexToGrade` 마지막에 `최태ONE`(8단, idx 25) → `TWO재용`(9단, idx 26) 추가(현장부소장 4~5단 → 현장소장 6~7단 → 최태ONE → TWO재용). `rankIndexToLabel`/승급 상한도 26으로 맞췄다.
- 등급 아이콘(1.0.12): 모든 등급 문자열 앞에 `👷` 화이바 얼굴 + 직종/계급별 고유 아이콘을 달았다 — `👷🚦 유도원`, `👷🔥 화기감시자`, `👷🧱 석고조공`, `👷⚡ 전기조공`, `👷🔧 배관조공`, `👷🛠️ 석고기공`, `👷💡 전기기공`, `👷🗜️ 배관기공`, `👷🦺 안전팀장`, `👷🪧 석고팀장`, `👷🔌 전기팀장`, `👷⚙️ 배관팀장`, `👷🎖️ 현장부소장`, `👷🏆 현장소장`, `💎 최태ONE`, `👑 TWO재용`.
- 게임 원본: `app/src/main/assets/index.html` — `mini-apps/janggi/index.html`을 그대로 복사

## 빌드

`main`의 `Build AAB` 워크플로(`.github/workflows/main.yml`)를 이 브랜치 ref로 수동 실행합니다.
(워크플로 파일은 `main` 것을 그대로 쓰고, 이 브랜치 루트가 곧 앱 프로젝트이므로 `gradle bundleRelease assembleDebug` 가 이 앱을 빌드합니다.)

```
gh workflow run main.yml -R rlvkfvk1234-lang/rlvkfvk1234 --ref janggi-android
```

로컬 빌드:

```
gradle bundleRelease assembleDebug assembleRelease
```

## 서명

업로드용 AAB는 빌드 산출물을 업로드 키스토어(`CN=Kim Wansu`, alias `dolseonggu`)로 `jarsigner` 서명해 만듭니다.
