# BOUNTY HUNTER — Phase 3 경기 운영과 진행 저장

실행: ChatGPT Work / High
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

1. 최신 main, 열린 PR, DEVLOG, PROJECT_HANDOFF 및 Phase 2의 실제 PR/CI/릴리스를 확인한다. Phase 2가 미배포면 먼저 그 검증을 마치고 별도 작업 브랜치에서 시작한다.
2. Phase 2 Core/Adapter 경계를 유지하며 서버 권위의 대기 → 진행 → 종료 상태, 참가자 등록, 개인 현상금 및 점수, 관리 권한이 있는 시작/종료, 서버 기준 순위를 구현한다. 최고 누적 현상금의 우승 판정을 적용한다. 종료된 경기에는 제출을 받지 않는다.
3. 타이머/목표 금액, 동점, PvP, 시작 인벤토리, 사망 및 중도 참가 정책은 사용자 결정 사항이다. 미확정이면 명시적인 플레이테스트 기본값이나 관리자 수동 시작/종료로 검증하고 출시 규칙으로 고정하지 않는다. 기존 월드나 플레이어 인벤토리를 자동 초기화하지 않는다.
4. 점수·활성 슬롯·세대·참가자·단계의 월드별 서버 저장/복원을 구현한다. 재접속과 정상 재시작, 저장 손상, 재제출 및 재경기 격리를 단위/전용 서버/실제 클라이언트에서 검증한다. 정상 저장과 비정상 종료 보장 범위를 구분한다.
5. Minecraft 26.3을 유지한다. 승인되지 않은 184종 아이템, 신규 MC 이식, 다중 버전 런처는 이번 범위에 넣지 않는다.
6. PR 검증 후 통과한 main만 dev prerelease로 배포하고 최초 공개 EXE 설치/업데이트 회귀를 확인한다. 기존 릴리스와 Bed Defense는 보존한다. stable은 발행하지 않는다.
7. README/ROADMAP/DEVLOG/PROJECT_HANDOFF/TESTING/VERSIONING과 다음 Work 지시문을 갱신한다. 실제 SHA, PR, CI, 배포, 사용자 PC 시험 절차와 미검증 범위를 보고한다.
