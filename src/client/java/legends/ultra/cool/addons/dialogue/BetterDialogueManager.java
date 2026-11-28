package legends.ultra.cool.addons.dialogue;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

public class BetterDialogueManager {
    private static final int POST_DIALOGUE_HOLD_TICKS = 40;

    private final Queue<DialogueQueue> queue = new ArrayDeque<>();
    private DialogueQueue activeDialogue;
    private final int dialogueDuration = 80;
    private int dialogueProgression = 0;
    private int finishedAtTick = -1;
    private boolean dialogueDone = false;

    public boolean renderDialogueText(GuiGraphicsExtractor ctx, Minecraft client, Component text, int x, int y, int maxWidth, int textColor, boolean autoNext) {
        if (text == null) return false;

        String textS = text.getString();

        if (finishedAtTick < 0) {
            dialogueProgression++;
        }

        int progressionIndex = dialogueProgression;
        String subText = textS.substring(0, Math.min(textS.length(), progressionIndex));

        text = Component.literal(subText);

        List<FormattedCharSequence> lines = client.font.split(text, maxWidth);

        int lineHeight = client.font.lineHeight + 2;
        for (int i = 0; i < lines.size(); i++) {
            ctx.text(
                    client.font,
                    lines.get(i),
                    x,
                    y + 10 + i * lineHeight,
                    textColor,
                    false
            );
        }

        if (subText.length() >= textS.length()) {
            dialogueDone = true;
            int now = getCurrentTick(client);
            if (finishedAtTick < 0) {
                finishedAtTick = now;
            }

            if (autoNext && now - finishedAtTick >= POST_DIALOGUE_HOLD_TICKS) {
                advance();
                return true;
            }
        }

        return false;
    }

    public boolean dialogueDone() {
        return dialogueDone;
    }

    public boolean skipOrAdvance(Minecraft client) {
        DialogueQueue dialogue = getActiveDialogue();
        if (dialogue == null || dialogue.getMessage() == null) {
            return false;
        }

        if (dialogueDone) {
            advance();
            return true;
        }

        String text = dialogue.getMessage().getString();

        dialogueProgression = text.length();
        dialogueDone = true;
        finishedAtTick = getCurrentTick(client);
        return true;
    }

    public void addQueue(String speakerName, int targetEntityId, LivingEntity npc, Component dialogue) {
        queue.offer(new DialogueQueue(speakerName, targetEntityId, npc, dialogue));
    }

    public boolean hasDialogue() {
        return activeDialogue != null || !queue.isEmpty();
    }

    public DialogueQueue getActiveDialogue() {
        if (activeDialogue == null) {
            activeDialogue = queue.poll();
            dialogueProgression = 0;
            finishedAtTick = -1;
            dialogueDone = false;
        }

        return activeDialogue;
    }

    public void advance() {
        activeDialogue = null;
        dialogueProgression = 0;
        finishedAtTick = -1;
        dialogueDone = false;
    }

    public void clear() {
        queue.clear();
        activeDialogue = null;
        dialogueProgression = 0;
        finishedAtTick = -1;
        dialogueDone = false;
    }

    private static int getCurrentTick(Minecraft client) {
        if (client == null || client.gui == null) {
            return 0;
        }

        return client.gui.hud.getGuiTicks();
    }
}
