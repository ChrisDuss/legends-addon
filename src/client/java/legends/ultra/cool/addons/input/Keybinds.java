package legends.ultra.cool.addons.input;

import com.mojang.blaze3d.platform.InputConstants;
import legends.ultra.cool.addons.LegendsAddon;
import legends.ultra.cool.addons.hud.HudEditorScreen;
import legends.ultra.cool.addons.hud.HudManager;
import legends.ultra.cool.addons.hud.widget.TimerWidget;
import legends.ultra.cool.addons.storage.VaultStorageManager;
import legends.ultra.cool.addons.util.AddonServerGate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Keybinds {
    public static KeyMapping OPEN_EDITOR;
    public static KeyMapping TOGGLE_TIMER;
    public static KeyMapping RESET_TIMER;
    public static KeyMapping OPEN_VAULT;
    public static KeyMapping OPEN_WARDROBE;
    public static KeyMapping OPEN_BESTIARY;
    public static KeyMapping OPEN_BAZAAR;
    public static KeyMapping OPEN_DAILY;
    public static KeyMapping TEST;
    public static final KeyMapping.Category MAIN_CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, "main"));

    public static void init() {
        OPEN_EDITOR = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Toggle Editor",
                        InputConstants.Type.KEYSYM,
                        GLFW.GLFW_KEY_RIGHT_SHIFT,
                        MAIN_CATEGORY
                )
        );

        TOGGLE_TIMER = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Toggle Timer",
                        GLFW.GLFW_KEY_X,
                        MAIN_CATEGORY
                ));

        RESET_TIMER = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Reset Timer",
                        GLFW.GLFW_KEY_C,
                        MAIN_CATEGORY
                ));

        OPEN_VAULT = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Open Vault",
                        GLFW.GLFW_KEY_V,
                        MAIN_CATEGORY
                ));

        OPEN_WARDROBE = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Open Wardrobe",
                        GLFW.GLFW_KEY_G,
                        MAIN_CATEGORY
                ));

        OPEN_BESTIARY = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Open Bestiary",
                        GLFW.GLFW_KEY_UNKNOWN,
                        MAIN_CATEGORY
                ));

        OPEN_BAZAAR = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Open Bazaar",
                        GLFW.GLFW_KEY_UNKNOWN,
                        MAIN_CATEGORY
                ));

        OPEN_DAILY = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Open Dailies",
                        GLFW.GLFW_KEY_UNKNOWN,
                        MAIN_CATEGORY
                ));

        TEST = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "Test",
                        GLFW.GLFW_KEY_UNKNOWN,
                        MAIN_CATEGORY
                ));

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) {
                return;
            }

            ScreenKeyboardEvents.allowKeyPress(screen).register((scr, input) -> {
                if (TEST == null || TEST.isUnbound() || !TEST.matches(input)) {
                    return true;
                }

                return !sendTestCommand(client);
            });
        });


        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            //OPEN EDITOR
            while (OPEN_EDITOR.consumeClick()) {
                client.gui.setScreen(new HudEditorScreen());
            }

            if (!AddonServerGate.shouldRunOnCurrentServer()) {
                return;
            }

            while (OPEN_VAULT.consumeClick()) {
                VaultStorageManager.openStorageMenu(client);
            }

            while (OPEN_WARDROBE.consumeClick()) {
                if (client.gui.screen() == null && client.getConnection() != null) {
                    client.getConnection().sendCommand("wardrobe");
                }
            }

            while (OPEN_BESTIARY.consumeClick()) {
                if (client.gui.screen() == null && client.getConnection() != null) {
                    client.getConnection().sendCommand("bestiary");
                }
            }

            while (OPEN_BAZAAR.consumeClick()) {
                if (client.gui.screen() == null && client.getConnection() != null) {
                    client.getConnection().sendCommand("bz");
                }
            }

            while (OPEN_DAILY.consumeClick()) {
                if (client.gui.screen() == null && client.getConnection() != null) {
                    client.getConnection().sendCommand("daily");
                }
            }
//
//            while (TEST.wasPressed()) {
//                if (client.currentScreen == null) {
//                    sendTestCommand(client);
//                }
//            }

            //TIMER
            HudManager.getWidgets().forEach(widget -> {
                if (widget instanceof TimerWidget timer && timer.isEnabled()) {
                    while (TOGGLE_TIMER.consumeClick()) {
                        timer.toggleTick();
                    }

                    while (RESET_TIMER.consumeClick()) {
                        timer.reset();
                    }
                }
            });
        });
    }

    private static boolean sendTestCommand(Minecraft client) {
        if (client == null
                || client.gui.screen() instanceof HudEditorScreen
                || !AddonServerGate.shouldRunOnCurrentServer()
                || client.getConnection() == null) {
            return false;
        }

        client.getConnection().sendCommand("lorereload");
        return true;
    }
}
