package io.github.rolano.hardcoretoggle.mixin;

import io.github.rolano.hardcoretoggle.HardcoreToggle;

import net.minecraft.client.gui.Gui;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Redirect(remap = false, method = "renderHearts", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/LevelData;isHardcore()Z"))
    private boolean hardcoreToggle$heartStyle(LevelData level) {
        return level.isHardcore() ^ HardcoreToggle.flipped();
    }
}
