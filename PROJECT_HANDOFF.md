# 프로젝트 인수인계

기준일: 2026-12-02
Canonical: https://github.com/darkkyoung/Minecraft_BountyHunter
기준 브랜치: main (작업 시작 시 원격 HEAD 재확인)
참고: https://github.com/darkkyoung/Minecraft_BedDefense, main 조사 기준 fcacb38a2e9bdf4266f2558bf2697462d9606a1b (읽기 전용).

## 현황

Phase 0 초기화 문서와 후보 카탈로그. 아직 실행 코드/JAR/EXE/CI/릴리스 없음.
초기 기술 후보: MC Java 26.3, Fabric Loader 0.19.5, Fabric API 0.163.0+26.3, Java 25, Gradle 9.7.1, .NET 10 WPF Windows x64. BedDefense 기준이며 Bounty Hunter에서 실제 빌드/의존성 검증 전에는 잠정값이다.

## 핵심 제약

기존 Fabric 프로필을 사용한 안전한 모드 설치/업데이트, Bounty Hunter와 BedDefense 격리, main 검증된 개발 릴리스만 설치. 3개 개인 슬롯과 완료 슬롯만 교체는 고정. 나머지 게임 밸런스는 사용자 승인 대기.

## 다음 작업

[Phase 1 Work 지시문](work/PHASE_1.md)을 사용한다. 로드/버전 확인 가능한 모드와 첫 개발 배포를 만들고 실제 Windows/공개 릴리스 테스트를 수행한다. 사용자 PC에서 직접 시험하는 부분은 별도 기록한다.
