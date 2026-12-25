# Bounty Hunter


**[IntelliJ IDEA 개발 환경 · Git Pull 후 바로 실행](INTELLIJ_DEV.md)**
## 2026-12-22 · Alpha 26 시각 마감 (공개 dev 94)

- 행운 상자: 작은 브라스/목재 프레임, 무지개 물음표 아이콘과 가격 칩, 티어별 슬롯 컬러·선택 프레임·가장자리 음영. 회전 중 하단 텍스트 제거, 진행 표시만 유지하고 확정 결과는 상단에 표시. 기존 연속 룰렛·서버 지급·확률/가격 유지.
- 경기 통계: 우승자/경기시간 리본, 전체/개인 탭, 금액 3종 카드 및 티어별 수집량/상점 구매 횟수 구획, 얼굴 아이콘과 팀 색상 순위, 좁은 창에서도 내용을 스크롤해 확인. 기존 통계 데이터 및 명령, 경기 결과 불변.
- 상점: 실제 블록형 게임 건축물을 연상시키는 새 사막 교역소 아트. 기존 외곽 목재 프레임, 다섯 개 상품·가격·버튼 유지. 배너는 원본 비율을 유지하며 높이에 맞춰 클리핑.
- 검증: [PR #27](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/27) · [최종 PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51037847620) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51038567044) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-94-84eb6e4c4389). 배포 SHA `84eb6e4c43895679d910b28a7c84efbfbba5906a`, 게시 2026-12-22 19:54 KST. PR/main 모드 빌드, 단위 및 전용 서버 GameTest, 실제 Fabric 클라이언트 회전/결과 및 통계 두 탭, Windows EXE/WPF, 공개 다운로드·기존 26.4 EXE 업그레이드 및 반복 설치 검증 통과. 실제 클라이언트 캡처 검토 후 확정 결과 상단 표시·화살표 겹침 수정. 사용자 PC GUI 배율 및 실제 다인 멀티플레이 최종 확인은 남음.


**Minecraft 26.4 Alpha 26 최신 개발판** · [dev 94](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-94-84eb6e4c4389) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-94-84eb6e4c4389/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51038567044)

실제 Fabric 테스트 화면 · [상점](docs/screens/frontier-shop-alpha26.webp) · [룰렛 회전](docs/screens/lucky-spinning-alpha26.webp) · [룰렛 결과](docs/screens/lucky-result-alpha26.webp) · [최종 순위](docs/screens/statistics-ranking-alpha26.webp) · [내 기록](docs/screens/statistics-personal-alpha26.webp)

**이전 Minecraft 26.4 Alpha 25 개발판** · [dev 91](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-91-811157a02db9) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-91-811157a02db9/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030730844)

## 2026-12-22 · Alpha 24/25 통합 (공개 dev 91)

- 선두 추적: 300 G부터 개인별 구매당 +100 G, 현재 선두 제외, 같은 차원의 상대 선두만 대상. 방향 30초, 구매자별 60초 제한, 대상에게 경고. PvP 금지 시 비활성화.
- 종료: 제한 시간 10초부터 중앙 카운트다운, 마지막 3초 빨간색, 우승/공동 우승 타이틀 및 소리. 수동 종료에도 동일 결과 연출. 채팅 [통계 보기] 또는 `/bountyhunter stats`에서 팀/개인 결과 열기.
- 통계: 경과 경기 시간, 누적 획득/지출, 최종 순위 및 개인 기여, 제출 F~A 횟수, 최고 티어, 상점 구매 횟수, 관리자 지급 구분. v5 월드 저장에 포함하며 v1~4 복구 기록은 일부 미집계 표시. 완료 경기 TSV: `bountyhunter-results/<match UUID>.tsv`.
- 시스템: 신규 팀 시작 시 팀별 인원차 최대 1명, PvP 기본 바닐라/팀킬 금지/PvP 금지(참가자에 귀속된 피해만), 프로토콜 버전 일치 확인, 저장 시 미지급 행운 상자 처리, 대체 수배 불가 시 차감하지 않음. 팀 지갑 일괄 계산, 표시용 골드 캐시, 전송/상점 상태 중복 계산 축소. 기존 수배/가격/월드 유지.
- 검증: [PR #26](https://github.com/darkkyoung/Minecraft_BountyHunter/pull/26) · [PR CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030040125) · [main CI](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51030730844) · [공개 릴리스](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-91-811157a02db9). 배포 SHA `811157a02db9bb3a8ec26e2c1c080788fd525112`, 게시 2026-12-22 19:15 KST. PR/main 빌드·단위·전용 서버 GameTest 8개·실제 Fabric 클라이언트 종료 통계 열기·Windows EXE/WPF·공개 다운로드·이전 공개 EXE 업데이트 및 반복 설치 검증 통과. 실사용 PC 프레임, 실제 다인 멀티 검증 및 비정상 프로세스 강제종료 시 월드와 모드 저장의 완전한 트랜잭션은 별도 과제로 남김.


**Minecraft 26.4 Alpha 23 이전 개발판** · [dev 89](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-89-d2de01775ff3) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-89-d2de01775ff3/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51019516527)

## Alpha 23 · 개인별 상점 가격

첫 구매는 나침반 200 G, 새로고침 50 G, 엔더의 눈 100 G. 각 상품을 실제 구매할 때마다 해당 플레이어의 다음 가격만 100 G씩 상승합니다. 행운 상자는 10 G 고정입니다. 서버와 참가자는 같은 빌드를 사용하세요.


**Minecraft 26.4 Alpha 22 이전 개발판** · [dev 87](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-87-9f15fadf8c3b) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-87-9f15fadf8c3b/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/51011638837)

치트 활성 관리자 또는 OP 참가자 전용: 경기 중 `/bountyhunter give 1`, `/bountyhunter give 2`, `/bountyhunter give 3`, `/bountyhunter give all`로 현재 수배 아이템 지급, `/bountyhunter gold 1000`으로 1,000 G 추가. 공간 부족 시 전체 지급 거절, 자동 제출 없음, 팀 공용 잔액 반영. 기존 런처 업데이트 가능.


**Minecraft 26.4 Alpha 21 이전 개발판** · [dev 85](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-85-1da22a7440a2) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-85-1da22a7440a2/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49521006431)

작업 표시줄 아이콘, 상점 하단 문구 및 나침반 꽝 표시, HUD 캐싱·탐색 시간 분할을 반영했습니다. **아이콘 수정은 새 Windows EXE로 교체**해야 합니다. 기존 그래픽·메모리 설정은 유지합니다. 서버와 참가자는 동일 빌드를 사용하세요.

**Minecraft 26.4 Alpha 19 이전 개발판** · [dev 80](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-80-e94fdd447cfb) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-80-e94fdd447cfb/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49335229493)

상점 네 상품과 안내 문구의 레이아웃을 수정하고 U 편집을 이동·접기 가능한 리모컨으로 개편했습니다. HUD를 화면 하단까지 이동할 수 있습니다. 기존 26.4 EXE에서 업데이트 조회 후 설치하세요. 서버와 참가자는 동일 빌드를 사용하세요.


마인크래프트 바닐라 야생 기반 멀티플레이어 현상금 수집 경쟁 모드.

**Minecraft 26.4 Alpha 18 이전 개발판** · [dev-mc26.4-78-971372a0a5c7](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-78-971372a0a5c7) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-78-971372a0a5c7/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49329753135)

N 상점 네 번째 상품인 무지개 물음표의 행운 상자에서 10 G로 랜덤 아이템 1개를 획득합니다. B 도감의 배너를 얇게 바꾸고, 수배지의 단일 목표 ×1은 표시하지 않습니다.

실제 Fabric 테스트 화면 · [N 상점](docs/screens/alpha18-shop.webp) · [B 도감](docs/screens/alpha18-guide.webp) · [룰렛 결과](docs/screens/alpha18-roulette.webp)

서버와 참가자 모두 같은 빌드를 설치하세요. [시작 화면](docs/screens/alpha17-home.png) · [게임 방법](docs/screens/alpha17-help.png) · [대기방](docs/screens/alpha17-room.png)

![Alpha 17 시작 팝업](docs/screens/alpha17-home.png)

[방장 설정](docs/screens/alpha17-host.png) · [개인 설정](docs/screens/alpha17-guest.png) · [핫바 단축키](docs/screens/alpha17-keys.png)

<details>
<summary>이전 빌드와 변경 이력</summary>

**Minecraft 26.4 이전 Alpha 17 개발판** · [dev-mc26.4-74-c87caf5d2045](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-74-c87caf5d2045) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-74-c87caf5d2045/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49278390289)

**이전 26.4 Alpha 16 개발판.** [dev 65](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-65-e1fb2329d89f) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-65-e1fb2329d89f/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49209837572). 순위표 간격 확대, 경기 시작 전 닉네임 설정, 나침반 2.5배 확대와 차감액/남은 시간 분리. 기존 dev 63 EXE에서 업데이트 조회 및 설치 가능. 서버와 클라이언트는 동일한 dev 65 JAR 사용.

**이전 26.4 Alpha 15 개발판.** [dev 63](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-63-af42321e98ef) · [새 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-63-af42321e98ef/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49206334473). 새 EXE는 기존 Fabric의 누락된 Fabric API만 추가하고 기존 Iris·Sodium과 프로필은 유지합니다. 핫바 옆에 B 도감과 N 상점이 나란히 표시됩니다. B는 도감, N은 상점입니다. 전체 도감은 현재 바운티를 우선하고 나머지는 바닐라 크리에이티브 순서입니다. 개인전 순위와 우승은 보유 골드, 팀전은 공용 잔액 기준입니다. 엔더의 눈은 최대 2,000블록 내 안전 이동 성공 시에만 100 G 차감합니다. 아래 Alpha 14 링크는 이전 공개판입니다.

[개발 Release / BountyHunter-Setup.exe](https://github.com/darkkyoung/Minecraft_BountyHunter/releases) · [Windows 설치 및 업데이트 안내](launcher/README.md) · [자동 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/workflows/launcher.yml)

**Minecraft 26.4** · [dev 57 / Alpha 14](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-57-a49c13707b1d) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-57-a49c13707b1d/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49140348669)

새 EXE를 받아 실행하세요. 기존 EXE에서도 모드 JAR은 업데이트할 수 있지만 Fabric API 누락 복구 기능은 새 EXE에만 들어 있습니다. 서버와 클라이언트를 함께 업데이트하세요.

실제 Fabric 테스트 화면 · [도감](docs/screens/frontier-guide-alpha14.webp) · [상점](docs/screens/frontier-shop-alpha14.webp) · [나침반](docs/screens/frontier-compass-alpha14.webp) · [교체 결과](docs/screens/frontier-refresh-alpha14.webp)

**이전 Minecraft 26.4 dev 53 / alpha.13.** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-53-022775d369ee) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-53-022775d369ee/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49134855987) · [추적 화면](docs/screens/tracking-compass-alpha13.webp). 기존 26.4 EXE에서 업데이트 조회 후 설치하면 됩니다. 전용 서버와 클라이언트를 함께 업데이트하세요.

**이전 Minecraft 26.4 dev 50 / alpha.12.** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-50-fb4e356657e1) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-50-fb4e356657e1/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49129378262) · [팀전 HUD](docs/screens/team-rank-hud-alpha12.webp). 기존 26.4 EXE에서 업데이트 조회 후 설치하면 됩니다. 전용 서버와 클라이언트를 함께 업데이트하세요.

**이전 Minecraft 26.4 dev 48 / alpha.11.** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-48-456f635e773d) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-48-456f635e773d/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49127183073) · [수배지와 순위](docs/screens/wanted-hud-alpha11.webp) · [B 도감](docs/screens/field-guide-alpha11.webp). 기존 26.4 EXE에서 업데이트 조회 후 설치하면 됩니다.

**이전 Minecraft 26.4 dev 45 / alpha.10.** [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-45-887694afb4fa/BountyHunter-Setup.exe) · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-45-887694afb4fa) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49123593800) · [Windows 실행 화면](docs/screens/bounty-trail-launcher-alpha10.webp). 새 배너와 전용 프로필 아이콘을 적용하려면 새 EXE를 받으세요. 기존 26.4 EXE에서도 모드 JAR 업데이트는 가능합니다.

**이전 Minecraft 26.4 dev 32 / alpha.9:** [Windows EXE 받기](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-32-390e19dd8312/BountyHunter-Setup.exe) · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-32-390e19dd8312) · [배포 및 Windows 업데이트 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49115230687). 기존 26.4 지원 EXE를 받은 경우 **업데이트 조회 → 업데이트 설치**로 적용하세요.

**검증된 Phase 1 배포:** [Windows EXE 직접 받기](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-5-16888aa8f23f/BountyHunter-Setup.exe) · [dev 5 / alpha.2](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-5-16888aa8f23f) · [처음 받은 EXE로 업데이트한 Windows 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806). EXE SHA-256: `27948209eaafa8c8b7192de587a00303b616da0ff34d45837e0a53cbf92687bd`. 게임을 실행하면 `/bountyhunter version`이 모드·Minecraft·Loader의 로드된 버전을 표시합니다.

**이전 Phase 2 dev 11 / alpha.3:** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312) · [처음 설치용 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-11-43b6e5f48312/BountyHunter-Setup.exe) · [출시 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301) · [실제 제출 HUD](docs/screens/phase2-bounty-submission.png). 기존 사용자는 처음 받은 EXE에서 **업데이트 조회 → 업데이트 설치**만 실행하면 됩니다.

**Minecraft 26.3 플레이테스트 dev 13 / alpha.4:** [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19) · [처음 설치용 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.3-13-58ed5a241b19/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440). 기존 사용자는 처음 받은 EXE에서 **업데이트 조회 → 업데이트 설치**를 사용하면 됩니다.

</details>

## 핵심 게임 루프

- 참가자마다 개인 현상금 대상(바닐라 블록/아이템) 3개를 동시에 표시합니다.
- 요청된 대상을 확보하고 손에 든 채 우클릭하면 서버에서 제출을 검증하고 아이템을 차감하며 현상금을 지급합니다.
- 완료한 슬롯만 즉시 랜덤 대상 하나로 교체합니다. 나머지 두 슬롯은 유지합니다.
- 구매 후 남은 골드가 가장 많은 개인 또는 팀이 승리합니다. 동점이면 공동 1위입니다.
- 방장이 시작 전에 아이템별 티어를 조정할 수 있습니다.

## 26.4 플레이테스트

- 대기 중 접속하면 중앙 팝업이 열립니다. **시작하기 → 게임 방법 → 모드 설정(방장) 또는 개인 설정 → 대기방 → 전원 준비 완료 → 방장의 게임 시작** 순서로 진행합니다. 다시 열 때는 `/bountyhunter`를 사용하세요.
- 방장은 LAN 월드를 연 플레이어, 전용 서버에서는 접속 중인 운영자 중 먼저 접속한 사람입니다. 제한 시간과 팀, 티어, 초기화 옵션을 정합니다. 인벤토리 초기화는 기본 OFF이고 켜면 시작 시 참가자의 소지품·방어구·보조 손이 삭제됩니다.
- **B 도감 · N 상점 · U UI 편집**. 상점은 경기 중에 사용할 수 있습니다. U에서 단축키 세 개를 함께 옮기고 크기를 조절해 저장할 수 있습니다. 키는 게임 조작 설정에서 바꿉니다.
- 대기방에서 얼굴·닉네임·팀을 확인하고 방장도 준비를 누르세요. 설정이나 참가자가 변경되면 다시 준비해야 합니다. 기본 5초 카운트다운 중에는 잠시 모험 모드가 됩니다.
- 생존 모드에서만 제출할 수 있습니다. 주 손이 비어 있을 때만 보조 손으로 제출할 수 있어, 주 손의 비대상 아이템은 바닐라대로 사용됩니다. 우클릭을 누르고 있는 동안 한 번만 제출하며 대상 아이템은 동시에 설치·사용되지 않습니다. 수량이 부족하면 HUD에 안내합니다.
- 전체 도감 1,686개 중 출제 후보는 1,391개입니다. 새 경기에서는 전 티어 각 1개를 제출합니다. F/E/D/C/B/A 순으로 10/50/200/800/3,500/15,000 G를 지급합니다. 기존 공개판에서 진행 중인 경기는 원래 카탈로그를 유지합니다.
- 정상 저장·종료 후 같은 월드에 다시 접속하면 슬롯과 점수, 경기 상태를 다시 불러옵니다. 강제 종료 직전 진행의 복원은 보장하지 않습니다.
- 참가 등록은 없습니다. 종료 후 관리자나 콘솔이 `/bountyhunter reset`을 실행하면 인벤토리나 월드를 지우지 않고 다음 경기의 대기 상태로 돌아갑니다.
- 친구와 테스트할 때 서버와 클라이언트 모두 같은 Minecraft 버전과 동일한 dev JAR를 사용합니다. 현재 개발 배포 상태는 [Releases](https://github.com/darkkyoung/Minecraft_BountyHunter/releases)와 [개발일지](DEVLOG.md)에서 확인합니다.

## 개발 및 테스트 환경

하나의 새 Windows x64 런처에서 아래 두 Minecraft Java 버전을 선택할 수 있습니다. 기존 26.3 전용 EXE는 26.3에서 계속 동작합니다. 26.4로 플레이하려면 다중 버전 EXE를 받아야 합니다.

| Minecraft | Fabric Loader | Fabric API | Java |
| --- | --- | --- | --- |
| 26.4 | 0.20.1 | 0.169.3+26.4 | 25 |
| 26.3 | 0.19.5 | 0.163.0+26.3 | 25 |

런처는 선택한 버전과 정확히 일치하는 dev만 조회합니다. 새 버전은 별도 게임 폴더에서 시작하고 기존 월드를 자동 변환하거나 옮기지 않습니다.

게임·공식 런처 종료 → 기존 Fabric 프로필과 실제 폴더 선택 → 설치 → 공식 런처에서 해당 프로필 실행. 이후 같은 EXE에서 **업데이트 조회 → 업데이트 설치**. 기존 Fabric 환경은 Bounty Hunter JAR만 관리합니다. 공식 런처의 Bounty Hunter 전용 프로필 아이콘과 설치 런처의 새 배너는 [설치 런처 안내](launcher/README.md)를 참고하세요. Bed Defense가 있는 폴더는 경고하고, 다른 모드·월드·설정은 그대로 둡니다.

## 프로젝트 문서

| 문서 | 목적 |
| --- | --- |
| [ROADMAP.md](ROADMAP.md) | 단계별 목표와 완료 조건 |
| [DEVLOG.md](DEVLOG.md) | 날짜별 개발 이력 및 검증 기록 |
| [PROJECT_HANDOFF.md](PROJECT_HANDOFF.md) | 현재 상태, 다음 작업, 인수인계 |
| [AGENTS.md](AGENTS.md) | 개발자 및 AI 작업 규칙 |
| [docs/GAME_DESIGN.md](docs/GAME_DESIGN.md) | 핵심 규칙, 확정/미확정 사항 |
| [docs/MATCH_OPERATIONS.md](docs/MATCH_OPERATIONS.md) | 경기 명령, 저장 및 복구 범위 |
| [docs/BOUNTY_CATALOG.md](docs/BOUNTY_CATALOG.md) | 현상금 데이터 계약, 초안 |
| [docs/LAUNCHER_PIPELINE.md](docs/LAUNCHER_PIPELINE.md) | 설치·업데이트·배포 계약 |
| [docs/TESTING.md](docs/TESTING.md) | CI, 서버/클라이언트 및 Windows 실플레이 검증 |
| [docs/VERSIONING.md](docs/VERSIONING.md) | 버전 및 개발 릴리스 정책 |

Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter

Reference (read-only): https://github.com/darkkyoung/Minecraft_BedDefense — launcher architecture and release pipeline, not gameplay.
