# Cwo Client

마인크래프트 Java Edition 클라이언트입니다. Windows용 런처와 Fabric 모드로 되어 있어요.

**[⬇ 최신 버전 다운로드](https://github.com/dlglflrl12/cwo-releases/releases/latest)** — `Cwo Launcher Setup` 으로 시작하는 .exe 를 받아 실행하세요.
처음 실행할 때 Windows 경고가 뜨면 **추가 정보 → 실행**을 누르면 됩니다. 정품 Java Edition 계정이 필요해요.

Mojang 및 Microsoft와 관련이 없는 개인 프로젝트입니다.

## 코드

| 폴더 | 내용 |
|---|---|
| `mod/` | **클라이언트 모드** (Fabric, Minecraft **1.20.1 ~ 26.4.1**, 25개 버전) — HUD, 줌, 프리룩, 웨이포인트, 커스텀 메인 메뉴 등 |
| `launcher/` | **전용 런처** (Electron) — MS 로그인, 버전 선택, Fabric 자동 설치, Modrinth 모드 검색/설치, 자바 자동 설치 |

---

## 준비물

- **JDK 25** (모드 빌드용) — https://adoptium.net
- **Node.js 20 이상** (런처용) — https://nodejs.org
- (권장) IntelliJ IDEA + Minecraft Development 플러그인

## 1. 모드 빌드

모드는 **마인크래프트 버전마다 따로** 만듭니다 (버전마다 게임 내부가 달라서).
지원 버전 목록과 버전별 Fabric API·Java 버전은 `mod/versions.txt` 에 있습니다.

```bash
cd mod
./gradlew build -Pmc=1.21.4        # 원하는 버전 (Windows: gradlew.bat build -Pmc=1.21.4)
```

- 빌드하려면 **Java 25** 가 필요합니다 (만들어지는 모드는 버전에 맞게 Java 17/21/25 용).
- 결과물 `mod/build/libs/cwo-client-<모드버전>+<마크버전>.jar` 를 **`launcher/bundled-mods/`** 에 넣으면,
  런처가 그 마인크래프트 버전으로 실행할 때 알맞은 jar 하나만 골라 넣어 줍니다.
- GitHub에 올리면 25개 버전을 모두 자동으로 빌드해서 런처 설치 파일에 같이 넣습니다.

### 버전마다 다른 코드 쓰는 법

소스 안에 이렇게 적으면, 빌드할 때 그 버전에 맞는 줄만 남습니다 (`mod/common.gradle`).

```java
//#if MC >= 1.21.6
g.pose().pushMatrix();
//#else
g.pose().pushPose();
//#endif
```

이름만 바뀐 클래스는 `mod/renames.txt` 에 한 줄로 적으면 자동으로 바뀝니다 (예: 1.21.11 부터 `ResourceLocation` → `Identifier`).
화면 그리기·입력처럼 자주 바뀌는 건 `gui/Draw.java`, `gui/CwoScreen.java`, `util/Mc.java` 에 모아 두었습니다.

런처 없이 모드만 바로 테스트하려면:

```bash
./gradlew runClient -Pmc=1.21.4
```

### 버전별로 빠지는 모드

게임 구조가 크게 바뀌어서 일부 모드는 특정 버전에서 메뉴에 나오지 않습니다.

| 모드 | 못 쓰는 버전 |
|---|---|
| Fog | 1.21.6 이상 |
| Block Outline | 1.21.1 이하 |
| Hitboxes · Chunk Borders | 1.21.9 이상 (F3+B / F3+G 사용) |
| Time Changer | 26.1 이상 |
| Hit Color | 26.4 이상 |

## 2. 런처 실행

```bash
cd launcher
npm install
npm start
```

## 3. 설치 파일 만들기

```bash
npm run dist:win     # Windows 설치 파일 (.exe)
npm run dist:mac     # macOS (.dmg)
npm run dist:linux   # Linux (.AppImage)
```

결과물은 `launcher/dist/` 에 생깁니다.

> 글꼴: 모드와 런처에 Inter(SIL Open Font License)가 들어 있어요. 라이선스 파일은 `font/ofl.txt`, `src/fonts/OFL.txt`. 서명되지 않은 앱이라 첫 실행 때 Windows SmartScreen / macOS 경고가 뜰 수 있어요.

---

## 모드 기능 (56개 모듈 + 클라이언트 설정)

**오른쪽 Shift** 로 모듈 메뉴를 엽니다. 카테고리마다 컬럼이 떠 있어요.
- 모듈 이름 **왼쪽 클릭**: 켜기/끄기 · **오른쪽 클릭**(또는 오른쪽 화살표): 세부 설정 펼치기
- 모듈 위에 마우스를 잠깐 올리면 컬럼 옆에 **설명**이 떠요
- 컬럼 **머리를 끌어서** 위치 옮기기, 머리 **오른쪽 클릭**으로 접기 · 컬럼 위에서 **스크롤**
- 아무 글자나 **타자를 치면** 아래 검색창에서 모듈을 찾아요 (ESC로 지우기)
- 설정 줄을 **오른쪽 클릭하면 기본값**으로 돌아가요 (바뀐 설정은 이름 옆에 보라 점)
- 색 설정: 칸을 누르면 **색 고르기 창** (색/채도 사각형, 색상·투명도 막대, 프리셋, HEX, 무지개 Chroma)
- 모드마다 **Toggle Key**: 칸을 누르고 키를 누르면 그 키로 모드를 켜고 꺼요 (Backspace = 지우기, 다른 키와 겹치면 빨간색). 켜고 끌 때 오른쪽 위에 알림이 떠요
- HUD 모듈은 **Style** 칸을 펼치면 배경·테두리·글자색·라벨색·크기 설정이 나와요
- 일시정지 메뉴 왼쪽 위 **Cwo** 버튼, 메인 메뉴의 **Mods** 버튼으로도 열 수 있어요

**HUD 편집기** (메뉴 아래 **Edit HUD**)
- 끌어서 옮기면 화면 가장자리·가운데·다른 HUD에 **자석처럼 맞춰져요** (보라 안내선)
- 오른쪽 아래 점을 끌거나 **스크롤**로 크기 조절 · **방향키**로 1칸씩 (Shift = 5칸)
- **오른쪽 클릭**: 그 HUD 설정 창 · **R**: 위치 초기화 · **Delete**: 숨기기
- 위 막대의 **Widgets** 에서 HUD를 한 번에 켜고 끄기

게임 안 글자는 전부 영어입니다.

**HUD** (드래그로 위치, 스크롤로 크기 조절)
FPS · CPS · Coordinates · Keystrokes · Armor Status · Potion Effects · Compass · Ping · Server Address · Clock · Memory · Speed · Reach Display · Combo Counter · Day Counter · Saturation · Item Counter · Waypoints · Stopwatch (숫자패드 + 시작/멈춤, − 초기화) · Pack Display · Block Info · Inventory · Session Time · Light Level (밝기, 몹이 나올 수 있는지)

모든 HUD 공통 Style 설정: Background, Background Color, Background Opacity, Rounded Corners, Border, Border Color, Text Color, Label Color, Text Shadow, Scale (글자 HUD는 Brackets, Alignment, Two-tone Text 추가)

**Visual**
Zoom (Hold/Toggle, 부드러운 전환, 스크롤 배율) · Freelook (감도, 앞/뒤 시점) · Fullbright (밝기) · Crosshair (모양 5종, 대상 조준 시 색 변경) · Weather · Main Menu · Screen Overlays (낮은 불, 호박·비네트·가루눈·포탈·물속 효과 숨기기) · Fog (거리, 네더·물·용암·가루눈 안개 없애기) · Block Outline (색) · Time Changer · Chunk Borders · Own Nametag · Clear Nametags (벽 뒤 이름표를 선명하게) · Hide Explosions (폭발 이펙트 숨기기) · Retro Items (떨어진 아이템이 항상 나를 바라보는 2D 아이템, 크기, 블록도 납작하게)

**PvP**
Hand View (손 아이템 위치·회전·크기, 오프핸드 따로, 오프핸드 숨기기, 장착 애니메이션 끄기) · Swing Speed (휘두르기 속도, 성급함/피로 무시) · Hurt Cam (맞을 때 흔들림 세기) · Hit Color (맞을 때 번쩍이는 색) · Particles (블록 부서짐/캐는 파티클 숨기기, 타격 파티클 배수, 항상 크리/날카로움) · Hitboxes (색)

**Utility**
Shulker Preview (셜커 상자 안 미리보기) · Item Info (내구도, 음식 수치) · Death Point (죽은 자리 기억) · Reconnect Button · Durability Alert · Toggle Sprint · Auto GG · Chat (시간 표시, 기록 최대 1000줄, 서버 옮겨도 유지) · Tab List (핑 숫자) · Boss Bar (숨기기·크기) · Scoreboard (숨기기·크기·위치)

좁은 화면(예: 1080p에서 GUI 배율 4)에서는 메뉴가 살짝 줄어들어 5개 컬럼이 한 줄에 들어가요.

**Client**
Smooth Font, Accent Color, Blur Behind Menus, Menu Opacity, Menu Animations, HUD Edge Margin, Remember Layout, Toggle Notifications, Show HUD with F3 Open

### 기본 키

| 키 | 기능 |
|---|---|
| 오른쪽 Shift | 모듈 메뉴 |
| C | 줌 (누르는 동안) |
| 왼쪽 Alt | 프리룩 |
| B | 현재 위치에 웨이포인트 추가 |

키는 마인크래프트 **설정 → 조작 → Cwo Client** 에서 바꿀 수 있어요.

### 웨이포인트 명령어

```
/wp add 집              현재 위치 저장
/wp add 집 100 64 -200  좌표 지정
/wp remove 집
/wp list
/wp clear
```

설정은 `config/cwoclient.json`, 웨이포인트는 `config/cwoclient-waypoints.json` 에 저장됩니다.

## 런처 기능

- 마이크로소프트 계정 로그인 (여러 계정, 토큰은 OS 보안 저장소로 암호화) · 게임을 끄지 않고 메인 화면에서 계정 바꾸기·추가
- **프로필** (페더 클라이언트처럼): 프로필마다 버전·로더(Fabric/바닐라)·모드·설정·월드가 따로
  - Play 화면 아래 프로필 버튼으로 바로 바꾸기, **Profiles** 탭에서 만들기 / 편집 / 복제 / 폴더 열기 / 삭제
  - 새 프로필을 만들 때 시작 묶음(성능·셰이더·음성·미니맵)을 고르거나 **다른 프로필의 모드를 복사**
  - 프로필 버전을 바꾸면 **모드도 새 버전용으로 자동 교체**, 새 버전용이 아직 없는 모드는 꺼둠
  - 프로필마다 메모리 따로 정하기 가능
- 모든 정식 버전(+스냅샷 옵션) 실행
- 버전에 맞는 **자바 자동 다운로드** (Adoptium)
- **Fabric + Fabric API 자동 설치**
- **Modrinth 모드 검색 / 설치 / 켜기·끄기 / 삭제** — 고른 프로필에, 그 프로필 버전에 맞는 파일로 (필수 의존 모드 자동 설치, 이미 깐 모드는 "Installed" 표시, **Update all**로 한 번에 업데이트)
- 원클릭 묶음: 성능 팩(Sodium, Lithium, FerriteCore, EntityCulling, ImmediatelyFast), 셰이더(Iris), 음성 채팅, 미니맵
- 메모리 설정, 실행 로그, 게임 실행 시 런처 숨기기

---

## Lunar / Dawn과 다른 점

| 기능 | 상태 |
|---|---|
| 음성 채팅 | 내장 대신 **Simple Voice Chat** 원클릭 설치 (서버에도 설치되어 있어야 함) |
| 망토/코스메틱, 친구·파티 | 자체 서버가 필요해서 제외 |
| 모션 블러, 리플레이 | 아직 없음 — 다음 단계 후보 |
| FPS 최적화 | 런처의 **성능 팩**(Sodium 등)으로 대신 |

리치 표시, 프리룩, 토글 스프린트, 풀브라이트는 Lunar에도 있는 기능이지만, **서버마다 허용 규칙이 다르니** 접속하는 서버 규칙을 확인하고 쓰세요. 하이픽셀에서는 규칙에 걸릴 수 있는 모드가 자동으로 꺼집니다 (Client → Hypixel).

## 문제가 생기면

- 모드 빌드 오류: 에러 메시지 전체를 복사해 주시면 고칠 수 있어요. (마인크래프트 내부 이름은 버전마다 조금씩 달라집니다.)
- 게임이 바로 꺼짐: 런처의 **실행 로그**를 열어 마지막 부분을 확인하세요.
- 지원 목록에 없는 버전에서는 Cwo 모드 없이 Fabric과 직접 설치한 모드만 실행됩니다.
