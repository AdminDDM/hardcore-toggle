package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
abstract class ClientMixin {
    @Inject(method = "method_2954()V", at = @At("TAIL"), remap = false)
    private void hardcoreToggle$tick(CallbackInfo ci) {
        HardcoreToggle.tick((MinecraftClient) (Object) this);
    }
}
