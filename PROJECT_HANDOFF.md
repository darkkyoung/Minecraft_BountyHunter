# 프로젝트 인수인계

## 2026-12-25 · 독립 IntelliJ 개발 환경

- Gradle 9.8.0 공식 Wrapper(배포 SHA-256 고정), JDK 25, 공유 `.run` 실행 구성으로 소스에서 직접 `runClient` 실행. [설정 안내](INTELLIJ_DEV.md).
- 게임 코드, 모드 버전, 기존 배포 워크플로/설치 경로는 유지. 개발 월드는 저장소별 `run/`로 격리.
- 검증: 후보 PR의 기존 CI 및 추가 Windows Wrapper/컴파일/실행 작업 그래프 검사. 사용자 Windows IntelliJ 실제 플레이는 별도 확인 필요.


## 2026-12-22 · Alpha 26 시각 마감 (공개 dev 94)

- 행운 상자: 작은 브라스/목재 프레임, 무지개 물음표 아이콘과 가격 칩, 티어별 슬롯 컬러·선택 프레임·가장자리 음영. 회전 중 하단 텍스트 제거, 진행 표시만 유지하고 확정 결과는 상단에 표시. 기존 연속 룰렛·서버 지급·확률/가격 유지.
- 경기 통계: 우승자/경기시간 리본, 전체/개인 탭, 금액 3종 카드 및 티어별 수집량/상점 구매 횟수 구획, 얼굴 아이콘과 팀 색상 순위, 좁은 창에서도 내용을 스크롤해 확인. 기존 통계 데이터 및 명령, 경기 결과 불변.
- 상점: 실제 블록형 게임 건축물을 연상시키는 새 사막 교역소 아트. 기존 외곽 목재 프레임, 다섯 개 상품·가격·버튼 유지. 배너는 원본 비율을 유지하며 높이에 맞춰 클리핑.
- 검증: [PR #27](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/27) · [최종 PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51037847620) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51038567044) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-94-84eb6e4c4389). 배포 SHA `84eb6e4c43895679d910b28a7c84efbfbba5906a`, 게시 2026-12-22 19:54 KST. PR/main 모드 빌드, 단위 및 전용 서버 GameTest, 실제 Fabric 클라이언트 회전/결과 및 통계 두 탭, Windows EXE/WPF, 공개 다운로드·기존 26.4 EXE 업그레이드 및 반복 설치 검증 통과. 실제 클라이언트 캡처 검토 후 확정 결과 상단 표시·화살표 겹침 수정. 사용자 PC GUI 배율 및 실제 다인 멀티플레이 최종 확인은 남음.


## 2026-12-22 · Alpha 24/25 통합 (공개 dev 91)

- 선두 추적: 300 G부터 개인별 구매당 +100 G, 현재 선두 제외, 같은 차원의 상대 선두만 대상. 방향 30초, 구매자별 60초 제한, 대상에게 경고. PvP 금지 시 비활성화.
- 종료: 제한 시간 10초부터 중앙 카운트다운, 마지막 3초 빨간색, 우승/공동 우승 타이틀 및 소리. 수동 종료에도 동일 결과 연출. 채팅 [통계 보기] 또는 `/bountyhunter stats`에서 팀/개인 결과 열기.
- 통계: 경과 경기 시간, 누적 획득/지출, 최종 순위 및 개인 기여, 제출 F~A 횟수, 최고 티어, 상점 구매 횟수, 관리자 지급 구분. v5 월드 저장에 포함하며 v1~4 복구 기록은 일부 미집계 표시. 완료 경기 TSV: `bountyhunter-results/<match UUID>.tsv`.
- 시스템: 신규 팀 시작 시 팀별 인원차 최대 1명, PvP 기본 바닐라/팀킬 금지/PvP 금지(참가자에 귀속된 피해만), 프로토콜 버전 일치 확인, 저장 시 미지급 행운 상자 처리, 대체 수배 불가 시 차감하지 않음. 팀 지갑 일괄 계산, 표시용 골드 캐시, 전송/상점 상태 중복 계산 축소. 기존 수배/가격/월드 유지.
- 검증: [PR #26](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/26) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030040125) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030730844) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-91-811157a02db9). 배포 SHA `811157a02db9bb3a8ec26e2c1c080788fd525112`, 게시 2026-12-22 19:15 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트 종료 통계 열기·Windows EXE/WPF·공개 다운로드·이전 공개 EXE 업데이트 및 반복 설치 검증 통과. 실사용 PC 프레임, 실제 다인 멀티 검증 및 비정상 프로세스 강제종료 시 월드와 모드 저장의 완전한 트랜잭션은 별도 과제로 남김.


## 2026-12-22 · Alpha 23 개인별 상점 가격 (공개 dev 89)

현재 작업: 개인별 상점 상품 가격 인상. 팀 공용 잔액과 개인 구매 이력 분리. 행운 상자 10 G, 기존 저장 호환. [PR #25](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/25) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51018828595) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51019516527) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-89-d2de01775ff3). 배포 SHA `d2de01775ff39e99ba801b77d3aa212fae4c2f64`, 게시 2026-12-22 18:20 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트·Windows EXE/WPF 및 공개 다운로드·이전 버전 EXE 업데이트 검증 통과. 사용자 실제 PC 확인은 미실행.


## 2026-12-22 · Alpha 22 관리자 테스트 지급 (공개 dev 87)

- `/bountyhunter give 1|2|3|all`: 실행자 본인의 실제 활성 수배 슬롯에서 요구 수량만큼 지급. 36칸 일반 인벤토리에 합치거나 빈 칸에 넣는다. 공간 부족 시 전체 거절, 바닥 드롭이나 기존 아이템 삭제 없음. 자동 제출·슬롯 변경 없음.
- `/bountyhunter gold <amount>`: 양의 정수(1~2,147,483,647)만 허용; 기존 보유액에 더하고 개인 순위/팀 공용 지갑·팀 순위와 동기화한다. 누적 long 오버플로는 거절하며 기존 저장 구조 사용.
- 치트 활성 관리자/OP, 진행 중 경기의 살아 있는 참가자(관전자 제외)로 한정. 치트 없는 통합 서버 방장도 지급 불가. 콘솔 직접 실행 불가. 기존 규칙 및 네트워크 형식 불변.
- 검증: 실제 서버 인벤토리(스택 합치기, 모든 슬롯, 전체 지급 원자성, 크리에이티브, 종료 거절), 골드 개인/팀·저장·오버플로, 실제 Fabric 클라이언트 명령 트리와 지급 및 비관리자 거절. [PR #24](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/24) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51011004954) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51011638837) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-87-9f15fadf8c3b). 배포 SHA `9f15fadf8c3bca54b651ff9cb8f6093d90400a5e`, 게시 2026-12-22 17:37 KST. PR/main 단위·전용 서버 필수 GameTest 8개, 실제 Fabric 클라이언트, Windows EXE/WPF 및 공개 다운로드·이전 버전 EXE 업데이트 모두 통과. 실제 사용자 PC에서의 테스트는 미실행.



## 2026-12-15 · Alpha 21 대기방·룰렛·도감 (공개 dev 85)

- 설정의 닉네임 옆 연필, 하단 UI 편집, 팀 색상 행 및 서버 확정 팀의 개인별 룰렛 연출.
- 행운 상자 연속 필름 스트립과 고정 선택 프레임, 엔더의 눈 성공 영수증, 나침반 하단 안내 삭제.
- [도감 전수 상태 점검](docs/CATALOG_REVIEW_ALPHA21.md): 검토 101/보류 68/제외 126은 실제 미출제. 출제 목록과 경제 설정을 변경하지 않는다.
- 프레임타임: 수직 동기화 60Hz, 렌더 거리 23→12, 시뮬레이션 거리 27 및 4GiB 힙 확인. 동일 장면 모드 유무 A/B 측정은 사용자 PC에서 필요. 그래픽/JVM 설정 자동 변경 없음.
- [PR #23](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/23) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49520397613) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49521006431) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-85-1da22a7440a2). 배포 SHA `1da22a7440a2e3faa1b07b007c46ab805403fff1`, 게시 2026-12-15 19:44 KST. PR 및 main의 JAR/전용 서버(GameTest 필수 7개)/실제 Fabric 클라이언트/Windows EXE·WPF·아이콘 검사 성공. 공개 다운로드 및 이전 공개판 EXE 업데이트 검증 성공. 실사용 PC 프레임과 실제 멀티 참가자 동시 룰렛, 시각 디자인은 사용자 재확인 필요. 

## 2026-12-15 · Alpha 20 아이콘·상점·성능 (공개 dev 83)

- [PR #22](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/22) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49512521746) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-83-e99a3b181f6f) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49513146263). 배포 SHA `e99a3b181f6ff7f79cbcea09942cdcaa8aeaa4b3`, 공개 2026-12-15 19:01 KST. 전용 서버/JAR 재현성, 실제 Fabric 클라이언트, Windows WPF/PE 및 native HWND 소형·대형 아이콘 검증, 공개 다운로드 및 구버전 EXE 업데이트 모두 성공.
- 초기 CI 49511843104의 WPF OnSourceInitialized 중복 선언은 기존 초기화 훅에 통합해 해결했다. 시작/상점/게임 규칙, 사용자 그래픽·JVM 설정 유지. 실제 PC FPS/프레임타임 및 Explorer의 고정 아이콘 캐시는 사용자 재검증 필요. 새 EXE로 교체한 뒤 필요하면 고정 해제/다시 고정.

## 2026-12-15 · Alpha 20 아이콘·상점·성능 (검증 후보)

- 사용자 Alpha 19 피드백: Windows 작업 표시줄 아이콘, 상점 하단 안내 제거 및 나침반 실패 문구 변경, 프레임 하락. ICO 소형 DIB 프레임·256 PNG, 런처 AppUserModelID 및 HWND native small/large icon을 보강하며 기존 EXE는 직접 교체해야 한다.
- 상점의 기본/확인 하단 문구를 없애고 구매 버튼의 필요한 위험 안내는 툴팁으로 제공한다. 나침반 실패 문구를 1,000 블록 범위 내 없음으로 변경. 로드된 청크만 검사, 가격 및 실패 과금 불변.
- HUD 수배지/순위 문자열과 아이템을 용량 제한 캐시에서 재사용하고 20 클라이언트 틱마다 갱신(리소스 변경 대비). 타이머는 초 변경 시만 포맷. 나침반은 기존 셀/청크 예산 외 2ms 목표 시간 슬라이스, 128셀 단위로 양보하며 기존 탐색 순서·반경 유지. 개별 청크 조사 자체는 선점할 수 없다.
- 새 실제 Fabric 클라이언트·Windows HWND 검사 및 캐시 단위 테스트를 CI에서 실행한다. 사용자 PC의 FPS/프레임타임과 Windows Explorer 캐시 동작은 별도 검증; 23청크, 4GiB 힙 92% 사용 상태에서 12~16청크 및 시스템 RAM 여유 시 6GiB 비교 권장. 그래픽·JVM 설정 자동 변경 없음. 이 후보의 검증 및 공개 결과는 위의 dev 83 기록 참조.


## 2026-12-15 · Alpha 19 UI 편집 리모컨 (공개 dev 80)

- [PR #21](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/21) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49334446557) · [공개 배포](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-80-e94fdd447cfb) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49335229493). 배포 SHA `e94fdd447cfb3229b2198db9b7a2f4fedc891cbd`, 공개 2026-12-15 01:33 KST. 서버/JAR·실제 Fabric 클라이언트·Windows·공개 다운로드 및 기존 EXE 업데이트 모두 성공. 실제 사용자 PC의 GUI 배율/다인 환경은 별도 확인.


- 상점 최대 높이 270 GUI px, 작은 화면은 상품 간격과 배너 높이를 줄이고 전용 불투명 본문을 그려 제목/목록/안내를 분리한다. 가챠 가격·확률 및 나머지 상품 규칙 유지.
- U 편집: 이동·접기 가능한 서부극 리모컨, 기존 정렬/스냅/크기/취소/저장/기본값 유지. 수정한 HUD는 전체 화면 아래 1px까지 배치 가능. 이전 위치와 기본값은 기존 65px 예약 의미를 유지하며 편집 시 전체 화면 좌표로 변환한다. 리모컨 위치는 개인 설정 저장. 공개 및 검증 완료.


## 2026-12-15 · Alpha 18 행운 상자 공개

- 10 G, 한 번에 아이템 1개. 꽝은 흙 25%; F/E/D/C/B/A는 30/24/13/6/1.8/0.2%의 초기 알파 확률(빈 티어는 비꽝 확률 내 재정규화). 승인된 활성 카탈로그에서 흙은 일반 풀 제외. 생존 중 개인/팀 지갑과 기존 구매 토큰으로 서버에서 결정하며 중복 구매 차단. 룰렛 90틱, 당첨 결과에 맞춰 감속. 인벤토리 삽입 우선, 남은 수량만 정면 투척. 정상 종료/접속 해제 시 지급 처리. 비정상 종료 중 트랜잭션 영속성과 실제 다인 플레이는 별도 검증 대상.
- 알파 피드백 반영. N 상점 네 번째 줄의 무지개 물음표, B 도감의 27 GUI 픽셀 서부극 배너, WANTED 단일 목표 수량 생략. 이전 경기의 2개 이상 표시와 완료 표시는 유지.
- [PR #20](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/20) 및 [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49328698290) 통과. [main 971372a](https://github.com/darkkyoung/Minecraft_BountyHunter/commit/971372a0a5c72fac918f899551634d80a8545327)의 [dev-mc26.4-78-971372a0a5c7](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-78-971372a0a5c7)를 공개했다. [main 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49329753135)에서 서버/GameTest, 실제 Fabric 클라이언트 및 Windows WPF 배포, 공개 다운로드와 기존 EXE 업데이트를 확인했다. JAR SHA-256은 `98a3b2273bb6a327c2e03d782992a9a805841bfc2d2fd067c7ff0776bc8f8cec`이다.
- 다음 실제 알파는 호스트·게스트 모두 같은 빌드로 접속한 후 N 상점 구매, 기존 경기의 복수 수량, 개인/팀 잔액 및 다른 GUI 배율을 확인한다.

## 2026-12-14 · Alpha 17 멀티 대기방과 단일 수집

[dev-mc26.4-74-c87caf5d2045](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-74-c87caf5d2045) · [PR #19](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/19) · [검증 607cae9f](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49277743370) · [main c87caf5d](https://github.com/darkkyoung/Minecraft_BountyHunter/commit/c87caf5d20452222e5efb21c86e041e8e66cc0ac) · [개발판 배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289)

서버·클라이언트 동일 빌드가 필요하다. `lobby_v2`로 접속자, 준비, 버전, 방장, 팀 및 초기화 옵션을 공유한다. 대기방의 준비 상태는 서버 메모리에만 둔다. [운영 안내](docs/MATCH_OPERATIONS.md)와 [확인 항목](docs/TESTING.md)을 참고한다.

다음 완료 조건은 2인 이상이 팀전에서 다른 스킨 및 닉네임을 확인하고, 준비 후 설정 변경과 재접속 시 시작이 차단되며, 전원 재확인 후 정상 시작하는 것이다. 실제 사용자 환경의 플레이 시간별 경제 지표도 수집한다.

## 2026-12-14 — Alpha 17 경기 설정 및 구매 연출 후보

- 인벤토리 초기화 기본 OFF. 관리자/방장만 대기 중 변경하고 실제 시작 성공 시 참가자의 소지품·방어구·보조 손을 삭제한다. 취소/실패 시 삭제하지 않으며 새 경기/서버 재시작 시 OFF. 월드/상자/엔더 상자/경험치는 건드리지 않는다. 초기 목표 추첨은 삭제 예정 소지품을 제외한다. 기존 저장 형식 v3 유지.
- 닉네임 중앙 입력 팝업, 저장·기본값·취소. UUID 기반 개인 설정 및 경기 ID 검증. 기존 명령은 호환용 유지.
- 수배지 아이콘 중앙 정렬, 우클릭 제출 전 핫바 선택 동기화(보트 포함), 기존 서버 수량·세대 검증 유지. 일반 비대상 아이템은 바닐라 동작 유지.
- 교체 시 이전 목표 아이콘+이름과 차감 금액 2배 크기, 날아가는 연출; 꽝은 X와 제목/범위 내에 없음/차감액 세 줄. 가격 확인 순서 변경. 가격 및 소리 유지.
- 검증 후보: 실제 클라이언트 보트 제출, 닉네임 팝업, 인벤토리 초기화 서버 검사 추가. CI와 공개 배포 전 dev 65 유지.

## 2026-12-14 — Alpha 16 순위표·닉네임·나침반 연출 공개 (dev 65)

- 순위표 너비 132→148, 이름/금액 사이 최소 10 GUI px 및 금액/코인 분리. 굵은 이름의 실제 렌더 폭을 검사한다.
- 대기 중 개인별 모드 설정에서 닉네임 설정/기본값 복원. 한글·문자·숫자·밑줄 1~16 UTF-16 단위, UUID/실제 계정 이름 및 권한 불변. 대기 입력은 서버 실행 동안 보관, 새 경기 리셋 시 기본값. 시작 시 확정된 표시 이름은 기존 경기 파일에 저장. 중복 표시 이름은 UUID로 구분한다.
- 나침반 0.24→0.60(2.5배), 중앙 아래 방향/남은 시간, 구매 차감액 별도 줄 75% 글씨. 가격과 탐색 로직 불변. GUI 배율/FOV별 실제 가독성 확인 필요.
- [PR #18](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/18) 병합, 소스 `e1fb2329d89fe1957d9804495115b3541609580a`. [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49209453482)와 [main 배포 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49209837572) 모두 성공. 서버/JAR, 실제 Fabric 클라이언트, Windows, 공개 EXE 및 기존 EXE 업데이트 통과. [dev 65](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-65-e1fb2329d89f) 공개 확인. 사용자 FOV/GUI 및 실제 2인 동시 플레이 검증은 별도.
- 기존 dev 63 런처에서 업데이트 설치. 이후 수정은 AGENTS.md 9번에 따라 검증·병합·공개 배포까지 기본 수행.

## 2026-12-14 — B/N 단축키 HUD 및 기존 Fabric 설치 개선

- 핫바 옆에 기존 도감(B)과 서부극 상점(N) 아이콘을 동일한 슬롯 크기로 표시한다. UI 편집에서는 도감·상점 묶음의 위치/크기를 조절한다. 실제 키 설정을 표시하고, 경기 지갑이 없으면 상점 그림을 흐리게 표시한다. 실제 클라이언트 캡처 검사를 추가했다.
- [PR #17](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/17) · [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49205692670) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49206334473) · [26.4 dev 63 / Alpha 15](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-63-af42321e98ef) · 소스 `af42321e98efb3d37caa019f974a9268c1d8c23b`.
- 전용 서버 GameTest, 실제 Fabric 클라이언트의 B/N HUD, Windows 설치·복구 140개 단언과 WPF 실행, 공개 EXE의 SHA-256 및 기존 공개 EXE의 업데이트를 자동 검증했다.
- [새 EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-63-af42321e98ef/BountyHunter-Setup.exe)로 기존 Fabric에 설치한다. EXE 자체는 자동 업데이트되지 않는다. 멀티 테스트는 서버와 두 클라이언트를 dev 63 JAR로 맞춘 뒤 진행한다.
- 실제 Iris/Sodium 사용자 환경과 독립 개발 클라이언트 2개 동시 접속은 별도 사용자 QA 대상이다.


## 2026-12-14 — 기존 Fabric API 누락 복구

- 기존 Fabric 선택 시 API 누락만으로 설치를 막지 않는다. 공식 manifest의 버전/해시가 일치하는 Fabric API를 신규 파일로 추가하고 전체 모드 의존성을 검증한다. 기존 API, Iris/Sodium, Loader, 월드와 프로필은 변경하지 않는다. 중복 및 비호환은 차단한다. 설치 실패 시 신규 파일까지 복구한다. 누락 자동 설치에는 dev 63의 새 EXE가 필요하다.


## 2026-12-14 — Alpha 15 검증 후보

- B 도감과 N 상점 단축키, 현재 바운티 우선·바닐라 크리에이티브 정렬, 핫바 옆 도감책 배치, 교체 카드 비행, WANTED 단독 제목과 픽셀 코인 아이콘을 반영한다.
- 개인전은 보유 잔액, 팀전은 공용 잔액으로 순위·최종 우승을 계산한다. 팀원 행은 누적 획득 기여이며 별도 지갑이 아니다. 기존 저장 v3와 구매 토큰 유지.
- 엔더의 눈은 현재 차원 최대 2,000블록 내 최대 3개 원거리 청크를 비동기로 로드한다. 안전 후보가 없으면 로드된 근거리 지형을 재시도하며 성공 시에만 100 G 차감한다. 동시 탐색 최대 2건, 종료/이탈 시 취소. 실제 실행 및 배포 검증은 PR Actions 결과를 확인한다.


## 2026-12-14 — 26.4 Alpha 14 서부극 도감과 상점

- 서버와 클라이언트를 함께 업데이트한다. 구매 패킷 purchase_v2는 상품과 슬롯을 구분하며 기존 지갑 및 매치 저장 v3를 유지한다. 대체 후보나 안전한 도착지가 없으면 무료다. 나침반은 탐색 실패 시에도 과금한다.
- 다음 검증은 여러 PC의 동시 구매와 장거리 추적 시 서버 틱 지연 측정이다.

- [dev 57 / Alpha 14](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-57-a49c13707b1d) · [PR #15](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/15) · [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49139870320) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49140348669) · 소스 `a49c13707b1d07157d941a950c6172b6fab80436`

## 2026-12-14 — 26.4 Alpha 13 도감·소비·추적

- 매치 저장 v3는 플레이어별 소비 장부를 보존하며 v1/v2의 초기 소비는 0이다. Alpha 13 이상 양쪽에서 지갑·편집·추적을 사용한다. 추적은 현재 차원의 로드된 96블록 반경 내 블록·대표 광석·드롭·내용물이 이미 정해진 보관함이며 실패해도 비용은 환불하지 않는다.
- 현재 26.4 개발판 [dev 53 / alpha.13](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-53-022775d369ee) · 소스 `022775d369eeeef2ae96e2cacf3ac839d9d6357b` · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49134855987).

## 2026-12-14 — 26.4 Alpha 12 팀전 HUD
- 새 팀전 랭킹 패킷은 서버의 팀 합계와 우리 팀원만 담으며 최대 5명과 생략 수를 전송한다. 기존 패킷은 개인전과 이전 클라이언트에 남아 있다. 새 팀전 HUD는 서버와 클라이언트 모두 Alpha 12 이상을 설치해야 표시된다.
- 현재 26.4 개발판 [dev 50 / alpha.12](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-50-fb4e356657e1) · 소스 `fb4e356657e16eb41630e11acef47e3d912cb3ca` · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49129378262). 팀전에서 한 명의 실제 Fabric 클라이언트와 서버에 저장된 팀원/상대 기록으로 총점·순위 갱신을 확인했다. 여러 독립 사용자 PC에서의 다인 가독성 확인은 후속이다.


## 2026-12-14 — 26.4 Alpha 11 개발판 공개 (dev 48)

- 현재 26.4 개발판 [dev 48 / alpha.11](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-48-456f635e773d) · 소스 `456f635e773df9ec7ffae093ae6d261f9cc89558` · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49127183073). 런처 EXE 변경 없이 기존 26.4용에서 업데이트 가능하다. 클라이언트 검증과 별도로 실제 사용자 2인 이상에서 순위 동기화와 화면 가독성을 확인한다.


## 2026-12-14 — 26.4 Alpha 11 UI 검증 후보

- Alpha 11 후보의 신규 순위표는 참가자에게 상위 6명과 필요 시 본인 한 줄을 보낸다. 팀전에도 개인 점수 순위라고 표기하며 팀 우승 계산은 기존대로다. HUD 설정 파일의 예전 현상금 배치 키는 유지하고, 순위표 배치는 별도 키로 저장한다. 공개 배포 전에는 Alpha 10이 런처에서 선택된다.


## 2026-12-13 — 26.4 Alpha 10 공개 (dev 45)

- 현재 Windows/Minecraft 26.4 개발판은 [dev 45 / alpha.10](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-45-887694afb4fa)이며 소스는 `887694afb4fa1129f0092968d9055a513a2312fe`이다. [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49123593800)이 서버/클라이언트/Windows/공개 기존 EXE 업그레이드를 통과했다. [런처 화면](docs/screens/bounty-trail-launcher-alpha10.webp). 남은 것은 실제 계정으로 공식 런처 프로필 아이콘 확인, 독립 클라이언트 2대 수동/랜덤 팀 배정·재접속과 시간 제한 플레이, 티어별 제출 수량 체감이다. 26.3은 독립된 기존 개발판을 유지한다.


## 2026-12-13 — Alpha 10 런처 및 공식 프로필 아이콘

- [PR #11](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/11)에 26.4 설정 명령 직렬화 수정, 새 EXE의 추적 삽화, 전용 프로필 아이콘 이관을 포함한다. 새 EXE로 전용 프로필 설치/업데이트/복구 시 기본 아이콘을 바꿀 수 있다. 공식 Minecraft Launcher 자체의 로그인·실제 프로필 화면은 사용자 PC 점검 범위다.


기준일: 2026-12-12
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter
기준 브랜치: main (작업 시작 시 원격 HEAD 재확인)
참고: https://github.com/darkkyoung/Minecraft_BedDefense, main 조사 기준 fcacb38a2e9bdf4266f2558bf2697462d9606a1b (읽기 전용).

## 현황

Phase 1 구현: `bountyhunter` 첫 부트 JAR와 한국어 명령, 전용 WPF 설치기와 검증 후 게시 파이프라인. 초기 main `1890539`, 참조 dev 135. 같은 EXE로 모드를 올리고, 런처 교체는 수동이다. 독립 설치도 선택할 수 있다. [개발일지](DEVLOG.md)에서 배포·검증 근거를 확인한다. 실제 사용자 PC는 미검증.

최초 공개 검증: [PR #1](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/1), main `d7332e3`, [dev 2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-2-d7332e3a768b), [CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46848174695). 이 최초 EXE는 후속 빌드의 호환성 기준이다. 설치 상태 구분 및 해시는 `launcher/bootstrap.json`과 개발일지를 참고한다.

**Phase 1 완료:** 배포 커밋 `16888aa8f23fc589a714acb2a37dcdfa11e3d184`, [PR #2](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/2), [dev 5](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f), [최종 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806). 첫 공개 EXE로 dev 2 → dev 5 실제 업데이트를 검증했다. 문서 전용 커밋 이후에도 dev 5가 이 기록의 배포 기준이다. Phase 1 배포에는 현상금 루프가 없으며 안정판은 아직 없다.

## Phase 2

개인 3슬롯과 서버 검증 우클릭 제출, 누적액 및 한국어 HUD를 구현한다. `core`의 상태 전이는 게임 버전에 독립적이고 Fabric 연동에만 실제 인벤토리와 네트워크를 연결한다. 점수/슬롯은 서버 프로세스 수명 동안만 유지하며, 경기 운영과 정식 카탈로그는 아직 결정되지 않았다. [dev 11 / alpha.3](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312)에 공개했다. [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301)와 [첫 EXE 업데이트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150575841419)가 통과했다. 검증 증거는 [개발일지](DEVLOG.md), 제출 HUD는 [실제 화면](docs/screens/phase2-bounty-submission.png) 참조.

## Phase 3

같은 Minecraft 26.3에서 수동 대기·진행·종료와 참가 등록, 순위·우승 결과를 관리한다. 정상 종료 후 진행과 결과를 월드에서 복원하고 손상된 파일은 보존한 채 경기 기능만 비활성화한다. [경기 운영과 저장](docs/MATCH_OPERATIONS.md). [dev 13 / alpha.4](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19) 공개, [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440)와 [최초 EXE 갱신](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150583729511) 통과.

## 핵심 제약

기존 Fabric 프로필을 사용한 안전한 모드 설치/업데이트, Bounty Hunter와 BedDefense 격리, main 검증된 개발 릴리스만 설치. 3개 개인 슬롯과 완료 슬롯만 교체는 고정. 나머지 게임 밸런스는 사용자 승인 대기.

## 다음 작업

[Phase 4 Work 지시문](work/PHASE_4.md): 26.4 중심의 버전별 카탈로그 검토와 사용자 승인 밸런스. 사용자 PC 설치 절차는 [launcher/README.md](launcher/README.md). 실제 공식 런처 로그인은 CI에서 수행하지 않는다.

## Minecraft 26.4와 버전 인식 런처

- 표준 개발 타깃은 26.4, 이전 26.3 dev 자산은 그대로 제공한다. 26.4는 다중 버전 EXE를 최초 한 번 받아 별도 게임 폴더에 설치한다.
- 다음 개발은 [버전 정책](docs/VERSIONING.md)을 따라 26.4/26.3 레지스트리 차이, 사용자 승인 티어, 별도 멀티플레이 QA를 이어간다.
- [26.4 배포](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-18-399b5bac2b10)에 [26.3/26.4 다중 버전 EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-18-399b5bac2b10/BountyHunter-Setup.exe)를 포함했다. [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261)와 [공개 업데이트 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261/job/150593287767)을 통과했다.

## 26.4 접속 채팅 메뉴

`/bountyhunter`로 메뉴를 다시 연다. 싱글플레이 월드 소유자는 치트 없이 모드 경기를 운영하고 전용 서버의 관리자 권한은 유지한다. Bed Defense는 참고만 했으며 수정하지 않았다.

[접속 채팅 메뉴 개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-20-01c8060fc97a)과 [기존 EXE 업데이트 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187/job/150622846570). 26.4 사용자에게 새 EXE가 필요하지 않다. 26.3의 이전 배포는 그대로 보존한다.

## 상단 중앙 현상금 HUD

진행 중 HUD가 상단 중앙에 있다. 제작법 알림은 그대로 보이며, 겹치는 화면 폭에서는 HUD만 잠시 아래로 내려간다. HUD가 표시되지 않으면 보스 체력바의 바닐라 위치를 유지한다.

[상단 중앙 HUD 배포](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-24-b385f7c88cde) 및 [실제 화면 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/job/150638258885). 26.4는 기존 EXE에서 업데이트 조회 및 설치로 적용한다.

## 클라이언트 도감과 HUD 편집

편집은 플레이어 자신의 config/bountyhunter-hud.properties에만 저장한다. B 메뉴의 보상은 기존 서버 카탈로그와 분리된 참고 초안이다.

[26.4 alpha.8 개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-29-79c36bec4233) · [PR #9](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/9) · [배포 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996) · [첫 26.4 EXE 업데이트 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996/job/151055910348). 배포는 `79c36bec4233a7026489d99228694abca02a25a7`에서 수행했다. 다음은 실제 플레이 캡처로 레이아웃과 가독성을 확인하고, 별도 승인 후 후보 항목의 티어·보상·등장 조건을 정식 카탈로그에 반영하는 일이다.

## 2026-12-13 — 26.4 인벤토리형 HUD·도감과 경기 시작

- Bed Defense main `1688ae02815b95a8e8c43439f0031268df757c2e`의 `BedDefenseHud`(무배경 텍스트/아이콘), AllBlocks master `18b0fc6e96a651c8be96485ffb22b61f31066741`의 `BlockCodexScreen`(12열×7행 슬롯, hover), `BlockRaceSetupManager`(5초 타이틀과 pling 피치) 참고. 두 저장소는 변경하지 않는다.
- 26.4 도감은 중앙 소형 패널·아이콘 슬롯·티어 탭·호버 상세로 개편, 총 후보 수 표기 제거. 편집 및 B 단축키 유지. 상단은 현상금 3개를 불투명한 어두운 배경과 얇은 테두리가 있는 단일 패널로 묶었다. 아이콘 슬롯과 세로 구분선만 두고 이름·티어·요구량·보상을 유지한다. 도감은 밝은 회색 인벤토리 패널과 바닐라식 슬롯을 쓰고 머리말에만 [AI 장부 장식](docs/FIELD_GUIDE_ART.md)을 적용했다.
- 경기 시작은 5초 서버 틱 카운트다운 이후에만 보드 활성화; 참가 등록 잠금, 준비 상태 변경 및 종료 명령에 의한 취소. 기존 인벤토리·월드 시간·게임 모드는 바꾸지 않는다. 재시작 시 카운트다운은 대기로 복귀한다.
- 신규 경기의 활성 8종은 32/64개와 F=10/E=30 G 적용. 212개 도감은 수량 초안이며 생존·스택 크기·단계 제한 등 미승인 항목은 서버 추첨에 추가하지 않는다. 이전 경기의 저장 카탈로그는 별도 보존하고 새 경기부터 신규 카탈로그를 적용한다.
- [PR #10](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/10)의 실제 클라이언트 검증에 HUD 테두리·배경과 도감 바탕·장부 스프라이트 검사를 추가했다. 사용자 PC에서는 밝은 지형 위 대비 및 작은 GUI 배율의 글자 가독성을 별도로 확인한다. 랜덤 제출량 범위는 미확정으로 이번 UI 변경에는 포함하지 않는다.

- 배포 SHA `390e19dd8312388641d1e61668225b0dcafabd4b`, [26.4 dev 32 / alpha.9](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-32-390e19dd8312). [PR 검사](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49114854513)와 [main 공개 패키지·기존 Windows 런처 업데이트 검사](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49115230687) 통과. 실제 26.4 Fabric 캡처는 [HUD](docs/screens/bounty-hud-inventory.png)와 [B 도감](docs/screens/field-guide-inventory.webp) 참조.


## 2026-12-13 — 26.4 Full catalog / submission UX (검증 후보)
- 승인된 티어 개정표의 1,686개 ID, 티어, 최소/최대, 상태 및 출제 조건을 `src/main/resources/bountyhunter/guide/26.4-full.tsv`로 이전. 후보 1,391개만 출제 가능, 검토 101/보류 68/제외 126은 도감만 표시한다. 런타임 레지스트리와 손 스택 한도를 검사하고 상한을 실제 스택에 맞춘다. A는 1개. 티어 먼저 추첨(F/E/D/C/B/A=25/30/25/13/6/1, 가능 티어끼리 정규화) 후 항목 및 수량 무작위. 차원/전리품 조건은 현재 차원 또는 소지 여부로 보수적으로 해금한다. 영구적인 진행도 해금과 계열 가중치 보정, 개별 생존 경로의 전수 검증은 후속 작업이다.
- 저장된 실제 수량의 범위 검증 및 이전 두 고정 카탈로그 복원 유지. 우클릭 서버 성공 시 정확한 수량만 차감, 손 흔들기/1인칭 장비 리셋 모션, 경험치 픽업 음향과 파티클, 보상 강조. 도감과 HUD 단축키에 기존 AI 장부 스프라이트 재사용. HUD 편집 중앙/가장자리 스냅, 6방향 정렬, Alt 일시 해제, 5% 배율 조절 추가.
- 검증 후보이며 main/공개 배포 완료를 의미하지 않는다. 실제 CI, 멀티플레이 및 사용자 PC의 디자인·밸런스 검토 필요. 새 버전이 검증될 때까지 기존 dev 32 유지.


## 2026-12-13 — 공통 시작 메뉴 (Alpha 10 후보)
- Say It! `55f5469ce1ef220556380ebd5817c2b5d8840754` ChallengeMenu와 Bed Defense `1688ae02815b95a8e8c43439f0031268df757c2e` ChallengeMenu/ChallengeSetupWizard/BedDefenseClient의 환영→설정→카운트다운→채팅 닫기 방식을 참고했다. 참조 저장소는 변경하지 않는다.
- 싱글/멀티 모두 [게임 시작] → [모드 설정] → [게임 시작]. 참가 등록/취소, 현상금 규칙 안내, 방장·관리자 전용 카운트다운 3/5/10초 선택(기본 5초, 현재 서버 실행 중에만 유지). 싱글 호스트가 설정을 열면 생존/호환 조건 하에 자동 참가 등록한다. 멀티의 일반 참가자는 등록만 가능하고 기존 관리자/호스트 권한을 유지한다.
- 서버 승인 후 등록 참가자만 임시 모험 모드로 변경, 메뉴 UI 패킷으로 채팅 표시를 지우고 열린 채팅 화면 닫기, 카운트다운 종료 시 생존 복귀 후 HUD 활성화. 시작 후 채팅 메뉴를 다시 출력하지 않는다. 취소/이탈/서버 정상 종료 시 복구, 영속적인 플레이어 태그로 재접속 시 중단 복구. 인벤토리나 월드를 초기화하지 않는다. 강제 종료/죽음/타 모드 상호작용 복구는 실측 검증 필요.
- 이전 Alpha 10 CI `49119482685`에서 26.4 swing API와 GameRenderer 필드명 오류를 발견했다. SwingAnimation.DEFAULT를 사용하는 서버 애니메이션으로 수정하고 잘못된 클라이언트 렌더러 직접 접근을 제거했다. 정확한 먹기 모션 자체는 아직 구현되지 않았다. 전용 서버/싱글 클라이언트의 모험→생존 및 채팅 닫기 회귀 테스트를 추가했으며 새 CI 확인 전 배포하지 않는다.


## 2026-12-13 — 자동 참가 및 경기 설정 (Alpha 10 후보)
- 참가 등록/취소 및 인원 수 UI 제거. 시작 시 모든 접속 플레이어의 UUID를 스냅샷으로 확정하며 호환 모드·생존 상태를 요구한다. 카운트다운 중 접속/이탈 발생 시 취소 및 모험 모드 복구; 경기 시작 후 신규 접속은 다음 경기부터, 기존 참가자의 재접속은 기존 보드 유지. 기존 `/bountyhunter join`은 설정을 여는 호환 별칭이다.
- 모드 설정: 티어 표 수정(현재 승인된 출제 후보, 개별 A~F 변경/기본값 복원, 서버 추첨 및 B키 도감 동기화), 전체 제한 시간 무제한/15/30/60/90/120분(명령 1~1440분), 개인전/팀전 2~4팀, 인게임 시간 초기화 ON/OFF. 기본 개인전·무제한·시간 초기화 OFF. ON은 시작 시 `time of minecraft:overworld set 0`만 실행; 인벤토리 및 건축물 유지. 기존 카운트다운 기본 5초 유지.
- 팀 배정: 접속자 전체 균등 셔플과 무제한 재추첨, 플레이어별 수동 이동, 배정 완료 후 설정 복귀. 시작 시 모든 접속자 배정/빈 팀 없음 검증. 개인별 3슬롯과 제출은 유지, 팀원 G 합산(정확한 정수 합계), 동점 공동 우승. 제한 시간은 서버 게임틱 20틱=1초 기준, 카운트다운 제외, 서버 중단 시 일시정지. 남은 시간/팀 점수는 액션바. 시간 종료 시 제출 차단 및 결과 확정.
- 월드 경기 저장 형식 v2에 설정, 팀 UUID, 티어 변경, 남은 초 저장; v1 읽기 유지. 기존 승인된 후보 외의 보류·제외는 변경 불가. 티어 상향 시 기존 수량 범위를 A=1, B≤4, C≤16으로 제한하며 하향 시 아이템 고유 범위 유지. 팀 색상은 메뉴 이름으로만 표시(바닐라 스코어보드/친선 공격 정책 미변경).
- 이전 CI `49120903606`의 26.4 `getTags()` 컴파일 오류를 `removeTag` 반환값 및 확정 참가 목록으로 대체. 자동 참가·모험→생존·팀 재추첨/수동배정/타이머 종료·팀 점수·저장 복원 테스트 작성. 실제 멀티 2인 팀전, 시간 초기화, 새 빌드 CI 검증은 아직 완료되지 않았다. PR #11 검증 후보이며 main 및 런처 배포 보류.
