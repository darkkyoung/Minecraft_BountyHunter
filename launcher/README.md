# Bounty Hunter Launcher
Windows x64 / .NET 10 WPF 단일 EXE. 관리자 권한이나 별도 .NET 설치가 필요하지 않습니다. 미서명 개발용입니다. Minecraft 계정 인증은 공식 런처에 맡깁니다.

1. 공식 런처에서 Java 26.3을 한 번 실행하고, 호환 Fabric Loader/API가 있는 Fabric 프로필을 준비합니다. 다른 모드와 분리된 gameDir를 권장합니다.
2. 게임과 공식 런처를 종료합니다. [dev Releases](https://github.com/darkkyoung/Minecraft_BountyHunter/releases)에서 가장 높은 빌드 번호의 **BountyHunter-Setup.exe**를 한 번 받습니다.
3. **기존 Fabric에 설치 → 프로필 선택**. 실제 설치 폴더를 확인하고 **설치**를 누릅니다. Bed Defense와 같은 폴더이면 두 모드가 함께 로드된다는 경고가 표시됩니다. 호환성 오류는 재설치 없이 중단합니다.
4. **공식 런처 열기** → 동일 Fabric 프로필 → 테스트 월드에서 **/bountyhunter version**. 첫 실행 버전 메시지를 확인합니다. 개인 슬롯이나 점수는 이번 빌드에 없습니다.
5. 다음 dev 빌드가 나오면 게임·공식 런처를 종료하고 **처음 받은 동일 EXE**에서 **업데이트 조회 → 업데이트 설치**. 최신 상태에서는 공식 런처 열기가 주 작업입니다. 런처 프로그램 자체를 교체할 때만 새 EXE가 필요합니다.
6. 독립 설치를 직접 선택하면 instances/BountyHunter_26.3 및 전용 실행 프로필을 구성합니다. 기존 Bed Defense 환경은 이관하거나 삭제하지 않습니다.

중단된 설치는 같은 프로필을 선택해 다시 조회하면 복구됩니다. 백업 및 transaction.json을 지우지 마세요. 설치 차단 시 원인에 나온 모드·버전·프로필을 확인하세요. [검증·실기기 확인](../docs/TESTING.md)
