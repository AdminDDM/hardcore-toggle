package io.github.rolano.hardcoretoggle.mixin;

import java.util.Arrays;
import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Mutable
    @Accessor(value = "field_1839", remap = false)
    abstract void hardcoreToggle$keys(KeyMapping[] keys);

    @Inject(method = "method_1636()V", at = @At("HEAD"), remap = false)
    private void hardcoreToggle$register(CallbackInfo ci) {
        KeyMapping[] keys = ((Options) (Object) this).keyMappings;
        KeyMapping key = HardcoreToggle.key();
        for (KeyMapping entry : keys) if (entry == key) return;
        KeyMapping[] expanded = Arrays.copyOf(keys, keys.length + 1);
        expanded[keys.length] = key;
        hardcoreToggle$keys(expanded);
    }
}
