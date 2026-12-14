package com.darkkyoung.bountyhunter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Independent roulette odds, in per-thousand units. No client-controlled rewards. */
public final class LuckyDraw {
    public static final int WIN_INDEX = 40, STRIP_SIZE = 45, SPIN_TICKS = 90;
    private static final String DIRT = "minecraft:dirt";
    private static final String[] TIERS = {"F","E","D","C","B","A"};
    private static final int[] WEIGHTS = {300,240,130,60,18,2};
    public record Prize(String itemId, String tier) {}
    public record Roll(Prize prize, List<String> strip) {
        public Roll { strip = List.copyOf(strip); }
    }
    private LuckyDraw() {}
    public static Roll draw(Catalog catalog, RandomGenerator random) {
        var pool = catalog.entries().stream().filter(e -> !DIRT.equals(e.itemId())).toList();
        Prize prize = new Prize(DIRT, "X");
        if (random.nextInt(1000) >= 250 && !pool.isEmpty()) {
            int total = 0;
            for (int i=0;i<TIERS.length;i++) {
                final String tier=TIERS[i];
                if (pool.stream().anyMatch(e -> e.tier().equals(tier))) total += WEIGHTS[i];
            }
            int ticket=random.nextInt(total);
            for (int i=0;i<TIERS.length;i++) {
                final String tier=TIERS[i];
                var choices=pool.stream().filter(e -> e.tier().equals(tier)).toList();
                if (!choices.isEmpty() && (ticket -= WEIGHTS[i]) < 0) {
                    prize=new Prize(choices.get(random.nextInt(choices.size())).itemId(), tier);
                    break;
                }
            }
        }
        var strip=new ArrayList<String>(STRIP_SIZE);
        for (int i=0;i<STRIP_SIZE;i++) {
            if (i==WIN_INDEX) strip.add(prize.itemId());
            else if (pool.isEmpty() || random.nextInt(4)==0) strip.add(DIRT);
            else strip.add(pool.get(random.nextInt(pool.size())).itemId());
        }
        return new Roll(prize,strip);
    }
}
