package legends.ultra.cool.addons.mixin.client;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface InGameHudAccessor {
    @Accessor("overlayMessageString")
    Component legends$getOverlayMessage();

    @Accessor("overlayMessageString")
    void legends$setOverlayMessage(Component text);
}
