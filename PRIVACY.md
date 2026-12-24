# 배관 규격 — 개인정보처리방침 (2026-12-25)

**배관 규격**(패키지 `com.kimwansu.pipespec`, 이하 "앱")은 배관·강관·PVC·소켓 규격을 오프라인으로 조회하는 유틸리티 앱입니다.

## 1. 수집하는 개인정보
- 앱은 **회원가입·로그인이 없으며, 이름·이메일·전화번호·위치·연락처 등 개인정보를 수집·저장·전송하지 않습니다.**
- 배관 규격 데이터(`pipespec_data.json`)는 앱 내부(assets)에 포함되어 **인터넷 연결 없이도 모든 조회 기능이 동작**합니다.
- 즐겨찾기와 마지막 선택 상태는 사용자 기기 내부(SharedPreferences)에만 저장되며 외부로 전송되지 않습니다.

## 2. 광고 (Google AdMob)
- 앱은 무료 운영을 위해 **Google AdMob 하단 배너 광고**를 표시합니다.
- 광고 제공을 위해 Google AdMob SDK가 기기 광고 ID(AD_ID), 대략적인 기기·네트워크 정보를 수집·이용할 수 있습니다. 이는 Google의 개인정보처리방침(https://policies.google.com/privacy) 및 AdMob 정책에 따라 처리됩니다.
- 광고 ID는 Android 설정 > 개인정보 보호 > 광고에서 재설정·삭제할 수 있습니다.

## 3. 앱 권한
- `INTERNET`, `ACCESS_NETWORK_STATE`, `com.google.android.gms.permission.AD_ID` — **광고 로드 전용**
- 결제(BILLING) 권한·라이브러리 없음, 카메라·위치·연락처 권한 없음

## 4. 문의
- 개발자: 김완수 (배관 규격)
- 문의: Google Play 스토어 앱 등록 정보의 개발자 연락처
