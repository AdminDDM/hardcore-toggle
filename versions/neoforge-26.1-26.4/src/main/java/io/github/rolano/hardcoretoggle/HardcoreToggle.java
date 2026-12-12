package io.github.rolano.hardcoretoggle;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Locale;
import java.util.Objects;

@Mod(value = "hardcore_toggle", dist = Dist.CLIENT)
public final class HardcoreToggle {
    private static HardcoreToggle instance;
    private final HeartPreferences preferences;
    private KeyMapping key;
    private String scope;
    private boolean flipped;
    private boolean held;

    public HardcoreToggle(IEventBus modBus) {
        preferences = new HeartPreferences(FMLPaths.CONFIGDIR.get().resolve("hardcore-toggle.properties"));
        modBus.addListener(this::registerKeys);
        NeoForge.EVENT_BUS.addListener(this::tick);
        instance = this;
    }

    private void registerKeys(RegisterKeyMappingsEvent event) {
        KeyMapping.Category category = new KeyMapping.Category(Identifier.fromNamespaceAndPath("hardcore_toggle", "controls"));
        event.registerCategory(category);
        key = new KeyMapping("key.hardcore_toggle.toggle", InputConstants.UNKNOWN.getValue(), category);
        event.register(key);
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        String next = scopeOf(client);
        if (!Objects.equals(scope, next)) {
            scope = next;
            flipped = scope != null && preferences.isFlipped(scope);
        }
        if (key == null) {
            return;
        }
        boolean pressed = key.consumeClick();
        while (key.consumeClick()) {
        }
        boolean down = key.isDown();
        if (pressed && !held && scope != null && KeyConflictContext.IN_GAME.isActive() && client.player != null) {
            flipped = preferences.toggle(scope);
        }
        held = down;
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
        return instance != null && instance.flipped;
    }
}
