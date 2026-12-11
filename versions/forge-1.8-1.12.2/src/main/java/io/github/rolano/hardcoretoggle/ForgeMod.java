package io.github.rolano.hardcoretoggle;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid="hardcore_toggle",name="Hardcore Toggle",version="1.0",clientSideOnly=true,
    acceptableRemoteVersions="*",acceptedMinecraftVersions="[1.8,1.13)")
public final class ForgeMod {
    @Mod.EventHandler public void initialize(FMLInitializationEvent event) {
        if (!event.getSide().isClient()) return;
        Toggle.initialize(0);
        Object fml = FMLCommonHandler.instance().bus();
        FMLCommonHandler.instance().bus().register(this);
        if (fml != MinecraftForge.EVENT_BUS) MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Toggle.tick();
    }
}
