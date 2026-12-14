# 런처 및 릴리스 파이프라인 — 설계 계약

상태: Phase 1 기반과 26.3/26.4 버전별 런처. 참조의 Core/WPF/Tests/트랜잭션을 별도 복사했고 참조 저장소는 변경하지 않았다.
참조 커밋: fcacb38a2e9bdf4266f2558bf2697462d9606a1b; 참조 문서: https://github.com/darkkyoung/Minecraft_BedDefense/blob/main/docs/LAUNCHER_PIPELINE.md

## 제품

BountyHunter-Setup.exe, Windows x64, self-contained .NET WPF. 공식 Minecraft Launcher를 대신하는 인증/게임 실행기가 아니라 모드 설치·업데이트 보조 도구다. 기존 Fabric 프로필 설치가 기본. 현재/최신 dev 빌드, 변경 내용, gameDir, 호환 여부, 업데이트 및 공식 런처 열기를 제공한다. 독립 설치에서는 26.3 또는 26.4를 선택할 수 있다. 기존 Fabric에서는 실제 상속 버전을 사용한다. 런처 EXE 자체 교체는 수동 다운로드만 지원한다.

## 설치/보존

mod ID bountyhunter를 JAR 메타데이터로 식별한다. 새 설치는 mods/bountyhunter-managed.jar; 기존 단일 설치 파일의 안전한 이름을 유지한다. 다른 모드, saves/config, 공식 프로필, 인증 정보, 기존 BedDefense 관리 폴더를 변경하지 않는다. 같은 gameDir을 공유하는 동일 버전 프로필에도 적용된다. 서로 다른 지원 Minecraft 버전이 같은 gameDir을 사용하면 차단하고 전용 게임 폴더를 안내한다. 중복·비호환·실행 중·경로 이탈/정션·동시 설치 및 검증 실패는 적용 전에 차단한다.

기존 모드 업데이트는 .bountyhunter-existing 상태/백업/잠금/저널에 한정한다. HTTPS allowlist, 길이/SHA-256, JAR ID/버전/의존성 검사 후 staging. 원자적 교체, 복구 저널, 재실행 시 미완료 복구 및 외부 파일 변경 감지. 실패한 다운로드와 업데이트는 기존 JAR을 보존한다. 기존 환경 의존성을 자동 업그레이드하지 않는다. 단 Fabric API 최상위 JAR이 없을 경우 공식 manifest의 API를 staging에서 검증하고 Bounty Hunter와 동일 트랜잭션에서 새 파일로만 추가한다. 전체 의존성 검증 실패 시 적용하지 않는다. 중복·비호환 API 및 기존 파일은 변경하지 않는다.
독립 설치 시 전용 instances/BountyHunter_<MC>, 별도 버전/프로필 및 소유 범위. 사용자 기존 게임 파일 이동·삭제 금지. Alpha 10부터 전용 프로필만 기존 기본 Emerald 표시를 내장 장부 PNG로 이관한다. 일반·Microsoft Store 프로필 JSON을 같은 백업/복구 절차로 처리한다. 기타 기존 Fabric 프로필과 사용자가 고른 다른 전용 프로필 아이콘은 그대로 둔다.

## 배포

GitHub Actions: PR/main 검증 → Gradle 테스트 및 서버 smoke → Windows Core/EXE/설치 fixture → main에서만 draft prerelease 업로드 → 완전 자산 공개 → 공개 다운로드/설치 검증. 실패 시 선택 가능 상태를 유지하지 않는다.
태그 dev-mc<MC>-<buildNumber>-<commit12>. 자산: BountyHunter-Setup.exe 및 해시 sidecar, bountyhunter JAR, manifest.json, SHA256SUMS.txt, 필요 의존성 메타데이터. manifest에는 schemaVersion, channel, MC/Loader/API/modVersion, full commit, buildNumber, tag, notes 및 파일 role/name/url/size/sha256. 공식 게임 바이너리와 인증 정보 재배포 금지.
선택한 Minecraft 버전과 정확히 일치하는 완전 공개 dev prerelease 중 최신 buildNumber를 조회한다. 불완전/불일치/변조 릴리스는 fail closed. 태그/자산 재사용·자동 다운그레이드 금지. 검증용 Actions artifact는 최종 배포 출처가 아니다. 해시는 신뢰한 GitHub/HTTPS 기준이며 코드 서명과 동일하지 않다. 서명되지 않은 EXE는 그 상태를 표시한다.


## 배포 게이트
단일 워크플로에서 서버 GameTest·JAR 재현성·공식 Maven SHA-1 및 배포 파일 SHA-256 검사, 실제 게임 클라이언트 부트, Windows Core 및 두 설치 방식, 실제 EXE WPF 렌더를 검사한다. 기존 프로필에서는 SHA-256뿐 아니라 내부 mod ID와 버전도 확인한다. 같은 빌드가 정상 설치되어 있으면 상태와 백업도 다시 쓰지 않는다.

이 워크플로가 만든 draft만 공개 검사 실패 시 다시 숨긴다. PR과 수동 실행은 게시하지 않는다. 첫 26.4 공개판은 이전 26.4 공개 JAR가 없으므로 같은 버전의 합성 이전판으로 새 EXE를 검증한다. 26.3은 bootstrap.json에 고정한 최초 실제 공개 EXE로 dev 2에서 dev 13으로 갱신하는 회귀 경로를 유지한다. 게임 바이너리·사용자 계정 정보는 배포하지 않는다. 검증 기록은 Actions의 server-boot-evidence, client-boot-evidence, windows-validation, release-validation에 있다.

[dev 5의 공개 검증](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46850765806)에서 첫 EXE가 첫 JAR를 최신 JAR로 올렸다. Windows 검증용 합성 마인크래프트 루트와 실제 사용자의 월드는 분리한다.

문서만 변경한 main 커밋은 새 dev를 발행하지 않는다. PR은 그대로 검증한다. 공개 EXE의 바이트·공개 sidecar·원본 해시를 대조한다.
