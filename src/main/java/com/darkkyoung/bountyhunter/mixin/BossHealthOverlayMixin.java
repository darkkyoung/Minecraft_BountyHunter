package com.darkkyoung.bountyhunter.mixin;

import com.darkkyoung.bountyhunter.client.BountyClient;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
    @WrapMethod(method = "extractRenderState")
    private void bountyhunter$belowBoard(GuiGraphicsExtractor graphics, Operation<Void> original) {
        int offset = BountyClient.bossBarOffset(graphics);
        if (offset == 0) {
            original.call(graphics);
            return;
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(0, offset);
            original.call(graphics);
        } finally {
            pose.popMatrix();
        }
    }
}
