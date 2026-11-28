package legends.ultra.cool.addons.hud.widget.otherTypes;

import legends.ultra.cool.addons.dialogue.BetterDialogueManager;
import legends.ultra.cool.addons.dialogue.DialogueQueue;
import legends.ultra.cool.addons.data.WidgetConfigManager;
import legends.ultra.cool.addons.hud.HudWidget;
import legends.ultra.cool.addons.util.AddonServerGate;
import net.minecraft.client.Minecraft;
import legends.ultra.cool.addons.mixin.client.MannequinDescriptionInvoker;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BetterDialogueWidget extends HudWidget {
    public static final String WIDGET_NAME = "Better Dialogue";
    private static final String PREFIX_NPC = "[NPC]";
    private static final String PREFIX_PLAYER = "[YOU]";
    private static final Pattern DIALOGUE_PATTERN = Pattern.compile(".*?\\[(?:NPC|YOU)\\]\\s*(.+?)\\s*>>\\s*(.+)$");
    private static final String AUTO_LOCK_KEY = "autoLock";
    private static final String AUTO_PAN_KEY = "autoPan";
    private static final String AUTO_NEXT_KEY = "autoNext";
    private static final String BG_TOGGLE_KEY = "bgToggle";
    private static final String BG_COLOR_KEY = "bgColor";
    private static final String BORDER_TOGGLE_KEY = "brdToggle";
    private static final String BORDER_COLOR_KEY = "brdColor";
    private static final String TEXT_COLOR_KEY = "textColor";
    private static final boolean DEFAULT_AUTO_LOCK = false;
    private static final boolean DEFAULT_AUTO_PAN = false;
    private static final boolean DEFAULT_AUTO_NEXT = true;
    private static final boolean DEFAULT_BG_TOGGLE = true;
    private static final boolean DEFAULT_BORDER_TOGGLE = true;
    private static final int DEFAULT_BG_COLOR = 0xFF000000;
    private static final int DEFAULT_BORDER_COLOR = 0xFFFFFFFF;
    private static final int DEFAULT_TEXT_COLOR = 0xFFFFFFFF;
    private static final float AUTO_PAN_SPEED = 0.12f;
    private static final double PLAYER_FALLBACK_RADIUS_SQUARED = 4.0D;

    public static BetterDialogueWidget INSTANCE;
    private static boolean spaceActionDown;

    private static String activeSpeakerName;
    private static Component activeMessage;
    private static int activeTargetEntityId = -1;
    private static int activeUntilTick = Integer.MIN_VALUE;
    private static int lastResolveTick = Integer.MIN_VALUE;
    private static int dialogueDuration = 160;
    private static DialogueQueue resolvedDialogue;

    public BetterDialogueWidget() {
        super(WIDGET_NAME, 0, 0);
        INSTANCE = this;
    }

    public static boolean isEnabledGlobal() {
        return AddonServerGate.shouldRunOnCurrentServer() && INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean shouldAutoLock() {
        return WidgetConfigManager.getBool(WIDGET_NAME, AUTO_LOCK_KEY, DEFAULT_AUTO_LOCK);
    }

    public static boolean shouldAutoPan() {
        return WidgetConfigManager.getBool(WIDGET_NAME, AUTO_PAN_KEY, DEFAULT_AUTO_PAN);
    }

    public static boolean shouldAutoNext() {
        return WidgetConfigManager.getBool(WIDGET_NAME, AUTO_NEXT_KEY, DEFAULT_AUTO_NEXT);
    }

    public static boolean shouldShowBackground() {
        return WidgetConfigManager.getBool(WIDGET_NAME, BG_TOGGLE_KEY, DEFAULT_BG_TOGGLE);
    }

    public static int backgroundColor() {
        return WidgetConfigManager.getInt(WIDGET_NAME, BG_COLOR_KEY, DEFAULT_BG_COLOR);
    }

    public static boolean shouldShowBorder() {
        return WidgetConfigManager.getBool(WIDGET_NAME, BORDER_TOGGLE_KEY, DEFAULT_BORDER_TOGGLE);
    }

    public static int borderColor() {
        return WidgetConfigManager.getInt(WIDGET_NAME, BORDER_COLOR_KEY, DEFAULT_BORDER_COLOR);
    }

    public static int textColor() {
        return WidgetConfigManager.getInt(WIDGET_NAME, TEXT_COLOR_KEY, DEFAULT_TEXT_COLOR);
    }

    public static void setAutoLock(boolean value) {
        WidgetConfigManager.setBool(WIDGET_NAME, AUTO_LOCK_KEY, value, true);
    }

    public static void setAutoPan(boolean value) {
        WidgetConfigManager.setBool(WIDGET_NAME, AUTO_PAN_KEY, value, true);
    }

    public static void setAutoNext(boolean value) {
        WidgetConfigManager.setBool(WIDGET_NAME, AUTO_NEXT_KEY, value, true);
    }

    public static boolean shouldLockPlayerInput() {
        return shouldAutoLock() && hasActiveDialogue();
    }

    public static boolean handleDialogueAction() {
        return hasActiveDialogue()
                && INSTANCE != null
                && INSTANCE.manager.skipOrAdvance(Minecraft.getInstance());
    }

    public static boolean handleSpaceDialogueAction(boolean pressed) {
        if (!pressed) {
            spaceActionDown = false;
            return false;
        }

        if (!hasActiveDialogue()) {
            return false;
        }

        if (spaceActionDown) {
            return true;
        }

        spaceActionDown = true;
        return handleDialogueAction();
    }

    public static void tickAutoPan(Minecraft client) {
        if (!shouldAutoPan() || !hasActiveDialogue() || client == null || client.player == null) {
            return;
        }

        Entity target = getActiveTargetEntity();
        if (target == null) {
            return;
        }

        Vec3 origin = client.player.getEyePosition();
        Vec3 destination = target.getEyePosition();
        double dx = destination.x - origin.x;
        double dy = destination.y - origin.y;
        double dz = destination.z - origin.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        if (horizontalDistance < 1.0E-4D) {
            return;
        }

        float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float targetPitch = (float) (-(Mth.atan2(dy, horizontalDistance) * (180.0D / Math.PI)));
        float yaw = Mth.rotLerp(AUTO_PAN_SPEED, client.player.getYRot(), targetYaw);
        float pitch = Mth.lerp(AUTO_PAN_SPEED, client.player.getXRot(), Mth.clamp(targetPitch, -90.0F, 90.0F));

        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
        client.player.setYHeadRot(yaw);
    }

    public static boolean isNpcMessage(Component message) {
        if (message == null) return false;
        String raw = message.getString();
        return raw != null && (raw.contains(PREFIX_NPC) || raw.contains(PREFIX_PLAYER));
    }

    public static boolean captureNpcMessage(Component message) {
        if (message == null) {
            clearActiveDialogue();
            return false;
        }

        DialogueMatch match = parseDialogue(message.getString());
        if (match == null) {
            return false;
        }

        Minecraft client = Minecraft.getInstance();
        String speakerName = match.speakerName().trim();
        Component messageText = extractStyledSubstring(message, match.messageStart(), match.messageEnd());
        int targetEntityId = resolveClosestNpcEntityId(client, speakerName);
        if (client != null
                && client.player != null
                && speakerContainsEntityName(speakerName, normalizeName(client.player.getName().getString()))) {
            targetEntityId = client.player.getId();
        }
        if (messageText == null || messageText.getString().isBlank()) {
            clearActiveDialogue();
            return false;
        }

        LivingEntity target = null;
        if (client != null && client.level != null && targetEntityId >= 0) {
            Entity entity = client.level.getEntity(targetEntityId);
            if (entity instanceof LivingEntity living) {
                target = living;
            }
        }
        if (INSTANCE != null) {
            INSTANCE.manager.addQueue(speakerName, targetEntityId, target, messageText.copy());
            if (resolvedDialogue == null) {
                lastResolveTick = Integer.MIN_VALUE;
            }
        }
        return true;
    }

    public static boolean hasActiveDialogue() {
        return hasActiveDialogue(Minecraft.getInstance());
    }

    public static String getActiveSpeakerName() {
        if (!hasActiveDialogue()) {
            return "";
        }

        DialogueQueue dialogue = INSTANCE.manager.getActiveDialogue();
        return dialogue == null || dialogue.getSpeakerName() == null ? "" : dialogue.getSpeakerName();
    }

    public static Component getActiveMessage() {
        if (!hasActiveDialogue()) {
            return null;
        }

        DialogueQueue dialogue = INSTANCE.manager.getActiveDialogue();
        return dialogue == null || dialogue.getMessage() == null ? null : dialogue.getMessage().copy();
    }

    public static int getActiveTargetEntityId() {
        Minecraft client = Minecraft.getInstance();
        if (!hasActiveDialogue(client)) {
            return -1;
        }

        if (activeTargetEntityId >= 0) {
            return activeTargetEntityId;
        }

        DialogueQueue dialogue = INSTANCE.manager.getActiveDialogue();
        return dialogue == null ? -1 : dialogue.getTargetEntityId();
    }

    public static Entity getActiveTargetEntity() {
        Minecraft client = Minecraft.getInstance();
        int entityId = getActiveTargetEntityId();
        if (client == null || client.level == null || entityId < 0) {
            return null;
        }

        return client.level.getEntity(entityId);
    }


    public static void clearActiveDialogue() {
        activeSpeakerName = null;
        activeMessage = null;
        activeTargetEntityId = -1;
        activeUntilTick = Integer.MIN_VALUE;
        lastResolveTick = Integer.MIN_VALUE;
        resolvedDialogue = null;
        if (INSTANCE != null) {
            INSTANCE.manager.clear();
        }
    }

    private static final float PREVIEW_BODY_YAW = 150f;
    private static final float PREVIEW_RENDER_X_SLANT = -22f;
    private static final float PREVIEW_TARGET_PIXELS = 25f;

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void drawFixedHeadEntity(GuiGraphicsExtractor context, LivingEntity entity, int x1, int y1, int x2, int y2, int size) {
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1f);
        state.lightCoords = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;

        if (state instanceof LivingEntityRenderState livingState) {
            livingState.bodyRot = PREVIEW_BODY_YAW;
            livingState.yRot = 0f;
            livingState.xRot = 0f;
            livingState.scale = 1f;
        }

        float slantRadians = PREVIEW_RENDER_X_SLANT * ((float) Math.PI / 180f);
        Quaternionf rotation = new Quaternionf()
                .rotateZ((float) Math.PI)
                .rotateX(slantRadians);
        Quaternionf overrideRotation = new Quaternionf()
                .rotateX(slantRadians);
        Vector3f translation = new Vector3f(0f, (state.boundingBoxHeight / 1.3f), 0f);

        context.entity(state, size, translation, rotation, overrideRotation, x1, y1, x2, y2);
    }

    private int previewScale(LivingEntity entity) {
        float largest = Math.max(entity.getBbWidth(), entity.getBbHeight());
        return Math.max(125, Math.min(125, Math.round(PREVIEW_TARGET_PIXELS / Math.max(1f, largest))));
    }

    private final BetterDialogueManager manager = new BetterDialogueManager();

    @Override
    public void render(GuiGraphicsExtractor context) {
        if (!hasActiveDialogue()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        DialogueQueue dial = manager.getActiveDialogue();
        if (dial == null || dial.getMessage() == null) {
            return;
        }

        Entity resolvedTarget = getActiveTargetEntity();
        LivingEntity target = resolvedTarget instanceof LivingEntity living ? living : dial.getTarget();
        Component text = dial.getMessage();

        int padding = 15;
        int screenWidth = context.guiWidth();
        int screenHeight = context.guiHeight();
        int centerX = screenWidth / 2;
        int width = (int) (0.6 * screenWidth);
        int height = (int) (0.25 * screenHeight);

        Component skipText = Component.literal("Skip >");
        Component nextText = Component.literal("Next >");

        int entityWidth = target == null ? 0 : (int) (width * 0.2);

        int x = centerX - width / 2;
        int y = screenHeight - height - 25;
        int textX = x + entityWidth;

        int configuredTextColor = textColor();

        //context.fill(0, 0, screenWidth, screenHeight, 0x80000000);
        if (shouldShowBackground()) {
            context.fill(x - padding, y - padding, x + width + padding, y + height + padding, backgroundColor());
        }
        if (shouldShowBorder()) {
            drawBorder(context, x - padding, y - padding, width + padding * 2, height + padding * 2, borderColor());
        }
        if (target != null) {
            drawFixedHeadEntity(context, target, x, y, x + entityWidth, y + height, previewScale(target));
        }
        context.text(
                client.font,
                manager.dialogueDone() ? nextText : skipText,
                x + width - client.font.width(manager.dialogueDone() ? nextText : skipText),
                y + height - client.font.lineHeight,
                configuredTextColor,
                false);

        int maxTextWidth = (width - entityWidth) - padding;

        manager.renderDialogueText(context, client, text, textX, y, maxTextWidth, configuredTextColor, shouldAutoNext());
    }

    @Override
    public double getWidth() {
        return 0;
    }

    @Override
    public double getHeight() {
        return 0;
    }

    @Override
    public boolean hasSettings() {
        return true;
    }

    @Override
    public List<HudSetting> getSettings() {
        return List.of(
                HudSetting.section("Style"),
                HudSetting.toggle(
                        BG_TOGGLE_KEY, "Background",
                        () -> true,
                        BetterDialogueWidget::shouldShowBackground,
                        value -> WidgetConfigManager.setBool(WIDGET_NAME, BG_TOGGLE_KEY, value, true),
                        DEFAULT_BG_TOGGLE
                ),
                HudSetting.color(
                        BG_COLOR_KEY, "BG Color",
                        BetterDialogueWidget::shouldShowBackground,
                        BetterDialogueWidget::backgroundColor,
                        value -> WidgetConfigManager.setInt(WIDGET_NAME, BG_COLOR_KEY, value, true),
                        DEFAULT_BG_COLOR
                ),
                HudSetting.toggle(
                        BORDER_TOGGLE_KEY, "Border",
                        () -> true,
                        BetterDialogueWidget::shouldShowBorder,
                        value -> WidgetConfigManager.setBool(WIDGET_NAME, BORDER_TOGGLE_KEY, value, true),
                        DEFAULT_BORDER_TOGGLE
                ),
                HudSetting.color(
                        BORDER_COLOR_KEY, "Border Color",
                        BetterDialogueWidget::shouldShowBorder,
                        BetterDialogueWidget::borderColor,
                        value -> WidgetConfigManager.setInt(WIDGET_NAME, BORDER_COLOR_KEY, value, true),
                        DEFAULT_BORDER_COLOR
                ),
                HudSetting.color(
                        TEXT_COLOR_KEY, "Text Color",
                        () -> true,
                        BetterDialogueWidget::textColor,
                        value -> WidgetConfigManager.setInt(WIDGET_NAME, TEXT_COLOR_KEY, value, true),
                        DEFAULT_TEXT_COLOR
                ),
                HudSetting.section("Dialogue option"),
                HudSetting.toggle(
                        AUTO_LOCK_KEY, "Auto lock",
                        () -> true,
                        BetterDialogueWidget::shouldAutoLock,
                        BetterDialogueWidget::setAutoLock,
                        DEFAULT_AUTO_LOCK
                ),
                HudSetting.toggle(
                        AUTO_PAN_KEY, "Auto pan",
                        () -> true,
                        BetterDialogueWidget::shouldAutoPan,
                        BetterDialogueWidget::setAutoPan,
                        DEFAULT_AUTO_PAN
                ),
                HudSetting.toggle(
                        AUTO_NEXT_KEY, "Auto next",
                        () -> true,
                        BetterDialogueWidget::shouldAutoNext,
                        BetterDialogueWidget::setAutoNext,
                        DEFAULT_AUTO_NEXT
                )
        );
    }

    private static boolean hasActiveDialogue(Minecraft client) {
        if (!isEnabledGlobal() || INSTANCE == null || !INSTANCE.manager.hasDialogue()) {
            return false;
        }

        ensureResolvedTarget(client);

        return true;
    }

    private static void ensureResolvedTarget(Minecraft client) {
        DialogueQueue dialogue = INSTANCE.manager.getActiveDialogue();
        if (dialogue == null) {
            activeSpeakerName = null;
            activeMessage = null;
            activeTargetEntityId = -1;
            resolvedDialogue = null;
            return;
        }

        if (dialogue != resolvedDialogue) {
            resolvedDialogue = dialogue;
            activeSpeakerName = dialogue.getSpeakerName();
            activeMessage = dialogue.getMessage();
            activeTargetEntityId = dialogue.getTargetEntityId();
            activeUntilTick = getCurrentTick(client) + dialogueDuration;
            lastResolveTick = Integer.MIN_VALUE;
        }

        int now = getCurrentTick(client);
        if (now == lastResolveTick) {
            return;
        }

        lastResolveTick = now;

        if (client == null || client.level == null) {
            activeTargetEntityId = -1;
            return;
        }

        Entity current = activeTargetEntityId >= 0 ? client.level.getEntity(activeTargetEntityId) : null;
        if (current != null && matchesSpeaker(current, activeSpeakerName)) {
            if (!isPlayerTargetEntity(current)) {
                Entity playerTarget = findClosestPlayerTargetEntity(client, current);
                if (playerTarget != null) {
                    activeTargetEntityId = playerTarget.getId();
                }
            }
            return;
        }

        activeTargetEntityId = resolveClosestNpcEntityId(client, activeSpeakerName);
    }

    private static int resolveClosestNpcEntityId(Minecraft client, String speakerName) {
        if (client == null || client.level == null || client.player == null || speakerName == null || speakerName.isBlank()) {
            return -1;
        }

        int bestScore = Integer.MIN_VALUE;
        double bestDistance = Double.MAX_VALUE;
        Entity bestEntity = null;

        for (Entity entity : client.level.entitiesForRendering()) {
            if (!isEligibleNpcEntity(client, entity)) continue;
            int score = getSpeakerMatchScore(entity, speakerName);
            if (score < 0) continue;

            double distance = entity.distanceToSqr(client.player);
            if (score > bestScore || (score == bestScore && distance < bestDistance)) {
                bestScore = score;
                bestDistance = distance;
                bestEntity = entity;
            }
        }

        if (bestEntity == null) {
            return -1;
        }

        if (isPlayerTargetEntity(bestEntity)) {
            return bestEntity.getId();
        }

        Entity playerTarget = findClosestPlayerTargetEntity(client, bestEntity);
        return playerTarget == null ? bestEntity.getId() : playerTarget.getId();
    }

    private static boolean isEligibleNpcEntity(Minecraft client, Entity entity) {
        if (entity == null || entity == client.player) {
            return false;
        }

        return entity instanceof ClientAvatarEntity || entity instanceof ArmorStand;
    }

    private static Entity findClosestPlayerTargetEntity(Minecraft client, Entity origin) {
        if (client == null || client.level == null || origin == null) {
            return null;
        }

        Entity closest = null;
        double closestDistance = PLAYER_FALLBACK_RADIUS_SQUARED;

        for (Entity candidate : client.level.entitiesForRendering()) {
            if (candidate == null || candidate == origin || candidate == client.player) {
                continue;
            }

            if (!isPlayerTargetEntity(candidate)) {
                continue;
            }

            double distance = candidate.distanceToSqr(origin);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = candidate;
            }
        }

        return closest;
    }

    private static boolean isPlayerTargetEntity(Entity entity) {
        return entity instanceof Player || entity instanceof ClientAvatarEntity;
    }

    private static boolean matchesSpeaker(Entity entity, String speakerName) {
        return getSpeakerMatchScore(entity, speakerName) >= 0;
    }

    private static int getSpeakerMatchScore(Entity entity, String speakerName) {
        if (entity == null) {
            return -1;
        }

        String normalizedTarget = normalizeSpeakerSegment(speakerName);
        if (normalizedTarget.isBlank()) {
            return -1;
        }

        int bestScore = -1;
        for (String candidate : getCandidateNames(entity)) {
            int score = scoreNameMatch(normalizedTarget, candidate);
            if (score > bestScore) {
                bestScore = score;
            }
        }

        return bestScore;
    }

    private static Set<String> getCandidateNames(Entity entity) {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        addCandidateName(candidates, getMannequinName(entity));
        addCandidateName(candidates, entity.getDisplayName().getString());
        addCandidateName(candidates, entity.getName().getString());

        Component customName = entity.getCustomName();
        if (customName != null) {
            addCandidateName(candidates, customName.getString());
        }

        if (entity instanceof Player player) {
            addCandidateName(candidates, player.getGameProfile().name());
        }

        return candidates;
    }

    private static void addCandidateName(Set<String> candidates, String name) {
        String normalized = normalizeName(name);
        if (!normalized.isBlank()) {
            candidates.add(normalized);
        }
    }

    private static int scoreNameMatch(String target, String candidate) {
        if (target.isBlank() || candidate.isBlank()) {
            return -1;
        }

        if (candidate.equals(target)) {
            return 1000;
        }

        if (speakerContainsEntityName(target, candidate)) {
            return 950;
        }

        if (candidate.endsWith(" " + target)) {
            return 900;
        }

        if (containsWholePhrase(candidate, target)) {
            return 800;
        }

        if (target.endsWith(" " + candidate)) {
            return 700;
        }

        if (candidate.contains(target)) {
            return 600;
        }

        int targetWordMatches = countTargetWordMatches(target, candidate);
        if (targetWordMatches > 0) {
            return 500 + targetWordMatches;
        }

        int editDistance = levenshteinDistance(target, candidate);
        int maxLength = Math.max(target.length(), candidate.length());
        int allowedDistance = Math.max(1, maxLength / 3);
        if (editDistance <= allowedDistance) {
            return 300 - editDistance;
        }

        return -1;
    }

    private static boolean speakerContainsEntityName(String speakerSegment, String entityName) {
        String target = normalizeSpeakerSegment(speakerSegment);
        String candidate = normalizeSpeakerSegment(entityName);
        return !target.isBlank() && !candidate.isBlank() && containsWholePhrase(target, candidate);
    }

    private static boolean containsWholePhrase(String candidate, String target) {
        if (candidate.equals(target)) {
            return true;
        }

        return candidate.startsWith(target + " ")
                || candidate.endsWith(" " + target)
                || candidate.contains(" " + target + " ");
    }

    private static int countTargetWordMatches(String target, String candidate) {
        String[] targetWords = target.split(" ");
        String[] candidateWords = candidate.split(" ");
        int matches = 0;

        for (String targetWord : targetWords) {
            if (targetWord.isBlank()) {
                continue;
            }

            for (String candidateWord : candidateWords) {
                if (candidateWord.equals(targetWord)) {
                    matches++;
                    break;
                }
            }
        }

        return matches;
    }

    private static int levenshteinDistance(String left, String right) {
        int[] prev = new int[right.length() + 1];
        int[] curr = new int[right.length() + 1];

        for (int j = 0; j <= right.length(); j++) {
            prev[j] = j;
        }

        for (int i = 1; i <= left.length(); i++) {
            curr[0] = i;
            char leftChar = left.charAt(i - 1);

            for (int j = 1; j <= right.length(); j++) {
                int cost = leftChar == right.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }

            int[] swap = prev;
            prev = curr;
            curr = swap;
        }

        return prev[right.length()];
    }

    private static String getMannequinName(Entity entity) {
        if (entity instanceof Mannequin) {
            Component mannequinName = ((MannequinDescriptionInvoker) entity).legends$getDescription();
            if (mannequinName != null) {
                return mannequinName.getString();
            }
        }

        return "";
    }

    private static DialogueMatch parseDialogue(String raw) {
        if (raw == null) {
            return null;
        }

        Matcher matcher = DIALOGUE_PATTERN.matcher(raw);
        if (!matcher.matches()) {
            return null;
        }

        String speakerName = matcher.group(1);
        String message = matcher.group(2);
        if (speakerName == null || message == null) {
            return null;
        }

        int messageStart = matcher.start(2);
        int messageEnd = matcher.end(2);

        while (messageStart < messageEnd && Character.isWhitespace(raw.charAt(messageStart))) {
            messageStart++;
        }

        while (messageEnd > messageStart && Character.isWhitespace(raw.charAt(messageEnd - 1))) {
            messageEnd--;
        }

        return new DialogueMatch(speakerName, messageStart, messageEnd);
    }

    private static int getCurrentTick(Minecraft client) {
        if (client == null || client.gui == null) {
            return 0;
        }

        return client.gui.hud.getGuiTicks();
    }

    private static Component extractStyledSubstring(Component source, int start, int end) {
        if (source == null || start >= end) {
            return null;
        }

        MutableComponent result = Component.empty();
        int[] index = {0};

        source.visit((style, segment) -> {
            int segmentStart = index[0];
            int segmentEnd = segmentStart + segment.length();
            int copyStart = Math.max(start, segmentStart);
            int copyEnd = Math.min(end, segmentEnd);

            if (copyStart < copyEnd) {
                String piece = segment.substring(copyStart - segmentStart, copyEnd - segmentStart);
                result.append(Component.literal(piece).setStyle(style));
            }

            index[0] = segmentEnd;
            return Optional.empty();
        }, Style.EMPTY);

        return result;
    }

    private static String normalizeName(String name) {
        if (name == null) {
            return "";
        }

        int bracket = name.indexOf('[');
        if (bracket > 0) {
            name = name.substring(0, bracket);
        }

        name = name
                .replaceAll("[^\\p{L}\\p{Nd}]+", " ")
                .toLowerCase(Locale.ROOT)
                .trim();

        return name.replaceAll("\\s+", " ");
    }

    private static String normalizeSpeakerSegment(String name) {
        if (name == null) {
            return "";
        }

        name = name
                .replaceAll("[^\\p{L}\\p{Nd}]+", " ")
                .toLowerCase(Locale.ROOT)
                .trim();

        return name.replaceAll("\\s+", " ");
    }

    private record DialogueMatch(String speakerName, int messageStart, int messageEnd) {
    }
}
