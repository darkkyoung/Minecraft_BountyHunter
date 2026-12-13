package com.darkkyoung.bountyhunter.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccess {
    @Invoker("setTransformation") void bountyhunter$transform(Transformation transform);
    @Invoker("setBillboardConstraints") void bountyhunter$billboard(Display.BillboardConstraints constraints);
    @Invoker("setBrightnessOverride") void bountyhunter$brightness(Brightness brightness);
}
