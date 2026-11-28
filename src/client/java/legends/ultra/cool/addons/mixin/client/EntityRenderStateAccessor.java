package legends.ultra.cool.addons.mixin.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityRenderState.class)
public interface EntityRenderStateAccessor {

    @Accessor("nameTag")
    void legends$setDisplayName(Component text);

    @Accessor("nameTag")
    Component legends$getDisplayName();

    @Accessor("nameTagAttachment")
    Vec3 legends$getNameLabelPos();

    @Accessor("nameTagAttachment")
    void legends$setNameLabelPos(Vec3 pos);
}
