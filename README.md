# 장기 노(로)가다 — Android

`janggi-android` 브랜치입니다. `main`(돌성구)은 그대로 두고, 이 브랜치 루트에 '장기 노(로)가다' 안드로이드 프로젝트를 올려 빌드합니다.

- 패키지: `com.kimwansu.jangginorogada`
- 버전: versionCode `23` / versionName `1.0.22`
- minSdk 24 / targetSdk 36 / compileSdk 36
- 광고: AdMob 전면 광고 (`AndroidAds.showInterstitial()`, 앱 ID `ca-app-pub-8350312636758479~1070190349`, 단위 `.../5169217450` (돌성구와 분리된 전용 AdMob 앱))
- 결제: 없음 — 순수 광고(AdMob) 전용 무료 앱. 1.0.20에서 Google Play 인앱결제(Billing 라이브러리·`AndroidBilling` 브리지·`BILLING` 권한·유료 달 충전 UI)를 완전히 제거했다.
- 음성: 네이티브 한국어 TTS (`AndroidTTS.speak(text, pitch, rate)`, `android.speech.tts.TextToSpeech` + `Locale.KOREAN`). WebView 의 `speechSynthesis` 가 안드로이드에서 무음이라 네이티브로 읽는다. Android 11+ TTS 엔진 탐색을 위해 매니페스트에 `<queries>` `TTS_SERVICE` 선언. 엔진이 0.25 미만 / 2.0 초과를 무음 처리하는 경우가 있어 1.0.4 에서 검증된 안전 범위(pitch `0.25`~`2.0`, rate `0.3`~`2.0`)로 자른다.
  - 1.0.13: `initTts()` 가 `setLanguage(Locale.KOREAN)` 뒤 `getVoices()` 를 훑어 **한국어 남성 보이스**(구글 TTS `ko-kr-x-ism-*` / `ko-kr-x-kod-*`, 그 외 이름·feature 의 `male`·`man`·`kor-m`, `female` 은 제외)를 골라 `setVoice()` 로 고정한다. 음성 데이터 미설치(`notInstalled`) 보이스는 감점하고 로컬 음성을 통신 음성보다 먼저 고른다. 남성 보이스가 없으면 기본 한국어 보이스를 그대로 쓴다. 게임은 pitch `0.36` / rate `1.18` 전송(`'영차, 장군!'`·`'영차, 멍군!'`·`'영차, 한 수 쉼!'`·`'이동 불가!'`).
- 효과음: 네이티브 `AndroidAudio` (`@JavascriptInterface`) — 착수음·장군음은 1.0.14부터 **`SoundPool` + 실제 녹음 MP3**(`res/raw`), 입장음·미닫이문은 기존 `AudioTrack` 합성음을 그대로 쓴다. Web Audio 가 WebView 에서 무음이던 문제와, 삼성 게임 부스터 등이 `USAGE_GAME` 을 무음 처리하던 문제를 함께 피한다.
  - **1.0.14 착수음 교체**: 1.0.13의 네이티브 합성음(`AudioTrack`)이 기기에서 무음으로 사라져, 실제 녹음된 원목 효과음 MP3 로 바꿨다. `initSoundPool()` 이 `onCreate()` 에서 5개 파일을 미리 로드하고(`AudioAttributes`: `USAGE_MEDIA` / `CONTENT_TYPE_SONIFICATION`, `maxStreams = 6`), `onDestroy()` 에서 `release()` 한다. 합성기 `synthClack()`·`synthBomb()` 과 그 보조 함수들은 지웠다.
    | 기물 | 파일 | 재생 rate | 소리 |
    |---|---|---|---|
    | 졸(S)·사(G)·왕(K) | `res/raw/sfx_slide.mp3` | 1.00 | 나무판 위를 스윽~ 미끄러지는 원목 소리 |
    | 차(R)·포(P) | `res/raw/sfx_chariot.mp3` | 0.95 | 단단하고 묵직한 원목 보드 타격 |
    | 상(E) | `res/raw/sfx_elephant.mp3` | 0.88 | 가장 묵직한 원목 "쿵!" |
    | 마(H) | `res/raw/sfx_horse.mp3` | 0.95 | 묵직한 나무 보드 타격 |
    | 장군·멍군 | `res/raw/sfx_bomb.mp3` | 0.85 | 손이 판을 내리치는 강타 "쾅!" |
  - 음원 출처: `downloads/janggi-sfx/` 의 실제 녹음(무료 CC0) — `sfx_slide_trimmed.mp3`(원본 `fs_801350` 나무판 미끄러짐), `fs_670316`(Wood Knock Clean Close), `fs_536768`, `fs_506718`, `fs_449955`. 앱에 넣을 때 앞뒤 무음을 자르고(상 108ms 등) 40Hz 하이패스·페이드 후 **30ms 최대 RMS 기준 -13.5dBFS(미끄러짐 -14.5dBFS, 폭탄 -6dBFS)로 음량을 맞춰** 넣었다(원본 피크 편차 15dB → 기기에서 기물별 음량이 튀지 않게).
  - **1.0.15 성우 음성 4종 교체**: `'영차, 장군!'`·`'영차, 멍군!'`·`'영차, 한 수 쉼!'`·`'이동 불가!'` 를 기기 TTS 대신 **실제 성우 녹음 MP3**(`res/raw/sfx_voice_check|meong|pass|invalid.mp3`)로 재생한다. `SoundPool` 의 `maxStreams` 를 8 로 올리고 4개를 `initSoundPool()` 에서 함께 미리 로드하며, `AndroidAudio.playVoice(kind)` 가 `loadedSfxIds` 확인 후 `play(id, 1.0f, 1.0f, 3, 0, 1.0f)` 로 낸다. TTS(`initTts`)는 초읽기 10~1초용으로 그대로 남는다.
  - **1.0.16 사운드 24종 최종 개편**: 장군·멍군·한 수 쉼을 **2배속**으로 다시 녹음하고(`sfx_voice_check|meong|pass.mp3`, 톤 유지), 이동 불가를 **여자 성우**로 교체(`sfx_voice_invalid.mp3`)했다. 새로 **외통승·외통패**(`sfx_voice_win|lose.mp3`)와 **여자 성우 초읽기 13종**(`sfx_time_2m|1m|30s.mp3`, `sfx_cnt_1`~`sfx_cnt_10.mp3` = "하나"~"열")을 넣어 `res/raw` 는 **착수음 5 + 음성 6 + 시간안내 3 + 카운트 10 = 24개 MP3** 다. `SoundPool` 은 `maxStreams = 12` 로 올리고 음성 id 를 `Map<String, Integer> voiceMap` 에 담아 `check`·`meong`·`pass`·`invalid`·`win`·`lose`·`time2m`·`time1m`·`time30s`·`cnt1`~`cnt10` **19종**을 이름으로 찾아 `playSfx(id, 3, 1.0f)` 로 낸다(없는 키는 `Log.w` 후 무음). HTML 은 `playAlert('win'|'lose')` → `AndroidAudio.playVoice('win'|'lose')`, `tickSideClock` 의 2분·1분·30초 진입과 10~1초 카운트 → `playVoice('time2m'|'time1m'|'time30s'|'cntN')`, 상점·출석·광고 보상 8곳은 `playAlert('shop')`(가벼운 착수음)로 분리해 결제할 때 "외통승!" 이 나오지 않는다. TTS(`initTts`)는 웹 대체 경로용으로만 남는다.
  - 1.0.13 추가: `playClack(pieceType)` — 기물별 **리얼 나무 착수음**을 네이티브에서 합성한다(사인·삼각파 없음, 짧은 노이즈 임펄스 + 2차 목재 공명 + DC 제거).
  - `playEnter()`: **가야금·어쿠스틱 현악 화음**(Karplus-Strong 발현 모델, D4·F#4·D5·E5 를 0.11초 간격으로, 약 1.45초). 딜레이 버퍼 길이 N = SR/freq 를 저역 통과 노이즈(DC 제거)로 채우고 `0.996` 감쇠 + 인접 샘플 평균으로 울린다. 삼각파 오실레이터 아르페지오(1.0.7 이전)는 전자음이라 걷어냈다. `enterSoundPlayed` 가드로 앱 실행 중 1회만 울리고, `WebViewClient.onPageFinished` 에서도 자동 호출한다.
  - `playSlidingDoor()`: 대국실 입장 한옥 나무 미닫이문 "드르르륵- 탁!" (0~0.42초 레일 마찰 노이즈 밴드패스 640→320Hz + 0.42초 지점 문설주 타격 185→62Hz).
  - 1.0.13(1.0.14에서 폐기): `playClack(pieceType)` — 기물별 **리얼 나무 착수음**을 네이티브에서 합성한다(사인·삼각파 없음, 짧은 노이즈 임펄스 + 2차 목재 공명 + DC 제거). 아래 합성 파라미터는 1.0.14에서 실제 녹음 MP3 로 교체되며 삭제됨.
    - 졸(S)·사(G)·왕(K): 나무판 위를 스윽 미끄러져 작게 '톡' (0.16초, 700~1200Hz 나뭇결 마찰 + 원목 안착)
    - 상(E): 묵직한 나무알을 콱 (0.14초, 120~300Hz 판 울림 + 목재 크랙)
    - 마(H): 스윽 끌다 탁 (0.15초, 0~0.07초 마찰 뒤 0.06초 타격)
    - 차(R)·포(P): 경질 원목 '딱!' (0.10초, 280~900Hz 공명)
  - 1.0.13(1.0.14에서 폐기): `playBomb()` — 장군·멍군 손 타격 "쾅!!" (0.42초, 350~900Hz 북·나무판 바디 + 90~130Hz 초저음 + 폭발 공기압 노이즈).
- 착수음(Web Audio 대체 경로, 1.0.13 / 앱 빌드에는 1.0.14부터 네이티브 SoundPool 이 먼저 잡힌다): `playClack(heavy, pieceType)` 와 `playBombImpact()` 는 `window.AndroidAudio.playClack(pt)` / `playBomb()` 이 있으면 그것만 쓰고, 없는 환경(브라우저 미리보기)에서만 Web Audio 로 같은 소리를 흉내 낸다.
- 음성 문구(1.0.9 → 1.0.13): `'영차, 장군!'`, `'영차, 멍군!'`, `'영차, 한 수 쉼!'`, `'이동 불가!'` 모두 pitch `0.36` / rate `1.18`. 1.0.13 은 기본 여성 보이스 대신 **한국어 남성 보이스**를 골라 쓰므로 같은 pitch 에서도 톤이 굵게 들린다.
- 전자음 제거(1.0.8): 장군(`playAlert('check')`)·멍군(`playAlert('meong')`)·한 수 쉼(`playYoungCha()`)·이동 불가(`playInvalidMove()`)에서 음성 앞에 나던 오실레이터 효과음을 모두 빼고 음성만 남겼다. 장군·멍군 손 타격의 폭탄음(`playBombImpact()`)은 `triggerPieceAnim` 경로에서 그대로 유지.
- 로비·인게임 제목(1.0.8): `.lob-brand` / `.brand` 를 Pretendard·Noto Sans KR 900 굵기로. 로비는 `#2b1405` 20px, 인게임은 흰색 + 진한 그림자 16.5px.
- 로비 포진 버튼(1.0.8): 팔각 장기알(`.mini-oct`) 33px(`max-width: 22%`), 테두리·한자를 더 진하고 굵게.
- 인트로 스플래시(1.0.10부터): `#splashScreen` — `GAME STUDIO NGDJG` 엠블럼(將)·타이틀을 2.1초 보여주고 0.45초 페이드로 로비 전환. 터치하면 바로 건너뛴다.
- 클랜 시스템(1.0.11부터): `#clanModal` + 로비 하단 `🛡️ 클랜` 탭. 클랜 창설(엠블럼 **11종 현장 공구·장비** — 🔧 스패너, 🔨 망치, 🪛 몽키, 🗜️ 파이프렌치, 🧤 목장갑, ⛑️ 화이바, 🦺 조끼, 🥾 각반, 🧦 발토시, 🪚 그라인더, ⚙️ 초크그라인더 / 클랜명 2~10자 / 한줄 소개 24자), 클랜명·소개 검색, 가입·탈퇴, 내 정보란 `[엠블럼클랜명]` 배지. 기본 클랜 4개는 노가다연합(⛑️)·강남현장(🔧)·서초배관(🗜️)·해운대공구(🔨).
- **클랜 서버 실연동(1.0.17)**: 클랜을 `localStorage` 에서 **Supabase 실서버**로 옮겼다. `janggi_clan_my`(내 소속·클랜원 목록·평균 점수), `janggi_clan_list`(전체 클랜), `janggi_clan_create`, `janggi_clan_join`, `janggi_clan_leave` RPC 를 쓰고, 클랜원 목록은 `localStorage` `jg_my_clan`, 목록 캐시는 `jg_clans_list` 에 남겨 오프라인에서도 마지막 상태를 보여 준다. 클랜원 수 대신 **클랜원 평균 점수**를 표시한다.
- **실시간 관심대국 중계(1.0.17)**: 로비 `관심대국` 목록이 `janggi_live_rooms` 로 **실제 진행 중인 유저 대국**을 받아 🔴 LIVE 로 보여 주고, 누르면 `startLiveRoomSpectate()` 가 `janggi_poll_room` 을 1.6초 간격으로 폴링해 판·차례·마지막 수를 실시간으로 따라간다. 대국이 끝나면 승자·종료 사유를 띄운다. 진행 중인 방이 없으면 기존 로컬 시범 관전(`WATCH_MATCHES`)으로 대체한다.
- **관전 타이머 버그 수정(1.0.17)**: `startSpectate()` 가 없던 변수(`choTime`/`hanTime`)를 건드려 관전 진입 시 타이머가 깨지던 것을 `choTime = 180; hanTime = 180;` 로 고쳤다.
- **1.0.18 — 관전 치명 버그 수정**: `startSpectate()`·`startLiveRoomSpectate()` 가 **존재하지 않는 함수**(`createInitialBoard` / `bestAIMove` / `executeMove`)를 불러 `ReferenceError` 로 죽던 것을 실제 함수 `initBoard(opts)` / `pickBestMove(board, side, depth)` / `applyMove(mv, isAI)` 로 바꿨다. 실패해도 `isSpectating` 이 켜진 채 남지 않도록 `try/catch` + `spectateFailed()` 로 복구하고, `initBoard()` 는 일반 대국 진입 시 `stopSpectate()` 로 관전 흔적을 반드시 지운다. `playRankBtn`·`rematchBtn` 에도 `stopSpectate()` 를 넣어, 관전 칸을 눌렀다가 "다시 한 판"·"랭킹전 신청"에서 판이 안 움직이던 증상(장기알이 안 잡히고 시계만 흐르던 치명 버그)을 없앴다.
- **1.0.18 — 관전 폴링**: `janggi_poll_room` 은 방 참가자에게만 응답해 관전자에게는 늘 null 이었다. 읽기 전용 `janggi_room_state` RPC 가 있으면 그것으로, 없으면 기존 `poll_room` 으로 폴백한다(서버 SQL 은 `janggi-db/fix-1.0.18.sql`).
- **1.0.18 — 착수음 음량 정규화**: 착수음 5종(`sfx_slide`·`sfx_chariot`·`sfx_elephant`·`sfx_horse`·`sfx_bomb`)이 성우 음성보다 4~9dB 작았다(mean -19.4~-22.0dB vs 음성 -12~-17dB). 컴프레서(threshold -22dB / ratio 4) + 리미터(-1dBFS)로 **mean -14.6~-14.8dB, peak -1.2~-2.8dB** 로 올렸다. 길이(0.186~0.500초)는 원본과 동일하고, 성우 음성 19종과 가야금 입장음은 건드리지 않았다.
- **1.0.18 — 스킨·포진·소리 저장**: `pieceStyle`·`choSetup`·`soundOn` 을 바꿀 때 `jg_piece_style`·`jg_cho_setup`·`jg_sound_on` 에 저장하고 앱 시작 시 복원한다(달 500개로 산 나무알·메탈알이 재실행하면 풀리던 문제). 보유하지 않은 스킨이 저장돼 있으면 일반알로 되돌린다.
- **1.0.18 — 매칭 취소 환불**: `cancelMatchBtn` 이 `janggi_cancel_waiting` 으로 서버 대기방을 정리하고, 매칭 시작 때 차감한 대국권을 돌려준다(서버에 최대 25초 남아 다른 사람과 엉뚱하게 매칭되던 문제).
- **1.0.18 — 광고 보상 타이밍**: 800ms 타이머로 광고와 무관하게 대국권을 주던 것을, 네이티브 `onAdShown` → `onAdClosed` 콜백 기반으로 바꿨다. `AndroidAds.isLoaded()` 로 광고 준비 여부를 먼저 확인하고, 광고가 실제로 뜨지 않았으면 지급하지 않고 안내만 한다(웹 미니앱은 기존 데모 동작 유지).
- **1.0.18 — 이탈 3.5초 유예**: `visibilitychange` 에서 화면을 벗어난 시각을 기록해 **3.5초 이상** 벗어났을 때만 이탈로 센다(알림만 잠깐 봐도 5회 실격패로 가던 문제).
- **1.0.18 — 안전·경미**: 재연결에서 `board_json` 과 `board` 둘 다 지원(서버 RPC 는 `board_json`), 저장돼 있던 남은 시간도 복원. 닉네임·채팅 발신자·기보 대국자를 `escHtml()` 로 이스케이프(XSS). 기보 저장이 `QuotaExceededError` 면 오래된 기보부터 지우고 재시도. 연속 착수 시 앞 수 착수음이 애니메이션에 덮여 사라지던 것을 앞 수 소리를 먼저 울리도록 보완.
- **1.0.19 — Play Billing Library 8.3.0**: Play Console 이 7.1.1 을 막아("최신 수익 창출 기능을 사용하려면 8.0.0 이상으로 업데이트") `com.android.billingclient:billing:7.1.1` → `8.3.0` 으로 올렸다. 8.x 에서 `ProductDetailsResponseListener.onProductDetailsResponse` 가 `List<ProductDetails>` 대신 `QueryProductDetailsResult` 를 받게 바뀐 것에 맞춰 `queryProductDetailsAsync` 콜백을 `queryResult.getProductDetailsList()` 로 수정했다. 결제·소비·보류결제 흐름과 게임 기능은 그대로다.
- **1.0.20 — 결제 제거·광고 전용**: 사용자 지시("장기 결제 없애버리고 수정해줘")로 Google Play 인앱결제를 전부 걷어냈다. `app/build.gradle.kts` 에서 `com.android.billingclient:billing:8.3.0` 의존성 제거, `AndroidManifest.xml` 에서 `com.android.vending.BILLING` 권한 제거, `MainActivity.java` 에서 `BillingClient`·`MOON_SKUS`·`PurchasesUpdatedListener`·`queryAndLaunch`·`AndroidBilling` 브리지·결제 콜백(`callJs`) 제거. `index.html` 상점에서 "🌙 달 충전 (Google Play 결제)" 섹션과 `MOON_SKUS`/`onBillingSuccess`/`onBillingError`/`.moon-pkg` 핸들러를 삭제했다. 출석체크·광고 보상 대국권·달 교환(대국권 6종·나무/메탈 장기알·닉네임/급수 초기화)은 그대로다. AdMob·SoundPool 사운드 24종·TTS·WebView 는 무변경.
- **1.0.21 — 플레이어 차단**: 사용자 요구("장기 플레이어 차단 생성해줘 차단하면 안만나는거로")로 상대를 차단하면 서로 매칭되지 않는다. `janggi_blocks`(blocker_id, blocked_id, blocked_name, created_at; PK (blocker_id, blocked_id), blocked_id 인덱스, RLS+권한 회수)와 RPC `janggi_block_player`·`janggi_unblock_player`·`janggi_blocked_list` 를 추가하고, `janggi_matchmaking` 이 양방향 차단 관계인 대기방을 후보에서 뺀다(`janggi-db/block-player.sql`). 앱에는 대국 화면 상대 바의 `🚫 차단` 버튼과 대국 종료 모달의 `🚫 상대 차단` 버튼(사람 상대일 때만, 봇·관전은 숨김), 확인 모달(`'{닉}'님을 차단할까요? 차단하면 앞으로 매칭되지 않습니다.`), 프로필 모달의 `🚫 차단 관리 (N)` 목록·`차단 해제` 를 넣었다. 차단/해제는 서버 RPC 와 `localStorage` 캐시(`janggi_blocked_players`, 미전송 차단·해제 큐)를 함께 쓰고, 매칭 응답에 차단한 상대 id 가 있으면 대국을 취소하고 대국권을 돌려준다. 닉네임은 `escHtml()` 로 이스케이프한다. 차단/해제 안내에는 `playAlert('win')` 을 쓰지 않는다. AdMob·사운드 24종·결제 제거 상태는 무변경.
- **1.0.22 — 앱 강제 종료(튕김) 수정·기물 먹음 소리**: 사용자 신고 "왜장기 두다가 튕기냐? 그리고 기물먹을때 소리도 나와야지 / 앱이아예 꺼졌어".
  - **뒤로가기로 앱이 꺼지던 문제**: targetSdk 36(Android 16)부터는 `onBackPressed()`·`KEYCODE_BACK` 이 아예 호출되지 않고 시스템 기본 뒤로가기(액티비티 종료)가 실행돼, 대국 중 장기판 가장자리(차·포가 있는 0·8열)를 스와이프하면 앱이 통째로 종료됐다. `AndroidManifest` 에 `android:enableOnBackInvokedCallback="false"` 를 넣고 `MainActivity` 에 `OnBackPressedCallback`(`OnBackPressedDispatcher`)을 등록해 `window.__jchkBack()` 로 처리한다 — 대국 중에는 "대국 중에는 뒤로가기로 나갈 수 없어요" 배너만 띄우고 앱을 끄지 않으며, 열린 모달은 닫고, 관전 중이면 로비로 가고, 로비에서만 "뒤로 한 번 더 누르면 앱을 종료합니다" 두 번 누르기로 종료한다.
  - **WebView 렌더러 종료 복구**: `WebViewClient.onRenderProcessGone` 이 없으면 렌더러가 죽거나(크래시) 시스템이 메모리 회수로 죽일 때 WebView 가 앱 프로세스까지 통째로 kill 한다. `onRenderProcessGone` 이 `true` 를 돌려주고 죽은 WebView 를 걷어 내 `attachWebView()` 로 새 WebView 를 만들어 게임 화면을 다시 띄운다(대국은 매 수 `saveActiveGame()` 으로 `jg_active_game` 에 저장돼 있어 35초 내 자동 재연결).
  - **JS 브리지·효과음·광고 크래시 방어**: `@JavascriptInterface`(`AndroidAudio`/`AndroidTTS`/`AndroidAds`) 진입점 전체를 `try/catch(Throwable)` 로 감싸 JavaBridge 스레드의 예외가 앱을 죽이지 않게 했다(기물 먹음 소리·장군 강타·성우 음성이 매 수 불리는 경로). `playPcm` 스레드/AudioTrack 생성·`synthEnterSound`/`synthSlidingDoor` 합성도 `Throwable` 방어, `voiceMap` 은 `ConcurrentHashMap`, `soundPool` 은 `volatile`, `initSoundPool()` 은 WebView 로드 전에 실행. AdMob 은 `destroyed`/`isFinishing()`/`isDestroyed()` 가드와 `attachCallback`·`notifyWeb` 예외 방어, `onResume`/`onPause` 의 `SoundPool.autoResume/autoPause` 도 try/catch.
  - **JS 쪽 방어**: `applyMove` 빈 칸/잘못된 수 가드, `triggerPieceAnim` `draw`/소리 예외 격리, AI 타이머 세대(`gameSeq`) 가드로 이전 판 타이머가 새 판에 두지 않게, 폴링 응답이 깨져도(`board_json` 배열 검증·`try/catch`) 다음 초에 재시도, 매 수 `saveActiveGame()`.
  - **기물 먹음 전용 소리 `res/raw/sfx_capture.mp3`**: 기존 CC0 원목 녹음 2종(`sfx_chariot` `딱!` + `sfx_elephant` `쿵!`, `sfx_chariot` 한 번 더)을 겹쳐 만든 "딱-쾅!" (0.27초, mean -11.5dB / peak -1.3dB — 일반 착수음 -14.7dB 보다 약 3dB 크다). `AndroidAudio.playCapture(pieceType)` → SoundPool, 플레이어·AI·온라인 상대(폴링 동기화)가 기물을 잡는 수면 모두 울리고, 장군이 겹치면 캡처 타격 → 폭탄 강타 → "장군" 음성이 모두 난다. 일반 착수(비캡처)는 기존 `playClack` 그대로. 코드는 `S`(졸)·`G`(사)·`K`(왕) 1.04배속, `E`(상) 0.90, `H`(마) 0.95, `R`(차)·`P`(포) 1.00.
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
