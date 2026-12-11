package io.github.rolano.hardcoretoggle;

import com.google.common.net.HostAndPort;
import java.util.Locale;
import java.util.Objects;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

public final class HardcoreToggle {
    private static final HeartPreferences preferences = new HeartPreferences(FabricLoader.getInstance().getConfigDir().resolve("hardcore-toggle.properties"));
    private static final KeyMapping key = new KeyMapping("key.hardcore_toggle.toggle", -1, "key.categories.misc");
    private static String scope;
    private static boolean flipped;
    private static boolean held;

    public static KeyMapping key() { return key; }

    public static void tick(Minecraft client) {
        String next = scopeOf(client);
        if (!Objects.equals(scope, next)) {
            scope = next;
            flipped = scope != null && preferences.isFlipped(scope);
        }
        boolean pressed = key.consumeClick();
        while (key.consumeClick()) {
        }
        if (pressed && !held && scope != null && client.screen == null && client.player != null) {
            flipped = preferences.toggle(scope);
        }
        held = key.isDown();
    }

    private static String scopeOf(Minecraft client) {
        if (client.level == null) return null;
        IntegratedServer server = client.getSingleplayerServer();
        if (server != null) return "world:" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        ServerData data = client.getCurrentServer();
        if (data == null || data.ip == null) return null;
        try {
            HostAndPort address = HostAndPort.fromString(data.ip.trim()).withDefaultPort(25565);
            String host = address.getHost();
            if (host.isEmpty()) return null;
            return "server:[" + host.toLowerCase(Locale.ROOT) + "]:" + address.getPort();
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static boolean flipped() { return flipped; }
}
