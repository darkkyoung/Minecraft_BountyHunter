# 개발일지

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

서버 권위의 참가자별 상품 구매 기록, 저장 형식 v4(이전 버전 읽기 지원), wallet_v2 가격 동기화, 동적 차감 표시. 나침반 실패도 구매로 처리하고 안전 이동 실패·교체 실패는 차감/인상 없음. [PR #25](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/25) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51018828595) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51019516527) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-89-d2de01775ff3). 배포 SHA `d2de01775ff39e99ba801b77d3aa212fae4c2f64`, 게시 2026-12-22 18:20 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트·Windows EXE/WPF 및 공개 다운로드·이전 버전 EXE 업데이트 검증 통과. 사용자 실제 PC 확인은 미실행.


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

- 실제 Fabric 캡처 · [N 상점](docs/screens/alpha18-shop.webp) · [B 도감](docs/screens/alpha18-guide.webp) · [룰렛 결과](docs/screens/alpha18-roulette.webp)

## 2026-12-14 · Alpha 17 멀티 대기방과 단일 수집

[dev-mc26.4-74-c87caf5d2045](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-74-c87caf5d2045) · [PR #19](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/19) · [검증 607cae9f](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49277743370) · [main c87caf5d](https://github.com/darkkyoung/Minecraft_BountyHunter/commit/c87caf5d20452222e5efb21c86e041e8e66cc0ac) · [개발판 배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289)

- 기존 실패 화면에서 늦게 도착한 설정 팝업이 HUD를 가렸다. 설명에서 설정으로 바로 이동하고 수신한 참가자 갱신은 열린 화면에만 반영한다. 단축키 그림은 각각 별도 영역에서 확인한다.
- 방장을 포함한 전원 준비를 서버에서 검사한다. 설정 버전이 다른 준비 입력은 거절한다. F부터 A까지 기존 초안 가격을 10/50/200/800/3,500/15,000 G로 변경했다.
- 단위 검사, [전용 서버 6건과 JAR 재현성](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289/job/151614502001), [실제 Fabric 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289/job/151614501317), [Windows 런처](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289/job/151615533405), [공개 파일 다운로드·기존 EXE 갱신·재실행](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289/job/151616636388)을 통과했다. PR과 dev 74의 JAR SHA-256은 `59d969204751cd8f1f6c027e21cbabb90ed98fd2221d2bfaa85377b6a0ebee2c`로 일치한다. 실사용 PC 여러 대의 동시 조작과 밸런스는 미검증이다.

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
- EXE SHA-256 `d6b9af888049596ece5e380ee55aebdc7083b09b0372ffbf1f3fbf5c5c1500a2` · JAR SHA-256 `339e996ddabcf986e8a186aaca3bead5423711f2fe10b2a2e3f8f8b2af8265e6`.
- 실제 Iris/Sodium 사용자 환경과 독립 개발 클라이언트 2개 동시 접속은 별도 사용자 QA 대상이다.


## 2026-12-14 — 기존 Fabric API 누락 복구

- 기존 Fabric 선택 시 API 누락만으로 설치를 막지 않는다. 공식 manifest의 버전/해시가 일치하는 Fabric API를 신규 파일로 추가하고 전체 모드 의존성을 검증한다. 기존 API, Iris/Sodium, Loader, 월드와 프로필은 변경하지 않는다. 중복 및 비호환은 차단한다. 설치 실패 시 신규 파일까지 복구한다. 누락 자동 설치에는 dev 63의 새 EXE가 필요하다.


## 2026-12-14 — Alpha 15 검증 후보

- B 도감과 N 상점 단축키, 현재 바운티 우선·바닐라 크리에이티브 정렬, 핫바 옆 도감책 배치, 교체 카드 비행, WANTED 단독 제목과 픽셀 코인 아이콘을 반영한다.
- 개인전은 보유 잔액, 팀전은 공용 잔액으로 순위·최종 우승을 계산한다. 팀원 행은 누적 획득 기여이며 별도 지갑이 아니다. 기존 저장 v3와 구매 토큰 유지.
- 엔더의 눈은 현재 차원 최대 2,000블록 내 최대 3개 원거리 청크를 비동기로 로드한다. 안전 후보가 없으면 로드된 근거리 지형을 재시도하며 성공 시에만 100 G 차감한다. 동시 탐색 최대 2건, 종료/이탈 시 취소. 실제 실행 및 배포 검증은 PR Actions 결과를 확인한다.


## 2026-12-14 — 26.4 Alpha 14 서부극 도감과 상점

- AI로 생성한 황야 장부와 잡화점 텍스처를 적용했다. 티어색은 수배지의 아이콘 뒤에만 깔고 테두리를 두껍게 했다. 상점은 가격 클릭 후 한 번 더 확인하며 결과는 중앙 자막과 효과음으로 표시한다.
- Java 25 로컬 컴파일과 핵심 단위 테스트 19개 통과. 서버·클라이언트 및 Windows 결과는 Actions에서 별도 확인한다.

- [PR #15](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/15) · [PR 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49139870320) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49140348669) · [dev 57 / Alpha 14](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-57-a49c13707b1d) · 배포 SHA `a49c13707b1d07157d941a950c6172b6fab80436`
- 전용 서버에서 1,000블록 포함·1,001블록 제외, 실제 Fabric 클라이언트에서 목표 선택과 구매 확인·공용 잔액·중복 교체 차단·이동·나침반 표시·꽝을 확인했다. Windows 런처와 공개 업데이트 검사를 통과했다. 사용자 PC에서의 효과음 청취와 여러 독립 클라이언트 동시 플레이는 별도다.
- JAR SHA-256 `eca03a67c0acc23d3bbf576f4da47fff1ac7b51608abd9acae6eae4c0e2fff79` · EXE SHA-256 `640f0952e640e2c37cf76f5fed550c88e980a753f3869dc65b0ffbf10aa53695`
- [도감](docs/screens/frontier-guide-alpha14.webp) · [상점](docs/screens/frontier-shop-alpha14.webp) · [나침반](docs/screens/frontier-compass-alpha14.webp) · [교체 결과](docs/screens/frontier-refresh-alpha14.webp)

## 2026-12-14 — 26.4 Alpha 13 도감·소비·추적

- 도감 기반 티어 편집·검색·활성 카드 색 강조, 채팅 설정의 인라인 타이머, 패턴 수배지, 도감 책 슬롯 및 독립 타이머 편집을 추가했다. 개인·공용 팀 잔액을 순위와 분리하고 50 G 목록 교체, 100 G 3D 나침반 추적을 구현했다. 세대·구매 토큰·운영 권한은 서버에서 검증한다.
- [PR #14](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/14) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49134409183) · [main CI/공개 Windows 업데이트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49134855987) · 배포 SHA `022775d369eeeef2ae96e2cacf3ac839d9d6357b` · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-53-022775d369ee).
- 로컬 Java 25 컴파일 및 집중 단위 테스트 19개, 실제 Fabric 클라이언트의 도감 편집 저장·검색·공용 잔액·구매 재전송 차단·추적 바늘 렌더·꽝 차감, Windows 런처 및 이전 EXE 업그레이드를 검증했다. 실제 사용자 PC 경험은 별도다. JAR SHA-256 `64327b7c5c4e282b5480fe784adb48a4faa697ce1611b2c54161ae6d7b298436`. EXE SHA-256 `b5a692a86a18525b68540ac4997ef0b0f2d5866a6f976fe2b62aadb01da1f81b`.

## 2026-12-14 — 26.4 Alpha 12 팀 순위 HUD
- 팀전 HUD에 서버가 합산한 전체 팀 순위와 우리 팀 배지를 배치하고, 아래에 우리 팀원 얼굴·이름·개인 점수를 표시한다. 동점은 같은 순위를 받으며 합계 계산과 승패 규칙은 그대로다. 기존 개인전 HUD와 이전 클라이언트의 개인 순위 폴백을 유지한다.
- 한 화면에 최대 5명(본인 포함), 나머지는 /bountyhunter rank로 페이지 조회한다. 실제 Fabric 클라이언트의 렌더링 및 제출 후 순위 역전 검증을 추가했다.
- [PR #13](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/13) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49128990200) · [main CI/공개 Windows 업데이트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49129378262) · 배포 SHA `fb4e356657e16eb41630e11acef47e3d912cb3ca` · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-50-fb4e356657e1).
- 로컬 Java 25 컴파일 및 단위 테스트 18개, 전용 서버 GameTest·패키지 부트, 실제 Fabric 클라이언트의 팀 순위 렌더링·제출 후 역전·종료 초기화, Windows 런처와 기존 EXE 업데이트를 검증했다. 여러 독립 사용자 PC에서의 시야 확인은 별도다. JAR SHA-256 `a1b53b2b8744e6b3d3afb29598a4b18bbad9b2d35285757a3e6f81150fe86685`, EXE SHA-256 `dfee650876176b370d07029752e716368fc2a9c5c8741efd080d7bed3e041570`.


## 2026-12-14 — 26.4 Alpha 11 개발판 공개 (dev 48)

- [PR #12](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/12) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49126821181) · [main CI/공개 Windows 업데이트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49127183073) · 배포 SHA `456f635e773df9ec7ffae093ae6d261f9cc89558` · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-48-456f635e773d).
- 서버 GameTest·패키지 부트, 실제 Fabric 클라이언트에서 관리자 메뉴의 무확인 시작, 일반 유저의 변경 거부, 비프리셋 시간, 도감 스크롤, 이중 HUD 편집, 제출 전단 확인과 구버전 EXE 업데이트를 검증했다. JAR SHA-256 `ab4ea87c2bd4c7c7fef1f8ccb25d904b3a0df50f8e3ce19971eccdbd3286718d`, EXE SHA-256 `c5d9b08e1ce4311a5435a0626fb23aa66c95aad5a770853eb225301a8ac91830`.


## 2026-12-14 — 26.4 Alpha 11 UI 검증 후보

- 26.4 Alpha 10 공개판 피드백. 올블록의 수동 증감 방식에 임의 분 입력을 더했다. 바닐라 확인창은 채팅 클릭이 상위 권한 명령을 호출해서 생겼으므로 모드 메뉴에 서버 권한을 검사하는 전용 동작을 뒀다. 수배지, 슬롯 티어 색, 클릭 탭·스크롤, 장부 B, 독립 편집 가능한 순위표와 서버 승인 시 초록 전단 비행을 추가했다.


## 2026-12-13 — 26.4 Alpha 10 공개 (dev 45)

- [PR #11](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/11) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49123249129) · 배포 SHA `887694afb4fa1129f0092968d9055a513a2312fe` · [main 배포와 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49123593800) · [dev 45 / alpha.10](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-45-887694afb4fa).
- 서버 GameTest 4개, JAR 재현성·패키지 부트, 실제 Fabric 클라이언트, Windows Core 134개 확인과 WPF 라이트/다크 22개 레이아웃, 공개 EXE 검증과 기존 공개 EXE 업그레이드 통과. [Windows 실행 화면](docs/screens/bounty-trail-launcher-alpha10.webp). [JAR](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-45-887694afb4fa/bountyhunter-0.1.0-alpha.10%2B26.4.jar) SHA-256 `7ef3a9375f6a4d3df92d3a684b484a8cb02f592fc06d17dd823acca059fed223`, [EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-45-887694afb4fa/BountyHunter-Setup.exe) SHA-256 `773f2822417d9f96c1edcae0537e4c41078f00d6c80bcc281388b60e9d806ba0`.
- 실제 로그인된 공식 런처 아이콘 표시, 독립 사용자 PC 2대에서 팀전 및 장시간 획득 밸런스는 자동 CI와 별개다.


## 2026-12-13 — Alpha 10 런처 및 공식 프로필 아이콘

- AI 삽화의 새 Windows 배너를 1440×288으로 최적화하고, 제목과 안내는 WPF 텍스트로 렌더링한다. 전용 프로필 기본 에메랄드만 장부 PNG로 이관하고 기존 Fabric 프로필과 사용자 지정 아이콘은 그대로 둔다. 26.4 명령 등록은 Brigadier 문자열 대신 Minecraft의 직렬화 가능한 StringArgument를 사용해 서버·클라이언트가 같은 명령 트리를 읽도록 수정했다. [PR #11](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/11)에서 검증 후 공개한다.


최신 항목을 위에 추가한다. 날짜, 목표, 실제 변경, 커밋/PR/릴리스/검증 근거, 미완료, 다음 행동을 기록한다. 기록을 사후에 지우지 않는다.

## 2026-12-12 — Phase 3: 경기 운영과 월드 진행 저장

- 시작 main `426691bd0a52bd200ca19048fecae8e87dcb3ac2`, 이전 개발판 dev 11. 26.3, Fabric 의존성 및 Windows 런처 소스는 그대로 유지했다.
- 사전 참가, 운영자 수동 경기 시작/종료와 결과 초기화, 순위와 승자, UUID로 격리되는 새 경기, 월드 파일 원자 교체 및 손상 데이터 보존을 구현했다. [운영 문서](docs/MATCH_OPERATIONS.md).
- 재접속과 정상 서버 종료/다시 시작, 종료 후 제출 거부, 이전 경기 패킷 격리, 손상 시 경기 기능만 중단하는 검증을 추가했다. 실제 클라이언트 1개의 전용 서버 접속·재접속·정상 종료 후 동일 월드 복원, 운영자 명령과 손상 파일 유지가 통과했다. 별도 로컬 검사에서도 독립 Java 프로세스 3번에 걸쳐 진행 → 종료·승자 → 새 대기 상태를 같은 월드에서 확인했다.
- [PR #5](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/5) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958401014) · 배포 SHA `58ed5a241b19713314caa1587b507ce6835c3270` · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440) · [dev 13 / alpha.4](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19). 순수 Java Core 단위 테스트 8개, 전용 서버 GameTest, 실제 Fabric 클라이언트, Windows 안전성/복구 및 공개 자산 검증 통과.
- [최초 공개 dev 2 EXE의 dev 13 갱신](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150583729511): 기존 환경을 보존하고 같은 버전의 재설치를 무변경으로 처리했다. EXE SHA-256 `6bf3132524daf91fd3327c3e357e6f9c80ecd2fa5271f98c5c83c48d3e73c051`, JAR SHA-256 `7e141831cd26a94deb993ec7866213a91d35bac55f0e7599bfc4d181aa84dd83`. stable 미발행. 실제 사용자 PC, 독립 클라이언트 2대, 강제 종료 원자성은 검증 범위 밖이다.
- PvP, 사망, 타이머 및 정식 동점 정책은 미확정이다. 다음은 [Phase 4](work/PHASE_4.md).

## 2026-12-12 — Phase 2: 개인 현상금 루프와 Core 분리

- 시작 main `61ef199a04809a23b5476612adba4c5ec2d59652`. Windows/.NET 런처 로직과 Minecraft/Fabric 의존성은 변경하지 않았다.
- 서버 권위 3슬롯·가중 추첨·누적 점수·제출 차감, 우클릭 중복 방지, 런타임 재접속 복원, 한국어 HUD 및 승인 전 테스트용 아이템 8종을 분리했다.
- 전용 서버 모의 참가자 둘과 실제 Fabric 클라이언트 한 개의 전용 서버 접속·재접속을 구분해 통과했다. 우클릭, 비대상 눈덩이, 수량·점수, 실제 HUD 및 두 해상도, 토스트/사이드바 렌더를 검증했다.
- [PR #4](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/4) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48955914761) · 배포 SHA `43b6e5f48312b62e3a22a51ec62586ff34853115` · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301) · [dev 11 / alpha.3](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312). Core 단위 테스트 5개와 JDK 독립 컴파일, 전용 서버 GameTest 및 패키징된 서버 부트, 실제 클라이언트, Windows와 공개 배포를 통과했다.
- [최초 EXE 재사용 및 공개 파일 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150575841419): 첫 공개 dev 2 EXE로 dev 11 JAR를 설치했고 기존 환경 보존 및 동일 빌드 무변경 재설치를 확인했다. EXE SHA-256 `1a0efa9f37858048d3fe75e2e809eb6351d4f42690aea701ff37799cf6a262d6`, JAR SHA-256 `918285fa68dc71edef231833e5216d81bb9ae18f6f6900a3acb49d9755062b58`. stable 미발행.
- [실제 제출 HUD](docs/screens/phase2-bounty-submission.png) 및 [렌더 캡처와 로그](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/artifacts/16609073141).
- 서버 재시작 이후 영속성, 실제 독립 클라이언트 2대, 사용자 PC 및 정식 승리·PvP·가격 규칙은 후속 범위다.
- 다음은 [Phase 3](work/PHASE_3.md). 신규 MC 이식은 Phase 7이며 이전 월드와 26.3 배포를 보존한다.

## 2026-12-02 — Phase 1 종료: 첫 EXE로 실제 두 공개판 사이 업데이트

- [PR #2](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/2), 배포 커밋 `16888aa8f23fc589a714acb2a37dcdfa11e3d184`, [dev 5 / alpha.2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f), [최종 main 배포 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806).
- dev 2에서 내려받은 원래 EXE와 manifest를 고정 해시로 검증하고 실제 dev 2 JAR를 격리 Fabric 프로필에 설치했다. 이 EXE가 dev 5를 조회해 alpha.2로 교체하고, Bed Defense JAR·백업·월드·설정·프로필을 보존하고 같은 빌드를 다시 적용해도 추가 백업이 생기지 않음을 검증했다.
- EXE SHA-256 `27948209eaafa8c8b7192de587a00303b616da0ff34d45837e0a53cbf92687bd`; JAR SHA-256 `e8aa2210b9ee5830355004ec12a71b1f9a72183c9d89862214ca499285172f27`. 현재 EXE는 Windows 실행·공개 sidecar·원본 빌드까지 대조했다.
- Gradle 단위 검사, 실제 전용 서버 GameTest, Xvfb 클라이언트 접속, 배포 JAR+공식 Fabric API만 넣은 별도 서버의 실제 한국어 버전 명령/종료, 재현 빌드, Windows 120개 안전성 단언, WPF 다크/라이트 22개 화면 및 공개 설치 검증 통과.
- 문서 전용 main 변경은 새 개발 빌드를 만들지 않는다. stable 발행 없음. 실제 PC의 공식 런처 로그인/모드팩 체감은 Physical Acceptance Pending. 다음은 [Phase 2](work/PHASE_2.md).

## 2026-12-02 — 최초 공개 개발 배포 검증

- [PR #1](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/1), main `d7332e3a768bdda3bdd5d8698d6b35004d5ded7c`, [최초 dev 2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-2-d7332e3a768b). SHA-256: EXE `7fb5662a55c51de6a47dffa55eb327d5a5d9464b4e1c9434b70544c94bd0fd91`; JAR `17198a5c998e3b0be88e80ca3883121d0d82745a40ee60d7b36acc8a74b80273`.
- [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46848174695): 서버·실제 Fabric 클라이언트, 재현 JAR, 공식 의존성, Windows 120개 안전성 단언, 별도 WPF 22개 화면 상태, 설치/복구와 공개 EXE 다운로드/실행, 합성 구버전 → 공개 alpha.1 → 같은 빌드 no-op 통과. [Windows 캡처](docs/screens/first-boot-launcher.png).
- 후속 alpha.2에서 명령에 실제 게임/Loader 버전도 출력한다. 첫 공개 EXE·manifest의 해시를 고정해 새로운 EXE로 바꿔치기 없이 실제 업데이트를 검증한다. stable 금지, 사용자 PC 검증은 별도.

## 2026-12-02 — Phase 1: 첫 실행 및 Windows 개발 런처

- 시작 main `189053999f3d3c3c67d12898cf2a88ee10713e47`. 참조 BedDefense `fcacb38a2e9bdf4266f2558bf2697462d9606a1b` (읽기 전용), dev 135. 새 코드·릴리스 없이 시작했다.
- 공통 Fabric 진입점과 한국어 버전 명령, 실제 서버/클라이언트 부트 검사. 개발판에서 게임 규칙·카탈로그를 활성화하지 않았다.
- Core/WPF/Tests 및 트랜잭션 이식. 별도 프로필/경로/잠금/재사용 가능한 EXE, Bed Defense 공유 경고와 보존 시험, 공개 자산 완전성 검사와 무변경 재설치.
- GitHub Actions는 합성 이전 설치와 첫 공개 EXE를 사용하고, 이후에는 실제 이전 공개 EXE/JAR를 가져와 업데이트한다. 런처 EXE 자체 업데이트는 수동이다.
- 검증 증거: [개발 CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/workflows/launcher.yml), [공개 Releases](https://github.com/darkkyoung/Minecraft_BountyHunter/releases). 사용자 PC의 인증 실행/SmartScreen/실제 모드팩은 Physical Acceptance Pending.

## 2026-12-02 — Phase 0: 프로젝트 초기화

- 사용자 요구: 개인 현상금 슬롯 3개, 바닐라 블록/아이템 수집, 우클릭 제출, 티어별 누적 보상, 제출한 슬롯만 랜덤 교체, 최고 누적 현상금 우승.
- BedDefense의 main (fcacb38a2e9bdf4266f2558bf2697462d9606a1b)의 README, launcher 구조, 빌드 설정 및 배포 계약을 읽기 전용으로 조사했다. 26.3/Fabric/Java 25 및 Windows .NET 10 WPF 개발 흐름을 재사용 후보로 선정했다.
- 대상 저장소가 빈 공개 저장소임을 확인하고 README, 초기 문서, 미승인 후보 카탈로그(184개)와 Phase 1 Work 지시문을 등록한다.
- 검증: GitHub 문서 등록 범위. 모드 컴파일, EXE 빌드, Windows 실행, 서버 및 멀티플레이, GitHub Release는 아직 수행되지 않았다.
- 다음: Phase 1 첫 실행 JAR와 Bounty Hunter 전용 런처/CI/개발 릴리스 구축.
- 미결정: 지원 MC 최종 버전, 티어/가격/수량/분포, PvP, 종료/동점, 초기 슬롯 정체 대응 및 저장 정책. 사용자 승인 전 정식 규칙으로 고정하지 않는다.

## Minecraft 26.4 포팅과 버전 인식 런처

- 26.4용 Fabric 명령 권한 및 HUD 호출을 이식하고, 버전별 테스트 카탈로그를 분리했다. 임시 8종은 동일하다.
- Windows 런처에서 버전별 dev 조회, 독립 프로필, 교차 설치 차단을 구현했다. 로컬 .NET 런처 검증 127개와 WPF 빌드가 통과했다.
- [PR #6](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/6), 배포 SHA `399b5bac2b1084dadd3373fe19586b742df8480e`, [26.4 dev prerelease](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-18-399b5bac2b10), [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261). Windows 공개 EXE SHA-256은 `adc9c69abd67d1c65597a89d7d60ea3a55185239d3a3e888beefe1985f33a923`이다.
- 실제 Fabric 클라이언트의 HUD, 우클릭 제출, 게임 상태 복원, 전용 서버에서 패키지 부팅을 확인했다. [Windows 공개 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48961745261/job/150593287767)에서 26.3/26.4 나란히 설치, 새 EXE의 26.4 JAR 갱신, 최초 EXE의 기존 26.3 업데이트를 확인했다.
- [26.4 아이템 ID 추가 28개](docs/REGISTRY_26_4.md)는 미분류로 기록했다. 정식 밸런스와 사용자 PC 확인은 별도다.

## 26.4 접속 채팅 메뉴

접속 시 채팅 안내 및 참가·상태·순위 버튼을 추가한다. 운영 권한과 경기 단계에 따라 시작·종료·새 대기실 버튼을 제공한다. 26.4 첫 공개 EXE와 JAR를 이후 업데이트 검증의 기준으로 고정한다.

- [PR #7](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/7), 배포 SHA `01c8060fc97a151eac748b1663c2597d78e0403f`, [26.4 dev prerelease](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-20-01c8060fc97a), [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187). [실제 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187/job/150621904428)에서 접속 메뉴와 클릭 이벤트, 치트 비활성 싱글플레이의 경기 운영을 확인했다. [공개 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48971107187/job/150622846570)에서 기존 공개 26.4 EXE를 그대로 사용해 기존 공개 26.4 JAR를 갱신했다.

## 상단 중앙 HUD와 보스바

사용자 플레이 피드백에 따라 상단 중앙에 현상금 3슬롯을 가로로 배치했다. 제작법 토스트와 겹치면 보드가 잠시 아래로 이동하며, 바닐라 보스 체력바는 보드 아래에서 기존 순서와 간격을 유지한다.

- [PR #8](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/8), 배포 SHA `b385f7c88cdeb907bf188467322b30bd6b2f16b0`, [26.4 dev prerelease](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-24-b385f7c88cde), [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278). [실제 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/job/150638258885)에서 제작법 알림·현상금 목록·보스바 2개 동시 표시, 기존 체력바 간격, 보드 비활성 시 기본 위치, GUI 배율 3과 사이드바를 확인했다. [캡처](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/artifacts/16617851512) · [기존 EXE 갱신](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48976240278/job/150639228406).

## 바운티 도감과 HUD 편집

핫바 오른쪽에 노란 도감 책과 키를 표시한다. 기본 B로 26.4 티어 초안 212개와 제안 보상 10/30/100/400/1,800/9,000 G를 열람한다. 도감의 제안 보상은 서버 경기의 실제 지급액을 변경하지 않는다.

- [PR #9](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/9), 배포 SHA `79c36bec4233a7026489d99228694abca02a25a7`, [26.4 dev prerelease](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-29-79c36bec4233), [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996). [실제 26.4 Fabric 클라이언트](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996/job/151055001541)에서 책 아이콘, 212개 실제 레지스트리 ID, B, 티어 탭, 드래그·크기 조절, 저장 뒤 디스크 재로드, 편집 취소를 확인했다. [도감](docs/screens/field-guide.png) · [편집](docs/screens/hud-editor.png). [공개 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49106117996/job/151055910348)에서 기존 26.4 지원 EXE로 JAR 업데이트와 최초 26.3 전용 EXE의 기존 업데이트를 검증했다. 사용자 PC 및 타 모드 HUD 조합 체감은 별도다.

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
