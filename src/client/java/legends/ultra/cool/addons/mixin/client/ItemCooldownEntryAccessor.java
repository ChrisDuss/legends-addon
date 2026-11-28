package legends.ultra.cool.addons.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface ItemCooldownEntryAccessor {
    @Accessor("startTime")
    int legends$getStartTick();

    @Accessor("endTime")
    int legends$getEndTick();
}
