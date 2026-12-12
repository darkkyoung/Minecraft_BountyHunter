# BOUNTY HUNTER — Phase 4 현상금 카탈로그와 밸런스

실행: ChatGPT Work / High
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

1. 최신 main, 열린 PR, DEVLOG, docs/BOUNTY_CATALOG.md, docs/MATCH_OPERATIONS.md 및 Phase 3의 검증·배포 상태를 확인한다.
2. 184개 초안을 그대로 채택하지 않는다. 실제 플레이어 획득 경로, 재생 가능성, 도구·차원·구조물 요구, 필요 수량, 같은 난이도 내 보상과 슬롯 정체를 비교하여 한국어 검토표를 작성한다. 티어·가격·등장 가중치는 사용자와 검토한 뒤 승인된 항목만 게임에 반영한다.
3. 현재 개발 타깃인 26.4 레지스트리로 카탈로그를 검사하고, 유지 중인 26.3의 레지스트리와 [26.4 차이표](../docs/REGISTRY_26_4.md)를 참고한다. 승인 취소·누락·제외와 레지스트리 비교 절차를 남긴다. 미승인 및 새 버전 아이템은 추첨에서 제외한다. 다른 Minecraft 버전으로 이식하거나 런처를 다시 설계하지 않는다.
4. 새 카탈로그가 진행 중인 경기의 슬롯·확정 보상·점수를 재추첨하거나 지우지 않도록 버전별 저장 및 호환 정책을 마련한다. 정상 저장/복원, 슬롯 부족, 오버플로, 분포와 반복 제출 밸런스를 검증한다.
5. 승인된 플레이테스트 카탈로그만 구현하고, PR CI가 통과하면 해당 Minecraft 버전의 dev prerelease와 공개된 다중 버전 EXE 업데이트를 검증한다. 최초 26.3 전용 EXE의 26.3 회귀를 유지한다. stable은 발행하지 않는다. 미승인 상태라면 검토표와 검증 준비까지만 마친다.
6. README, ROADMAP, DEVLOG, PROJECT_HANDOFF, TESTING 및 후속 Work 지시문에 검증과 배포 결과를 남긴다.
