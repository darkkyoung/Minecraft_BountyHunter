# Bounty Hunter

마인크래프트 바닐라 야생 기반 멀티플레이어 현상금 수집 경쟁 모드.

**Phase 3 — 수동 경기 운영 플레이테스트.** 생존 플레이어는 `/bountyhunter join`으로 등록하고, 관리자 또는 전용 서버 콘솔에서 `/bountyhunter start`를 실행합니다. 시작하면 현상금 3개가 표시됩니다. 경기 중 순위는 `/bountyhunter rank`, 경기 종료와 우승 발표는 `/bountyhunter end`입니다.

[개발 Release / BountyHunter-Setup.exe](https://github.com/darkkyoung/Minecraft_BountyHunter/releases) · [Windows 설치 및 업데이트 안내](launcher/README.md) · [자동 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/workflows/launcher.yml)

**Minecraft 26.4 dev 32 / alpha.9:** [Windows EXE 받기](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-32-390e19dd8312/BountyHunter-Setup.exe) · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-32-390e19dd8312) · [배포 및 Windows 업데이트 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49115230687). 기존 26.4 지원 EXE를 받은 경우 **업데이트 조회 → 업데이트 설치**로 적용하세요.

**검증된 Phase 1 배포:** [Windows EXE 직접 받기](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-5-16888aa8f23f/BountyHunter-Setup.exe) · [dev 5 / alpha.2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f) · [처음 받은 EXE로 업데이트한 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806). EXE SHA-256: `27948209eaafa8c8b7192de587a00303b616da0ff34d45837e0a53cbf92687bd`. 게임을 실행하면 `/bountyhunter version`이 모드·Minecraft·Loader의 로드된 버전을 표시합니다.

**이전 Phase 2 dev 11 / alpha.3:** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312) · [처음 설치용 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-11-43b6e5f48312/BountyHunter-Setup.exe) · [출시 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301) · [실제 제출 HUD](docs/screens/phase2-bounty-submission.png). 기존 사용자는 처음 받은 EXE에서 **업데이트 조회 → 업데이트 설치**만 실행하면 됩니다.

**Minecraft 26.3 플레이테스트 dev 13 / alpha.4:** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19) · [처음 설치용 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-13-58ed5a241b19/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440). 기존 사용자는 처음 받은 EXE에서 **업데이트 조회 → 업데이트 설치**를 사용하면 됩니다.

## 핵심 게임 루프

- 참가자마다 개인 현상금 대상(바닐라 블록/아이템) 3개를 동시에 표시합니다.
- 요청된 대상을 확보하고 손에 든 채 우클릭하면 서버에서 제출을 검증하고 아이템을 차감하며 현상금을 지급합니다.
- 완료한 슬롯만 즉시 랜덤 대상 하나로 교체합니다. 나머지 두 슬롯은 유지합니다.
- 경기 종료 시 가장 많이 누적한 참가자를 우승자로 발표합니다. 동점 공동 1위는 플레이테스트 기본값입니다.
- 티어/가격/등장 확률은 사용자가 추후 조정할 수 있도록 코드와 분리합니다.

## Phase 3 플레이테스트

- 26.4에서는 월드에 접속하면 채팅에 바운티 헌터 메뉴가 표시됩니다. 채팅을 열고 **[참가 등록]**을 누르거나 `/bountyhunter`로 메뉴를 다시 열 수 있습니다. 싱글플레이 월드 소유자는 바닐라 치트 설정을 바꾸지 않고 메뉴에서 경기를 운영할 수 있습니다.

- 핫바 오른쪽 **B**로 도감을 엽니다. 바닐라 인벤토리처럼 회색 패널 안에 실제 아이템 아이콘과 티어별 보상 초안을 표시합니다. 아이콘을 가리키면 이름·보상·제출량을 봅니다. 우하단 **편집**에서 HUD를 드래그하고 모서리로 크기를 조절한 뒤 저장할 수 있습니다. [실제 B키 도감](docs/screens/field-guide-inventory.webp) · [도감 머리말 장식](docs/FIELD_GUIDE_ART.md).
- 경기 시작 명령은 5초 카운트다운을 실행합니다. 진행 중 현상금 3개는 화면 상단 중앙의 어두운 인벤토리형 패널 하나에 표시됩니다. 제작법 알림이 떠도 사라지지 않고, 화면이 좁아 겹칠 때만 잠깐 알림 아래로 이동합니다. 보스 체력바는 현상금 목록 아래에 표시됩니다. [실제 HUD](docs/screens/bounty-hud-inventory.png).
- 생존 모드에서만 제출할 수 있습니다. 주 손이 비어 있을 때만 보조 손으로 제출할 수 있어, 주 손의 비대상 아이템은 바닐라대로 사용됩니다. 우클릭을 누르고 있는 동안 한 번만 제출하며 대상 아이템은 동시에 설치·사용되지 않습니다. 수량이 부족하면 HUD에 안내합니다.
- 26.4 전체 도감 1,686개에서 승인된 후보를 조건에 따라 추첨하며, 티어별 수량 범위에서 서버가 무작위 결정합니다. 검토·보류·제외는 도감에만 표시합니다. 진행 중이던 경기는 이전 카탈로그를 유지합니다.
- 정상 저장·종료 후 같은 월드에 다시 접속하면 슬롯과 점수, 경기 상태를 다시 불러옵니다. 강제 종료 직전 진행의 복원은 보장하지 않습니다.
- 시작 전 참가는 필수입니다. 종료 후 관리자나 콘솔이 `/bountyhunter reset`을 실행하면 인벤토리나 월드를 지우지 않고 다음 경기의 대기 상태로 돌아갑니다.
- 친구와 테스트할 때 서버와 클라이언트 모두 같은 Minecraft 버전과 동일한 dev JAR를 사용합니다. 현재 개발 배포 상태는 [Releases](https://github.com/darkkyoung/Minecraft_BountyHunter/releases)와 [개발일지](DEVLOG.md)에서 확인합니다.

## 개발 및 테스트 환경

하나의 새 Windows x64 런처에서 아래 두 Minecraft Java 버전을 선택할 수 있습니다. 기존 26.3 전용 EXE는 26.3에서 계속 동작합니다. 26.4로 플레이하려면 다중 버전 EXE를 받아야 합니다.

| Minecraft | Fabric Loader | Fabric API | Java |
| --- | --- | --- | --- |
| 26.4 | 0.20.1 | 0.169.3+26.4 | 25 |
| 26.3 | 0.19.5 | 0.163.0+26.3 | 25 |

런처는 선택한 버전과 정확히 일치하는 dev만 조회합니다. 새 버전은 별도 게임 폴더에서 시작하고 기존 월드를 자동 변환하거나 옮기지 않습니다.

게임·공식 런처 종료 → 기존 Fabric 프로필과 실제 폴더 선택 → 설치 → 공식 런처에서 해당 프로필 실행. 이후 같은 EXE에서 **업데이트 조회 → 업데이트 설치**. 기존 환경은 Bounty Hunter JAR만 관리합니다. Bed Defense가 있는 폴더는 경고하고, 다른 모드·월드·설정은 그대로 둡니다.

## 프로젝트 문서

| 문서 | 목적 |
| --- | --- |
| [ROADMAP.md](ROADMAP.md) | 단계별 목표와 완료 조건 |
| [DEVLOG.md](DEVLOG.md) | 날짜별 개발 이력 및 검증 기록 |
| [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md) | 현재 상태, 다음 작업, 인수인계 |
| [AGENTS.md](AGENTS.md) | 개발자 및 AI 작업 규칙 |
| [docs/GAME_DESIGN.md](docs/GAME_DESIGN.md) | 핵심 규칙, 확정/미확정 사항 |
| [docs/MATCH_OPERATIONS.md](docs/MATCH_OPERATIONS.md) | 경기 명령, 저장 및 복구 범위 |
| [docs/BOUNTY_CATALOG.md](docs/BOUNTY_CATALOG.md) | 현상금 데이터 계약, 초안 |
| [docs/LAUNCHER_PIPELINE.md](docs/LAUNCHER_PIPELINE.md) | 설치·업데이트·배포 계약 |
| [docs/TESTING.md](docs/TESTING.md) | CI, 서버/클라이언트 및 Windows 실플레이 검증 |
| [docs/VERSIONING.md](docs/VERSIONING.md) | 버전 및 개발 릴리스 정책 |

Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

Reference (read-only): https://github.com/darkkyoung/Minecraft_BedDefense — launcher architecture and release pipeline, not gameplay.


### Alpha 10 시작 메뉴 (검증 후보)
월드 접속 시 환영 및 소개 → **[게임 시작]** → 모드 설정(참가 등록/취소, 방장·관리자 카운트다운 선택) → **[게임 시작]**. 참가자는 카운트다운 중 모험 모드, 완료 시 생존 모드. 채팅 화면은 즉시 닫히며 시작 후 자동 메뉴 재출력은 없다. `/bountyhunter`로 다시 열 수 있다. 인벤토리 초기화 없음.


### 경기 설정 개편 (Alpha 10 검증 후보)
접속 중인 플레이어 전원 자동 참가. 방장/관리자는 티어 표, 제한 시간, 개인/팀전(2~4팀), 랜덤/수동 팀 배정 및 인게임 시간 초기화를 설정합니다. 카운트다운 5초, 제한 시간은 시작 후 계산합니다. 설정·팀·남은 시간은 월드에 저장됩니다. 기존 참가 등록 절차는 제거됩니다.
