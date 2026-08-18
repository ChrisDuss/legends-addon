package legends.ultra.cool.addons.dialogue;

import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;

public class DialogueQueue {
    private final String speakerName;
    private final int targetEntityId;
    private final LivingEntity target;
    private final Text message;

    public DialogueQueue(String speakerName, int targetEntityId, LivingEntity t, Text m) {
        this.speakerName = speakerName;
        this.targetEntityId = targetEntityId;
        target  = t;
        message = m;
    }

    public String getSpeakerName() {
        return speakerName;
    }

    public int getTargetEntityId() {
        return targetEntityId;
    }

    public LivingEntity getTarget() {
        return target;
    }

    public Text getMessage() {
        return message;
    }
}
