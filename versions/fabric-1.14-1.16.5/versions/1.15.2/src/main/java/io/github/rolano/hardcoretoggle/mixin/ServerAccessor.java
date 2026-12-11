package io.github.rolano.hardcoretoggle.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftServer.class)
public interface ServerAccessor {
    @Accessor(value = "field_4565", remap = false)
    String hardcoreToggle$folder();
}
