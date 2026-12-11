package io.github.rolano.hardcoretoggle.mixin;

import java.util.Arrays;
import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
abstract class OptionsMixin {
    @Inject(method = "method_865()V", at = @At("HEAD"), remap = false)
    private void hardcoreToggle$register(CallbackInfo ci) {
        GameOptions options = (GameOptions) (Object) this;
        KeyBinding[] keys = options.allKeys;
        KeyBinding key = HardcoreToggle.key();
        for (KeyBinding entry : keys) if (entry == key) return;
        KeyBinding[] expanded = Arrays.copyOf(keys, keys.length + 1);
        expanded[keys.length] = key;
        options.allKeys = expanded;
    }
}
