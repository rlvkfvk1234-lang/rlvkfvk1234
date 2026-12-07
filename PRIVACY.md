# 돌성구 개인정보처리방침 · Privacy Policy

**시행일: 2026년 12월 7일**

본 개인정보처리방침은 안드로이드 앱 **돌성구**(패키지명 `com.kimwansu.dolseonggu`, 이하 "앱")에 적용됩니다.
앱은 개발자 **김완수**가 제공하며, 이용자의 개인정보를 소중히 다룹니다.

앱은 **Google AdMob** 광고를 표시하며, 이 과정에서 Google 및 그 파트너가 광고 제공을 위해 일부 기기 정보를 처리합니다(아래 3항).

---

## 1. 개발자가 직접 수집하는 개인정보

**개발자는 개인정보를 직접 수집하지 않습니다.**

- 회원가입, 로그인, 이름·전화번호·이메일·주소 등의 입력 절차가 없습니다.
- 앱에는 개발자의 자체 서버가 없으며, 게임 기록을 개발자에게 전송하지 않습니다.
- 위치, 연락처, 사진, 카메라, 마이크 등 기기의 개인정보에 접근하지 않습니다.

## 2. 기기 안에만 저장되는 정보

게임 진행을 위해 아래 정보가 이용자의 기기 내부(앱의 로컬 저장소, `localStorage`)에만 저장됩니다.

| 항목 | 내용 | 저장 위치 |
|---|---|---|
| 게임 포인트 | 랭킹 보상으로 적립된 포인트(P) | 기기 내부 |
| 쿠폰 | 포인트로 교환한 금액권 쿠폰의 종류(1,000원·3,000원·5,000원·10,000원), 쿠폰 번호, 발급일, 사용 여부 | 기기 내부 |
| 쿠폰 지급 신청 | 지급 신청한 쿠폰 번호·금액, 신청 시 입력한 연락처 또는 닉네임, 신청 시각, 상태(정산 대기중) | 기기 내부 |
| 최고 점수 / 명예의 전당 | 최고 점수와 TOP 5 기록 | 기기 내부 |
| 설정 | 음소거 여부 등 간단한 설정값 | 기기 내부 |

- 쿠폰 지급 신청 시 입력하는 연락처나 닉네임은 **지급 안내를 위한 정보**이며, 현재는 기기 안에만 저장되고 외부로 전송되지 않습니다. 쿠폰 정산 시스템(서버)을 연결하는 경우에는 전송 항목과 목적을 이 방침에 먼저 공개한 뒤 시행합니다.

- 위 정보는 **기기 밖으로 전송되지 않으며**, 개발자나 제3자가 열람할 수 없습니다.
- 앱을 삭제하거나 기기 설정에서 앱 데이터를 삭제하면 위 정보도 함께 삭제됩니다.

## 3. 광고 (Google AdMob)

앱은 5스테이지를 클리어할 때마다 **Google AdMob 전면 광고**를 표시합니다.
광고는 Google LLC(및 그 광고 파트너)가 제공하며, 광고를 불러오고 표시하는 과정에서 다음 정보가 자동으로 수집·처리될 수 있습니다.

| 구분 | 수집될 수 있는 정보 | 목적 |
|---|---|---|
| 기기·광고 식별자 | 광고 ID(Android Advertising ID), 앱 세트 ID(App Set ID) | 광고 게재, 빈도 제한, 관심 기반 광고 |
| 네트워크 정보 | IP 주소, 통신사·네트워크 유형 | 광고 전송, 대략적 지역 파악, 부정 클릭 방지 |
| 기기 정보 | 기기 모델, 운영체제 버전, 화면 크기, 언어·국가 설정 | 광고 형식 최적화 |
| 광고 이용 기록 | 광고 노출·클릭·시청 완료 여부, 앱 실행·이용 관련 이벤트 | 광고 성과 측정, 정산 |
| 진단 정보 | SDK 오류·성능 관련 로그 | 서비스 안정성 개선 |

- 위 정보는 Google 이 자사의 개인정보처리방침에 따라 처리하며, 일부 정보는 **국외(미국 등)로 이전**될 수 있습니다.
- Google 의 개인정보 처리 방식: https://policies.google.com/privacy
- Google 광고 파트너 서비스에서의 정보 이용: https://policies.google.com/technologies/partner-sites
- **맞춤 광고 거부·광고 ID 재설정**: 기기 설정 → Google → 광고 에서 광고 ID를 삭제하거나 맞춤 광고를 끌 수 있습니다(https://adssettings.google.com). 이 경우에도 앱은 정상 동작하며, 맞춤형이 아닌 일반 광고가 표시됩니다.
- 개발자는 AdMob 을 통해 개별 이용자를 식별할 수 있는 정보를 제공받지 않으며, 광고 수익 정산을 위해 Google 이 제공하는 **집계된 통계**만 확인합니다.
- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동 대상 앱으로 설정하지 않았습니다(아래 6항).

## 4. 앱이 요청하는 권한

| 권한 | 사용 목적 |
|---|---|
| `VIBRATE` (진동) | 공이 벽돌에 부딪힐 때의 진동 피드백 |
| `INTERNET` (인터넷) | Google AdMob 광고 요청·수신 |
| `ACCESS_NETWORK_STATE` | 광고 요청 시 네트워크 연결 상태 확인 (Google Mobile Ads SDK) |
| `com.google.android.gms.permission.AD_ID` | 광고 ID 사용 (Android 13 이상) |
| `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS` | Android Privacy Sandbox 광고 API 사용 (Google Mobile Ads SDK) |
| `WAKE_LOCK`, `FOREGROUND_SERVICE` | Google Mobile Ads SDK 가 광고 수신·예약 작업을 처리할 때 사용 (앱이 별도로 사용자를 추적하지 않음) |

- 위치, 저장공간, 연락처, 사진, 카메라, 마이크 권한은 요청하지 않습니다.

## 5. 제3자 제공 및 처리위탁

- 개발자는 이용자의 개인정보를 제3자에게 판매하거나 제공하지 않습니다.
- 다만 광고 게재를 위해 **Google LLC(Google AdMob)** 가 위 3항의 정보를 자사의 정책에 따라 수집·처리합니다. 이는 광고 SDK를 통한 자동 처리이며, 개발자가 별도로 정보를 전달하는 것이 아닙니다.
- 그 밖의 개인정보 처리위탁은 없습니다.

## 6. 아동의 개인정보

- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동의 개인정보를 알면서 수집하지 않습니다.
- 앱은 Google Play의 아동 대상 앱 정책에 따라 아동 대상으로 신고되지 않았고, AdMob 에서도 아동 대상·만 14세 미만 이용자 대상 광고 요청으로 설정하지 않았습니다.
- 보호자께서 앱이 아동의 정보를 처리한다고 판단되는 상황을 발견하면 아래 문의처로 알려 주시기 바랍니다.

## 7. 이용자의 권리와 데이터 삭제

- 개발자는 이용자의 개인정보를 보관하지 않으므로, 개발자에게 요청할 열람·정정·삭제 대상 정보가 없습니다.
- 기기에 저장된 게임 기록(포인트·쿠폰·점수)은 **앱 삭제** 또는 **기기 설정 → 애플리케이션 → 돌성구 → 저장공간 → 데이터 삭제**로 언제든 직접 삭제할 수 있습니다.
- 광고 ID와 맞춤 광고 설정은 **기기 설정 → Google → 광고**에서 직접 관리할 수 있습니다.
- 광고 관련 정보 처리에 대한 문의는 Google 개인정보처리방침의 문의 절차를 이용하실 수 있습니다.

## 8. 방침의 변경

- 이 방침이 변경되는 경우, 변경 내용과 시행일을 이 문서에 게시합니다.
- 수집 항목이 늘어나는 등 중요한 변경이 있을 때에는 앱 업데이트 공지 또는 스토어 등록정보를 통해 알립니다.
- 개정 이력: 2026-12-07 Google AdMob 광고 도입(광고 ID·인터넷 권한, 제3자 광고 처리 내용) 반영.

## 9. 문의처

- 개발자: 김완수 (Kim Wan-su)
- 문의: GitHub 저장소 이슈 — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
- 스토어 등록정보의 개발자 연락처 이메일로도 문의하실 수 있습니다.

---

## English Summary

**Privacy Policy for the Android game "돌성구" (com.kimwansu.dolseonggu)** — Effective date: December 7, 2026.

- **The developer does not collect personal data directly.** The app has no sign-up, no account, and no developer server.
- Game progress (points, coupons, high score, top-5 records, sound setting) is stored **only in local storage on the user's device** and is deleted when the app or its app data is removed.
- The app shows **Google AdMob interstitial ads every 5 stages**. To serve ads, Google LLC and its ad partners may automatically collect and process the **advertising ID (AD_ID), App Set ID, IP address, approximate location derived from IP, device information (model, OS version, screen size, language), ad impression/click events, and diagnostic logs**, and may transfer this data internationally (e.g., to the United States).
- Google's handling of this data: https://policies.google.com/privacy and https://policies.google.com/technologies/partner-sites
- Users can opt out of personalized advertising or reset/delete the advertising ID in **Settings → Google → Ads** (https://adssettings.google.com). The app still works normally, showing non-personalized ads.
- Permissions: `VIBRATE` (haptics), `INTERNET` and `ACCESS_NETWORK_STATE` (ads), `com.google.android.gms.permission.AD_ID` (advertising ID), the Android Privacy Sandbox ad permissions (`ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`), and `WAKE_LOCK` / `FOREGROUND_SERVICE` used internally by the Google Mobile Ads SDK. No location, storage, contacts, camera, or microphone permissions are requested.
- The developer does not sell or share personal data; only Google's automatic processing through the ad SDK takes place.
- The app is not directed to children under 14 and is not configured as a child-directed app for AdMob.
- The developer holds no personal data to access, correct, or delete; device-stored game data can be deleted at any time by uninstalling the app or clearing its data.
- Changes to this policy will be posted in this document with an effective date.
- Contact: GitHub issues — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
