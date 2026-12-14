# 현상금 도감 장부 스프라이트

## Alpha 18 도감 머리말과 행운 상자

- [frontier_guide_header.png](../src/main/resources/assets/bountyhunter/textures/gui/sprites/frontier_guide_header.png)는 AI 일러스트의 중앙 파노라마만 540×46 PNG로 크롭했다. 도감 머리말은 테두리 포함 27 GUI 픽셀이며 창 높이에 따라 늘어나지 않는다. 왼쪽은 텍스트가 읽히도록 어둡고, 오른쪽은 황야와 서부 마을이 보인다. 슬롯·검색·스크롤은 일러스트와 분리한다.
- [lucky_question.png](../src/main/resources/assets/bountyhunter/textures/gui/sprites/lucky_question.png)는 상점 네 번째 줄의 16×16 RGBA 픽셀 아이콘이다. 대각선 무지개 그라데이션과 가운데의 굵은 크림색 물음표를 사용한다.
- [도감](screens/alpha18-guide.webp) · [상점](screens/alpha18-shop.webp) · [룰렛](screens/alpha18-roulette.webp)은 Alpha 18 Fabric 실구동 캡처다.

배너 밑그림 프롬프트:

> A shallow Western game UI title strip, tightly composed for a 10:1 center crop. Refined sepia woodcut etched in restrained antique gold, a low line of desert mesas and frontier storefronts on the right, quietly fading to near-black warm umber on the left for a title. No text, emblems, borders or grunge.

## 2026-12-14 · Alpha 17 멀티 대기방과 단일 수집

시작 화면과 게임 방법은 각각 `frontier_scene_0`과 `frontier_scene_1`을 사용한다. AI로 만든 황야와 현상금 거래 장면을 화면 왼쪽과 아래쪽에서 검정으로 점차 어둡게 한다. 문구, 키 이름, 가격은 게임에서 별도로 그린다. 도감의 상점·편집 버튼을 제거했다.

## Alpha 14 아트

게임 GUI 스프라이트 경로에 새로 생성한 두 그림을 560px 폭의 PNG로 패키징한다. frontier_ledger는 가죽 장부와 황야의 기수, frontier_shop은 줄무늬 차양의 서부 잡화점과 청록색 진열대를 담는다. 글자와 가격, 상품 및 목표 아이콘은 실행 중에 표시한다. 장부 검색과 티어 편집, 상점 구매는 같은 가죽·황동 버튼을 사용한다.

[field_journal.png](../src/main/resources/assets/bountyhunter/textures/gui/sprites/field_journal.png)는 AI로 생성한 원본에서 투명 여백을 정리하고 최근접 보간으로 줄인 20×20 PNG다. 단축바 옆에 표시한다. 패널, 텍스트, 아이템, 티어 상태와 버튼은 게임의 GUI가 그리므로 해상도와 조작이 이 이미지에 의존하지 않는다.

생성 프롬프트:

> Use case: stylized-concept. Asset type: a single tiny decorative game GUI sprite for a Minecraft-style bounty catalog header. Centered isolated antique gold-stamped dark chestnut field journal, bound with a narrow rust red strap and one subdued golden coin seal. Orthographic front three-quarter, coarse crisp 16-bit pixel art, simple bold silhouette readable at 24 pixels, dark umber outlines, flat colors, limited palette. Subject occupies most of frame with padding all around. Transparent background, no shadow outside the silhouette, no text, no numbers, no interface, no additional objects.


Alpha 14 Fabric 테스트 서버에 접속한 클라이언트의 실제 화면이다. 대기 중에는 상점이 비활성화된다.

[도감](screens/frontier-guide-alpha14.webp) · [상점](screens/frontier-shop-alpha14.webp) · [나침반](screens/frontier-compass-alpha14.webp) · [교체 결과](screens/frontier-refresh-alpha14.webp)
