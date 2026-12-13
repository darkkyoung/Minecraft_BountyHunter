# 서부극 수배지 HUD

게임 HUD의 수배 전단은 ChatGPT 내장 이미지 생성으로 만든 가로형 픽셀 양피지다. 요청한 그림은 글자나 UI가 없는 서부극의 빈 황갈색 수배지로, 테두리의 종이 마모와 구석의 붉은 밀랍 도장만 남긴 앞면 텍스처다. 150×54 PNG로 축소해 `src/main/resources/assets/bountyhunter/textures/gui/sprites/wanted_parchment.png`에 넣었다. 아이템 이름, 드로잉, 가격, 상태 및 등급 색상은 GUI에서 별도로 읽어 렌더링한다.

도감은 바닐라 인벤토리 기반을 유지한다. 같은 티어 색을 도감에서 슬롯 테두리, 탭과 툴팁에 사용하되 어두운 배경과 밝은 배경에 맞춰 명도를 달리한다. 제출 연출의 초록색 채움과 날아가는 종이는 서버 확인 패킷에만 반응한다.

[실제 HUD 및 개인 순위](screens/wanted-hud-alpha11.webp) · [도감 스크롤](screens/field-guide-alpha11.webp) · [제출 직후 초록 표시](screens/submission-confirmed-alpha11.webp) · [이전 전단 비행](screens/submission-paper-flight-alpha11.webp). 자동화된 26.4 Fabric 클라이언트의 테스트 월드 화면이다.
