package legends.ultra.cool.addons.mixin.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mannequin.class)
public interface MannequinDescriptionInvoker {
    @Invoker("getDescription")
    Component legends$getDescription();
}
