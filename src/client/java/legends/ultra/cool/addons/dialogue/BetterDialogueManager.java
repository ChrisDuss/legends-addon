package legends.ultra.cool.addons.dialogue;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.*;

public class BetterDialogueManager {
    private static final int POST_DIALOGUE_HOLD_TICKS = 40;

    private final Queue<DialogueQueue> queue = new ArrayDeque<>();
    private DialogueQueue activeDialogue;
    private final int dialogueDuration = 80;
    private int dialogueProgression = 0;
    private int finishedAtTick = -1;
    private boolean dialogueDone = false;

    public boolean renderDialogueText(DrawContext ctx, MinecraftClient client, Text text, int x, int y, int maxWidth, int textColor, boolean autoNext) {
        if (text == null) return false;

        String textS = text.getString();

        if (finishedAtTick < 0) {
            dialogueProgression++;
        }

        int progressionIndex = dialogueProgression;
        String subText = textS.substring(0, Math.min(textS.length(), progressionIndex));

        text = Text.literal(subText);

        List<OrderedText> lines = client.textRenderer.wrapLines(text, maxWidth);

        int lineHeight = client.textRenderer.fontHeight + 2;
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawText(
                    client.textRenderer,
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

    public boolean skipOrAdvance(MinecraftClient client) {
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

    public void addQueue(String speakerName, int targetEntityId, LivingEntity npc, Text dialogue) {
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

    private static int getCurrentTick(MinecraftClient client) {
        if (client == null || client.inGameHud == null) {
            return 0;
        }

        return client.inGameHud.getTicks();
    }
}
