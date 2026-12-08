# 돌성구 개인정보처리방침 · Privacy Policy

**시행일: 2026년 12월 8일**

본 개인정보처리방침은 안드로이드 앱 **돌성구**(패키지명 `com.kimwansu.dolseonggu`, 이하 "앱")에 적용됩니다.
앱은 개발자 **김완수**가 제공합니다.
앱은 **Google AdMob** 광고를 표시하며, 실시간 랭킹·포인트·쿠폰 지급 신청을 위해 **개발자의 서버(Supabase)** 를 사용합니다.

---

## 1. 개발자가 수집하는 정보

앱에는 회원가입이나 로그인이 없습니다. 대신 기기마다 자동으로 만들어지는 **임의의 기기 식별자(UUID)** 로 기록을 구분하며, 아래 정보를 **개발자의 서버**에 저장합니다.

| 항목 | 언제 | 목적 | 저장 위치 |
|---|---|---|---|
| 기기 식별자(UUID) | 최초 실행 시 자동 생성 | 내 기록·포인트를 구분 | 기기 + 서버 |
| 닉네임 (2~12자, 이용자가 직접 입력) | 최초 실행 및 변경 시 | 랭킹 표시, 쿠폰 지급 확인 | 기기 + 서버 |
| 게임 기록 (점수, 도달 스테이지, 그때의 등수, 적립 포인트) | 한 판이 끝날 때마다 | 실시간 랭킹, 포인트 정산 | 서버 |
| 포인트 잔액 (누적·사용·잔여) | 판 종료 및 쿠폰 신청 시 | 포인트 관리 | 기기 + 서버 |
| 음식권 기프티콘 신청 (음식권 종류, 사용한 포인트, 신청 시 입력한 연락처, **교환할 매장(지점) 이름**, 신청 시각, 처리 상태, **지급된 기프티콘의 쿠폰번호**) | 치킨·햄버거·피자 기프티콘을 신청할 때 | 기프티콘 지급 및 본인 확인 | 서버 |

- 이름·이메일·**주소**·위치·연락처 목록·사진·카메라·마이크는 **요청하지도, 수집하지도 않습니다.**
- **지급이 완료된 기프티콘의 쿠폰번호**는 개발자가 구매한 기프티콘을 이용자에게 전달하기 위해 서버에 저장되며, 이용자 본인의 쿠폰함 화면에만 표시됩니다.
- **전화번호(연락처)와 교환할 매장(지점) 이름**은 이용자가 **음식권 기프티콘을 신청할 때 직접 입력한 경우에만** 저장됩니다. 음식권은 **기프티콘으로 발송되어 매장에서 교환**하는 방식이라 발송·교환 확인을 위해 둘 다 입력해야 하며, 오직 기프티콘 발송과 정산에만 사용합니다.
- 게임 기록과 포인트는 랭킹·정산 목적 외에는 사용하지 않습니다.

## 2. 기기 안에 저장되는 정보 (`localStorage`)

게임 진행을 위해 아래 정보가 이용자의 기기 내부에도 저장됩니다.

| 항목 | 내용 |
|---|---|
| 기기 식별자 / 닉네임 | 위 1항의 값 사본 (서버에 연결하지 못해도 게임이 동작하도록) |
| 게임 포인트 | 마지막으로 확인된 포인트 잔액 |
| 음식권 신청 내역 | 음식권 종류, 사용 포인트, 신청 연락처·교환할 매장, 신청 시각, 상태, 지급된 쿠폰번호 |
| 최고 점수 / 명예의 전당 | 최고 점수와 TOP 5 기록 |
| 설정 | 음소거 여부 등 간단한 설정값 |

- 서버에 연결되지 않는 환경(예: 네트워크가 막힌 화면)에서는 위 값만으로 게임이 동작하며, 이때의 포인트·쿠폰은 **기기 안에서만** 계산됩니다.
- 앱을 삭제하거나 기기 설정에서 앱 데이터를 삭제하면 기기에 저장된 정보도 함께 삭제됩니다. (서버에 저장된 정보는 아래 7항 참고)

## 3. 서버 보관 위치 및 처리위탁

- 서버는 **Supabase Inc.** 의 데이터베이스 서비스를 이용하며, 데이터는 **싱가폴 리전(Asia-Pacific, ap-southeast-1)** 에 저장됩니다. 따라서 정보가 국외로 이전되어 보관될 수 있습니다.
- 앱은 데이터베이스 테이블에 직접 접근할 수 없고, 개발자가 정의한 **함수(판 기록 제출·랭킹 조회·내 상태 조회·쿠폰 신청)** 를 통해서만 읽고 쓸 수 있도록 제한되어 있습니다.
- 앱에 포함된 공개 키는 데이터를 읽고 쓰는 데 필요한 최소 권한만 가지며, 다른 이용자의 연락처를 조회하는 기능은 제공하지 않습니다.
- Supabase 개인정보처리방침: https://supabase.com/privacy

## 4. 광고 (Google AdMob)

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

## 5. 앱이 요청하는 권한

| 권한 | 사용 목적 |
|---|---|
| `VIBRATE` (진동) | 공이 벽돌에 부딪힐 때의 진동 피드백 |
| `INTERNET` (인터넷) | 랭킹·포인트 서버 통신 및 Google AdMob 광고 요청 |
| `ACCESS_NETWORK_STATE` | 광고 요청 시 네트워크 연결 상태 확인 (Google Mobile Ads SDK) |
| `com.google.android.gms.permission.AD_ID` | 광고 ID 사용 (Android 13 이상) |
| `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS` | Android Privacy Sandbox 광고 API 사용 (Google Mobile Ads SDK) |
| `WAKE_LOCK`, `FOREGROUND_SERVICE` | Google Mobile Ads SDK 가 광고 수신·예약 작업을 처리할 때 사용 (앱이 별도로 사용자를 추적하지 않음) |

- 위치, 저장공간, 연락처, 사진, 카메라, 마이크 권한은 요청하지 않습니다.

## 6. 제3자 제공 및 처리위탁

- 개발자는 이용자의 정보를 **판매하거나 제3자에게 제공하지 않습니다.**
- 다만 서비스 운영을 위해 아래 업체에 처리를 위탁합니다.
  - **Supabase Inc.** — 데이터베이스 보관(싱가폴 리전)
  - **Google LLC (Google AdMob)** — 광고 게재 (위 4항의 정보를 자사 정책에 따라 처리)
- 음식권 신청 시 입력한 연락처와 교환할 매장(지점) 이름은 **개발자 본인**이 기프티콘 발송·정산 목적으로만 열람합니다. 배달은 하지 않으며 배달 주소는 수집하지 않습니다.

## 7. 아동의 개인정보

- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동의 개인정보를 알면서 수집하지 않습니다.
- 앱은 Google Play의 아동 대상 앱 정책에 따라 아동 대상으로 신고되지 않았고, AdMob 에서도 아동 대상·만 14세 미만 이용자 대상 광고 요청으로 설정하지 않았습니다.
- 보호자께서 앱이 아동의 정보를 처리한다고 판단되는 상황을 발견하면 아래 문의처로 알려 주시기 바랍니다.

## 8. 이용자의 권리와 데이터 삭제

- 기기에 저장된 정보(포인트·쿠폰·점수)는 **앱 삭제** 또는 **기기 설정 → 애플리케이션 → 돌성구 → 저장공간 → 데이터 삭제**로 언제든 직접 삭제할 수 있습니다.
- **서버에 저장된 정보**(기기 식별자, 닉네임, 게임 기록, 포인트, 음식권 신청 내역 — 연락처·교환할 매장 포함)의 열람·정정·삭제를 원하시면 아래 문의처(GitHub 이슈)로 **닉네임과 기기의 "기기 번호"** 를 알려 주세요. 확인 후 삭제해 드립니다.
  - 기기 번호는 앱의 **쿠폰함 화면 맨 아래**에 표시되는 8자리 값입니다.
- 다만 이미 지급이 끝났거나 정산이 진행 중인 쿠폰 신청 기록은 부정 사용 방지와 정산 확인을 위해 **처리 완료 후 일정 기간** 보관될 수 있습니다.
- 광고 ID와 맞춤 광고 설정은 **기기 설정 → Google → 광고**에서 직접 관리할 수 있습니다.

## 9. 방침의 변경

- 이 방침이 변경되는 경우, 변경 내용과 시행일을 이 문서에 게시합니다.
- 수집 항목이 늘어나는 등 중요한 변경이 있을 때에는 앱 업데이트 공지 또는 스토어 등록정보를 통해 알립니다.
- 개정 이력
  - 2026-12-07 Google AdMob 광고 도입(광고 ID·인터넷 권한, 제3자 광고 처리 내용) 반영.
  - 2026-12-08 실시간 랭킹·포인트·쿠폰 지급 신청용 서버(Supabase, 싱가폴 리전) 도입에 따라 닉네임·기기 식별자·게임 기록·포인트·쿠폰 신청 연락처의 서버 저장 및 국외 이전 내용 반영.
  - 2026-12-08 쿠폰을 금액권에서 **음식권 기프티콘(치킨·햄버거·피자)** 으로 바꾸면서, 발송·매장 교환에 필요한 **교환할 매장(지점) 이름**과 연락처를 서버에 저장하는 항목 반영. 배달 주소는 수집하지 않습니다.
  - 2026-12-08 지급 방식이 문자 발송에서 **앱 쿠폰함의 쿠폰번호 표시**로 바뀜에 따라, 지급된 기프티콘의 **쿠폰번호**를 서버에 저장하는 항목과 그 이용 목적(본인 쿠폰함 표시)을 반영.

## 10. 문의처

- 개발자: 김완수 (Kim Wan-su)
- 문의: GitHub 저장소 이슈 — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
- 스토어 등록정보의 개발자 연락처 이메일로도 문의하실 수 있습니다.

---

## English Summary

**Privacy Policy for the Android game "돌성구" (com.kimwansu.dolseonggu)** — Effective date: December 8, 2026.

- **No sign-up or login.** The app creates a random per-device identifier (UUID) and stores the following on the developer's server (Supabase, hosted in the Singapore region): the device identifier, the **nickname** the player types (2–12 characters), **game records** (score, stage reached, rank at play, awarded points), **point balance**, and **food-coupon gift-card requests** (food item, points used, the contact number and **store to redeem at** entered when requesting, request time, status).
- Nickname, records and points are used only for the leaderboard and point/coupon settlement. The contact number and store name are entered by the player only when requesting a food coupon (both are required because the coupon is sent as a gift card and redeemed at that store); they are used only to send the gift card and settle the request.
- The app does not request or collect name, email, address, location, contacts, photos, camera or microphone. Coupons are gift cards redeemed in store; delivery addresses are not collected.
- Local copies of the nickname, balance, coupons and high scores are kept in the device's `localStorage`, so the game still works when the server is unreachable; in that case points and coupons are computed on the device only. Deleting the app or its data removes the local copies.
- Server data is hosted by **Supabase Inc.** in the **Singapore region (ap-southeast-1)**, so personal data may be transferred outside the user's country. The app can only call developer-defined functions (submit a run, read the leaderboard, read my status, request a coupon); it cannot access the database tables directly. https://supabase.com/privacy
- **Ads:** the app shows **Google AdMob interstitial ads every 5 stages**. Google LLC and its ad partners may automatically process the advertising ID, App Set ID, IP address, approximate location, device information, ad impression/click events and diagnostic logs, and may transfer this data internationally (e.g. to the United States). See https://policies.google.com/privacy and https://policies.google.com/technologies/partner-sites. Personalized ads can be turned off or the ad ID reset in **Settings → Google → Ads** (https://adssettings.google.com).
- Permissions: `VIBRATE`, `INTERNET` and `ACCESS_NETWORK_STATE` (server sync and ads), `com.google.android.gms.permission.AD_ID`, the Privacy Sandbox ad permissions, and `WAKE_LOCK` / `FOREGROUND_SERVICE` used internally by the Google Mobile Ads SDK.
- **Deletion:** local data can be deleted by uninstalling the app or clearing its data. To access, correct or delete server-stored data, contact the developer through GitHub issues with the nickname and the device number; completed or in-progress coupon settlement records may be kept for a limited period to prevent abuse and confirm payouts.
- The app is not directed to children under 14 and is not configured as a child-directed app for AdMob.
- Changes to this policy will be posted in this document with an effective date.
- Contact: GitHub issues — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
