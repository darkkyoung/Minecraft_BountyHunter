package com.darkkyoung.bountyhunter.core;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.Set;
import java.util.random.RandomGenerator;

public record Catalog(List<Entry> entries, Map<String, Range> ranges) {
    public record Range(int maximum, String condition) {}
    public Catalog(List<Entry> entries) { this(entries, Map.of()); }
    public Catalog withTiers(Map<String,String> overrides) {
        if (overrides.isEmpty()) return this;
        if (!expanded() || !entries.stream().map(Entry::itemId).collect(java.util.stream.Collectors.toSet()).containsAll(overrides.keySet()))
            throw new IllegalArgumentException("Only active candidate tiers can be edited");
        var changed = new java.util.ArrayList<Entry>();
        var changedRanges = new java.util.HashMap<>(ranges);
        for (var e : entries) {
            String tier = overrides.get(e.itemId());
            if (tier == null) { changed.add(e); continue; }
            int limit = switch (tier) { case "A" -> 1; case "B" -> 4; case "C" -> 16; default -> 64; };
            var range = ranges.get(e.itemId());
            int lo = Math.min(e.quantity(),limit), hi = Math.min(range.maximum(),limit);
            changed.add(new Entry(e.itemId(),tier,lo,(e.weight()==101 ? FullReview.singleReward(tier) : FullReview.reward(tier)),e.weight()));
            changedRanges.put(e.itemId(),new Range(hi,range.condition()));
        }
        return new Catalog(changed,changedRanges);
    }
    public boolean expanded() { return !ranges.isEmpty(); }
    public String condition(Entry e) { return ranges.containsKey(e.itemId()) ? ranges.get(e.itemId()).condition() : "오버월드"; }
    public boolean accepts(Entry base, Entry stored) {
        return base != null && base.itemId().equals(stored.itemId()) && base.tier().equals(stored.tier())
                && base.reward() == stored.reward() && base.weight() == stored.weight()
                && stored.quantity() >= base.quantity()
                && stored.quantity() <= ranges.getOrDefault(base.itemId(), new Range(base.quantity(), "")).maximum();
    }
    private static int tierWeight(String tier) {
        return switch (tier) { case "F" -> 25; case "E" -> 30; case "D" -> 25; case "C" -> 13; case "B" -> 6; case "A" -> 1; default -> 0; };
    }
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
        ranges = Map.copyOf(ranges);
        if (entries.size() < Board.SLOT_COUNT + 1)
            throw new IllegalArgumentException("Need three distinct slots and an immediately different replacement");
        Set<String> ids = new HashSet<>();
        int total = 0;
        for (Entry entry : entries) {
            if (!ids.add(entry.itemId())) throw new IllegalArgumentException("Duplicate item: " + entry.itemId());
            total = Math.addExact(total, entry.weight());
            var range = ranges.get(entry.itemId());
            if (range != null && (range.maximum() < entry.quantity() || range.maximum() > 64))
                throw new IllegalArgumentException("Invalid quantity range: " + entry.itemId());
        }
    }

    Entry draw(Set<String> excluded, RandomGenerator random) { return draw(excluded, random, e -> true); }

    Entry draw(Set<String> excluded, RandomGenerator random, Predicate<Entry> allowed) {
        if (expanded()) {
            var eligible = entries.stream().filter(e -> !excluded.contains(e.itemId()) && allowed.test(e)).toList();
            if (eligible.isEmpty()) throw new IllegalStateException("No eligible replacement");
            var tiers = eligible.stream().map(Entry::tier).distinct().sorted().toList();
            int ticket = random.nextInt(tiers.stream().mapToInt(Catalog::tierWeight).sum());
            String tier = tiers.getFirst();
            for (String t : tiers) { if ((ticket -= tierWeight(t)) < 0) { tier = t; break; } }
            final String selected = tier;
            var pool = eligible.stream().filter(e -> e.tier().equals(selected)).toList();
            var e = pool.get(random.nextInt(pool.size()));
            int max = ranges.getOrDefault(e.itemId(), new Range(e.quantity(), "")).maximum();
            return new Entry(e.itemId(), e.tier(), random.nextInt(e.quantity(), max + 1), e.reward(), e.weight());
        }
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
