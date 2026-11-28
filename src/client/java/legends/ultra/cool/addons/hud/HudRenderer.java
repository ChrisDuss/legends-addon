package legends.ultra.cool.addons.hud;

import legends.ultra.cool.addons.LegendsAddon;
import legends.ultra.cool.addons.data.WidgetConfigManager;
import legends.ultra.cool.addons.util.AddonServerGate;
import legends.ultra.cool.addons.util.UiVisibility;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class HudRenderer {
    private static boolean initialized = false;
    private static int lastScaledWidth = -1;
    private static int lastScaledHeight = -1;


    public static void init() {
        if (initialized) return;
        initialized = true;

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, "widgets"), (context, tickDelta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getWindow() != null) {
                int scaledWidth = context.guiWidth();
                int scaledHeight = context.guiHeight();

                if (lastScaledWidth <= 0 || lastScaledHeight <= 0) {
                    HudManager.getWidgets().forEach(WidgetConfigManager::applyWidgetPosition);
                }

                if (lastScaledWidth > 0 && lastScaledHeight > 0
                        && (scaledWidth != lastScaledWidth || scaledHeight != lastScaledHeight)) {
                    HudManager.getWidgets().forEach(w -> {
                        WidgetConfigManager.applyWidgetPosition(w);
                        w.onScreenSizeChanged(lastScaledWidth, lastScaledHeight, scaledWidth, scaledHeight);
                    });
                }

                lastScaledWidth = scaledWidth;
                lastScaledHeight = scaledHeight;
            }

            if (!AddonServerGate.shouldRunOnCurrentServer()) {
                return;
            }

            if (UiVisibility.isHudHidden()) {
                return;
            }

            HudManager.getWidgets().forEach(w -> {
                if (w.isEnabled()) w.render(context);
            });
        });
    }
}
