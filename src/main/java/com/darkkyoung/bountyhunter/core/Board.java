package com.darkkyoung.bountyhunter.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

/** Immutable, ordered per-player state. No inventory, network, clock or Minecraft references. */
public record Board(List<Slot> slots, long score) {
    public static final int SLOT_COUNT = 3;

    public record Slot(Catalog.Entry entry, long generation) {}
    public record Submission(String heldItemId, int heldCount, int slot, long generation) {}
    public record Transition(Board board, int consumed) {}

    public Board {
        slots = List.copyOf(slots);
        if (slots.size() != SLOT_COUNT || score < 0
                || slots.stream().anyMatch(slot -> slot.entry() == null || slot.generation() < 1)
                || slots.stream().map(slot -> slot.entry().itemId()).distinct().count() != SLOT_COUNT)
            throw new IllegalArgumentException("Invalid bounty board");
    }

    public static Board start(Catalog catalog, RandomGenerator random) { return start(catalog, random, e -> true); }

    public static Board start(Catalog catalog, RandomGenerator random, Predicate<Catalog.Entry> allowed) {
        Set<String> ids = new HashSet<>();
        List<Slot> slots = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            var entry = catalog.draw(ids, random, allowed);
            ids.add(entry.itemId());
            slots.add(new Slot(entry, 1));
        }
        return new Board(slots, 0);
    }

    public int indexOf(String itemId) {
        for (int i = 0; i < slots.size(); i++) if (slots.get(i).entry().itemId().equals(itemId)) return i;
        return -1;
    }

    public Optional<Transition> submit(Submission request, Catalog catalog, RandomGenerator random) {
        return submit(request, catalog, random, e -> true);
    }

    public Optional<Transition> submit(Submission request, Catalog catalog, RandomGenerator random, Predicate<Catalog.Entry> allowed) {
        int index = request.slot();
        if (index < 0 || index >= SLOT_COUNT) return Optional.empty();
        Slot old = slots.get(index);
        var entry = old.entry();
        if (old.generation() != request.generation() || !entry.itemId().equals(request.heldItemId())
                || request.heldCount() < entry.quantity() || score > Long.MAX_VALUE - entry.reward()
                || old.generation() == Long.MAX_VALUE) return Optional.empty();

        // Exclude the other two slots AND the just-completed target.
        Set<String> excluded = new HashSet<>();
        for (Slot slot : slots) excluded.add(slot.entry().itemId());
        if (catalog.entries().stream().filter(allowed).noneMatch(e -> !excluded.contains(e.itemId()))) return Optional.empty();
        var nextSlots = new ArrayList<>(slots);
        nextSlots.set(index, new Slot(catalog.draw(excluded, random, allowed), old.generation() + 1));
        return Optional.of(new Transition(new Board(nextSlots, score + entry.reward()), entry.quantity()));
    }
}

