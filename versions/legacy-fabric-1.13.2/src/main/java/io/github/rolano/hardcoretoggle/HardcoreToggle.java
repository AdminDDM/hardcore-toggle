package io.github.rolano.hardcoretoggle;

import com.google.common.net.HostAndPort;
import java.util.Locale;
import java.util.Objects;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.server.integrated.IntegratedServer;

public final class HardcoreToggle {
    private static final HeartPreferences preferences = new HeartPreferences(FabricLoader.getInstance().getConfigDir().resolve("hardcore-toggle.properties"));
    private static final KeyBinding key = new KeyBinding("key.hardcore_toggle.toggle", -1, "key.categories.misc");
    private static String scope;
    private static boolean flipped;
    private static boolean held;

    public static KeyBinding key() { return key; }

    public static void tick(MinecraftClient client) {
        String next = scopeOf(client);
        if (!Objects.equals(scope, next)) {
            scope = next;
            flipped = scope != null && preferences.isFlipped(scope);
        }
        boolean pressed = key.wasPressed();
        while (key.wasPressed()) {
        }
        if (pressed && !held && scope != null && client.currentScreen == null && client.player != null) {
            flipped = preferences.toggle(scope);
        }
        held = key.isPressed();
    }

    private static String scopeOf(MinecraftClient client) {
        if (client.world == null) return null;
        IntegratedServer server = client.getServer();
        if (server != null) return "world:" + server.getLevelName();
        ServerInfo data = client.getCurrentServerEntry();
        if (data == null || data.address == null) return null;
        try {
            HostAndPort address = HostAndPort.fromString(data.address.trim()).withDefaultPort(25565);
            String host = address.getHost();
            if (host.isEmpty()) return null;
            return "server:[" + host.toLowerCase(Locale.ROOT) + "]:" + address.getPort();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static boolean flipped() { return flipped; }
}
