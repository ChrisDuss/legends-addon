package legends.ultra.cool.addons.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface HandledScreenAccessor {
    @Accessor("leftPos")
    int legends$getX();

    @Accessor("topPos")
    int legends$getY();

    @Accessor("imageWidth")
    int legends$getBackgroundWidth();

    @Accessor("imageHeight")
    int legends$getBackgroundHeight();

    @Accessor("hoveredSlot")
    Slot legends$getFocusedSlot();
}
