package io.github.rolano.hardcoretoggle;

import com.google.common.net.HostAndPort;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import SERVERDATACLASS;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.EVENTPACKAGE.TickEvent;
STORAGEIMPORT
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

public final class HardcoreClient {
    private static final HeartPreferences preferences = new HeartPreferences(FMLPaths.CONFIGDIR.get().resolve("hardcore-toggle.properties"));
    private static final KeyBinding key = new KeyBinding("key.hardcore_toggle.toggle", -1, "key.categories.misc");
    private static String scope;
    private static boolean flipped;
    private static boolean held;

    static void install() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(HardcoreClient::setup);
        MinecraftForge.EVENT_BUS.addListener(HardcoreClient::tick);
    }

    private static void setup(FMLClientSetupEvent event) {
        ClientRegistry.registerKeyBinding(key);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.func_71410_x();
        String next = scopeOf(client);
        if (!Objects.equals(scope, next)) {
            scope = next;
            flipped = scope != null && preferences.isFlipped(scope);
        }
        boolean pressed = key.func_151468_f();
        while (key.func_151468_f()) {
        }
        if (pressed && !held && scope != null && client.field_71462_r == null && client.field_71439_g != null) {
            flipped = preferences.toggle(scope);
        }
        held = key.func_151470_d();
    }

    private static String scopeOf(Minecraft client) {
        if (client.field_71441_e == null) return null;
        IntegratedServer server = client.func_71401_C();
        if (server != null) return "world:" + WORLDFOLDER;
        ServerData data = client.func_147104_D();
        if (data == null || data.field_78845_b == null) return null;
        try {
            HostAndPort address = HostAndPort.fromString(data.field_78845_b.trim()).withDefaultPort(25565);
            String host = address.getHost();
            if (host.isEmpty()) return null;
            return "server:[" + host.toLowerCase(Locale.ROOT) + "]:" + address.getPort();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static boolean heartStyle(boolean hardcore) {
        return hardcore ^ flipped;
    }
}
