package com.darkkyoung.bountyhunter.mixin;

import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager$ToastInstance")
public interface ToastInstanceAccess {
    @Accessor("toast")
    Toast bountyhunter$toast();

    @Accessor("firstSlotIndex")
    int bountyhunter$firstSlot();
}
