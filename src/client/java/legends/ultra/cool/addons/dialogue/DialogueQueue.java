package legends.ultra.cool.addons.dialogue;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class DialogueQueue {
    private final String speakerName;
    private final int targetEntityId;
    private final LivingEntity target;
    private final Component message;

    public DialogueQueue(String speakerName, int targetEntityId, LivingEntity t, Component m) {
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

    public Component getMessage() {
        return message;
    }
}
