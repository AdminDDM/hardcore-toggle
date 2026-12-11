package io.github.rolano.hardcoretoggle;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.IDN;
import java.util.Locale;
import java.util.Objects;

public final class Toggle {
    private static volatile boolean flipped;
    private static Object client;
    private static Object key;
    private static Field level;
    private static Field player;
    private static Field screen;
    private static Field address;
    private static Method integratedServer;
    private static Method currentServer;
    private static Method folderName;
    private static Method consumeClick;
    private static Method isDown;
    private static HeartPreferences preferences;
    private static String scope;
    private static boolean held;

    static void initialize(int unbound) {
        try {
            Class<?> type = Class.forName("net.minecraft.client.Minecraft");
            client = method(type, "func_71410_x", "getMinecraft", "getInstance").invoke(null);
            level = field(type, "field_71441_e", "world", "level");
            player = field(type, "field_71439_g", "player", "thePlayer");
            screen = field(type, "field_71462_r", "currentScreen", "screen");
            integratedServer = method(type, "func_71401_C", "getIntegratedServer", "getSingleplayerServer");
            currentServer = method(type, "func_147104_D", "getCurrentServerData", "getCurrentServer");
            preferences = new HeartPreferences(((File)field(type, "field_71412_D", "gameDir", "mcDataDir").get(client))
                    .toPath().resolve("config").resolve("hardcore-toggle.properties"));
            Class<?> binding = Class.forName("net.minecraft.client.settings.KeyBinding");
            key = binding.getConstructor(String.class, int.class, String.class)
                    .newInstance("key.hardcore_toggle.toggle", unbound, "key.category.hardcore_toggle.controls");
            Class.forName("net.minecraftforge.fml.client.registry.ClientRegistry")
                    .getMethod("registerKeyBinding", binding).invoke(null, key);
            consumeClick = method(binding, "func_151468_f", "isPressed", "consumeClick");
            isDown = method(binding, "func_151470_d", "isKeyDown", "isDown");
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not initialize Hardcore Toggle", error);
        }
    }

    static void tick() {
        if (key == null) return;
        try {
            String next = scopeOf();
            if (!Objects.equals(next, scope)) {
                scope = next;
                flipped = scope != null && preferences.isFlipped(scope);
            }
            boolean pressed = (Boolean)consumeClick.invoke(key);
            while ((Boolean)consumeClick.invoke(key)) {
            }
            boolean down = (Boolean)isDown.invoke(key);
            if (pressed && !held && scope != null && screen.get(client) == null && player.get(client) != null)
                flipped = preferences.toggle(scope);
            held = down;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not update heart style", error);
        }
    }

    private static String scopeOf() throws ReflectiveOperationException {
        if (level.get(client) == null) return null;
        Object local = integratedServer.invoke(client);
        if (local != null) {
            if (folderName == null) folderName = method(local.getClass(), "func_71270_I", "getFolderName");
            String folder = (String)folderName.invoke(local);
            return folder == null || folder.isEmpty() ? null : "world:" + folder;
        }
        Object server = currentServer.invoke(client);
        if (server == null) return null;
        if (address == null) address = field(server.getClass(), "field_78845_b", "serverIP", "ip");
        return serverScope((String)address.get(server));
    }

    static String serverScope(String input) {
        if (input == null || (input = input.trim()).isEmpty()) return null;
        String host = input;
        String portText = null;
        if (input.charAt(0) == '[') {
            int end = input.indexOf(']');
            if (end < 0) return null;
            host = input.substring(1, end);
            if (end < input.length() - 1) {
                if (input.charAt(end + 1) != ':') return null;
                portText = input.substring(end + 2);
            }
        } else {
            int colon = input.indexOf(':');
            if (colon >= 0 && colon == input.lastIndexOf(':')) {
                host = input.substring(0, colon);
                portText = input.substring(colon + 1);
            }
        }
        int port = 25565;
        try {
            if (portText != null && !portText.isEmpty()) {
                if (!portText.matches("[0-9]+")) return null;
                port = Integer.parseInt(portText);
                if (port < 1 || port > 65535) return null;
            }
            if (host.isEmpty() || host.indexOf('/') >= 0 || host.indexOf(' ') >= 0) return null;
            if (host.indexOf(':') < 0) host = IDN.toASCII(host);
            else if (!host.matches("[0-9a-fA-F:.]+(?:%[0-9A-Za-z_.-]+)?")) return null;
        } catch (IllegalArgumentException error) {
            return null;
        }
        return "server:[" + host.toLowerCase(Locale.ROOT) + "]:" + port;
    }

    public static boolean hearts(boolean hardcore) {
        return hardcore ^ flipped;
    }

    private static Method method(Class<?> cls, String... names) throws NoSuchMethodException {
        for (Class<?> type = cls; type != null; type = type.getSuperclass()) for (String name : names) {
            try {
                Method method = type.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException(cls.getName() + "." + names[0]);
    }

    private static Field field(Class<?> cls, String... names) throws NoSuchFieldException {
        for (Class<?> type = cls; type != null; type = type.getSuperclass()) for (String name : names) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(cls.getName() + "." + names[0]);
    }
}
