# 딱깨움 알람 개인정보처리방침 · Privacy Policy

**시행일: 2026년 12월 23일**

본 개인정보처리방침은 안드로이드 앱 **딱깨움 알람**(패키지명 `com.kimwansu.alarmapp`, 이하 "앱")에 적용됩니다.
앱은 개발자 **돌성구 스튜디오(김완수)** 가 제공합니다.
앱은 **광고 전용 무료 앱**으로, **Google AdMob** 광고를 표시합니다. 회원가입·로그인·개발자 서버가 없으며, **인앱 결제가 없습니다.**

---

## 1. 개발자가 수집하는 정보

- **앱은 개발자의 서버로 전송하는 개인정보가 없습니다.** 개발자는 별도의 서버를 운영하지 않으며, 회원가입이나 로그인(이메일·비밀번호·소셜 계정)이 없습니다.
- 이름·이메일·주소·위치·연락처 목록·사진·카메라·마이크는 **요청하지도, 수집하지도 않습니다.**
- 알람 설정(시간, 반복 요일, 알람 이름, 소리·진동 설정 등)은 **이용자의 기기 내부 저장소에만 저장**되며, 외부로 전송되지 않습니다. (아래 2항)
- 앱에는 광고 게재·성과 측정을 위한 **Google AdMob**만 포함되어 있으며, 이 과정에서 Google이 처리하는 정보는 아래 4항에 안내합니다.
- **인앱 결제가 없습니다.** 앱은 무료이며, 결제 라이브러리와 결제 권한(`com.android.vending.BILLING`)을 포함하지 않습니다.

## 2. 기기 안에 저장되는 정보

알람을 울리고 유지하기 위해 아래 정보가 이용자의 기기 내부 저장소(앱 전용 SharedPreferences)에만 저장됩니다.

| 항목 | 내용 |
|---|---|
| 알람 목록 | 알람 시간(시·분), 반복 요일, 알람 이름(이용자가 입력한 라벨), 켜기/끄기 상태 |
| 알람 소리 설정 | 소리 켜기/끄기, 선택한 알람 소리(내장 멜로디 3종 또는 기기 기본 알람음), 진동 켜기/끄기, 스누즈 간격(없음·5분·10분) |
| 권한 안내 기록 | 알림 권한 안내를 이미 표시했는지 여부 |

- 위 정보는 개발자가 열람하거나 외부로 전송할 수 없습니다.
- 앱을 삭제하거나 기기 설정에서 **애플리케이션 → 딱깨움 알람 → 저장공간 → 데이터 삭제**를 하면 기기에 저장된 정보도 함께 삭제됩니다.

## 3. 서버 보관 및 처리위탁

- 앱은 개발자의 서버를 사용하지 않으므로, 개발자가 보관하는 이용자 정보나 국외로 이전하는 정보가 없습니다.
- 다만 광고 제공을 위해 **Google LLC(Google AdMob)** 가 광고 요청 과정에서 처리하는 정보는 아래 4항과 같으며, 일부 정보는 **국외(미국 등)로 이전**될 수 있습니다.
- Google의 개인정보 처리 방식: https://policies.google.com/privacy

## 4. 광고 (Google AdMob)

앱은 **알람을 끌 때(`알람 끄기` 버튼)** **Google AdMob 전면 광고를 1회** 표시합니다. 스누즈(`N분 뒤 다시 울림`)를 누르거나 앱을 여는 것만으로는 광고를 표시하지 않습니다. 알람 소리·진동은 `알람 끄기`를 누르는 즉시 멈추며, 광고가 알람 끄기를 막지 않습니다(광고를 불러오지 못하거나 오프라인이면 광고 없이 바로 닫힙니다).

광고는 Google LLC(및 그 광고 파트너)가 제공하며, 광고를 불러오고 표시하는 과정에서 다음 정보가 자동으로 수집·처리될 수 있습니다.

| 구분 | 수집될 수 있는 정보 | 목적 |
|---|---|---|
| 기기·광고 식별자 | 광고 ID(Android Advertising ID), 앱 세트 ID(App Set ID) | 광고 게재, 빈도 제한, 관심 기반 광고 |
| 네트워크 정보 | IP 주소, 통신사·네트워크 유형 | 광고 전송, 대략적 지역 파악, 부정 클릭 방지 |
| 기기 정보 | 기기 모델, 운영체제 버전, 화면 크기, 언어·국가 설정 | 광고 형식 최적화 |
| 광고 이용 기록 | 광고 노출·클릭·시청 완료 여부, 앱 실행·이용 관련 이벤트 | 광고 성과 측정, 정산 |
| 진단 정보 | SDK 오류·성능 관련 로그 | 서비스 안정성 개선 |

- 위 정보는 Google이 자사의 개인정보처리방침에 따라 처리하며, 일부 정보는 **국외(미국 등)로 이전**될 수 있습니다.
- Google의 개인정보 처리 방식: https://policies.google.com/privacy
- Google 광고 파트너 서비스에서의 정보 이용: https://policies.google.com/technologies/partner-sites
- **맞춤 광고 거부·광고 ID 재설정**: 기기 설정 → Google → 광고에서 광고 ID를 삭제하거나 맞춤 광고를 끌 수 있습니다(https://adssettings.google.com). 이 경우에도 앱은 정상 동작하며, 맞춤형이 아닌 일반 광고가 표시됩니다.
- 개발자는 AdMob을 통해 개별 이용자를 식별할 수 있는 정보를 제공받지 않으며, 광고 수익 정산을 위해 Google이 제공하는 **집계된 통계**만 확인합니다.
- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동 대상 앱으로 설정하지 않았습니다(아래 7항).

## 5. 앱이 요청하는 권한

| 권한 | 사용 목적 |
|---|---|
| `INTERNET` (인터넷) | Google AdMob 광고 요청 |
| `ACCESS_NETWORK_STATE` (네트워크 상태) | 광고를 불러올 수 있는지 네트워크 상태 확인 |
| `com.google.android.gms.permission.AD_ID` | 광고 ID 사용 (Android 13 이상) |
| `POST_NOTIFICATIONS` (알림) | 알람이 울릴 때 알림·전체 화면 알람 표시 (Android 13 이상) |
| `SCHEDULE_EXACT_ALARM` (Android 12~12L) / `USE_EXACT_ALARM` (Android 13 이상) | 정해진 시각에 정확히 알람이 울리도록 예약 |
| `USE_FULL_SCREEN_INTENT` (전체 화면 인텐트) | 잠금 화면 위에 알람 화면 표시 (Android 14 이상) |
| `VIBRATE` (진동) | 알람 진동 |
| `WAKE_LOCK` (화면/프로세스 깨우기) | 알람이 울리는 동안 화면을 켜고 소리 재생을 유지 |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 알람 소리를 재생하는 전경 서비스 실행 |
| `RECEIVE_BOOT_COMPLETED` (부팅 완료) | 재부팅, 시간·시간대 변경, 앱 업데이트 뒤에 예약된 알람 복원 |

- Google Mobile Ads SDK가 광고 수신·측정에 사용하는 권한(예: `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`)이 매니페스트에 합쳐질 수 있으며, 앱이 별도로 이용자를 추적하는 데 쓰지 않습니다.
- 알람 소리는 앱에 내장된 멜로디 3종 또는 기기의 기본 알람음만 사용하며, 마이크나 외부 파일에 접근하지 않습니다.
- 위치, 저장공간, 연락처, 사진, 카메라, 마이크 권한은 요청하지 않습니다.

## 6. 제3자 제공 및 처리위탁

- 개발자는 이용자의 정보를 **수집하지 않으며, 판매하거나 제3자에게 제공하지 않습니다.**
- 광고 게재를 위해 **Google LLC (Google AdMob)** 가 위 4항의 정보를 자사 정책에 따라 처리합니다.
- 그 밖의 제3자 서비스나 처리위탁은 없습니다.

## 7. 아동의 개인정보

- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동의 개인정보를 알면서 수집하지 않습니다.
- 앱은 Google Play의 아동 대상 앱 정책에 따라 아동 대상으로 신고되지 않았고, AdMob에서도 아동 대상·만 14세 미만 이용자 대상 광고 요청으로 설정하지 않았습니다.
- 보호자께서 앱이 아동의 정보를 처리한다고 판단되는 상황을 발견하면 아래 문의처로 알려 주시기 바랍니다.

## 8. 이용자의 권리와 데이터 삭제

- 앱이 개발자 서버에 보관하는 정보가 없으므로, 개발자에게 삭제를 요청할 정보가 없습니다.
- **기기에 저장된 정보**(알람 목록·소리 설정 등)는 **앱 삭제** 또는 **기기 설정 → 애플리케이션 → 딱깨움 알람 → 저장공간 → 데이터 삭제**로 언제든 직접 삭제할 수 있습니다. 앱 삭제 시 기기에 저장된 모든 데이터가 초기화됩니다.
- 광고 ID와 맞춤 광고 설정은 **기기 설정 → Google → 광고**에서 직접 관리할 수 있습니다.
- 그 밖의 문의는 아래 문의처로 연락해 주시면 확인 후 지체 없이 답변해 드립니다.

## 9. 방침의 변경

- 이 방침이 변경되는 경우, 변경 내용과 시행일을 이 문서에 게시합니다.
- 수집 항목이 늘어나는 등 중요한 변경이 있을 때에는 앱 업데이트 공지 또는 스토어 등록정보를 통해 알립니다.
- 개정 이력
  - 2026-12-23 최초 게시(딱깨움 알람 1.0.1 출시용).

## 10. 문의처

- 개발자: 돌성구 스튜디오 / 김완수 (Kim Wan-su)
- 문의: **rlvkfvk1234@gmail.com**
- GitHub 저장소 이슈 — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
- 스토어 등록정보의 개발자 연락처 이메일로도 문의하실 수 있습니다.

---

## English Summary

**Privacy Policy for the Android app "딱깨움 알람" (Alarm, `com.kimwansu.alarmapp`)** — Effective date: December 23, 2026.

- **The app has no developer server, no sign-up or login, and no in-app purchases.** It does not collect or transmit any personal information to the developer. Alarm settings (time, repeat days, label, sound/vibration settings, snooze) are stored **only on the device** in the app's private storage.
- **No name, email, address, location, contacts, photos, camera or microphone data are collected.**
- **Ads**: The app shows one Google AdMob interstitial ad when the user turns an alarm off. Google LLC (and its ad partners) may collect the Android advertising ID, app set ID, IP address (approximate location), device information, ad interaction data and diagnostic logs for ad delivery, frequency capping, measurement and fraud prevention. See https://policies.google.com/privacy.
- **Permissions**: exact alarm scheduling (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`), notifications (`POST_NOTIFICATIONS`), full-screen intent, vibration, wake lock, foreground media playback service, restore alarms after reboot (`RECEIVE_BOOT_COMPLETED`), and internet/network state/ad ID for ads.
- **Deletion**: device data is removed when you uninstall the app or clear its storage.
- **Children**: the app is not directed at children under 14.
- **Contact**: 돌성구 스튜디오 / 김완수 (Kim Wan-su) — rlvkfvk1234@gmail.com
