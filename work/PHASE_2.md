# BOUNTY HUNTER — Phase 2: 세 개의 개인 현상금과 서버 제출
실행: ChatGPT Work / High
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

Phase 1 검증 기준: [dev 5](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f), 배포 커밋 `16888aa8f23fc589a714acb2a37dcdfa11e3d184`.

최신 main, 열린 PR, 첫 공개 dev와 후속 설치 검증 기록, AGENTS.md, PROJECT_HANDOFF.md, GAME_DESIGN.md, BOUNTY_CATALOG.md를 확인한 뒤 별도 브랜치에서 실제 구현한다.
1. 작은 테스트 전용 서버 데이터 풀만 사용한다. 실제 생존 획득 가능한 바닐라 ID, 수량, 보상, 가중치, 슬롯 3개 충족 여부와 오버플로를 검증한다. 184개 미승인 초안과 가격·확률을 제품 기본값으로 정하지 않는다.
2. 플레이어 UUID별 독립적인 세 슬롯·세대·누적 점수를 서버에 둔다. 손에 든 대상 우클릭 시 서버가 인벤토리와 수량, 슬롯 세대, 보상을 검증한다. 성공한 한 건에서만 차감·적립·그 슬롯 교체. 실패 시 변경 없음. 연타·양손·이전 패킷으로 이중 지급할 수 없어야 한다.
3. 클라이언트 HUD는 서버에서 받은 세 슬롯/수량/보상/누적액을 한국어로 표시한다. 성공한 제출은 바닐라 사용/설치와 중복 처리하지 않고 비대상 아이템은 정상 사용한다. 재접속 후 상태를 동기화한다.
4. 단위·전용 서버 GameTest·실제 클라이언트 검증으로 두 참가자 분리, 세 슬롯 각각 제출, 나머지 두 슬롯 불변, 잘못된 제출/중복/재접속을 확인한다. 경기 종료·동점·가격 정책은 사용자 승인 전 확정하지 않는다.
5. Phase 1 Windows 설치 보존·롤백·공개 업데이트 검증을 유지한다. PR/CI 확인 후 main의 immutable dev prerelease로 배포하고, 최초 EXE에서도 새 JAR 업데이트가 되는지 확인한다. stable 출시는 금지한다.
6. README/ROADMAP/DEVLOG/PROJECT_HANDOFF/TESTING 갱신. SHA, PR, CI, Release, PC 시험 절차 및 미검증 항목을 구분해 보고한다.
