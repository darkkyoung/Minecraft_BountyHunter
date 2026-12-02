# BOUNTY HUNTER — Phase 1: Development Launcher & First Boot
실행: ChatGPT Work / High
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter
Reference (read-only): https://github.com/darkkyoung/Minecraft_BedDefense
참조 main 기준: fcacb38a2e9bdf4266f2558bf2697462d9606a1b

## 목표
BedDefense에서 사용하던 Windows 설치·업데이트 런처와 검증된 GitHub Releases 파이프라인을 Bounty Hunter 전용으로 계승한다. 사용자는 최초 EXE 1회 다운로드 후 같은 런처에서 업데이트 조회/설치를 누르고 공식 Minecraft Launcher로 새 모드 빌드를 실제 테스트한다. 이번 Phase는 배포·실행 기반과 첫 smoke JAR를 완성한다. 완전한 현상금 게임 루프는 Phase 2에 구현한다.

## A. 기준선
- 대상 저장소 최신 main, AGENTS.md, README.md, ROADMAP.md, DEVLOG.md, PROJECT_HANDOFF.md 및 docs/*를 읽고 HEAD를 기록한다. 기존 파일과 이력이 있으면 보존하고 중복 작업을 피한다.
- BedDefense의 launcher/, .github/workflows/, gradle.properties, build.gradle, docs/LAUNCHER_PIPELINE.md, docs/LAUNCHER_ACCEPTANCE.md 및 최신 릴리스를 읽기 전용으로 조사한다. 현재 참조는 26.3/Fabric/Java 25, Loader 0.19.5, API 0.163.0+26.3, Gradle 9.7.1, .NET 10 WPF이다. 공식 배포 및 실제 빌드 가능 여부를 확인하고 기술 기준을 고정한다. 충돌/미확인 시 기록하고 무단으로 다른 MC 버전으로 전환하지 않는다.
- 소유자·프로젝트·패키지·mod ID·상태 경로·배포 URL·브랜드 등 BedDefense 잔존 참조를 전부 검토한다. 참조 저장소 수정·릴리스·설치 파일 변경 금지.

## B. 첫 실행 빌드
- Java/Fabric Gradle 프로젝트를 생성하고 mod ID는 bountyhunter, group은 com.darkkyoung.bountyhunter로 분리한다.
- 클라이언트/전용 서버 모두 초기화 가능한 최소 mod JAR와 로드 확인 로그 또는 /bountyhunter version 명령을 구현한다. 사용자에게 게임이 완성되었다고 표시하지 않는다.
- 의존성 버전, 빌드 재현성, 모드 메타데이터, 한국어 표시를 검증한다. docs/catalog/bounty_catalog.draft.json은 미승인 설계 자료로 유지하고 전체 티어/가격/확률을 게임 규칙으로 확정하지 않는다.

## C. Windows 런처
- BedDefense의 WPF/Core/Tests 구조 및 다운로드 검증, 프로필 탐색, 트랜잭션/백업/복구를 실제 재사용·적응한다. 단순 UI 복제품은 불충분하다.
- BountyHunter-Setup.exe: Windows x64 self-contained single-file, 관리자 권한·별도 .NET 설치 불필요. 전용 브랜드와 한국어 UI. 현재/최신 빌드 번호, 커밋, 변경점, 대상 gameDir, 설치/업데이트/공식 런처 열기 및 실패 이유 표시.
- 기존 Fabric 프로필 설치가 기본값. 실제 gameDir을 해석하고 호환 Loader/API를 재사용하며 기존 프로필 JSON, 다른 모드, saves/config, 다른 프로젝트 설치 상태를 변경하지 않는다. 전용 게임 폴더를 권장하고 BedDefense와 동일 폴더 공유 시 경고한다. 불일치/중복/충돌은 수정하지 않고 차단한다.
- mod ID로 기존 bountyhunter JAR 하나만 식별·교체(없으면 bountyhunter-managed.jar). .bountyhunter-existing 별도 상태/잠금/백업/저널, HTTPS·허용 URL·SHA-256·크기·JAR identity 검증, 임시 다운로드, 원자적 교체와 실패/강제 종료 복구. 경로 이탈/링크/정션·게임 실행 중·동시 설치 차단. 다른 파일을 임의 삭제하지 않는다.
- 독립 설치 모드는 기존 엔진을 안전하게 이식하고 검증 가능한 경우에만 포함(별도 BountyHunter_<MC> 경로·프로필·버전 ID). 미완료면 UI에 노출하지 말고 Phase 1-B 후속으로 명시한다.
- 공식 런처 계정 인증과 게임 실행은 공식 프로그램에 위임한다. 인증 토큰 수집 금지. 런처 자체 업데이트는 동일 안전성 검증을 통과한 경우만 제공, 아니면 수동 새 EXE 안내. 무서명 상태를 숨기지 않는다.

## D. GitHub Actions 및 배포
- PR에서 Gradle build/test, 전용 서버 smoke, Windows Core 회귀 테스트, 실제 self-contained EXE UI smoke 및 합성 Fabric 프로필 설치 테스트를 수행한다.
- main에서만 모든 선행 검증 통과 후 immutable prerelease를 배포한다. 태그 dev-mc<MC>-<buildNumber>-<commit12>. draft에 완전한 assets 업로드 후 공개. BountyHunter-Setup.exe, SHA-256 sidecar, bountyhunter JAR, manifest.json, SHA256SUMS.txt 및 지원하는 의존성 메타데이터를 제공한다.
- manifest에는 schemaVersion/channel/MC/Loader/API/modVersion/full commit/buildNumber/tag/notes/파일명·role·HTTPS URL·size·SHA-256을 기록한다. 최신 호환 dev는 buildNumber 기준으로 선택, /releases/latest 의존 금지. 신뢰 가능한 공식 Fabric 배포 외에 게임 바이너리 재배포 금지. 실패/불완전 릴리스 선택 금지, 공개 검증 실패 시 draft로 복귀. 동일 태그/자산 덮어쓰기 금지.
- 공개 릴리스 실제 다운로드/해시/설치/업데이트/동일 빌드 no-op 확인. 최초 릴리스는 자체 합성 이전 버전 fixture로 업데이트 검증하고 BedDefense EXE를 Bounty Hunter 이전 버전으로 사용하지 않는다. 가능하면 다음 별도 빌드도 실제 공개 업데이트 경로로 검증한다.
- 작업 브랜치/PR에서 검증하고 성공한 대상 HEAD만 main에 병합하여 최초 개발 prerelease를 게시한다(이번 개발 배포 범위). 실패/권한 문제는 숨기거나 우회하지 않는다. stable 정식 출시 및 외부 서비스 변경 금지.

## E. 종료 조건
- 코드/워크플로/테스트/launcher 안내문이 대상 저장소에 있다.
- 실제 커밋·PR·CI run 링크와 결과, dev release 링크/태그/EXE 이름/해시를 보고한다. 실패 또는 미실행은 PASS라고 쓰지 않는다.
- 사용자 PC에서는 공식 Minecraft Launcher를 닫고 EXE 설치 → 공식 런처 실행 → mod 로드 확인 → 이후 동일 EXE 업데이트 검증할 수 있는 한국어 절차를 제공한다. 실제 사용자의 PC 실행은 Physical Acceptance Pending으로 구분한다.
- README.md, ROADMAP.md, DEVLOG.md, PROJECT_HANDOFF.md, docs/LAUNCHER_PIPELINE.md, docs/TESTING.md, docs/VERSIONING.md를 실제 구현 및 검증 수준에 맞게 갱신하고 미해결 사항을 기록한다. 이후 Phase 2 개인 현상금 슬롯/서버 제출/점수/HUD를 위한 다음 Work 지시문을 제시한다.
