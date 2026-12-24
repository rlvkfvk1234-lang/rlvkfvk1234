# 배관 규격 — Android (1.0.2)

`pipespec-android` 브랜치입니다. 브랜치 루트가 곧 안드로이드 프로젝트입니다.

- **앱 이름**: 배관 규격
- **패키지**: `com.kimwansu.pipespec`
- **버전**: versionCode `3` / versionName `1.0.2`
- **minSdk 24 / targetSdk 36 / compileSdk 36** (Kotlin 1.9.24 + AGP 8.5.2 + Gradle 8.7)
- **오프라인 즉시 조회 · 로그인 없음 · BILLING 권한 없음**
- **광고**: 하단 고정 AdMob 적응형 배너 (실제 ID 적용 — `app/src/main/res/values/strings.xml` 상단 두 줄)
- **테마**: 야외 햇빛에서도 잘 보이는 밝은 도면 라이트 테마(흰 도면 카드 + 진한 네이비 글씨 + 파란 CAD 선 + 청록 치수선)

## 기능

상단 4개 큰 탭: **강관 / 엘보 / 이음쇠 / 플랜지**

### 1. 강관
- **SPP(SGP)**: `KS D 3507`(SPP) / `JIS G 3452`(SGP) 전환, 15A~600A
- **STPG**: `Sch 10 / 20 / 40 / 80`, 15A~600A (JIS G 3454 / KS D 3562)
- **STS(스테인리스)**: `Sch 5S / 10S / 20S / 40 / 80`, 15A~600A (JIS G 3459)
- **PVC**: `VP`(KS M 3401:2021, PN 20/16/12.5/10) · `VG1`/`VG2`(KS M 3404:2009) · `VU`(JIS K 6741:2016)
- 벡터 CAD 단면도(ØOD, ØID, t, 중심선) + 외경·두께·내경·단위중량
- **U볼트 호환 정보 토글** (15A~100A, SPS U볼트 규격 참고)

### 2. 엘보
- **강관·STS 맞대기**: `45° / 90° / 180°`, `롱(Long) / 숏(Short)` — JIS B 2311:2015 / JIS B 2312:2015
- **PVC TS**: `90° / 45°` — JIS K 6743:2016 (KS M 3402 대응)
- **STS 소켓(SW)**: `90° / 45°` — JIS B 2316:2017 Sch80

### 3. 이음쇠
- **강관·STS 맞대기**: `티(동경/이경)` · `레듀샤(동심/편심)` · `캡` — JIS B 2312:2015
- **PVC TS**: `티` · `소켓` — JIS K 6743:2016
- **STS 소켓(SW)**: `티` · `소켓(카플링)` — JIS B 2316:2017

### 4. 플랜지
- KS/JIS `5K / 10K / 20K` — JIS B 2220:2012 (외경 D, PCD C, 볼트수 N, 구멍지름 h, 두께 t, 볼트 호칭)

### 현장 편의
- 호칭경 **◀/▶ 빠른 이동**, **가로 스크롤 칩**, **검색**(예: `100`, `4b`, `4B`, `100A`)
- **즐겨찾기**(현재 조합 저장·복원, SharedPreferences)
- 이경티 가지 / 레듀샤 작은쪽 선택 칩
- 규격표에 없는 조합은 추측하지 않고 **"규격 없음"** 카드로 안내
- 인셋 처리: `WindowInsetsCompat.Type.systemBars() or displayCutout()` 을 루트에 패딩 적용 → 상태바·내비게이션 바 겹침 0건
- 하단 광고는 스크롤 영역과 분리된 **고정 영역** → 도면을 가리지 않음

## 데이터 정확성 (KS/JIS 공식 수치)

모든 수치는 `app/src/main/assets/pipespec_data.json` 한 곳에 있으며, `work/pipespec/build_data.py` 로 생성하고 `work/pipespec/verify_pipe_data.py` 로 검증합니다.

### 100A-4B 스크린샷 검증값 (100% 일치)
| 항목 | 값 |
|---|---|
| SPP/SGP 100A | OD 114.3 / t 4.5 / ID 105.3 / **12.2 kg/m** |
| 엘보 롱 90° | F 152.4, ØD 114.3 |
| 엘보 롱 45° | H 63.1, ØD 114.3 |
| 엘보 롱 180° | P 304.8, K 209.6, ØD 114.3 |
| 동경 티 | C 104.8, M 104.8, C+C 209.6, ØD 114.3 |
| 레듀샤 100×90 | H 101.6, D1 114.3, D2 101.6, 편심 E 6.35 |
| 캡 100A | ØD 114.3, E 63.5, E1 76.2, 한계두께 8.6 |
| 플랜지 100A | 5K: D200/C165/8-Ø19/t16 · 10K: D210/C175/8-Ø19/t18 · 20K: D225/C185/8-Ø23/t24 |

### 교차 검증 공식 (자동 스크립트)
- 강관: `ID = OD − 2t`, 탄소강 `W = 0.02466·t·(OD−t)`, STS `W = 0.02491·t·(OD−t)`
- 엘보: `90° F = R`, `45° H = R·tan22.5°`(±0.1), `180° P = 2R`, `K = R + OD/2`(±0.1)
- 레듀샤: `E = (D1−D2)/2`
- PVC: `ID = OD − 2t`, `W = ρ·π/4·(OD²−ID²)`, ρ=1.43 g/cm³ (계산값)
- PVC TS 소켓: `L = 2l + Z`
- SW 소켓: 카탈로그 실제 소켓깊이 ≥ JIS B 2316 최소 깊이

### 규격 없음 / 제외 (추측 채움 없음)
- **175A · 225A · 550A**: JIS B 2311/B 2312 검증된 맞대기 피팅 표에 없어 호칭 목록에서 제외
- **SGP 600A**: JIS G 3452 규정이 500A까지 → "규격 없음"
- **STPG Sch10/20**: 규정 호칭만 표시(예: Sch10은 350A~600A, Sch20은 50A~600A)
- **STPG Sch40/Sch80 600A**, **STS Sch5S/10S/20S 350A~**: JIS 규정 없음 → "규격 없음"
- **엘보**: 15A·20A 숏 90°/180° 없음, 15~32A 숏 45° 없음, 400A~ 180° 없음
- **이경 티**: 검증된 20A~350A(57조합)만 수록, 400A~ "규격 없음"
- **레듀샤**: 검증된 20A~500A(70조합)만 수록, 600A "규격 없음"
- **PVC TS 이음관**: 검증된 JIS K 6743 13~150mm만 수록, 65A 45° 엘보 없음
- **STS 소켓(SW)**: JIS B 2316:2017 표5/6 검증 범위 15A~80A만 수록
- **U볼트**: SPS 규격표 참고값 15A~100A만

## AdMob 실제 ID (한 곳)
`app/src/main/res/values/strings.xml` 상단:
```xml
<string name="admob_app_id" translatable="false">ca-app-pub-8350312636758479~3319136044</string>
<string name="admob_banner_id" translatable="false">ca-app-pub-8350312636758479/3098489248</string>
```
2026-12-25 AdMob(`rlvkfvk1123@gmail.com`, 게시자 `pub-8350312636758479`)에서 발급한 실제 ID입니다. 앱 `배관 규격`, 배너 광고 단위 `배관 규격 하단 배너`.

## 빌드
GitHub Actions `Build AAB` (main 브랜치의 `.github/workflows/main.yml`)를 `--ref pipespec-android` 로 실행:
```
gh workflow run main.yml -R rlvkfvk1234-lang/rlvkfvk1234 --ref pipespec-android
```
- `gradle bundleRelease assembleDebug` — `bundleRelease` 가 `lintRelease` 에 의존하도록 연결되어 lint 오류 시 빌드 실패
- 아티팩트: `dolseonggu-build` (unsigned `app-release.aab`, `app-debug.apk`)

## 서명 (로컬)
업로드 키: `downloads/pipespec-signing/pipespec-upload.jks` (alias `pipespec`)
비밀번호: 같은 폴더 `keystore-password.txt`
자세한 절차·검증 결과·해시는 `downloads/pipespec-signing/README-업로드안내.md` 참고.
