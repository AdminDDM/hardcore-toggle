package io.github.rolano.hardcoretoggle.mixin;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLanguage.class)
abstract class ClientLanguageMixin {
    @Shadow(remap = false) @Final @Mutable private Map<String, String> storage;

    @Inject(remap = false, method = "<init>", at = @At("RETURN"))
    private void hardcoreToggle$label(CallbackInfo ci) {
        String key = "key.hardcore_toggle.toggle";
        if (!storage.containsKey(key)) {
            Map<String, String> translations = new HashMap<>(storage);
            translations.put(key, "Toggle Hardcore Hearts");
            storage = Map.copyOf(translations);
        }
    }
}
