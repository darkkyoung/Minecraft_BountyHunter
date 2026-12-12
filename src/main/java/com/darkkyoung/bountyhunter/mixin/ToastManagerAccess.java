package com.darkkyoung.bountyhunter.mixin;

import java.util.BitSet;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ToastManager.class)
public interface ToastManagerAccess {
    @Accessor("occupiedSlots")
    BitSet bountyhunter$occupiedSlots();
}
