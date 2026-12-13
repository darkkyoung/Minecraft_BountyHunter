package com.darkkyoung.bountyhunter.fabric;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Bounded random travel: generate at most three destination chunks asynchronously. */
final class SafeTravel {
    static final int RADIUS = 2000, MIN_DISTANCE = 16;
    private SafeTravel() {}

    static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isPassenger() && !player.isVehicle()
                && !player.isSleeping() && !player.isFallFlying();
    }

    static final class Search {
        private final ServerLevel level;
        private final BlockPos origin;
        private java.util.concurrent.CompletableFuture<?> pending;
        private int x, z, attempts, age, pendingAge;
        private BlockPos destination;
        Search(ServerPlayer player) { level = player.level(); origin = player.blockPosition(); }
        BlockPos destination() { return destination; }
        boolean step(ServerPlayer player) {
            if (player.level() != level || !eligible(player)) return true;
            if (++age > 600) return true;
            if (pending != null) {
                if (!pending.isDone()) {
                    if (++pendingAge < 180) return false;
                    // Do not cancel the shared generation future.
                    pending = null;
                } else {
                    if (!pending.isCompletedExceptionally() && !pending.isCancelled()) {
                        destination = find(player, x, z, origin);
                        if (destination != null) return true;
                    }
                    pending = null;
                }
            }
            var random = level.getRandom();
            while (attempts < 3) {
                boolean sampled = false;
                for (int n = 0; n < 80; n++) {
                    int dx = random.nextInt(RADIUS * 2 + 1) - RADIUS;
                    int dz = random.nextInt(RADIUS * 2 + 1) - RADIUS;
                    if (!within(dx, dz)) continue;
                    x = origin.getX() + dx;
                    z = origin.getZ() + dz;
                    if (!interior(x, z) || !level.getWorldBorder().isWithinBounds(new BlockPos(x, origin.getY(), z))) continue;
                    sampled = true;
                    break;
                }
                if (!sampled) break;
                attempts++;
                if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null) {
                    destination = find(player, x, z, origin);
                    if (destination != null) return true;
                    continue;
                }
                pending = level.getChunkSource().getChunkFuture(x >> 4, z >> 4,
                        net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
                pendingAge = 0;
                return false;
            }
            // If the long-distance samples were water or unsafe, try nearby loaded land.
            for (int i = 0; i < 80; i++) {
                int dx = random.nextInt(193) - 96, dz = random.nextInt(193) - 96;
                if (!within(dx, dz)) continue;
                destination = find(player, origin.getX() + dx, origin.getZ() + dz, origin);
                if (destination != null) return true;
            }
            return true;
        }
    }

    static boolean within(int dx, int dz) {
        long distance = (long) dx * dx + (long) dz * dz;
        return distance >= MIN_DISTANCE * MIN_DISTANCE && distance <= RADIUS * RADIUS;
    }

    private static boolean interior(int x, int z) {
        return (x & 15) >= 2 && (x & 15) <= 13 && (z & 15) >= 2 && (z & 15) <= 13;
    }

    private static BlockPos find(ServerPlayer player, int x, int z, BlockPos origin) {
        var level = player.level();
        if (!interior(x, z)) return null;
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return null;
        boolean nether = level.dimension().equals(Level.NETHER);
        int top = nether ? 124 : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        int bottom = nether ? Math.max(8, level.getMinY() + 1) : top;
        for (int y = top; y >= bottom; y--) {
            var pos = new BlockPos(x, y, z);
            if (pos.distSqr(origin) <= (double) RADIUS * RADIUS && safe(player, pos)) return pos;
        }
        return null;
    }

    static boolean move(ServerPlayer player, BlockPos pos) {
        if (pos == null || !eligible(player) || !safe(player, pos)) return false;
        var level = player.level();
        if (!player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot(), false)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        return true;
    }

    static boolean safe(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        if (!level.isInWorldBounds(pos.below()) || !level.isInWorldBounds(pos.above(2)) || !clear(level, pos)) return false;
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(pos));
        if (!level.getWorldBorder().isWithinBounds(box.inflate(1, 0, 1)) || !level.noCollision(player, box)
                || !level.getEntities(player, box).isEmpty()) return false;
        boolean exit = false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var near = pos.offset(dx, 0, dz);
            if (Math.abs(dx) + Math.abs(dz) == 1 && clear(level, near)) exit = true;
            for (int dy = -1; dy <= 1; dy++) {
                var b = level.getBlockState(near.offset(0, dy, 0));
                if (!b.getFluidState().isEmpty() || b.is(Blocks.MAGMA_BLOCK) || b.is(Blocks.CACTUS)
                        || b.is(Blocks.CAMPFIRE) || b.is(Blocks.SOUL_CAMPFIRE) || b.is(Blocks.FIRE)
                        || b.is(Blocks.SOUL_FIRE) || b.is(Blocks.SWEET_BERRY_BUSH) || b.is(Blocks.POWDER_SNOW)
                        || b.is(Blocks.WITHER_ROSE) || b.is(Blocks.POINTED_DRIPSTONE)) return false;
            }
        }
        return exit;
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        var floor = level.getBlockState(pos.below());
        return floor.isCollisionShapeFullBlock(level, pos.below()) && !(floor.getBlock() instanceof FallingBlock)
                && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()
                && level.getBlockState(pos.above(2)).isAir();
    }
}
