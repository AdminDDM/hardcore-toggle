package io.github.rolano.hardcoretoggle;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("HardcoreToggleCore")
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("io.github.rolano.hardcoretoggle.")
public final class ForgeCore implements IFMLLoadingPlugin {
    @Override public String[] getASMTransformerClass() { return new String[]{HeartTransformer.class.getName()}; }
    @Override public String getModContainerClass() { return null; }
    @Override public String getSetupClass() { return null; }
    @Override public void injectData(Map<String,Object> data) {}
    @Override public String getAccessTransformerClass() { return null; }
}
