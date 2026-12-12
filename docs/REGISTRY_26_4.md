# Minecraft 26.3 → 26.4 아이템 ID 비교

공식 Java 26.3과 26.4 각각을 별도로 초기화하고 `BuiltInRegistries.ITEM.keySet()`을 비교했다. 다른 모드는 로드하지 않았다. 버전별 바닐라 레지스트리 목록이며 블록 레지스트리 전체, 레시피·드롭 변화나 실제 생존 획득 난이도를 의미하지 않는다.

| 검사 | 결과 |
| --- | ---: |
| 26.3 아이템 ID | 1,658 |
| 26.4 아이템 ID | 1,686 |
| 추가 | 28 |
| 삭제 | 0 |

아래 항목은 추첨 비활성 상태다. 기존 플레이테스트 카탈로그는 그대로 유지한다. 스폰 알처럼 아이템 ID가 있어도 정상적인 생존에서 대상이 될 수 없는 항목은 승인 후보와 구분한다.

- `minecraft:brittle_ice`
- `minecraft:calcite_pillar`
- `minecraft:calcite_slab`
- `minecraft:calcite_stairs`
- `minecraft:calcite_wall`
- `minecraft:chiseled_packed_ice`
- `minecraft:chiseled_soulshale`
- `minecraft:frostbite_spawn_egg`
- `minecraft:ice_ball`
- `minecraft:ice_crystal`
- `minecraft:icicle`
- `minecraft:music_disc_flurry`
- `minecraft:packed_ice_brick_slab`
- `minecraft:packed_ice_brick_stairs`
- `minecraft:packed_ice_brick_wall`
- `minecraft:packed_ice_bricks`
- `minecraft:polished_calcite`
- `minecraft:polished_calcite_brick_slab`
- `minecraft:polished_calcite_brick_stairs`
- `minecraft:polished_calcite_brick_wall`
- `minecraft:polished_calcite_bricks`
- `minecraft:polished_calcite_slab`
- `minecraft:polished_calcite_stairs`
- `minecraft:polished_calcite_wall`
- `minecraft:snow_brick_slab`
- `minecraft:snow_brick_stairs`
- `minecraft:snow_brick_wall`
- `minecraft:snow_bricks`
