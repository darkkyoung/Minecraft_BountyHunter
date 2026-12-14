# Bounty Hunter Windows 런처

**Minecraft 26.4 Alpha 19 최신 개발판** · [dev 80](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-80-e94fdd447cfb) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-80-e94fdd447cfb/BountyHunter-Setup.exe) · [검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49335229493)

상점 네 상품과 안내 문구의 레이아웃을 수정하고 U 편집을 이동·접기 가능한 리모컨으로 개편했습니다. HUD를 화면 하단까지 이동할 수 있습니다. 기존 26.4 EXE에서 업데이트 조회 후 설치하세요. 서버와 참가자는 동일 빌드를 사용하세요.


**Minecraft 26.4 Alpha 18 이전 개발판** · [dev-mc26.4-78-971372a0a5c7](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-78-971372a0a5c7) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-78-971372a0a5c7/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49329753135) 기존 26.4 런처는 업데이트 조회 후 설치할 수 있습니다. 모드 사용 시 서버와 참가자 모두 같은 빌드를 설치하세요.

**26.4 이전 Alpha 16 개발판.** [dev 65](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-65-e1fb2329d89f) · [Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-65-e1fb2329d89f/BountyHunter-Setup.exe) · [배포 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/49209837572). 순위표 간격 확대, 경기 시작 전 닉네임 설정, 나침반 2.5배 확대와 차감액/남은 시간 분리. 기존 dev 63 EXE에서 업데이트 조회 및 설치 가능. 서버와 클라이언트는 동일한 dev 65 JAR 사용.

**[이전 dev 63 BountyHunter-Setup.exe 다운로드](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-63-af42321e98ef/BountyHunter-Setup.exe)** · [26.4 dev 63](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-63-af42321e98ef). 기존 Fabric 프로필에 API가 없을 때만 추가하는 기능에는 이 새 EXE가 필요합니다. 기존 Iris·Sodium을 쓰려면 **기존 Fabric에 설치**에서 해당 프로필을 선택하세요.

26.4 Alpha 10용 설치 EXE는 새 현상금 추적 배너를 표시합니다. 전용 설치를 진행하면 공식 Minecraft Launcher의 Bounty Hunter 프로필에 장부 아이콘이 표시됩니다. 기존 전용 프로필의 기본 에메랄드 아이콘은 새 EXE로 업데이트하거나 **설치 확인 / 복구**를 눌러 교체하세요. 이미 사용자가 바꾼 다른 아이콘과 기존 Fabric 프로필은 유지합니다. 기존 EXE의 게임 모드 업데이트는 가능하지만 EXE의 이미지 자체는 업데이트되지 않습니다.

[dev 45 Windows EXE](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/download/dev-mc26.4-45-887694afb4fa/BountyHunter-Setup.exe) · [개발판](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.4-45-887694afb4fa) · [실제 WPF 화면](../docs/screens/bounty-trail-launcher-alpha10.webp)

1. 공식 Minecraft Launcher에서 사용할 **Minecraft Java 26.3 또는 26.4**를 한 번 실행한 다음 게임과 공식 런처를 종료합니다.
2. 처음 설치하거나 26.4로 넘어갈 때는 다중 버전 **BountyHunter-Setup.exe**를 받습니다. 기존 26.3 전용 EXE는 26.3에 계속 사용할 수 있습니다.
3. 처음 설치라면 **처음 사용자 권장 → Minecraft 버전 → 설치** 순서로 진행합니다. 런처가 선택한 버전의 전용 Fabric 프로필을 구성하고 게임 폴더를 `instances/BountyHunter_26.3` 또는 `instances/BountyHunter_26.4`로 분리합니다.
4. 이미 준비한 Fabric 환경이 있다면 **기존 Fabric에 설치 → 프로필 선택 → 설치**를 누릅니다. 해당 프로필이 실제로 쓰는 버전과 폴더를 확인한 뒤 Bounty Hunter JAR을 관리합니다. Fabric API가 없으면 공식 배포의 검증된 API를 함께 설치합니다. 서로 다른 지원 버전이 같은 폴더를 공유하거나 API가 중복/비호환이면 설치를 보류합니다. 기존 Fabric Loader/API와 Iris·Sodium은 변경하지 않습니다.
5. **공식 런처 열기 → 해당 프로필 → 테스트 월드**에서 `/bountyhunter version`으로 버전을 확인합니다. 이후 같은 EXE에서 같은 환경을 선택하고 **업데이트 조회 → 업데이트 설치**를 누릅니다.

기존 Bed Defense, 이전 버전 Bounty Hunter와 그 월드·프로필은 자동으로 변경하거나 이관하지 않습니다. 중단된 설치는 같은 프로필에서 다시 조회하면 복구됩니다. 배포되지 않은 Minecraft 버전이나 스냅숏에는 설치하지 않습니다. 런처 EXE 자체의 자동 교체는 제공하지 않습니다.

[버전 지원 정책](../docs/VERSIONING.md) · [검증 및 실기기 확인](../docs/TESTING.md)
