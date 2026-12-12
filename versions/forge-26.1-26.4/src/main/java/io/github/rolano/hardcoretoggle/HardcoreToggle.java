package io.github.rolano.hardcoretoggle;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelResource;

import java.util.Locale;

@Mod("hardcore_toggle")
public final class HardcoreToggle {
    private static HeartPreferences preferences;
    private static String scope;
    private static boolean flipped;
    private static boolean held;

    public HardcoreToggle() {
        preferences = new HeartPreferences(FMLPaths.CONFIGDIR.get().resolve("hardcore-toggle.properties"));
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            key = new KeyMapping("key.hardcore_toggle.toggle", InputConstants.UNKNOWN.getValue(),
                    KeyMapping.Category.register(Identifier.fromNamespaceAndPath("hardcore_toggle", "controls")));
            event.register(key);
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> tick(Minecraft.getInstance()));
    }

    private static KeyMapping key;

    private static void tick(Minecraft client) {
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
