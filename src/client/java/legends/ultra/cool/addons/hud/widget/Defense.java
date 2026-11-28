package legends.ultra.cool.addons.hud.widget;

import legends.ultra.cool.addons.data.WidgetConfigManager;
import legends.ultra.cool.addons.hud.HudWidget;
import legends.ultra.cool.addons.mixin.client.InGameHudAccessor;
import legends.ultra.cool.addons.util.AddonServerGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Defense extends HudWidget {
    private static final Pattern DEF_PATTERN = Pattern.compile("❈\\s*(\\d+(?:[.,]\\d+)?)\\s*");

    private static Defense INSTANCE;

    private String defense = "0";
    private double cachedTextWidth = 0;
    private int cachedTextHeight = 0;

    public Defense(String name, double x, double y) {
        super(name, x, y);
        INSTANCE = this;
    }

    public static boolean isEnabledGlobal() {
        return AddonServerGate.shouldRunOnCurrentServer() && INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean shouldHideOverlay(Component overlay) {
        return isEnabledGlobal() && overlay != null && findDefenseMatch(overlay.getString()) != null;
    }

    public static Component stripDefenseOverlay(Component overlay) {
        if (!isEnabledGlobal() || overlay == null) {
            return overlay;
        }

        DefenseMatch match = findDefenseMatch(overlay.getString());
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
        int textColor = WidgetConfigManager.getInt(w, "textColor", 0xFF54FC54);
        TextAlignment textAlignment = TextAlignment.fromId(
                WidgetConfigManager.getString(w, TextAlignment.SETTING_KEY, TextAlignment.DEFAULT_ID)
        );

        String text = getDefense();
        int width = client.font.width(text) + 1;
        int height = client.font.lineHeight;
        double textX = textAlignment.leftX(x, width);

        cachedTextWidth = width;
        cachedTextHeight = height;

        if (bgToggle) {
            context.fill((int) (textX - 3), (int) (y - 3), (int) (textX + width + 2), (int) (y + height + 2), bgColor);
        }

        if (brdToggle) {
            drawBorder(context, (int) (textX - 3), (int) (y - 3), width + 5, height + 5, brdColor);
        }

        context.text(client.font, text, (int) textX + 1, (int) y + 1, textColor, !bgToggle);
    }

    private String getDefense() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui == null) {
            return defense;
        }

        InGameHudAccessor hud = (InGameHudAccessor) client.gui.hud;
        Component overlay = hud.legends$getOverlayMessage();
        if (overlay == null) {
            return defense;
        }

        DefenseMatch match = findDefenseMatch(overlay.getString());
        if (match != null) {
            defense = match.value();
        }

        return defense;
    }

    public double getTextCenterOffsetX() {
        double x = this.x;
        double edgeX = x + this.getWidth();
        double textW = getWidth();


        return edgeX - getVisualWidth() - textW/2;
    }

    public double getTextCenterOffsetY() {
        double y = this.y;
        double edgeY = y + this.getHeight();
        double textH = getHeight();

        return edgeY - getVisualHeight() - textH/2;
    }

    private static DefenseMatch findDefenseMatch(String text) {
        Matcher matcher = DEF_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }

        String value = matcher.group(1);
        if (value == null) {
            return null;
        }

        return new DefenseMatch(matcher.start(), matcher.end(), value);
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

    private record DefenseMatch(int start, int end, String value) {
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

        return client.font.width(defense);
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
                        0x80000000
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
                        0xFFFFFFFF
                ),
                HudSetting.color("textColor", "Text Color",
                        () -> true,
                        () -> WidgetConfigManager.getInt(w, "textColor", 0xFF54FC54),
                        c -> WidgetConfigManager.setInt(w, "textColor", c, true),
                        0xFF54FC54
                ),
                HudSetting.section("Alignment"),
                HudSetting.dropdown(TextAlignment.SETTING_KEY, "Text Align",
                        () -> WidgetConfigManager.getBool(w, "textToggle", true),
                        () -> WidgetConfigManager.getString(w, TextAlignment.SETTING_KEY, TextAlignment.DEFAULT_ID),
                        value -> TextAlignment.setForWidgetPreservingLeft(this, value, TextAlignment.DEFAULT_ID),
                        TextAlignment.DEFAULT_ID,
                        TextAlignment.options()
                )
        );
    }
}
