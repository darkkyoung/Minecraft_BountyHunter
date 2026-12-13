package com.darkkyoung.bountyhunter.fabric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
    static final int RADIUS = 96;
    private static final int CELLS_PER_TICK = 8192;
    private record Section(int x, int y, int z, int distance) {}
    private final ServerLevel level;
    private final BlockPos origin;
    private final Predicate<BlockState> matches;
    private final List<Section> order;
    private int best = RADIUS * RADIUS + 1;
    private BlockPos nearest;
    private int next, cell;

    DirectionSearch(ServerLevel level, BlockPos origin, Item item) {
        this.level = level;
        this.origin = origin.immutable();
        matches = state -> !state.isAir() && (state.getBlock().asItem() == item || sourceBlock(item, state));
        var areas = new ArrayList<Section>();
        for (int x = (origin.getX() - RADIUS) >> 4; x <= (origin.getX() + RADIUS) >> 4; x++) {
            for (int z = (origin.getZ() - RADIUS) >> 4; z <= (origin.getZ() + RADIUS) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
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
                    int d = distanceToSection(origin.getX(), x) + distanceToSection(origin.getY(), y) + distanceToSection(origin.getZ(), z);
                    if (d < best && chunk.getSection(i).maybeHas(matches)) areas.add(new Section(x, y, z, d));
                }
            }
        }
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(origin).inflate(RADIUS),
                entry -> entry.isAlive() && entry.getItem().is(item))) consider(drop.blockPosition());
        order = areas.stream().sorted(Comparator.comparingInt(Section::distance)).toList();
    }

    ServerLevel level() { return level; }
    BlockPos result() { return nearest; }

    boolean step() {
        int budget = CELLS_PER_TICK;
        var pos = new BlockPos.MutableBlockPos();
        while (next < order.size() && budget > 0) {
            var area = order.get(next);
            if (area.distance() >= best) return true;
            var chunk = level.getChunkSource().getChunkNow(area.x(), area.z());
            if (chunk == null) { next++; cell = 0; continue; }
            var section = chunk.getSection(chunk.getSectionIndexFromSectionY(area.y()));
            while (cell < 4096 && budget-- > 0) {
                int x = cell & 15, z = (cell >> 4) & 15, y = cell++ >> 8;
                if (matches.test(section.getBlockState(x, y, z))) {
                    pos.set((area.x() << 4) + x, (area.y() << 4) + y, (area.z() << 4) + z);
                    consider(pos);
                }
            }
            if (cell == 4096) { next++; cell = 0; }
        }
        return next == order.size();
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
