package io.github.rolano.hardcoretoggle;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelResource;

import java.util.Locale;

public final class HardcoreToggle {
    private static KeyMapping key;
    private static HeartPreferences preferences;
    private static String scope;
    private static boolean flipped;
    private static boolean held;

    public static KeyMapping createKey(java.io.File directory) {
        preferences = new HeartPreferences(directory.toPath().resolve("config").resolve("hardcore-toggle.properties"));
        key = new KeyMapping("key.hardcore_toggle.toggle", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("hardcore_toggle", "controls")));
        return key;
    }

    public static void onTick(Minecraft client) {
        if (key == null) {
            return;
        }
        updateScope(scopeOf(client));
        boolean pressed = key.consumeClick();
        while (key.consumeClick()) {
        }
        boolean down = key.isDown();
        if (pressed && !held && scope != null && client.screen == null && client.player != null) {
            flipped = preferences.toggle(scope);
        }
        held = down;
    }

    private static void updateScope(String next) {
        if (!java.util.Objects.equals(scope, next)) {
            scope = next;
            flipped = scope != null && preferences.isFlipped(scope);
        }
    }

    private static String scopeOf(Minecraft client) {
        if (client.level == null) {
            return null;
        }
        IntegratedServer server = client.getSingleplayerServer();
        if (server != null) {
            return "world:" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        }
        ServerData data = client.getCurrentServer();
        if (data != null && data.ip != null && ServerAddress.isValidAddress(data.ip.trim())) {
            ServerAddress address = ServerAddress.parseString(data.ip.trim());
            return "server:[" + address.getHost().toLowerCase(Locale.ROOT) + "]:" + address.getPort();
        }
        return null;
    }

    public static boolean flipped() {
        return flipped;
    }
}
