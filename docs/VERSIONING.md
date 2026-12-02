# 버전 정책

- Phase 1 고정: MC Java 26.3, Java 25, Loader 0.19.5, API 0.163.0+26.3, Loom 1.18.4(고정 릴리스), Gradle 9.7.1, .NET 10 win-x64. 사용자 PC는 별도 검증한다. 버전 미지원 시 실패 이유 기록, 임의로 다른 MC 버전의 JAR를 설치하지 않는다.
- 모드 버전은 SemVer prerelease(예: 0.1.0-alpha.1+<MC>, 예시), 런처 버전은 별도 관리. 빌드 identity는 full commit + buildNumber + immutable release tag.
- main은 검증한 단일 MC 계열 개발선. 다른 버전은 별도 mc/<version> 브랜치 및 독립 CI/실기기 검증.
- PR은 CI만 수행하고 공개 개발 릴리스를 게시하지 않는다. main의 통과한 빌드만 공개 dev prerelease로 게시. stable은 별도 사용자 승인.
