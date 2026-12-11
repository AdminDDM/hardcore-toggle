package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Redirect(method = "method_1760", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_5217;method_152()Z"), require = 1, remap = false)
    private boolean hardcoreToggle$heartStyle(LevelData level) {
        return level.isHardcore() ^ HardcoreToggle.flipped();
    }
}
