package legends.ultra.cool.addons.hud.widget;

import legends.ultra.cool.addons.data.WidgetConfigManager;
import legends.ultra.cool.addons.hud.BarDraggable;
import legends.ultra.cool.addons.hud.HudWidget;
import legends.ultra.cool.addons.mixin.client.InGameHudAccessor;
import legends.ultra.cool.addons.util.AddonServerGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Health extends HudWidget implements BarDraggable {
    private static final Pattern HEALTH_PATTERN = Pattern.compile("(♥\\s*(\\d+(?:[.,]\\d+)?)\\s*/\\s*(\\d+(?:[.,]\\d+)?)\\s*♥)");
    private static final float DEFAULT_BAR_Y_OFFSET = 13f;

    private static Health INSTANCE;

    LocalPlayer player;

    private String health = "Null";
    private double maxHealth = 0;
    private double currentHealth = 0;
    private double cachedTextWidth = 0;
    private int cachedTextHeight = 0;

    private final Bar hpBar;

    public static boolean barToggle = false;

    public Health(String name, int x, int y) {
        super(name, x, y);
        this.hpBar = new Bar(name, "HealthBar", x, y + DEFAULT_BAR_Y_OFFSET, 20, 20);
        INSTANCE = this;
    }

    public static boolean isEnabledGlobal() {
        return AddonServerGate.shouldRunOnCurrentServer() && INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean shouldHideOverlay(Component overlay) {
        return isEnabledGlobal() && overlay != null && findHealthMatch(overlay.getString()) != null;
    }

    public static Component stripHealthOverlay(Component overlay) {
        if (!isEnabledGlobal() || overlay == null) {
            return overlay;
        }

        HealthMatch match = findHealthMatch(overlay.getString());
        if (match == null) {
            return overlay;
        }

        Component stripped = removeMatchedRange(overlay, match.start(), match.end());
        return stripped.getString().isBlank() ? Component.empty() : stripped;
    }

    @Override
    public void render(GuiGraphicsExtractor context) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }

        final String w = getName();
        boolean bgToggle = WidgetConfigManager.getBool(w, "bgToggle", true);
        int bgColor = WidgetConfigManager.getInt(w, "bgColor", 0x80000000);
        boolean brdToggle = WidgetConfigManager.getBool(w, "brdToggle", true);
        int brdColor = WidgetConfigManager.getInt(w, "brdColor", 0xFFFFFFFF);
        boolean textToggle = WidgetConfigManager.getBool(w, "textToggle", true);
        int textColor = WidgetConfigManager.getInt(w, "textColor", 0xFFFC5454);
        TextAlignment textAlignment = TextAlignment.fromId(
                WidgetConfigManager.getString(w, TextAlignment.SETTING_KEY, TextAlignment.DEFAULT_ID)
        );
        barToggle = WidgetConfigManager.getBool(w, "barToggle", false);

        String text = getHealth();
        int width = client.font.width(text) + 1;
        int height = client.font.lineHeight;
        double textX = textAlignment.leftX(x, width);

        cachedTextWidth = width;
        cachedTextHeight = height;

        hpBar.setBarColor(0xFFFC5454);

        if (barToggle) {
            hpBar.render(context);
        }

        if (bgToggle)   context.fill((int) (textX - 3), (int) (y - 3), (int) (textX + width + 2), (int) (y + height + 2), bgColor);
        if (brdToggle)  drawBorder(context, (int) (textX - 3), (int) (y - 3), width + 5, height + 5, brdColor);
        if (textToggle) context.text(client.font, text, (int) textX + 1, (int) y + 1, textColor, !bgToggle);

        syncBarPosition();
    }

    private String getHealth() {
        player = Minecraft.getInstance().player;

        //for responsiveness
        if (player != null) {
            hpBar.setMin(player.getHealth());
            hpBar.setMax(player.getMaxHealth());
        }

        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui == null) {
            return health = "0";
        }

        InGameHudAccessor hud = (InGameHudAccessor) client.gui.hud;
        Component overlay = hud.legends$getOverlayMessage();
        if (overlay == null) {
            return health = "0";
        }

        HealthMatch match = findHealthMatch(overlay.getString());
        if (match != null) {
            currentHealth = Double.parseDouble(match.current().replace(',', '.'));
            maxHealth = Double.parseDouble(match.max().replace(',', '.'));
            currentHealth = player.getHealth() * (maxHealth/player.getMaxHealth());
            health = String.format("%.1f", currentHealth) + "/" + maxHealth;
        }

        return health;
    }

    public boolean isMouseOverBar(double mouseX, double mouseY) {
        if (!WidgetConfigManager.getBool(name, "barToggle", false)) {
            return false;
        }

        syncBarPosition();
        return hpBar.isMouseOver(mouseX, mouseY);
    }

    public double getBarX() {
        syncBarPosition();
        return hpBar.x;
    }

    public double getBarY() {
        syncBarPosition();
        return hpBar.y;
    }

    public double getBarLeft() {
        syncBarPosition();
        return hpBar.getVisualX();
    }

    public double getBarTop() {
        syncBarPosition();
        return hpBar.getVisualY();
    }

    public double getBarWidth() {
        return hpBar.getVisualWidth();
    }

    public double getBarHeight() {
        return hpBar.getVisualHeight();
    }

    public boolean isBarVisible() {
        return WidgetConfigManager.getBool(name, "barToggle", false);
    }

    public void setBarPosition(double x, double y) {
        syncBarPosition();
        hpBar.x = x;
        hpBar.y = y;
        saveBarCoordinates(false);
    }

    public void moveBar(double dx, double dy) {
        syncBarPosition();
        hpBar.move(dx, dy);
        saveBarCoordinates(false);
    }

    public void clampBar(int screenWidth, int screenHeight) {
        syncBarPosition();
        hpBar.clampToScreen(screenWidth, screenHeight);
        saveBarCoordinates(false);
    }

    public void saveBarPosition() {
        saveBarCoordinates(false);
        WidgetConfigManager.updateWidget(this);
    }

    @Override
    public void onScreenSizeChanged(int oldWidth, int oldHeight, int newWidth, int newHeight) {
        syncBarPosition();
    }

    private void syncBarPosition() {
        hpBar.x = WidgetConfigManager.getAnchoredXSetting(name, "barX", (float) x);
        hpBar.y = WidgetConfigManager.getAnchoredYSetting(name, "barY", (float) (y + DEFAULT_BAR_Y_OFFSET));
    }

    private void saveBarCoordinates(boolean autosave) {
        WidgetConfigManager.setAnchoredXSetting(name, "barX", (float) hpBar.x, autosave);
        WidgetConfigManager.setAnchoredYSetting(name, "barY", (float) hpBar.y, autosave);
    }

    private static String firstNonNull(String first, String second) {
        return first != null ? first : second;
    }

    private static HealthMatch findHealthMatch(String text) {
        Matcher matcher = HEALTH_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }

        String current = matcher.group(2);
        String max = matcher.group(3);
        if (current == null || max == null) {
            return null;
        }

        return new HealthMatch(matcher.start(), matcher.end(), current, max);
    }

    private static Component removeMatchedRange(Component overlay, int start, int end) {
        MutableComponent stripped = Component.empty();
        int[] cursor = {0};

        overlay.visit((style, text) -> {
            int segmentStart = cursor[0];
            int segmentEnd = segmentStart + text.length();
            cursor[0] = segmentEnd;

            if (end <= segmentStart || start >= segmentEnd) {
                appendSegment(stripped, text, style);
                return Optional.empty();
            }

            if (start > segmentStart) {
                appendSegment(stripped, text.substring(0, start - segmentStart), style);
            }

            if (end < segmentEnd) {
                appendSegment(stripped, text.substring(end - segmentStart), style);
            }

            return Optional.empty();
        }, Style.EMPTY);

        return stripped;
    }

    private static void appendSegment(MutableComponent target, String text, Style style) {
        if (!text.isEmpty()) {
            target.append(Component.literal(text).setStyle(style));
        }
    }

    private record HealthMatch(int start, int end, String current, String max) {
    }

    @Override
    public double getWidth() {
        if (cachedTextWidth > 0) {
            return cachedTextWidth;
        }

        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return 0;
        }

        return client.font.width(health);
    }

    @Override
    public double getHeight() {
        if (cachedTextHeight > 0) {
            return cachedTextHeight;
        }

        Minecraft client = Minecraft.getInstance();
        return client == null ? 0 : client.font.lineHeight;
    }

    @Override
    public double getVisualX() {
        double textX = currentTextAlignment().leftX(x, getWidth());
        return usesDecoratedBounds() ? textX - 3 : textX;
    }

    @Override
    public double getVisualY() {
        return usesDecoratedBounds() ? y - 3 : y;
    }

    @Override
    public double getVisualWidth() {
        return getWidth() + (usesDecoratedBounds() ? 5 : 0);
    }

    @Override
    public double getVisualHeight() {
        return getHeight() + (usesDecoratedBounds() ? 5 : 0);
    }

    private boolean usesDecoratedBounds() {
        return WidgetConfigManager.getBool(getName(), "bgToggle", true)
                || WidgetConfigManager.getBool(getName(), "brdToggle", true);
    }

    private TextAlignment currentTextAlignment() {
        return TextAlignment.fromId(
                WidgetConfigManager.getString(getName(), TextAlignment.SETTING_KEY, TextAlignment.DEFAULT_ID)
        );
    }

    @Override
    public List<HudSetting> getSettings() {
        final String w = this.getName();

        return List.of(
                HudSetting.section("Style"),
                HudSetting.toggle("bgToggle", "Background",
                        () -> true,
                        () -> WidgetConfigManager.getBool(w, "bgToggle", false),
                        b -> WidgetConfigManager.setBool(w, "bgToggle", b, true),
                        false
                ),
                HudSetting.color("bgColor", "BG Color",
                        () -> WidgetConfigManager.getBool(w, "bgToggle", true),
                        () -> WidgetConfigManager.getInt(w, "bgColor", 0x80000000),
                        c -> WidgetConfigManager.setInt(w, "bgColor", c, true),
                        0x00000000
                ),
                HudSetting.toggle("brdToggle", "Border",
                        () -> true,
                        () -> WidgetConfigManager.getBool(w, "brdToggle", false),
                        b -> WidgetConfigManager.setBool(w, "brdToggle", b, true),
                        false
                ),
                HudSetting.color("brdColor", "Border Color",
                        () -> WidgetConfigManager.getBool(w, "brdToggle", true),
                        () -> WidgetConfigManager.getInt(w, "brdColor", 0xFFFFFFFF),
                        c -> WidgetConfigManager.setInt(w, "brdColor", c, true),
                        0x00000000
                ),
                HudSetting.toggle("textToggle", "Text",
                        () -> true,
                        () -> WidgetConfigManager.getBool(w, "textToggle", true),
                        b -> WidgetConfigManager.setBool(w, "textToggle", b, true),
                        true
                ),
                HudSetting.color("textColor", "Text Color",
                        () -> true,
                        () -> WidgetConfigManager.getInt(w, "textColor", 0xFFFC5454),
                        c -> WidgetConfigManager.setInt(w, "textColor", c, true),
                        0xFFFC5454
                ),
                HudSetting.section("Alignment"),
                HudSetting.dropdown(TextAlignment.SETTING_KEY, "Text Align",
                        () -> WidgetConfigManager.getBool(w, "textToggle", true),
                        () -> WidgetConfigManager.getString(w, TextAlignment.SETTING_KEY, TextAlignment.DEFAULT_ID),
                        value -> TextAlignment.setForWidgetPreservingLeft(this, value, TextAlignment.DEFAULT_ID),
                        TextAlignment.DEFAULT_ID,
                        TextAlignment.options()
                ),
                HudSetting.section("Health bar"),
                HudSetting.toggle("barToggle", "Health Bar",
                        () -> true,
                        () -> WidgetConfigManager.getBool(w, "barToggle", false),
                        b -> WidgetConfigManager.setBool(w, "barToggle", b, true),
                        false
                ),
                HudSetting.toggle("invertToggle", "Invert Bar",
                        () -> true,
                        () -> WidgetConfigManager.getBool(w, "invertToggle", false),
                        b -> WidgetConfigManager.setBool(w, "invertToggle", b, true),
                        false
                ),
                HudSetting.slider(
                        "barWidth", "Bar width",
                        1f, 200f, 1f,
                        () -> true,
                        () -> WidgetConfigManager.getFloat(w, "barWidth", 80f),
                        v -> WidgetConfigManager.setFloat(w, "barWidth", (float) v, true),
                        80f
                ),
                HudSetting.color(
                        "barBrdColor", "Bar Color",
                        () -> true,
                        () -> WidgetConfigManager.getInt(w, "barBrdColor", 0xFFFFFFFF),
                        c -> WidgetConfigManager.setInt(w, "barBrdColor", c, true),
                        0xFFFFFFFF
                )
        );
    }
}
