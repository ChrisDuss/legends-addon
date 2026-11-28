package legends.ultra.cool.addons.util;

import legends.ultra.cool.addons.data.WidgetConfigManager;
import net.minecraft.client.Minecraft;
import java.util.Locale;

public final class AddonServerGate {
    private static final String SETTINGS_CONFIG_ID = "__general_settings__";
    private static final String LEGENDS_ONLY_MODE_KEY = "legendsServerOnlyMode";
    public static final String LEGENDS_SERVER_HOST = "legendsrpg.minehut.gg";
    private static final boolean DEFAULT_LEGENDS_ONLY_MODE = false;

    private AddonServerGate() {
    }

    public static boolean isLegendsOnlyModeEnabled() {
        return WidgetConfigManager.getBool(
                SETTINGS_CONFIG_ID,
                LEGENDS_ONLY_MODE_KEY,
                DEFAULT_LEGENDS_ONLY_MODE
        );
    }

    public static void setLegendsOnlyModeEnabled(boolean enabled) {
        WidgetConfigManager.setBool(SETTINGS_CONFIG_ID, LEGENDS_ONLY_MODE_KEY, enabled, true);
    }

    public static boolean shouldRunOnCurrentServer() {
        return !isLegendsOnlyModeEnabled() || isOnLegendsServer();
    }

    public static boolean isOnLegendsServer() {
        return isLegendsServerAddress(getCurrentServerAddress());
    }

    public static String getCurrentServerAddress() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.isLocalServer()) {
            return "";
        }

        var entry = client.getCurrentServer();
        if (entry == null || entry.ip == null) {
            if (client.getConnection() != null
                    && client.getConnection().getConnection() != null
                    && client.getConnection().getConnection().getRemoteAddress() != null) {
                return normalizeServerAddress(client.getConnection().getConnection().getRemoteAddress().toString());
            }
            return "";
        }

        return normalizeServerAddress(entry.ip);
    }

    public static boolean isLegendsServerAddress(String address) {
        return LEGENDS_SERVER_HOST.equals(normalizeServerAddress(address));
    }

    private static String normalizeServerAddress(String address) {
        if (address == null) {
            return "";
        }

        String normalized = address.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return "";
        }

        int slashIndex = normalized.indexOf('/');
        if (slashIndex >= 0) {
            normalized = normalized.substring(0, slashIndex);
        }

        int colonIndex = normalized.indexOf(':');
        if (colonIndex >= 0) {
            normalized = normalized.substring(0, colonIndex);
        }

        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }

        return normalized;
    }
}
