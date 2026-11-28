package legends.ultra.cool.addons.util;

import net.minecraft.client.Minecraft;

public final class UiVisibility {
    private UiVisibility() {
    }

    public static boolean isHudHidden() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.gui.hud.isHidden();
    }
}
