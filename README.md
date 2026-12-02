# Bounty Hunter

마인크래프트 바닐라 야생 기반 멀티플레이어 현상금 수집 경쟁 모드.

**상태: Phase 0 — 프로젝트 초기화 / 설계.** 아직 실행 가능한 모드 JAR 및 런처 EXE는 배포되지 않았습니다.

## 핵심 게임 루프

- 참가자마다 개인 현상금 대상(바닐라 블록/아이템) 3개를 동시에 표시합니다.
- 요청된 대상을 확보하고 손에 든 채 우클릭하면 서버에서 제출을 검증하고 아이템을 차감하며 현상금을 지급합니다.
- 완료한 슬롯만 즉시 랜덤 대상 하나로 교체합니다. 나머지 두 슬롯은 유지합니다.
- 경기 종료 시 가장 많은 누적 현상금을 획득한 참가자가 우승합니다.
- 티어/가격/등장 확률은 사용자가 추후 조정할 수 있도록 코드와 분리합니다.

## 개발 및 테스트 환경

초기 기술 목표(잠정): Minecraft Java 26.3 / Fabric / Java 25, BedDefense와 같은 환경. 실제 의존성 및 사용자 테스트 환경을 첫 구현 단계에서 검증하고 고정합니다.
Windows 11 x64용 Bounty Hunter 전용 설치·업데이트 런처(.NET 10 WPF)는 기존 BedDefense 런처를 참고하여 별도 프로젝트로 구현합니다.

예정 사용 흐름: 최초 Releases에서 BountyHunter-Setup.exe 다운로드 → 기존 Fabric 프로필 선택 → 설치 → 공식 Minecraft Launcher 실행 → 이후 같은 EXE의 업데이트 조회/설치로 최신 검증된 개발 빌드 테스트.
현 시점에는 아직 다운로드할 릴리스가 없습니다.

## 프로젝트 문서

| 문서 | 목적 |
| --- | --- |
| [ROADMAP.md](ROADMAP.md) | 단계별 목표와 완료 조건 |
| [DEVLOG.md](DEVLOG.md) | 날짜별 개발 이력 및 검증 기록 |
| [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md) | 현재 상태, 다음 작업, 인수인계 |
| [AGENTS.md](AGENTS.md) | 개발자 및 AI 작업 규칙 |
| [docs/GAME_DESIGN.md](docs/GAME_DESIGN.md) | 핵심 규칙, 확정/미확정 사항 |
| [docs/BOUNTY_CATALOG.md](docs/BOUNTY_CATALOG.md) | 현상금 데이터 계약, 초안 |
| [docs/LAUNCHER_PIPELINE.md](docs/LAUNCHER_PIPELINE.md) | 설치·업데이트·배포 계약 |
| [docs/TESTING.md](docs/TESTING.md) | CI, 서버/클라이언트 및 Windows 실플레이 검증 |
| [docs/VERSIONING.md](docs/VERSIONING.md) | 버전 및 개발 릴리스 정책 |

Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

Reference (read-only): https://github.com/darkkyoung/Minecraft_BedDefense — launcher architecture and release pipeline, not gameplay.
