package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.Tracking;
import com.darkkyoung.bountyhunter.mixin.DisplayAccess;
import com.darkkyoung.bountyhunter.mixin.ItemDisplayAccess;
import com.mojang.math.Transformation;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import org.joml.Vector3f;

final class TrackingCompass {
    private static final int ENTITY_ID = Integer.MIN_VALUE + 3412;
    private static Tracking target;
    private static int remaining;
    private static ClientLevel level;
    private static Display.ItemDisplay compass;

    private TrackingCompass() {}

    static void start(Tracking packet) {
        clear();
        target = packet;
        remaining = Tracking.TICKS;
    }

    static void clear() {
        if (level != null && compass != null && level.getEntity(ENTITY_ID) == compass)
            level.removeEntity(ENTITY_ID, Entity.RemovalReason.DISCARDED);
        compass = null;
        target = null;
        level = null;
        remaining = 0;
    }

    static void tick(Minecraft client) {
        if (target == null) return;
        var board = BountyClient.snapshot();
        if (client.level == null || client.player == null || board == null || !target.match().equals(board.matchId())
                || !target.dimension().equals(client.level.dimension().identifier().toString())
                || !client.player.isAlive() || remaining-- <= 0) { clear(); return; }
        if (compass == null) {
            level = client.level;
            var display = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
            display.setId(ENTITY_ID);
            var stack = new ItemStack(Items.COMPASS);
            stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(
                    Optional.of(new GlobalPos(level.dimension(), target.position())), false));
            var item = (ItemDisplayAccess) display;
            item.bountyhunter$setItemStack(stack);
            item.bountyhunter$setItemTransform(ItemDisplayContext.FIXED);
            var access = (DisplayAccess) display;
            access.bountyhunter$billboard(Display.BillboardConstraints.CENTER);
            access.bountyhunter$brightness(new Brightness(15, 15));
            access.bountyhunter$transform(new Transformation(null, null, new Vector3f(0.24f), null));
            aim(client, display);
            compass = display;
            level.addEntity(compass);
            // Render immediately instead of waiting for the first client entity tick.
            compass.tick();
        } else {
            aim(client, compass);
        }
    }

    private static void aim(Minecraft client, Display.ItemDisplay display) {
        var camera = client.gameRenderer.mainCamera();
        var p = camera.position();
        // The view quaternion's local forward is -Z; use the actual camera direction for depth.
        var ahead = camera.forwardVector();
        var down = new Vector3f(0, -0.26f, 0).rotate(camera.rotation());
        display.snapTo(p.x + ahead.x() * 1.05 + down.x, p.y + ahead.y() * 1.05 + down.y,
                p.z + ahead.z() * 1.05 + down.z, camera.yRot(), 0);
    }

    static boolean visible() {
        return compass != null && level != null && level.getEntity(ENTITY_ID) == compass
                && compass.itemRenderState() != null && compass.renderState() != null;
    }

    static void label(Minecraft client, GuiGraphicsExtractor g) {
        if (target == null || compass == null || client.player == null) return;
        var camera = client.gameRenderer.mainCamera();
        var pos = Vec3.atCenterOf(target.position()).subtract(camera.position());
        float yaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-pos.x, pos.z)) - camera.yRot());
        String horizontal = Math.abs(yaw) > 145 ? "뒤쪽" : yaw > 16 ? "오른쪽" : yaw < -16 ? "왼쪽" : "정면";
        String vertical = pos.y > Math.max(2, pos.horizontalDistance() * 0.24) ? " ↑"
                : pos.y < -Math.max(2, pos.horizontalDistance() * 0.24) ? " ↓" : "";
        String label = horizontal + vertical + " · " + ((remaining + 19) / 20) + "초";
        // Keep the needle unobscured and the caption clear of the centered purchase receipt.
        int w = client.font.width(label);
        int x = Math.min(g.guiWidth() - w - 6, g.guiWidth() / 2 + Math.max(36, g.guiHeight() / 8));
        int y = g.guiHeight() / 2 + g.guiHeight() / 6 - 4;
        g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xD02A1910);
        g.fill(x - 4, y - 3, x - 3, y + 11, 0xFFF2BD67);
        g.text(client.font, label, x, y, 0xFFFCE295, true);
    }
}
