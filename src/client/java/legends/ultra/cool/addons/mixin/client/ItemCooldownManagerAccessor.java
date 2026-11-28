package legends.ultra.cool.addons.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;

@Mixin(ItemCooldowns.class)
public interface ItemCooldownManagerAccessor {
    @Accessor("cooldowns")
    Map<Identifier, ?> legends$getEntries();

    @Accessor("tickCount")
    int legends$getTick();
}
