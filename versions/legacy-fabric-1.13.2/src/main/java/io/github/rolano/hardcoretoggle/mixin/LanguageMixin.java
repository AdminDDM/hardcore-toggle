package io.github.rolano.hardcoretoggle.mixin;

import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(I18n.class)
abstract class LanguageMixin {
    @Inject(method = "method_5934(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true, remap = false)
    private static void hardcoreToggle$translate(String key, Object[] args, CallbackInfoReturnable<String> result) {
        if ("key.hardcore_toggle.toggle".equals(key) && key.equals(result.getReturnValue())) {
            result.setReturnValue("Toggle Hardcore Hearts");
        }
    }
}
