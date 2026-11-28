package legends.ultra.cool.addons.storage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class VaultRenameScreen extends Screen {
    private static final int PANEL_WIDTH = 280;
    private static final int PANEL_HEIGHT = 132;

    private final Screen parent;
    private final int vaultNumber;
    private EditBox nameField;

    public VaultRenameScreen(Screen parent, int vaultNumber) {
        super(Component.literal("Rename Vault"));
        this.parent = parent;
        this.vaultNumber = vaultNumber;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        this.nameField = new EditBox(this.font, left + 20, top + 44, PANEL_WIDTH - 40, 20, Component.literal("Vault Name"));
        this.nameField.setMaxLength(30);
        this.nameField.setHint(Component.literal("Enter a vault name"));
        this.nameField.setValue(VaultStorageManager.getCustomName(this.vaultNumber));
        this.addRenderableWidget(this.nameField);
        this.setFocused(this.nameField);
        this.setInitialFocus(this.nameField);
        this.nameField.setFocused(true);

        this.addRenderableWidget(Button.builder(Component.literal("Save"), button -> saveAndClose())
                .bounds(left + 20, top + 84, 70, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Clear"), button -> {
                    this.nameField.setValue("");
                    saveAndClose();
                })
                .bounds(left + 105, top + 84, 70, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left + 190, top + 84, 70, 20)
                .build());
    }

    @Override
    public void onClose() {
        Minecraft client = this.minecraft;
        if (client != null) {
            client.gui.setScreen(this.parent);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER) {
            saveAndClose();
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
        context.fillGradient(0, 0, this.width, this.height, 0xD0100E14, 0xE008080A);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int right = left + PANEL_WIDTH;
        int bottom = top + PANEL_HEIGHT;

        context.fillGradient(left, top, right, bottom, 0xF0221C28, 0xF0100D12);
        context.fill(left, top, right, top + 1, 0xFFD84E45);
        context.fill(left, top + 1, left + 1, bottom, 0xFFD84E45);
        context.fill(right - 1, top + 1, right, bottom, 0xFF59211B);
        context.fill(left + 1, bottom - 1, right, bottom, 0xFF59211B);

        context.centeredText(this.font, Component.literal("Rename Vault #" + this.vaultNumber), this.width / 2, top + 14, 0xFFFFFF);
        context.text(this.font, Component.literal("This is local to your client."), left + 20, top + 30, 0xB8B8B8);

        String previewName = this.nameField == null ? "" : this.nameField.getValue();
        String preview = previewName.isBlank() ? VaultStorageManager.getDefaultName(this.vaultNumber) : previewName.trim();
        context.text(this.font, Component.literal("Preview: " + preview), left + 20, top + 110, 0xE86A5C);

        super.extractRenderState(context, mouseX, mouseY, deltaTicks);
    }

    private void saveAndClose() {
        VaultStorageManager.setCustomName(this.vaultNumber, this.nameField == null ? "" : this.nameField.getValue());
        onClose();
    }
}
