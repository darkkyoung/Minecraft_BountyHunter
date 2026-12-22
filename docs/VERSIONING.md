# 버전 정책

- Phase 1 고정: MC Java 26.3, Java 25, Loader 0.19.5, API 0.163.0+26.3, Loom 1.18.4(고정 릴리스), Gradle 9.7.1, .NET 10 win-x64. 사용자 PC는 별도 검증한다. 버전 미지원 시 실패 이유 기록, 임의로 다른 MC 버전의 JAR를 설치하지 않는다.
- 첫 실배포 `0.1.0-alpha.1+26.3` (dev 2) → `0.1.0-alpha.2+26.3` ([dev 5](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f)). 원래 EXE의 바이트는 고정하고 모드만 갱신하는 경로가 확인됐다.
- 모드 버전은 SemVer prerelease(예: 0.1.0-alpha.1+<MC>, 예시), 런처 버전은 별도 관리. 빌드 identity는 full commit + buildNumber + immutable release tag.
- main은 검증한 단일 MC 계열 개발선. 다른 버전은 별도 mc/<version> 브랜치 및 독립 CI/실기기 검증.
- PR은 CI만 수행하고 공개 개발 릴리스를 게시하지 않는다. main의 통과한 빌드만 공개 dev prerelease로 게시. stable은 별도 사용자 승인.

## 새 Minecraft 버전 지원 계획

- Phase 2는 26.3을 유지한다. 순수 Java `core`는 슬롯·가중 추첨·보상·제출 전이만 담당한다. Fabric 레지스트리, 실제 스택 차감, 패킷 및 HUD는 바깥 계층에 둔다.
- Phase 4에서 버전별 카탈로그와 레지스트리 차이를 검사한다. 추가 항목은 미분류로 두고 사용자 검토 전 추첨하지 않는다. 누락/이름 변경 후보는 검토해 기록하며 기존 보상 및 가중치를 자동 재책정하지 않는다.
- Phase 5에서 각 지원 버전의 서버/클라이언트/HUD·제출·보존 회귀 시험을 설계한다.
- Phase 7에서 정식 버전 감지, 공식 Fabric 호환 Loader/API/Loom 및 Java 확인, `mc/<version>` 이식 브랜치와 자동 시험을 구현한다. API 변경으로 빌드/시험이 실패하면 자동 공개하지 않고 이식 대상으로 기록한다. 공개 dev 채널과 사용자 설치 화면에 검증된 버전만 표시한다.
- 최초 공개 EXE는 26.3 전용이다. 다중 버전 런처의 지원 범위와 전용 Fabric 프로필 기본값은 `launcher/targets.json`에 있다. 해당 버전의 manifest와 payload를 검증하고 정확한 `dev-mc<version>-...`만 선택한다. 릴리스 매니페스트 형식은 v1을 유지한다.
- 새 버전 설치는 별도 프로필·게임 폴더를 사용한다. 기존 프로필, JAR, 배포 자산, 월드는 보존하며 자동 월드 변환은 하지 않는다.

Phase 2는 같은 Minecraft 26.3에서 [dev 11 / `0.1.0-alpha.3+26.3`](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312)으로 배포했다. [Windows 공개판 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150575841419)은 최초 dev 2 EXE를 그대로 사용했다. 다른 Minecraft 버전은 추가하지 않았다.

Phase 3는 Minecraft 26.3 및 런처 릴리스 매니페스트를 유지한다. 제출과 보드 동기화 채널은 경기 UUID가 포함된 v2로 바뀌므로 서버와 참가자는 같은 Phase 3 dev JAR를 사용한다. 경기 저장 파일은 크기/CRC/포맷 버전을 검증하며 v1 포맷이 카탈로그 변경 전의 경기 데이터를 임의로 변환하지 않는다.

Phase 3 [dev 13 / `0.1.0-alpha.4+26.3`](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19) 공개. [최초 dev 2 EXE 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150583729511)에서 새 JAR를 설치했다. 다른 Minecraft 버전, EXE 교체 자동화 및 stable은 추가하지 않았다.

## Minecraft 26.4와 버전별 런처

26.4 개발선은 Java 25, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Loom 1.19.7, Gradle 9.8.0을 사용한다. `gradle.properties`의 대상이 런처 지원 목록의 고정 조합과 일치하지 않으면 배포 준비가 중단된다. 26.3의 기존 dev 자산은 계속 그 버전에서 사용한다.

- 독립 설치는 지원 버전을 선택하고 해당 버전의 공식 순정 설치를 먼저 준비한다. 기존 Fabric을 선택하면 Minecraft 버전은 버전 JSON의 상속 관계에서 읽는다.
- 26.4는 기존 26.3과 동일한 플레이테스트 대상 8종을 써서 호환성을 먼저 확인한다. `bountyhunter/catalog/<Minecraft>.tsv`를 정확히 선택하며, 다른 버전 카탈로그로 자동 대체하지 않는다. 새 아이템은 승인 전 추첨하지 않는다.
- 기존 월드를 자동으로 새 버전에서 열거나 변환하지 않는다. 게임과 서버의 Minecraft 버전, 모드 버전을 일치시키고 서버 업그레이드는 별도 테스트 월드에서 먼저 확인한다.
- 향후 완전히 다른 Minecraft 버전은 호환 이식과 서버·클라이언트 검증, 지원 정책 갱신이 선행되어야 한다. 현재는 이 과정을 자동으로 시작하거나 EXE를 자동 교체하지 않는다.

## 2026-12-22 · Alpha 24/25 통합 (공개 dev 91)

- 선두 추적: 300 G부터 개인별 구매당 +100 G, 현재 선두 제외, 같은 차원의 상대 선두만 대상. 방향 30초, 구매자별 60초 제한, 대상에게 경고. PvP 금지 시 비활성화.
- 종료: 제한 시간 10초부터 중앙 카운트다운, 마지막 3초 빨간색, 우승/공동 우승 타이틀 및 소리. 수동 종료에도 동일 결과 연출. 채팅 [통계 보기] 또는 `/bountyhunter stats`에서 팀/개인 결과 열기.
- 통계: 경과 경기 시간, 누적 획득/지출, 최종 순위 및 개인 기여, 제출 F~A 횟수, 최고 티어, 상점 구매 횟수, 관리자 지급 구분. v5 월드 저장에 포함하며 v1~4 복구 기록은 일부 미집계 표시. 완료 경기 TSV: `bountyhunter-results/<match UUID>.tsv`.
- 시스템: 신규 팀 시작 시 팀별 인원차 최대 1명, PvP 기본 바닐라/팀킬 금지/PvP 금지(참가자에 귀속된 피해만), 프로토콜 버전 일치 확인, 저장 시 미지급 행운 상자 처리, 대체 수배 불가 시 차감하지 않음. 팀 지갑 일괄 계산, 표시용 골드 캐시, 전송/상점 상태 중복 계산 축소. 기존 수배/가격/월드 유지.
- 검증: [PR #26](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/26) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030040125) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030730844) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-91-811157a02db9). 배포 SHA `811157a02db9bb3a8ec26e2c1c080788fd525112`, 게시 2026-12-22 19:15 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트 종료 통계 열기·Windows EXE/WPF·공개 다운로드·이전 공개 EXE 업데이트 및 반복 설치 검증 통과. 실사용 PC 프레임, 실제 다인 멀티 검증 및 비정상 프로세스 강제종료 시 월드와 모드 저장의 완전한 트랜잭션은 별도 과제로 남김.

