package com.darkkyoung.bountyhunter.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

public record Catalog(List<Entry> entries) {
    public record Entry(String itemId, String tier, int quantity, long reward, int weight) {
        public Entry {
            if (itemId == null || !itemId.matches("minecraft:[a-z0-9_./-]{1,80}")
                    || tier == null || !tier.matches("[A-F]")
                    || quantity < 1 || quantity > 64 || reward < 1 || weight < 1)
                throw new IllegalArgumentException("Invalid bounty entry: " + itemId);
        }
    }

    public Catalog {
        entries = List.copyOf(entries);
        if (entries.size() < Board.SLOT_COUNT + 1)
            throw new IllegalArgumentException("Need three distinct slots and an immediately different replacement");
        Set<String> ids = new HashSet<>();
        int total = 0;
        for (Entry entry : entries) {
            if (!ids.add(entry.itemId())) throw new IllegalArgumentException("Duplicate item: " + entry.itemId());
            total = Math.addExact(total, entry.weight());
        }
    }

    Entry draw(Set<String> excluded, RandomGenerator random) {
        int total = 0;
        for (Entry entry : entries) if (!excluded.contains(entry.itemId())) total += entry.weight();
        if (total == 0) throw new IllegalStateException("No eligible replacement");
        int ticket = random.nextInt(total);
        for (Entry entry : entries) {
            if (!excluded.contains(entry.itemId()) && (ticket -= entry.weight()) < 0) return entry;
        }
        throw new IllegalStateException("Invalid draw");
    }
}
