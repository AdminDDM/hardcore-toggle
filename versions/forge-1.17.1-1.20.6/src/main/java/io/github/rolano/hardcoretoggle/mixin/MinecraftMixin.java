package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(remap = false, method = "tick", at = @At("TAIL"))
    private void hardcoreToggle$tick(CallbackInfo ci) {
        HardcoreToggle.onTick((Minecraft)(Object)this);
    }
}
