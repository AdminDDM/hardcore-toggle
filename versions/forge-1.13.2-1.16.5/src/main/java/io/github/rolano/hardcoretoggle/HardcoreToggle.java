package io.github.rolano.hardcoretoggle;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.commons.lang3.tuple.Pair;

@Mod("hardcore_toggle")
public final class HardcoreToggle {
    public HardcoreToggle() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> "1.0", (version, network) -> true));
        if (FMLEnvironment.dist == Dist.CLIENT) HardcoreClient.install();
    }
}
