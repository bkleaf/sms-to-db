# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트 개요

특정 전화번호에서 수신된 SMS를 감지하여 API 서버로 전송하는 Android 앱.
등록된 전화번호 관리, SMS 수신 감시, 설정 화면에서 API 서버 Base URL 지정, Foreground Service 백그라운드 실행, API 서버 전송까지 구현 완료.

## 빌드 및 실행

```bash
# 빌드
./gradlew assembleDebug

# 단위 테스트
./gradlew test

# 특정 테스트 실행
./gradlew testDebugUnitTest --tests "com.example.smstodb.ExampleUnitTest"

# 계측 테스트 (에뮬레이터/기기 필요)
./gradlew connectedAndroidTest

# 린트
./gradlew lint
```

## 기술 스택

- **언어**: Kotlin 2.2.10 (100%)
- **UI**: Jetpack Compose + Material 3
- **HTTP 클라이언트**: OkHttp 4.12.0
- **Min SDK**: 24 / **Target/Compile SDK**: 36
- **빌드**: Gradle Kotlin DSL, 버전 카탈로그(`gradle/libs.versions.toml`)
- **Java 호환**: Java 11
- **AGP**: 9.0.0

## 아키텍처

- **패키지**: `com.example.smstodb`

### 소스 구조

```
app/src/main/java/com/example/smstodb/
├── MainActivity.kt          # 메인 화면 (Compose UI, 권한 요청, 서비스 제어)
├── SettingsActivity.kt       # 설정 화면 (Base URL 관리)
├── MySmsReceiver.kt          # SMS 수신 BroadcastReceiver → API 전송
├── SmsService.kt             # Foreground Service (백그라운드 상시 실행)
├── SmsPreferences.kt         # SharedPreferences 관리 (전화번호, Base URL)
└── ui/theme/
    ├── Color.kt              # Material 3 색상 정의
    ├── Theme.kt              # 테마 설정 (다크/라이트, Dynamic Color)
    └── Type.kt               # Typography 정의
```

### 컴포넌트 설명

- **MainActivity**: Compose UI (`MainScreen` + `SmsToDbScreen`), TopAppBar에 설정 버튼, SMS/알림 런타임 권한 요청, 서비스 시작/중지 토글, Galaxy S22+ 화면 최적화
- **SettingsActivity**: 설정 화면. API 서버 Base URL 입력/저장, 현재 엔드포인트 경로 안내
- **MySmsReceiver**: `BroadcastReceiver`로 SMS 수신 → 멀티파트 PDU 병합 → 등록된 전화번호 확인 → `sendToDatabase()`로 API 서버 전송 (별도 스레드)
- **SmsService**: Foreground Service(`START_STICKY`)로 백그라운드 상시 실행, `onTaskRemoved()`로 앱 제거 시 재시작 예약
- **SmsPreferences**: SharedPreferences로 전화번호 목록(PhoneEntry: number+comment) 및 Base URL 관리. `getApiUrl()`로 Base URL + 엔드포인트 경로 조합. 전화번호 정규화(하이픈/공백 제거, +82→0 변환)

### API 전송

- Base URL 기본값: `https://www.bleaf.life` (설정에서 변경 가능)
- 엔드포인트: `/api/v1/card/transactions` (POST)
- 요청 형식: `{"phoneNumber": "...", "message": "..."}`
- HTTP 클라이언트: OkHttp (별도 스레드 실행)

### 권한 (AndroidManifest.xml)

- `RECEIVE_SMS`, `READ_SMS`, `INTERNET`
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`
- `POST_NOTIFICATIONS`
- `usesCleartextTraffic="true"` (HTTP 통신 허용)

## 개발 상태

SMS 수신 → 멀티파트 PDU 병합 → 등록 번호 확인 → API 전송까지 구현 완료. Foreground Service로 백그라운드 상시 실행 지원. 설정 화면에서 Base URL 변경 가능. Galaxy S22+ 화면 최적화 완료.

### 구현 완료 항목

- SMS 수신 감지 (BroadcastReceiver)
- 등록된 전화번호 관리 (추가/삭제/목록, 코멘트 포함)
- 전화번호 정규화 (하이픈, 공백, +82 처리)
- API 서버 POST 전송 (OkHttp, JSON, 멀티파트 SMS 병합 처리)
- Foreground Service (백그라운드 상시 실행, 자동 재시작)
- 설정 화면 (Base URL 변경)
- SMS/알림 런타임 권한 요청
- Material 3 + 다크/라이트 모드 + Dynamic Color 지원

### 메시지 유형별 감지 지원 범위

| 메시지 유형 | 감지 가능 | 비고 |
|------------|----------|------|
| SMS (P2P) | ✅ | 구현 완료 |
| A2P SMS (기업용) | ✅ | SMS와 동일하게 `SMS_RECEIVED`로 수신 |
| MMS | ❌ | Android 10+ 기본 SMS 앱만 접근 가능 |
| RCS | ❌ | 공개 API 없음, 통신사 전용 프로토콜 |

### 알려진 이슈

- **카드사 메시지 미감지**: 일부 카드사가 RCS(채팅+)로 메시지 발송 → `SMS_RECEIVED`로 감지 불가
- **해결 방법**: 단말기에서 RCS(채팅+) 기능 비활성화 → SMS로 대체 수신되어 감지 가능
- Galaxy S22+: 메시지 앱 → 설정 → 채팅+ 설정 → 채팅+ 사용 끄기

### Log 태그

| 태그 | 파일 | 용도 |
|------|------|------|
| `SMS_Check` | `MySmsReceiver.kt` | SMS 수신 확인, API 전송 시도/성공/실패/에러 |
| `SmsService` | `SmsService.kt` | 서비스 재시작 예약, onDestroy 호출 |

```bash
# Logcat 필터
adb logcat SMS_Check:D SmsService:D *:S
```

## 세션 기록

- `docs/2026-01-30-session-01.md` - 프로젝트 구조 분석, 빌드 설정 확인
- `docs/2026-01-30-session-02.md` - Foreground Service 구현, Galaxy S22+ UI 최적화
- `docs/2026-01-31-session-01.md` - 설정 화면 추가, Base URL 동적 관리, 전화번호 정규화 확인
- `docs/2026-01-31-session-02.md` - 프로젝트 전체 분석 및 문서 정리
- `docs/2026-02-01-session-01.md` - 메시지 유형별 감지 가능성 조사, RCS 문제 확인 및 해결
- `docs/2026-02-08-session-01.md` - 장문 SMS 분할 전송 문제 수정 (멀티파트 PDU 병합)
- `docs/2026-02-13-session-01.md` - 전화번호 목록 LazyColumn 스크롤 버그 수정 (weight 추가)

## 기록

- "기록"이라고 하면, 지금까지의 구현, 논의, 확인, 과정 등을 자세히 docs/ 하위에 md 파일로 기록해줘.
- 신규 파일로 작성할지 기존 문서에 업데이트 할 지는 확인 후 진행해줘.
