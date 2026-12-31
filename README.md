# 아빠모드

![아빠모드](docs/assets/feature-graphic.png)

퇴근하면 회사 알림을 맡아 두었다가 출근할 때 한꺼번에 돌려주는 안드로이드 앱입니다. 맡은 알림은 휴대폰 안에만 7일 동안 두고, 앱에는 인터넷 권한이 없습니다.

## 기능

- **회사 알림 맡기**: 회사 시간이 끝나면 저절로 켜져 고른 앱의 알림을 알림창에서 치우고 소리도 막습니다. 출근 시간이 되면 몇 건이 모였는지 한 번에 알립니다. 밤 근무처럼 자정을 넘는 시간도 됩니다
- **회사 방만 맡기기**: 카톡처럼 식구와도 쓰는 앱은 방이나 사람 이름을 정해 그 알림만 맡깁니다
- **급한 일 통과**: 전화와 알람, 정해 둔 말이 든 알림, 5분 안에 세 번째 온 메시지는 맡지 않습니다
- **지금 퇴근·야근·휴가**: 손으로 바꾼 것은 정한 때가 지나면 회사 시간대로 돌아갑니다. 빠른 설정 타일과 위젯에서도 켜고 끕니다
- **휴대폰 내려놓기**: 15분에서 2시간 동안 전화와 통과시킬 말만 빼고 모든 알림을 맡고, 그사이 몇 번 켰는지 셉니다
- **저녁**: 가족 시간에 휴대폰을 켠 횟수와 시간을 요일마다 보이고 앞 주와 견줍니다
- **퇴근길에 챙길 것**: 살 것과 할 일을 적어 두면 퇴근 시간에 알립니다. 요일마다 되풀이할 수 있습니다

## 구조

MVVM 한 모듈입니다. 화면은 `Now`를 받아 그리고, 바꾸는 일은 `ModeActions`로만 부탁합니다.

| 패키지 | 맡은 일 |
| --- | --- |
| `domain` | 화면과 저장소를 모르는 규칙. 회사 시간(`Schedule`), 맡을지 통과시킬지(`Judge`), 저녁 셈(`Evenings`), 챙길 것(`Errands`), 1.0 기록 바꾸기(`OldMode`) |
| `data` | Room 표와 마이그레이션, `ModeRepository`, 설정 |
| `notification` | 알림을 맡는 `HomeListener`, 통과한 알림을 대신 울리는 `Ring`, 알람과 이 앱의 알림 |
| `widget` | 홈 화면 위젯과 빠른 설정 타일 |
| `viewmodel` | 화면용 상태(`Now`)와 화면이 부탁하는 일 |
| `ui` | `theme`(색·글꼴), `components`, `screens` |

켜지고 꺼지는 순간의 일은 모두 `ModeApp.sync()`가 합니다. 알람, 부팅, 앱 열기, 단추가 모두 이것을 부르고, 마지막으로 맞춘 상태와 달라졌을 때만 알립니다.

지킬 것

- 맡지 않는 알림은 저장하거나 로그로 남기지 않습니다. 인터넷 권한을 넣지 않습니다.
- 맡을지는 `Judge` 한 곳에서만 정합니다. 규칙을 바꾸면 `ModeTest`에 통과해야 할 알림을 먼저 넣습니다. 급한 알림을 막는 것이 회사 알림을 놓치는 것보다 나쁩니다.
- 소리를 막는 동안에는 시스템이 다른 알림도 울리지 않습니다. 통과한 알림은 `Ring`이 반드시 대신 울려야 합니다.
- 데이터베이스를 바꾸면 버전을 올리고 마이그레이션과 `MigrationTest`를 함께 고칩니다. `fallbackToDestructiveMigration`은 쓰지 않습니다.
- 남색 밤과 등불 노랑은 '아빠모드가 켜져 있다'는 뜻으로만 씁니다.

## 빌드와 확인

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

JDK 21이 필요합니다. 시험은 모든 화면을 `app/build/screens/`에 그림으로 남기며, CI에서는 `screens` 산출물로 받습니다. 디버그판은 패키지 이름이 달라(`.debug`) 릴리스판과 나란히 설치됩니다.

- Application ID: `com.jeiel85.daddymode`
- 버전: 2.0.0 (`versionCode` 3), minSdk 24, targetSdk 36
- 릴리스 서명 파일은 `.keystore/`에만 두고 Git에 넣지 않습니다. 서명 값은 `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` 환경 변수나 `.keystore/release-signing.properties`(`keystorePath`, `storePassword`, `keyPassword`)에서 읽습니다.
- `./gradlew :app:exportReleaseToDesktop`은 Play용 AAB와 릴리스 노트를 바탕화면 Build 폴더로 내보냅니다.

## 글꼴과 그림

- Pretendard: SIL Open Font License 1.1. 필요한 글자만 추려 이름을 바꿔 넣었고, 전문은 `app/src/main/assets/licenses/`에 있습니다.
- 아이콘 원본: `art/icon-1024.png`

## 라이선스

모든 권리를 보유합니다. 저장소는 공개돼 있지만 오픈소스가 아닙니다. 자세한 조건은 [LICENSE](LICENSE)에 있습니다.
