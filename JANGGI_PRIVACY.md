# 장기 노(로)가다 개인정보처리방침 · Privacy Policy

**시행일: 2026년 12월 18일**

본 개인정보처리방침은 안드로이드 앱 **장기 노(로)가다**(패키지명 `com.kimwansu.jangginorogada`, 이하 "앱")에 적용됩니다.
앱은 개발자 **김완수**가 제공합니다.
앱은 실시간 대전·승강급·랭킹·클랜·기보 복기를 위해 **개발자의 서버(Supabase)** 를 사용하고, **Google AdMob** 광고를 표시하며, **Google Play 인앱 결제**로 달(🌙)을 충전할 수 있습니다.

---

## 1. 개발자가 수집하는 정보

앱에는 회원가입이나 별도의 로그인(이메일·비밀번호·소셜 계정)이 없습니다. 대신 기기마다 자동으로 만들어지는 **임의의 기기 식별자(플레이어 ID, UUID)** 로 기록을 구분하며, 아래 정보를 **개발자의 서버**에 저장합니다.

| 항목 | 언제 | 목적 | 저장 위치 |
|---|---|---|---|
| 기기 식별자(플레이어 ID) | 최초 실행 시 자동 생성 | 대전 매칭·전적·순위 구분 | 기기 + 서버 |
| 닉네임 (이용자가 직접 입력) | 최초 실행 및 변경 시 | 대전 상대·랭킹·클랜·기보에 표시 | 기기 + 서버 |
| 대국 기록·전적·레이팅·급수·승강급 점수·기보 | 대국 진행 및 종료 시 | 승강급·랭킹·전적 관리, 기보 복기 | 기기(최근 기보) + 서버 |
| 실시간 대전 정보 (대전방, 수순, 남은 시간, 접속 상태) | 대전·매칭·관전 중 | 실시간 대전·매칭·관전 제공 | 서버 |
| 대국 채팅 메시지 (이용자가 직접 입력한 내용) | 대국 중 상대에게 메시지를 보낼 때 | 대국 중 상대에게 표시 (대전방 참가자에게만) | 서버 |
| 클랜 정보 (클랜 이름, 배지, 소개, 멤버십·역할) | 클랜 생성·가입·탈퇴 시 | 클랜 기능 제공 | 서버 |
| 게임 재화·보유 아이템 (보유 달, 대국권, 보유 스킨, 출석 기록) | 출석·상점 이용·달 충전 시 | 게임 재화 관리 | 기기 |
| 인앱 구매 결과 (구매한 상품 ID, 결제 성공·취소 여부) | 달 충전(Google Play 인앱 결제) 시 | 달 지급 | 기기 (결제 승인·영수증·결제 수단 정보는 Google Play가 처리) |
| 설정값 (음소거 여부, 장기알 스킨, 초·한 포진) | 설정 변경 시 | 게임 설정 유지 | 기기 |

- 이름·이메일·주소·위치·연락처 목록·사진·카메라·마이크는 **요청하지도, 수집하지도 않습니다.**
- 대국 채팅은 이용자가 직접 입력한 내용만 대전 상대에게 전달되며, 앱의 다른 기능이나 광고·마케팅에 사용하지 않습니다.
- **결제 수단 정보(신용카드 번호 등)** 는 Google Play가 처리하며, 개발자는 결제 수단 정보를 받지 않습니다. 개발자는 Google Play가 제공하는 구매·환불 상태 정보만 확인합니다.
- 게임 기록·전적·달은 승강급·랭킹·상점 목적 외에는 사용하지 않습니다.

## 2. 기기 안에 저장되는 정보 (`localStorage`)

게임 진행을 위해 아래 정보가 이용자의 기기 내부에도 저장됩니다.

| 항목 | 내용 |
|---|---|
| 기기 식별자 / 닉네임 | 위 1항의 값 사본 (서버에 연결하지 못해도 로비가 동작하도록) |
| 게임 설정 | 음소거 여부, 장기알 스킨, 초·한 포진 |
| 게임 재화·아이템 | 보유 달, 대국권, 보유 스킨 |
| 기보 | 최근 대국 기보 (복기용, 최근 15판) |
| 진행 중인 대국 | 재연결용으로 임시 저장되는 대국 상태와 남은 시간 |

- 서버에 연결되지 않는 환경에서는 위 값만으로 일부 기능이 동작하며, 이때의 전적·달은 **기기 안에서만** 계산됩니다.
- 앱을 삭제하거나 기기 설정에서 앱 데이터를 삭제하면 기기에 저장된 정보도 함께 삭제됩니다. (서버에 저장된 정보는 아래 7항 참고)

## 3. 서버 보관 위치 및 처리위탁

- 서버는 **Supabase Inc.** 의 데이터베이스 서비스를 이용하며, 데이터는 **싱가폴 리전(Asia-Pacific, ap-southeast-1)** 에 저장됩니다. 따라서 정보가 국외로 이전되어 보관될 수 있습니다.
- 앱은 데이터베이스 테이블에 직접 접근할 수 없고, 개발자가 정의한 **함수(RPC: 대전 매칭·수순 동기화·대국 조회·대국 종료·채팅 전송·랭킹·클랜·플레이어 저장 등)** 를 통해서만 읽고 쓸 수 있도록 제한되어 있습니다.
- 앱에 포함된 공개 키는 데이터를 읽고 쓰는 데 필요한 최소 권한만 가지며, 다른 이용자의 개인정보를 조회하는 기능은 제공하지 않습니다.
- Supabase 개인정보처리방침: https://supabase.com/privacy

## 4. 광고 (Google AdMob)

앱은 대국 종료 후 로비로 돌아가거나 다시 대국을 시작할 때 **Google AdMob 전면 광고**를, 상점의 "광고 보고 대국권 +1판" 기능에서 **보상형 동영상 광고**를 표시합니다.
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
- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동 대상 앱으로 설정하지 않았습니다(아래 6항).

## 5. 앱이 요청하는 권한

| 권한 | 사용 목적 |
|---|---|
| `INTERNET` (인터넷) | 실시간 대전·랭킹·클랜 서버 통신, Google Play 인앱 결제, Google AdMob 광고 요청 |
| `com.google.android.gms.permission.AD_ID` | 광고 ID 사용 (Android 13 이상) |
| `com.android.vending.BILLING` | Google Play 인앱 결제(달 충전) |
| `ACCESS_NETWORK_STATE`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`, `WAKE_LOCK`, `FOREGROUND_SERVICE` | Google Mobile Ads SDK가 광고 수신·예약 작업을 처리할 때 사용 (앱이 별도로 사용자를 추적하지 않음) |

- 앱은 기기의 TTS(음성 합성) 엔진 중 설치된 한국어 음성 엔진을 찾아 안내 음성에 사용할 수 있습니다(별도 녹음·전송 없음).
- 위치, 저장공간, 연락처, 사진, 카메라, 마이크 권한은 요청하지 않습니다.

## 6. 제3자 제공 및 처리위탁

- 개발자는 이용자의 정보를 **판매하거나 제3자에게 제공하지 않습니다.**
- 다만 서비스 운영을 위해 아래 업체에 처리를 위탁합니다.
  - **Supabase Inc.** — 데이터베이스 보관(싱가폴 리전)
  - **Google LLC (Google AdMob)** — 광고 게재 (위 4항의 정보를 자사 정책에 따라 처리)
  - **Google LLC (Google Play)** — 인앱 결제 처리 및 구매 상태 확인
- 대국 채팅 내용은 같은 대전방의 상대에게만 표시되며, 신고·문의가 접수된 경우 부정 이용 확인을 위해 개발자가 해당 대화 기록을 열람할 수 있습니다.

## 7. 아동의 개인정보

- 앱은 만 14세 미만 아동을 대상으로 하지 않으며, 아동의 개인정보를 알면서 수집하지 않습니다.
- 앱은 Google Play의 아동 대상 앱 정책에 따라 아동 대상으로 신고되지 않았고, AdMob에서도 아동 대상·만 14세 미만 이용자 대상 광고 요청으로 설정하지 않았습니다.
- 보호자께서 앱이 아동의 정보를 처리한다고 판단되는 상황을 발견하면 아래 문의처로 알려 주시기 바랍니다.

## 8. 이용자의 권리와 데이터 삭제

- **기기에 저장된 정보**(달·대국권·보유 스킨·설정·최근 기보 등)는 **앱 삭제** 또는 **기기 설정 → 애플리케이션 → 장기 노(로)가다 → 저장공간 → 데이터 삭제**로 언제든 직접 삭제할 수 있습니다. 앱 삭제 시 기기에 저장된 모든 데이터가 초기화됩니다.
- **서버에 저장된 정보의 열람·정정·삭제 요청**: 서버에 저장된 정보(기기 식별자·닉네임·전적·레이팅·급수·기보·채팅·클랜 가입 정보)의 열람·정정·삭제를 원하시면 **rlvkfvk1234@gmail.com** 으로 **닉네임**(가능하면 대국에 쓴 닉네임과 대략적인 대국 시기)을 알려 주세요. 확인 후 지체 없이 처리해 드립니다. (GitHub 저장소 이슈 https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues 로도 요청할 수 있습니다.)
- 구매·환불 관련 기록은 Google Play 고객센터 및 Google Play 정책에 따라 처리·보관될 수 있습니다.
- 광고 ID와 맞춤 광고 설정은 **기기 설정 → Google → 광고**에서 직접 관리할 수 있습니다.

## 9. 방침의 변경

- 이 방침이 변경되는 경우, 변경 내용과 시행일을 이 문서에 게시합니다.
- 수집 항목이 늘어나는 등 중요한 변경이 있을 때에는 앱 업데이트 공지 또는 스토어 등록정보를 통해 알립니다.
- 개정 이력
  - 2026-12-18 최초 게시(장기 노(로)가다 1.0.18 출시용).

## 10. 문의처

- 개발자: 김완수 (Kim Wan-su)
- 문의: **rlvkfvk1234@gmail.com**
- GitHub 저장소 이슈 — https://github.com/rlvkfvk1234-lang/rlvkfvk1234/issues
- 스토어 등록정보의 개발자 연락처 이메일로도 문의하실 수 있습니다.

---

## English Summary

**Privacy Policy for the Android game "Janggi No(ro)gada" (장기 노(로)가다, `com.kimwansu.jangginorogada`)** — Effective date: December 18, 2026.

- **No sign-up or login.** The app creates a random per-device identifier (player ID, UUID) and stores the following on the developer's server (Supabase, hosted in the Singapore region): the player ID, the **nickname** the player types, **game records** (results, rating, rank/level, points, move records), **real-time match information**, **in-game chat messages** typed by players during a match, **clan information**, and **game currency / in-app purchase verification** (moons, match tickets, skins).
- **No name, email, address, location, contacts, photos, camera or microphone data are collected.** Payment is processed by Google Play; the developer does not receive card details.
- **Ads**: Google AdMob interstitial and rewarded video ads may collect the Android advertising ID, app set ID, IP address (approximate location), device information, ad interaction data and diagnostic logs, and may share them with Google LLC for advertising, analytics and fraud prevention.
- **Deletion**: device data is removed when you uninstall the app or clear its storage. You can request access, correction or deletion of server data by emailing **rlvkfvk1234@gmail.com** with your nickname. Purchase and refund records are handled by Google Play.
- **Children**: the app is not directed at children under 14.
- **Contact**: 김완수 (Kim Wan-su) — rlvkfvk1234@gmail.com
