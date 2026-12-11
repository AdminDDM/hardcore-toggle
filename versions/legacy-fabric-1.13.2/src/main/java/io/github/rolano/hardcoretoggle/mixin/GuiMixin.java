package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.world.level.LevelProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
abstract class GuiMixin {
    @Redirect(method = "method_18371()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_100;method_235()Z"), require = 1, remap = false)
    private boolean hardcoreToggle$heartStyle(LevelProperties level) {
        return level.isHardcore() ^ HardcoreToggle.flipped();
    }
}
