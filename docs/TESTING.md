# 검증 계획

## Alpha 23 개인별 상점 가격

단위 테스트: 각 상품의 인상, 팀원·상품 독립성, 실패 미인상, 고정 행운 상자, 저장/복구 및 초기화. 실제 Fabric 클라이언트 테스트: 두 번째 나침반 300 G 버튼 및 300 G 차감 표시, 지갑 및 다른 상품 인상 확인. [PR #25](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/25) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51018828595) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51019516527) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-89-d2de01775ff3). 배포 SHA `d2de01775ff39e99ba801b77d3aa212fae4c2f64`, 게시 2026-12-22 18:20 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트·Windows EXE/WPF 및 공개 다운로드·이전 버전 EXE 업데이트 검증 통과. 사용자 실제 PC 확인은 미실행.


## Alpha 22 관리자 지급 (검증 범위)

- JUnit: 개인/팀 골드 적립, 지출 보존, 슬롯 불변, 유효하지 않은 금액 및 참가자, 종료·오버플로 거절, 저장/로드.
- 전용 서버 GameTest: 1/2/3 슬롯 및 all, 정확한 실제 수량, 합치기, 기존 보조 손 유지, 크리에이티브에서도 공간 부족 시 원자적 전체 실패, 종료 거절.
- 실제 Fabric 클라이언트: 비관리자 및 치트 없는 로컬 방장 명령 미노출, OP 명령 실행, 실제 인벤토리 1/2/3/all, 팀 지갑·수배 보드·순위 갱신 및 deop 이후 지급 거절. Windows 공개 배포 및 이전 EXE 업데이트는 기존 CI.


## 2026-12-15 · Alpha 19 UI 편집 리모컨 (공개 dev 80)

- [PR #21](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/21) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49334446557) · [공개 배포](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-80-e94fdd447cfb) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49335229493). 배포 SHA `e94fdd447cfb3229b2198db9b7a2f4fedc891cbd`, 공개 2026-12-15 01:33 KST. 서버/JAR·실제 Fabric 클라이언트·Windows·공개 다운로드 및 기존 EXE 업데이트 모두 성공. 실제 사용자 PC의 GUI 배율/다인 환경은 별도 확인.


- 상점 최대 높이 270 GUI px, 작은 화면은 상품 간격과 배너 높이를 줄이고 전용 불투명 본문을 그려 제목/목록/안내를 분리한다. 가챠 가격·확률 및 나머지 상품 규칙 유지.
- U 편집: 이동·접기 가능한 서부극 리모컨, 기존 정렬/스냅/크기/취소/저장/기본값 유지. 수정한 HUD는 전체 화면 아래 1px까지 배치 가능. 이전 위치와 기본값은 기존 65px 예약 의미를 유지하며 편집 시 전체 화면 좌표로 변환한다. 리모컨 위치는 개인 설정 저장. 공개 및 검증 완료.


## Alpha 18 행운 상자 · 공개 및 검증

10 G / 1개 / 흙 25%, F 30%, E 24%, D 13%, C 6%, B 1.8%, A 0.2%. 빈 티어는 일반 당첨 내에서 재정규화. 서버가 구매 토큰·차감·추첨을 처리하고 90틱 후 지급한다. 슬롯 중첩을 먼저 시도하고 넘치는 아이템만 정면에 투척한다. 클라이언트는 결과와 룰렛을 표시한다. 자동 검사: 확률과 결과 정합성, 잔액 및 슬롯 불변, 인벤토리 병합/초과, 실제 클라이언트 구매 및 복귀. 비정상 종료 중 지급 영속성은 미보장.

- [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49328698290) 및 [공개 배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49329753135) 통과. 실제 Fabric 클라이언트에서 N 상점 네 번째 10 G 버튼의 구매 및 복귀, 무지개 물음표 렌더링, 얇은 B 도감 배너 및 기존 탐색을 확인한다. 단일 수량 생략과 기존 수량·완료 문구 유지를 함께 검사한다.

## 2026-12-14 · Alpha 17 멀티 대기방과 단일 수집

[PR #19](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/19) · [검증 607cae9f](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49277743370) · [main c87caf5d](https://github.com/darkkyoung/Minecraft_BountyHunter/commit/c87caf5d20452222e5efb21c86e041e8e66cc0ac) · [개발판 배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289)

- 자동 검사에서 복수 UUID의 준비·취소·이전 버전 거절, 참가자와 방장의 화면 전환, 준비 전 시작 차단, U 편집과 저장·취소, B 도감과 N 상점, 새 경기의 단일 수량을 확인한다.
- 추가로 로컬 Java에서 후보 1,391종 각각의 제출과 중복 거절, 여섯 티어 강제 적용(8,346가지), 1~1,000개 UUID의 준비 상태를 검사했다. 실제 접속 부하 시험은 별개다.
- 별도 실사용 확인 항목은 실제 2인 이상 동시 접속, 다섯 명 이상 명단의 페이지 전환, 운영자 이탈, 서로 다른 GUI 배율과 변경된 단축키, 장시간 플레이 보상 분포다.

Phase 1은 모드 빌드·서버/클라이언트 부트, Windows와 공개 배포 자동 검사를 구현한다. 실제 실행 결과는 DEVLOG와 해당 SHA의 Actions를 확인한다. Phase 2에서 아래 현상금의 자동 검증을 추가했다. 실제 통과 여부는 DEVLOG와 해당 PR/배포 SHA의 Actions를 확인한다. 경기 종료·서버 재시작 저장·실플레이는 별도 범위이다.

| 영역 | 테스트 |
| --- | --- |
| 모드 빌드 | 고정된 버전, Gradle build, JAR mod metadata, 전용 서버/클라이언트 로드 |
| 런처 | 합성 기존 프로필/외부 gameDir, 단일 JAR 설치/업데이트/no-op, 다른 모드 및 월드·설정·프로필 보존 |
| 실패 복구 | 해시/크기/ID 불일치, 네트워크 중단, 중복 JAR, 의존성 충돌, 링크/경로 이탈, 동시 실행, 게임 실행 중, 중단 후 복구 |
| 배포 | 실제 Windows EXE 생성/실행, 공개 manifest·asset 해시 및 업데이트, main만 게시, 실패 공개본 차단 |
| 현상금 | 서로 다른 참가자 상태, 최초 3슬롯, 1/2/3 각각 제출, 나머지 슬롯 불변, 점수 및 수량 차감, 비대상 제출 no-op |
| 동시성 | 중복 패킷·양손·연타, 경기 종료 후 거부, 점수 overflow, 재접속/서버 재시작, 카탈로그 오류 |
| 실플레이 | 사용자 Windows PC에서 공식 런처 프로필/설치/갱신/로드, 새 월드, 2인 이상 전용 서버, HUD, 사망/차원 이동 및 경기 완료 |

CI의 합성 프로필 및 서버 smoke는 실제 사용자 PC, 장시간 생존 플레이 또는 완전한 전용 서버 멀티플레이를 대신하지 않는다. Physical Acceptance Pending을 따로 명시한다. 테스트 데이터는 운영/사용자 월드에서 격리한다.


**완료한 자동 검사:** [dev 5 main](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806). `mod-package`는 단위 검사와 전용 서버 GameTest 후 배포할 JAR를 다시 빌드해 해시를 비교한다. 별도 빈 작업 폴더에서 스톡 Fabric 서버에 같은 JAR와 API만 설치해 `/bountyhunter version`의 실제 한국어 답변과 정상 종료를 확인한다(아티팩트 `packaged-server-console`). `client-boot`는 실제 Minecraft 클라이언트에서 테스트 월드에 접속하고 버전 명령 동기화를 확인한다. Windows는 기존/독립 설치, 안전성·복구, WPF 실행을 검사한다. `publish-dev`는 두 공개 EXE를 각각 내려받아 새 EXE의 해시/실행과 최초 EXE의 실제 업데이트 경로를 검사한다. 이 검사는 사용자 계정이나 실제 월드를 사용하지 않는다.

[Windows PC 최소 확인 절차](../launcher/README.md). 공유 환경에서 설치 전후 `mods`의 다른 JAR, `saves`, `config`, 양쪽 프로필 JSON과 `.beddefense-existing` 백업을 비교한다. 합성 fixture는 실제 사용자의 Minecraft 폴더와 분리한다. CI의 Xvfb 클라이언트 테스트는 인증된 Windows PC 플레이가 아니다.

[최초 main 실행](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46848174695) · [Windows 실제 렌더](screens/first-boot-launcher.png). 후속 CI는 첫 EXE를 다운로드해 고정 SHA-256을 확인한 다음 첫 공개 JAR가 있는 격리 폴더를 최신 빌드로 업데이트한다.

## Phase 2 검증 경계

- `BoardTest`: Minecraft/Fabric 없이 Core 소스를 JDK만으로 다시 컴파일한다. 3슬롯, 독립 상태, 가중 풀 검증, 차감 위임, 오버플로와 슬롯 세대 재사용 방지를 단위 시험한다.
- `BountyServerGameTest`: 전용 GameTest 서버에서 모의 서버 플레이어 두 명과 실제 아이템 스택을 사용한다. 실제 클라이언트 두 개의 접속 시험이 아니다.
- `ClientBootGameTest`: 실제 Fabric 클라이언트 한 개를 루프백의 전용 시험 서버에 접속시킨다. 실제 사용 키로 제출, 비대상 눈덩이 정상 사용, 인벤토리 차감, 슬롯 유지, 재접속과 HUD 렌더링을 검사한다. 초기·제출·GUI 배율 3·사이드바 캡처는 `client-boot-evidence`에 남긴다.
- Phase 2에서는 로그인 토스트와 겹칠 때 HUD를 숨겼다. 26.4 UI 개선 이후에는 상단 중앙에 목록을 유지하고, 토스트와 자리만 겹치면 목록을 잠시 아래로 옮긴다. F3·Tab·메뉴의 기존 숨김 동작은 유지한다. 여러 모드의 HUD 동시 사용은 실플레이 QA로 남긴다.
- Phase 1 Windows 안전성·롤백 및 첫 공개 EXE의 새 JAR 업데이트 검증을 그대로 사용한다.

**Phase 2 배포 결과:** [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301), [실제 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150574821797), [HUD 제출 화면](screens/phase2-bounty-submission.png), [캡처 묶음](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/artifacts/16609073141), [최초 EXE → 공개 alpha.3 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150575841419). 실제 독립 클라이언트 두 대, 장시간 사용자 PC 플레이, 여러 보스바와 타 모드 동시 표시, 서버 재시작 영속성은 검증되지 않았다.

## Phase 3 검증

- Core 단위 시험에서 순위 `1,1,3`, 종료 후 제출 거부, 서로 다른 경기 ID, 모든 단계의 파일 왕복, 손상·비호환 파일 보존을 검사한다.
- 전용 서버 GameTest는 모의 참가자 2명의 개인 인벤토리·수량·점수·우승 결과와 종료 후 제출을 검사한다.
- 실제 Fabric 클라이언트 1개로 비관리자 권한, 참가·시작, 우클릭, 재접속, 같은 월드의 정상 서버 중지/재실행, 종료, 재경기, 완료된 경기 복원과 손상 데이터 보존을 검사한다. 격리된 CI 테스트 월드와 로컬 전용 서버를 사용하며 실제 플레이어 2대 또는 사용자 PC 검증을 의미하지 않는다.
- 동일 Minecraft 26.3에서 첫 EXE의 공개 업데이트 경로를 유지한다. 정상 저장과 강제 종료의 차이는 [경기 운영 문서](MATCH_OPERATIONS.md)를 참고한다.

**Phase 3 배포 결과:** [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440)에서 모드 빌드·전용 서버 GameTest·패키지 부트·[실제 Fabric 클라이언트 및 정상 재시작](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150582648552)·Windows 안전성 및 [최초 공개 EXE 갱신](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150583729511)을 모두 통과했다. 로컬의 세 독립 JVM에서도 동일 월드의 진행/종료 후 결과/대기 복원을 보조 검증했다. 사용자 PC·독립 클라이언트 2대·취소/강제 종료에서의 인벤토리-경기 단일 트랜잭션은 검증하거나 보장하지 않는다.

## 버전별 런처 검증

- 로컬 .NET 안전성, 기존 설치 보존, 다른 버전 JAR 차단, 지원 버전별 dev 조회 검사 127개 통과. WPF 컴파일과 Windows 실행은 별도이며, Windows CI에서는 공개 자료와 첫 EXE의 검증 단계를 구분한다.
- 사용자 PC에서 직접 실행하거나 개인 모드팩을 검증하지 않았다.
- [26.4 공개 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261)은 26.4 실제 클라이언트의 Vulkan 렌더링과 HUD, 전용 서버 GameTest 및 패키지 부팅, Windows WPF와 설치 안전성 검사를 통과했다.
- [공개 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261/job/150593287767)에서 26.3/26.4 자산을 나란히 설치했다. 26.4 종전 공개판이 없으므로 새 EXE의 26.4 업데이트는 동일 버전의 합성 이전 JAR→실제 공개 JAR이다. 최초 26.3 전용 EXE는 최초 실제 공개 JAR→26.3 dev 13으로 갱신했다. 반복 설치는 새 백업을 만들지 않았다.

## 접속 채팅 메뉴

클라이언트 GameTest가 서버에서 실제 받은 채팅 버튼의 클릭 이벤트로 참가한다. 치트 비활성 싱글플레이의 시작·종료·초기화, 전용 서버 일반 참가자의 운영 버튼 비표시, 메뉴 재호출을 확인한다.

- [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187)의 [실제 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187/job/150621904428)에서 대기 메뉴의 채팅 화면을 촬영했다. 실제 받은 클릭 이벤트로 참가하고, 치트가 꺼진 싱글플레이에서 월드 소유자가 시작·종료·새 대기실을 실행했다. [공개 EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187/job/150622846570)로 기존 dev 18의 26.4 JAR를 갱신했고 최초 26.3 EXE의 기존 업데이트도 재확인했다. 사용자 PC는 별도다.

## 상단 중앙 현상금 HUD

- 실제 클라이언트의 스크린샷에서 현상금 목록 중심 좌표, 바닐라 보스 체력바 두 개의 위치·순서·간격, 보드 활성 전 기본 위치를 검사한다. 실제 서버 명령으로 새 조합법 알림을 띄운 상태에서 세 요소가 같은 화면에 남는지도 확인한다. GUI 배율 3과 사이드바 점수판도 별도로 확인한다.

- [26.4 배포 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278) 통과. [실제 화면 캡처 묶음](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/artifacts/16617851512)의 `bountyhunter-recipe-and-boss-bars`에서 제작법 해금 알림, 중앙 현상금, 보스바 두 개를 볼 수 있다. [대표 화면](screens/phase3-centered-recipe-boss-bars.png). [Windows 공개 업데이트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/job/150639228406)도 통과했다. 사용자 PC 실플레이는 별도다.

## 도감과 HUD 편집

실제 Fabric 클라이언트에서 노란 책 렌더, B 입력, A 티어, 편집 화면, 마우스 이동·모서리 크기 조절·저장과 파일 재로드 및 취소를 검사한다.

- [26.4 개발판 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996)에서 순수 테스트, 전용 서버, [실제 Fabric 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996/job/151055001541), [Windows 공개 릴리스 및 기존 EXE 갱신](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996/job/151055910348)이 통과했다. [노란 책](screens/hotbar-guide.png) · [티어 도감](screens/field-guide.png) · [이동과 축소 후 편집](screens/hud-editor.png). 실제 사용자 PC 검증은 별도다.

## 소형 도감/카운트다운/수량 회귀

26.4 아이콘 등록 여부와 최대 스택 크기, A 티어 1개, 실제 입력 및 마우스 편집, 정사각형 카드 제거 후 골드 제목/보스바 동시 렌더, 카운트다운 중 WAITING 및 보드 비활성, 완료 뒤 서버 권위 시작, 64개 이하 정확 차감, 기존 저장 복원 및 공개 EXE 업데이트를 구분하여 검증한다. 결과는 해당 Actions에 기록한다.



## 2026-12-22 · Alpha 24/25 통합 (공개 dev 91)

- 선두 추적: 300 G부터 개인별 구매당 +100 G, 현재 선두 제외, 같은 차원의 상대 선두만 대상. 방향 30초, 구매자별 60초 제한, 대상에게 경고. PvP 금지 시 비활성화.
- 종료: 제한 시간 10초부터 중앙 카운트다운, 마지막 3초 빨간색, 우승/공동 우승 타이틀 및 소리. 수동 종료에도 동일 결과 연출. 채팅 [통계 보기] 또는 `/bountyhunter stats`에서 팀/개인 결과 열기.
- 통계: 경과 경기 시간, 누적 획득/지출, 최종 순위 및 개인 기여, 제출 F~A 횟수, 최고 티어, 상점 구매 횟수, 관리자 지급 구분. v5 월드 저장에 포함하며 v1~4 복구 기록은 일부 미집계 표시. 완료 경기 TSV: `bountyhunter-results/<match UUID>.tsv`.
- 시스템: 신규 팀 시작 시 팀별 인원차 최대 1명, PvP 기본 바닐라/팀킬 금지/PvP 금지(참가자에 귀속된 피해만), 프로토콜 버전 일치 확인, 저장 시 미지급 행운 상자 처리, 대체 수배 불가 시 차감하지 않음. 팀 지갑 일괄 계산, 표시용 골드 캐시, 전송/상점 상태 중복 계산 축소. 기존 수배/가격/월드 유지.
- 검증: [PR #26](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/26) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030040125) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030730844) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-91-811157a02db9). 배포 SHA `811157a02db9bb3a8ec26e2c1c080788fd525112`, 게시 2026-12-22 19:15 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트 종료 통계 열기·Windows EXE/WPF·공개 다운로드·이전 공개 EXE 업데이트 및 반복 설치 검증 통과. 실사용 PC 프레임, 실제 다인 멀티 검증 및 비정상 프로세스 강제종료 시 월드와 모드 저장의 완전한 트랜잭션은 별도 과제로 남김.

## 2026-12-22 · Alpha 26 시각 마감 (공개 dev 94)

- 행운 상자: 작은 브라스/목재 프레임, 무지개 물음표 아이콘과 가격 칩, 티어별 슬롯 컬러·선택 프레임·가장자리 음영. 회전 중 하단 텍스트 제거, 진행 표시만 유지하고 확정 결과는 상단에 표시. 기존 연속 룰렛·서버 지급·확률/가격 유지.
- 경기 통계: 우승자/경기시간 리본, 전체/개인 탭, 금액 3종 카드 및 티어별 수집량/상점 구매 횟수 구획, 얼굴 아이콘과 팀 색상 순위, 좁은 창에서도 내용을 스크롤해 확인. 기존 통계 데이터 및 명령, 경기 결과 불변.
- 상점: 실제 블록형 게임 건축물을 연상시키는 새 사막 교역소 아트. 기존 외곽 목재 프레임, 다섯 개 상품·가격·버튼 유지. 배너는 원본 비율을 유지하며 높이에 맞춰 클리핑.
- 검증: [PR #27](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/27) · [최종 PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51037847620) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51038567044) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-94-84eb6e4c4389). 배포 SHA `84eb6e4c43895679d910b28a7c84efbfbba5906a`, 게시 2026-12-22 19:54 KST. PR/main 모드 빌드, 단위 및 전용 서버 GameTest, 실제 Fabric 클라이언트 회전/결과 및 통계 두 탭, Windows EXE/WPF, 공개 다운로드·기존 26.4 EXE 업그레이드 및 반복 설치 검증 통과. 실제 클라이언트 캡처 검토 후 확정 결과 상단 표시·화살표 겹침 수정. 사용자 PC GUI 배율 및 실제 다인 멀티플레이 최종 확인은 남음.

