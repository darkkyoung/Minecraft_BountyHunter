package com.darkkyoung.bountyhunter.mixin;

import java.util.BitSet;
import java.util.List;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ToastManager.class)
public interface ToastManagerAccess {
    @Accessor("visibleToasts")
    List<?> bountyhunter$visibleToasts();

    @Accessor("occupiedSlots")
    BitSet bountyhunter$occupiedSlots();
}
