package legends.ultra.cool.addons.overlay;

import legends.ultra.cool.addons.LegendsAddon;
import legends.ultra.cool.addons.mixin.client.HandledScreenAccessor;
import legends.ultra.cool.addons.util.AddonServerGate;
import legends.ultra.cool.addons.util.ContainerValueScanner;
import legends.ultra.cool.addons.util.ContainerScan;
import legends.ultra.cool.addons.util.UiVisibility;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class ContainerOverlay {
    private static final String FORAGING_TREE_TITLE = "foraging tree";
    private static final String RYAN_TITLE = "ryan's shop";
    private static final String TIER_ONE_TEXTURE = "textures/gui/t1_inv.png";

    private ContainerOverlay() {
    }

    private static Identifier texture =
            Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, TIER_ONE_TEXTURE);


    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {

            // Draw BEFORE the screen finishes (tooltips are later)
            ScreenEvents.afterBackground(screen).register((scr, ctx, mouseX, mouseY, delta) -> {
                if (!(scr instanceof AbstractContainerScreen<?> hs)) return;

                if (shouldOverlay(hs)) {
                    drawOverlay(hs, ctx);
                }
                ContainerValueScanner.render(hs, ctx);
            });

            // OPTIONAL: If you still want per-frame checks (like fTreeCheck), do it here too:
            // ScreenEvents.beforeRender(screen).register((scr, ctx, mouseX, mouseY, delta) -> fTreeCheck());
        });
    }


    public static void setTexture(String texturePath) {
        texture = Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, texturePath);
    }

    /**
     * Decide which container(s) get the overlay
     */
    private static boolean shouldOverlay(AbstractContainerScreen<?> hs) {
        return AddonServerGate.shouldRunOnCurrentServer() && !UiVisibility.isHudHidden() && hasTitle(hs, FORAGING_TREE_TITLE);
    }

    /**
     * Draw a texture on top of the container background area
     */
    private static void drawOverlay(AbstractContainerScreen<?> hs, GuiGraphicsExtractor ctx) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof AbstractContainerScreen<?> screen) {
            HandledScreenAccessor acc = (HandledScreenAccessor) screen;

            int guiX = acc.legends$getX();
            int guiY = acc.legends$getY();

            // HandledScreen gives you the container's top-left & size
            int w = 160;
            int h = 106;
            int x = guiX + 8;
            int y = guiY + 18;


            // This draws the whole texture stretched to w/h.
            ctx.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, w, h, w, h);
        }
    }

    public static void fTreeCheck() {
        if (!AddonServerGate.shouldRunOnCurrentServer()) {
            setTexture(TIER_ONE_TEXTURE);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> hs) || !hasTitle(hs, FORAGING_TREE_TITLE)) {
            setTexture(TIER_ONE_TEXTURE);
            return;
        }

        if (ContainerScan.containerHasNameAndLore("Tier Five", "100%")) {
            setTexture("textures/gui/t5_inv.png");
        } else if (ContainerScan.containerHasNameAndLore("Tier Four", "100%")) {
            setTexture("textures/gui/t4_inv.png");
        } else if (ContainerScan.containerHasNameAndLore("Tier Three", "100%")) {
            setTexture("textures/gui/t3_inv.png");
        } else if (ContainerScan.containerHasNameAndLore("Tier Two", "100%")) {
            setTexture("textures/gui/t2_inv.png");
        } else {
            setTexture(TIER_ONE_TEXTURE);
        }
    }

    private static boolean hasTitle(AbstractContainerScreen<?> hs, String expectedTitle) {
        return hs.getTitle().getString().toLowerCase().contains(expectedTitle);
    }

    public static void ryanContainer() {
        if (!AddonServerGate.shouldRunOnCurrentServer()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> hs) || !hasTitle(hs, RYAN_TITLE)) {
            setTexture("texture/gui/ryanshop_container_overlay");
        }
    }
}
