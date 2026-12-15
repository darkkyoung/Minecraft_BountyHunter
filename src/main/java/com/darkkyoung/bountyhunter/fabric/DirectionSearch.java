package com.darkkyoung.bountyhunter.fabric;

import java.util.PriorityQueue;
import java.util.Comparator;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Incremental read-only search. It never generates or force-loads a chunk. */
final class DirectionSearch {
    static final int RADIUS = 1000;
    private static final int CELLS_PER_TICK = 8192;
    // A shared round-robin search is already limited to one player per server tick.
    // Yield between chunk probes or 128-cell batches rather than monopolizing that tick.
    private static final long SLICE_NANOS = 2_000_000L;
    private record Section(int x, int y, int z, int distance) {}
    private final ServerLevel level;
    private final BlockPos origin;
    private final Predicate<BlockState> matches;
    private final Item item;
    private final PriorityQueue<Section> order = new PriorityQueue<>(Comparator.comparingInt(Section::distance));
    private int ring, edge;
    private int best = RADIUS * RADIUS + 1;
    private BlockPos nearest;
    private int cell;

    DirectionSearch(ServerLevel level, BlockPos origin, Item item) {
        this.level = level;
        this.origin = origin.immutable();
        matches = state -> !state.isAir() && (state.getBlock().asItem() == item || sourceBlock(item, state));
        this.item = item;
    }

    ServerLevel level() { return level; }
    BlockPos result() { return nearest; }

    // Walk concentric square rings. The next ring starts at least 16 * completedRing + 1 blocks away.
    boolean step() {
        int budget = CELLS_PER_TICK, probes = 512, loaded = 32;
        var pos = new BlockPos.MutableBlockPos();
        long started = System.nanoTime();
        boolean progressed = false;
        while (budget > 0) {
            if (progressed && System.nanoTime() - started >= SLICE_NANOS) return false;
            progressed = true;
            if (order.isEmpty()) {
                if (ring > 0 && ((ring - 1) * 16 + 1) * ((ring - 1) * 16 + 1) >= best) return true;
                if (probes-- == 0 || loaded == 0) return false;
                int dx = 0, dz = 0;
                if (ring > 0) {
                    int side = edge / (2 * ring), offset = edge % (2 * ring) - ring;
                    dx = switch (side) { case 0 -> offset; case 1 -> ring; case 2 -> -offset; default -> -ring; };
                    dz = switch (side) { case 0 -> -ring; case 1 -> offset; case 2 -> ring; default -> -offset; };
                }
                if (++edge >= 8 * ring) { ring++; edge = 0; }
                if (inspect((origin.getX() >> 4) + dx, (origin.getZ() >> 4) + dz)) loaded--;
                continue;
            }
            var area = order.peek();
            var chunk = level.getChunkSource().getChunkNow(area.x(), area.z());
            if (area.distance() >= best || chunk == null) { order.remove(); cell = 0; continue; }
            var section = chunk.getSection(chunk.getSectionIndexFromSectionY(area.y()));
            while (cell < 4096 && budget > 0) {
                int end = Math.min(4096, cell + Math.min(128, budget));
                budget -= end - cell;
                while (cell < end) {
                    int x = cell & 15, z = (cell >> 4) & 15, y = cell++ >> 8;
                    if (matches.test(section.getBlockState(x, y, z))) {
                        pos.set((area.x() << 4) + x, (area.y() << 4) + y, (area.z() << 4) + z);
                        consider(pos);
                    }
                }
                if (cell < 4096 && System.nanoTime() - started >= SLICE_NANOS) return false;
            }
            if (cell == 4096) { order.remove(); cell = 0; }
        }
        return false;
    }

    private boolean inspect(int x, int z) {
        int horizontal = distanceToSection(origin.getX(), x) + distanceToSection(origin.getZ(), z);
        if (horizontal >= best) return false;
        var chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null) return false;
        var bounds = new AABB(x << 4, level.getMinY(), z << 4, (x << 4) + 16, level.getMaxY() + 1, (z << 4) + 16);
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, bounds,
                entry -> entry.isAlive() && entry.getItem().is(item))) consider(drop.blockPosition());
        for (var entry : chunk.getBlockEntities().entrySet()) {
            var entity = entry.getValue();
            if (!(entity instanceof Container inventory) || entity.isRemoved()
                    || (entity instanceof RandomizableContainerBlockEntity random && random.getLootTable() != null)
                    || !isCloser(entry.getKey())) continue;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(item)) { consider(entry.getKey()); break; }
            }
        }
        for (int i = 0; i < chunk.getSections().length; i++) {
            int y = chunk.getSectionYFromSectionIndex(i);
            int distance = horizontal + distanceToSection(origin.getY(), y);
            if (distance < best && chunk.getSection(i).maybeHas(matches)) order.add(new Section(x, y, z, distance));
        }
        return true;
    }

    private boolean isCloser(BlockPos pos) {
        return pos.distSqr(origin) < best;
    }

    private void consider(BlockPos pos) {
        if (isCloser(pos)) { best = (int) pos.distSqr(origin); nearest = pos.immutable(); }
    }

    private static int distanceToSection(int coord, int section) {
        int lo = section << 4;
        int delta = coord < lo ? lo - coord : Math.max(0, coord - lo - 15);
        return delta * delta;
    }

    private static boolean sourceBlock(Item item, BlockState state) {
        if (item == Items.RAW_COPPER) return state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE);
        if (item == Items.RAW_IRON) return state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE);
        if (item == Items.RAW_GOLD) return state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE);
        if (item == Items.COAL) return state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE);
        if (item == Items.DIAMOND) return state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE);
        if (item == Items.EMERALD) return state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE);
        if (item == Items.REDSTONE) return state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE);
        if (item == Items.LAPIS_LAZULI) return state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE);
        if (item == Items.QUARTZ) return state.is(Blocks.NETHER_QUARTZ_ORE);
        return item == Items.GOLD_NUGGET && state.is(Blocks.NETHER_GOLD_ORE);
    }
}
