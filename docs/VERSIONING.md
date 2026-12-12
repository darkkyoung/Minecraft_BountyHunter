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
- 현재 런처는 `Manifest.cs`의 Minecraft/Loader/API 지원 상수와 `Downloads.cs`의 릴리스 필터, `ExistingProfiles.cs`, `Installation.cs`, 패키징 스크립트에서 26.3을 고정한다. 첫 EXE는 같은 26.3 내의 모드 업데이트 기준이다. 여러 Minecraft 버전을 지원하려면 런처와 검증 정책을 별도로 확장해야 한다.
- 새 버전 설치는 별도 프로필·게임 폴더를 사용한다. 기존 프로필, JAR, 배포 자산, 월드는 보존하며 자동 월드 변환은 하지 않는다.

Phase 2는 같은 Minecraft 26.3에서 [dev 11 / `0.1.0-alpha.3+26.3`](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-11-43b6e5f48312)으로 배포했다. [Windows 공개판 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48956247301/job/150575841419)은 최초 dev 2 EXE를 그대로 사용했다. 다른 Minecraft 버전은 추가하지 않았다.

Phase 3는 Minecraft 26.3 및 런처 릴리스 매니페스트를 유지한다. 제출과 보드 동기화 채널은 경기 UUID가 포함된 v2로 바뀌므로 서버와 참가자는 같은 Phase 3 dev JAR를 사용한다. 경기 저장 파일은 크기/CRC/포맷 버전을 검증하며 v1 포맷이 카탈로그 변경 전의 경기 데이터를 임의로 변환하지 않는다.

Phase 3 [dev 13 / `0.1.0-alpha.4+26.3`](https://github.com/darkkyoung/Minecraft_BountyHunter/releases/tag/dev-mc26.3-13-58ed5a241b19) 공개. [최초 dev 2 EXE 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/48958708440/job/150583729511)에서 새 JAR를 설치했다. 다른 Minecraft 버전, EXE 교체 자동화 및 stable은 추가하지 않았다.
