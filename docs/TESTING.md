# 검증 계획

Phase 1은 모드 빌드·서버/클라이언트 부트, Windows와 공개 배포 자동 검사를 구현한다. 실제 실행 결과는 DEVLOG와 해당 SHA의 Actions를 확인한다. 아래 현상금/동시성/실플레이 항목은 후속 단계이다.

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


[Windows PC 최소 확인 절차](../launcher/README.md). 공유 환경에서 설치 전후 `mods`의 다른 JAR, `saves`, `config`, 양쪽 프로필 JSON과 `.beddefense-existing` 백업을 비교한다. 합성 fixture는 실제 사용자의 Minecraft 폴더와 분리한다. CI의 Xvfb 클라이언트 테스트는 인증된 Windows PC 플레이가 아니다.

[최초 main 실행](https://github.com/darkkyoung/Minecraft_BountyHunter/actions/runs/46848174695) · [Windows 실제 렌더](screens/first-boot-launcher.png). 후속 CI는 첫 EXE를 다운로드해 고정 SHA-256을 확인한 다음 첫 공개 JAR가 있는 격리 폴더를 최신 빌드로 업데이트한다.
