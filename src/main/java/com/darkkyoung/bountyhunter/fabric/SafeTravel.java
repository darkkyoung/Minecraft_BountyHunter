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

/** Only an already loaded landing with standing room and a walkable exit is a sale. */
final class SafeTravel {
    private SafeTravel() {}

    static boolean move(ServerPlayer player) {
        if (player.isPassenger() || player.isVehicle() || player.isSleeping() || player.isFallFlying()) return false;
        var level = player.level();
        var random = level.getRandom();
        for (int i = 0; i < 80; i++) {
            int dx = random.nextInt(193) - 96, dz = random.nextInt(193) - 96;
            int r2 = dx * dx + dz * dz;
            if (r2 < 16 * 16 || r2 > 96 * 96) continue;
            int x = player.getBlockX() + dx, z = player.getBlockZ() + dz;
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || (x & 15) < 2 || (x & 15) > 13 || (z & 15) < 2 || (z & 15) > 13) continue;
            boolean nether = level.dimension().equals(Level.NETHER);
            int top = nether ? 124 : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
            int bottom = nether ? Math.max(8, level.getMinY() + 1) : top;
            for (int y = top; y >= bottom; y--) {
                var pos = new BlockPos(x, y, z);
                if (!safe(player, pos)) continue;
                if (!player.teleportTo(level, x + 0.5, y, z + 0.5, Set.of(), player.getYRot(), player.getXRot(), false))
                    return false;
                player.setDeltaMovement(Vec3.ZERO);
                player.resetFallDistance();
                return true;
            }
        }
        return false;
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
