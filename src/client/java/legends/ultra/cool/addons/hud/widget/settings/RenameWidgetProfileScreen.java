package legends.ultra.cool.addons.hud.widget.settings;

import legends.ultra.cool.addons.data.WidgetConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class RenameWidgetProfileScreen extends Screen {
    private static final int PANEL_WIDTH = 260;
    private static final int PANEL_HEIGHT = 118;
    private static final int FIELD_HEIGHT = 20;

    private final Screen parent;
    private final String profileId;
    private final String currentName;
    private EditBox nameInput;
    private String errorMessage = "";

    public RenameWidgetProfileScreen(Screen parent, String profileId, String currentName) {
        super(Component.literal("Rename Profile"));
        this.parent = parent;
        this.profileId = profileId;
        this.currentName = currentName == null ? "" : currentName;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = panelTop();

        nameInput = new EditBox(
                this.font,
                left + 20,
                top + 42,
                PANEL_WIDTH - 40,
                FIELD_HEIGHT,
                Component.literal("Profile name")
        );
        nameInput.setMaxLength(32);
        nameInput.setValue(currentName);
        addRenderableWidget(nameInput);

        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(left + 48, top + PANEL_HEIGHT - 30, 68, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left + 144, top + PANEL_HEIGHT - 30, 68, 20)
                .build());

        setFocused(nameInput);
        setInitialFocus(nameInput);
        nameInput.setFocused(true);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        Minecraft client = this.minecraft;
        if (client != null) {
            client.gui.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
        context.fillGradient(0, 0, this.width, this.height, 0xD0100E14, 0xE008080A);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = panelTop();
        int bottom = top + PANEL_HEIGHT;

        context.fillGradient(left, top, left + PANEL_WIDTH, bottom, 0xF0221C28, 0xF0100D12);
        drawBorder(context, left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFFD0D0D0);
        context.centeredText(font, title, this.width / 2, top + 12, 0xFFFFFFFF);
        context.text(font, Component.literal("Name"), left + 20, top + 30, 0xFFC8C8C8);

        if (!errorMessage.isBlank()) {
            context.centeredText(font, Component.literal(errorMessage), this.width / 2, bottom - 45, 0xFFFF6666);
        }

        super.extractRenderState(context, mouseX, mouseY, deltaTicks);
    }

    private void save() {
        String nextName = nameInput == null ? "" : nameInput.getValue().trim();
        if (nextName.isBlank()) {
            errorMessage = "Name is required.";
            return;
        }

        if (!WidgetConfigManager.renameProfile(profileId, nextName)) {
            errorMessage = "Name already exists.";
            return;
        }

        onClose();
    }

    private int panelTop() {
        return Math.max(8, (this.height - PANEL_HEIGHT) / 2);
    }

    private static void drawBorder(GuiGraphicsExtractor context, int x, int y, int width, int height, int color) {
        context.verticalLine(x, y, y + height, color);
        context.verticalLine(x + width, y, y + height, color);
        context.horizontalLine(x, x + width, y, color);
        context.horizontalLine(x, x + width, y + height, color);
    }
}
