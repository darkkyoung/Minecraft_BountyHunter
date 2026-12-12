package com.darkkyoung.bountyhunter.mixin;

import com.darkkyoung.bountyhunter.client.BountyClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftUseMixin {
    // Intercept at the vanilla input boundary, before vanilla emits any use/placement packet.
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void bountyhunter$submitInsteadOfUse(CallbackInfo info) {
        if (BountyClient.claimVanillaUse((Minecraft) (Object) this)) info.cancel();
    }
}
