# Bounty Hunter

마인크래프트 바닐라 야생 기반 멀티플레이어 현상금 수집 경쟁 모드.

**Phase 1 — 첫 실행 개발 빌드.** Windows 런처에서 Fabric 프로필을 선택해 설치한 뒤 월드에서 `/bountyhunter version`으로 확인합니다. 아래 게임 루프는 Phase 2 이후의 목표입니다.

[개발 Release / BountyHunter-Setup.exe](https://github.com/darkkyoung/Minecraft_BountyHunter/releases) · [Windows 설치 및 업데이트 안내](launcher/README.md) · [자동 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/workflows/launcher.yml)

**검증된 Phase 1 배포:** [Windows EXE 직접 받기](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-5-16888aa8f23f/BountyHunter-Setup.exe) · [dev 5 / alpha.2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f) · [처음 받은 EXE로 업데이트한 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806). EXE SHA-256: `27948209eaafa8c8b7192de587a00303b616da0ff34d45837e0a53cbf92687bd`. 게임을 실행하면 `/bountyhunter version`이 모드·Minecraft·Loader의 로드된 버전을 표시합니다.

## 핵심 게임 루프

- 참가자마다 개인 현상금 대상(바닐라 블록/아이템) 3개를 동시에 표시합니다.
- 요청된 대상을 확보하고 손에 든 채 우클릭하면 서버에서 제출을 검증하고 아이템을 차감하며 현상금을 지급합니다.
- 완료한 슬롯만 즉시 랜덤 대상 하나로 교체합니다. 나머지 두 슬롯은 유지합니다.
- 경기 종료 시 가장 많은 누적 현상금을 획득한 참가자가 우승합니다.
- 티어/가격/등장 확률은 사용자가 추후 조정할 수 있도록 코드와 분리합니다.

## 개발 및 테스트 환경

Minecraft Java **26.3**, Fabric Loader **0.19.5**, Fabric API **0.163.0+26.3**, Java **25**. Windows x64용 미서명 단일 EXE입니다. 별도 .NET 설치 없이 실행합니다.

게임·공식 런처 종료 → 기존 Fabric 프로필과 실제 폴더 선택 → 설치 → 공식 런처에서 해당 프로필 실행. 이후 같은 EXE에서 **업데이트 조회 → 업데이트 설치**. 기존 환경은 Bounty Hunter JAR만 관리합니다. Bed Defense가 있는 폴더는 경고하고, 다른 모드·월드·설정은 그대로 둡니다.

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
