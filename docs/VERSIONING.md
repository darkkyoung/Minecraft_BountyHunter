# 버전 정책

- 초기 기술 목표는 BedDefense 기준 MC Java 26.3/Fabric/Java 25. 실제 의존성과 사용자 환경을 Phase 1에서 확인 후 확정한다. 버전 미지원 시 실패 이유 기록, 임의로 다른 MC 버전의 JAR를 설치하지 않는다.
- 모드 버전은 SemVer prerelease(예: 0.1.0-alpha.1+<MC>, 예시), 런처 버전은 별도 관리. 빌드 identity는 full commit + buildNumber + immutable release tag.
- main은 검증한 단일 MC 계열 개발선. 다른 버전은 별도 mc/<version> 브랜치 및 독립 CI/실기기 검증.
- PR은 CI만 수행하고 공개 개발 릴리스를 게시하지 않는다. main의 통과한 빌드만 공개 dev prerelease로 게시. stable은 별도 사용자 승인.
