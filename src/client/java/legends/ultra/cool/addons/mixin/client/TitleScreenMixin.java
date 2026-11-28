package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.LegendsAddon;
import legends.ultra.cool.addons.update.UpdateManager;
import legends.ultra.cool.addons.update.UpdateManifest;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    @Unique
    private static final Identifier LEGENDS_TITLE_TEXTURE =
            Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, "textures/legends_addon_title.png");
    @Unique
    private static final int TITLE_TEXTURE_WIDTH = 1024;
    @Unique
    private static final int TITLE_TEXTURE_HEIGHT = 256;
    @Unique
    private static final int TITLE_VISIBLE_HEIGHT = 176;
    @Unique
    private static final int TITLE_TOP_MARGIN = 10;
    @Unique
    private static final int TITLE_SIDE_MARGIN = 24;
    @Unique
    private static final int TITLE_MIN_WIDTH = 340;
    @Unique
    private static final int TITLE_MAX_WIDTH = 680;
    @Unique
    private Button legends$updateButton;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void legends$addUpdateButton(CallbackInfo ci) {
        int buttonY = this.height / 4 + 48 + 96 + 20;
        this.legends$updateButton = Button.builder(UpdateManager.getButtonText(), button -> legends$handleUpdateButton())
                .bounds(this.width / 2 - 100, buttonY, 200, 20)
                .build();
        this.legends$updateButton.active = UpdateManager.isButtonActive();
        addRenderableWidget(this.legends$updateButton);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void legends$refreshUpdateButton(CallbackInfo ci) {
        if (this.legends$updateButton == null) {
            return;
        }

        this.legends$updateButton.setMessage(UpdateManager.getButtonText());
        this.legends$updateButton.active = UpdateManager.isButtonActive();
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"
            )
    )
    private void legends$replaceVanillaTitle(LogoRenderer logoDrawer, GuiGraphicsExtractor ctx, int screenWidth, float alpha) {
        int maxAllowedWidth = Math.max(TITLE_MIN_WIDTH, this.width - TITLE_SIDE_MARGIN);
        int drawWidth = Math.min(TITLE_MAX_WIDTH, maxAllowedWidth);
        drawWidth = Math.max(TITLE_MIN_WIDTH, Math.min(drawWidth, Math.round(this.width * 0.54f)));
        int drawHeight = Math.round(drawWidth * (TITLE_VISIBLE_HEIGHT / (float) TITLE_TEXTURE_WIDTH));

        int x = (this.width - drawWidth) / 2;
        int y = TITLE_TOP_MARGIN;
        int color = ARGB.white(logoDrawer.keepLogoThroughFade() ? 1.0f : alpha);

        ctx.blit(
                RenderPipelines.GUI_TEXTURED,
                LEGENDS_TITLE_TEXTURE,
                x,
                y,
                0.0f,
                0.0f,
                drawWidth,
                drawHeight,
                TITLE_TEXTURE_WIDTH,
                TITLE_VISIBLE_HEIGHT,
                TITLE_TEXTURE_WIDTH,
                TITLE_TEXTURE_HEIGHT,
                color
        );
    }

    @Unique
    private void legends$handleUpdateButton() {
        if (this.minecraft == null) {
            return;
        }

        if (!UpdateManager.canDownloadUpdate()) {
            UpdateManager.checkForUpdates();
            return;
        }

        UpdateManifest manifest = UpdateManager.getAvailableManifest();
        if (manifest == null) {
            return;
        }

        Screen titleScreen = (Screen) (Object) this;
        Component title = Component.literal("Update Legends Addon?");
        Component message = Component.literal("Install " + UpdateManager.getInstalledVersion() + " -> " + manifest.version()
                + ". Restart Minecraft after the download finishes.");

        this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            this.minecraft.gui.setScreen(titleScreen);
            if (confirmed) {
                UpdateManager.downloadAndInstall(this.minecraft);
            }
        }, title, message, Component.literal("Download"), Component.literal("Cancel")));
    }
}
