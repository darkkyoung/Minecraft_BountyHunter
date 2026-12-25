# Bounty Hunter — 개발 로드맵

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

상품별·개인별 +100 G, 행운 상자 제외. 기존 경기 지갑 보존, 구매 기록이 없는 기존 저장은 기본가부터 시작. [PR #25](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/25) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51018828595) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51019516527) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-89-d2de01775ff3). 배포 SHA `d2de01775ff39e99ba801b77d3aa212fae4c2f64`, 게시 2026-12-22 18:20 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트·Windows EXE/WPF 및 공개 다운로드·이전 버전 EXE 업데이트 검증 통과. 사용자 실제 PC 확인은 미실행.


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


## 2026-12-14 · Alpha 17 멀티 대기방과 단일 수집

[dev-mc26.4-74-c87caf5d2045](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-74-c87caf5d2045) · [PR #19](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/19) · [검증 607cae9f](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49277743370) · [main c87caf5d](https://github.com/darkkyoung/Minecraft_BountyHunter/commit/c87caf5d20452222e5efb21c86e041e8e66cc0ac) · [개발판 배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289)

- 완료한 범위는 시작과 설명 일러스트, 호스트·참가자 설정 분리, 서버가 확인하는 준비 상태, B/N/U 바로가기와 전 티어 1개 제출이다.
- 다음 알파에서는 서로 다른 PC 두 대 이상으로 팀 배정 변경, 재접속, 준비 취소 및 재시작을 확인한다. 첫 구매까지 걸린 시간과 티어별 보상 기여도를 기록한 뒤 가격을 재검토한다.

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
- 실제 Iris/Sodium 사용자 환경과 독립 개발 클라이언트 2개 동시 접속은 별도 사용자 QA 대상이다.


## 2026-12-14 — 기존 Fabric API 누락 복구

- 기존 Fabric 선택 시 API 누락만으로 설치를 막지 않는다. 공식 manifest의 버전/해시가 일치하는 Fabric API를 신규 파일로 추가하고 전체 모드 의존성을 검증한다. 기존 API, Iris/Sodium, Loader, 월드와 프로필은 변경하지 않는다. 중복 및 비호환은 차단한다. 설치 실패 시 신규 파일까지 복구한다. 누락 자동 설치에는 dev 63의 새 EXE가 필요하다.


## 2026-12-14 — Alpha 15 검증 후보

- B 도감과 N 상점 단축키, 현재 바운티 우선·바닐라 크리에이티브 정렬, 핫바 옆 도감책 배치, 교체 카드 비행, WANTED 단독 제목과 픽셀 코인 아이콘을 반영한다.
- 개인전은 보유 잔액, 팀전은 공용 잔액으로 순위·최종 우승을 계산한다. 팀원 행은 누적 획득 기여이며 별도 지갑이 아니다. 기존 저장 v3와 구매 토큰 유지.
- 엔더의 눈은 현재 차원 최대 2,000블록 내 최대 3개 원거리 청크를 비동기로 로드한다. 안전 후보가 없으면 로드된 근거리 지형을 재시도하며 성공 시에만 100 G 차감한다. 동시 탐색 최대 2건, 종료/이탈 시 취소. 실제 실행 및 배포 검증은 PR Actions 결과를 확인한다.


## 2026-12-14 — 26.4 Alpha 14 서부극 도감과 상점

- 서부극 도감과 상점, 선택 교체, 나침반 및 안전 이동을 검증한다. 다음 확인 대상은 다인 환경에서 팀원이 동시에 구매할 때의 표시와 탐색 지연이다.

- [dev 57 / Alpha 14](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-57-a49c13707b1d) · [PR #15](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/15) · [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49139870320) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49140348669) · 소스 `a49c13707b1d07157d941a950c6172b6fab80436`

## 2026-12-14 — 26.4 Alpha 13 도감·소비·추적

- 팀 공용 지갑과 획득 순위 분리, 50 G 새로고침과 100 G 추적, 검색 가능한 티어 편집 도감 및 타이머 HUD를 검증하고 공개한다.
- [26.4 dev 53 / Alpha 13](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-53-022775d369ee) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49134855987).

## 2026-12-14 — 26.4 Alpha 12 팀전 HUD
- 2~4팀 합계·공동 순위·우리 팀 강조와 우리 팀원 개인 점수를 같은 HUD에 표시한다. 개인전 회귀와 팀전의 접속·제출·종료 동기화를 자동 검증한다.
- [26.4 dev 50 / Alpha 12](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-50-fb4e356657e1) 팀전 HUD [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49129378262).


## 2026-12-14 — 26.4 Alpha 11 개발판 공개 (dev 48)

- [26.4 dev 48 / Alpha 11](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-48-456f635e773d)의 수배지·도감·순위 및 커스텀 설정을 [자동 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49127183073)했다. 사용자 PC 고해상도 화면과 독립 클라이언트 2대 다인 순위 플레이테스트는 후속이다.


## 2026-12-14 — 26.4 Alpha 11 UI 검증 후보

- Phase 6 후속 작업으로 수배지 HUD, 도감 필터·스크롤, 별도 위치·크기의 개인 순위와 제출 시각 효과, 모드 설정 커스텀 시간을 구현한다. PR의 서버·클라이언트·런처 검증과 실제 다인 플레이의 가독성을 분리한다.


## 2026-12-13 — 26.4 Alpha 10 공개 (dev 45)

- [Minecraft 26.4 dev 45 / alpha.10](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-45-887694afb4fa) 공개. 티어 카탈로그·경기 설정·팀 배정·제한 시간·추적 삽화·프로필 아이콘을 [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49123593800)했다. 실제 PC 2인 팀전, 시간 초기화 ON 체감과 획득 밸런스는 Phase 4/5로 계속 확인한다.


## 2026-12-13 — Alpha 10 런처 및 공식 프로필 아이콘

- 26.4 Alpha 10에 접속자 자동 참가, 팀과 경기 설정, 삽화 배너, 공식 런처의 전용 프로필 아이콘을 포함한다. 자동 검사 완료 및 공개 검증을 개발일지에 기록하고, 두 사용자 PC 멀티플레이와 밸런스 플레이테스트는 별도다.


상태: 2026-12-12 기준. 구현 및 공개 배포 증거는 DEVLOG에 따로 기록한다.

| Phase | 목표 | 완료 조건 | 상태 |
| --- | --- | --- | --- |
| 0 | 저장소, 게임 계약, 로드맵, 개발일지, 인수인계 | 초기 설계와 Work 지시문 커밋 | 완료(문서) |
| 1 | 개발 런처 & 첫 실행 빌드 | 첫 mod JAR, Windows EXE, CI, 검증된 GitHub dev prerelease, 설치/업데이트 시험 | 완료: 공개 dev 2 → dev 5 최초 EXE 그대로 업데이트 검증. 사용자 PC는 별도 |
| 1-B | 런처 추가 기능(필요 시) | 독립 설치·자체 업데이트 등 Phase 1 미구현 항목 검증 | 선택 사항: EXE 자체 갱신은 수동, 독립 설치는 Phase 1에 포함 |
| 2 | 현상금 핵심 게임 루프 | 플레이어별 3슬롯, 서버 제출/점수/단일 슬롯 갱신, HUD, 순수 Java Core/Adapter 분리 및 테스트 | 완료: 26.3 dev 11. 사용자 PC와 실제 독립 클라이언트 2대는 별도 |
| 3 | 경기 운영 | 수동 시작/종료·사전 참가·순위·우승·재접속·월드 저장/복원, 관리자 권한, 26.4 접속 채팅 메뉴 | 완료: 26.3 dev 13. 사용자 PC/실제 독립 클라이언트 2대 및 강제 종료 보장은 별도 |
| 4 | 카탈로그 및 밸런스 | 사용자 승인 티어표, 등록 검증, 획득 난이도·장시간/단기 게임 플레이테스트, 분포/정체 분석, 버전별 카탈로그 및 레지스트리 추가·삭제·ID 변경 후보 비교 | 예정 |
| 5 | 멀티플레이 실전 QA | 독립 클라이언트 2인 이상, 전용 서버, 패킷/중복/차감/저장/업데이트 회귀, 버전별 회귀 시험 설계 | 예정 |
| 6 | UI/UX 및 릴리스 후보 | 최종 HUD, 설정/경기 안내, 배포·복구 검증, 사용자 승인 | 인벤토리형 HUD·B 도감, HUD 편집과 5초 카운트다운은 [26.4 dev 32](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-32-390e19dd8312)에 배포. 사용자 PC 가독성과 밸런스는 별도 확인 |
| 7 | Minecraft 신규 버전 지원 | 26.3/26.4 버전별 런처를 우선 구현. 이후 정식판 자동 감지, Fabric 의존성 조회, 이식 브랜치·CI, 검증 후 dev 공개 | 자동 감지·이식 제안은 후속 |

각 Phase는 최신 main에서 분기하고 해당 Phase가 실제로 구현되었는지, CI와 실제 플레이가 각각 검증되었는지 별도 기록한다. 미확정 규칙은 docs/GAME_DESIGN.md의 결정 대기 목록 참조.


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
