package io.github.rolano.hardcoretoggle.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLanguage.class)
abstract class LanguageMixin {
    @Inject(method = "method_4679(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, remap = false)
    private void hardcoreToggle$label(String key, CallbackInfoReturnable<String> ci) {
        if ("key.hardcore_toggle.toggle".equals(key)) ci.setReturnValue("Toggle Hardcore Hearts");
    }
}
