package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;
import java.io.File;
import java.util.Arrays;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow
    public KeyMapping[] keyMappings;

    @Shadow
    public abstract File getFile();

    @Unique
    private boolean hardcoreToggle$registered;

    @Inject(method = "load()V", at = @At("HEAD"), remap = false)
    private void hardcoreToggle$registerKey(CallbackInfo info) {
        if (hardcoreToggle$registered) {
            return;
        }
        KeyMapping key = HardcoreToggle.createKey(getFile().getAbsoluteFile().getParentFile());
        keyMappings = Arrays.copyOf(keyMappings, keyMappings.length + 1);
        keyMappings[keyMappings.length - 1] = key;
        hardcoreToggle$registered = true;
    }
}
