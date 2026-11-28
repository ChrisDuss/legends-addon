package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.util.CustomNameplateState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class EntityRenderStateCustomNameplateMixin implements CustomNameplateState {
    @Unique
    private Component legends$customNameplate;

    @Unique
    private Vec3 legends$customNameplatePos;

    @Unique
    private Component legends$customNameText;

    @Unique
    private Component legends$customStatsText;

    @Unique
    private double legends$Health;

    @Unique
    private double legends$MaxHealth;

    @Override
    public Component legends$getCustomNameplate() {
        return this.legends$customNameplate;
    }

    @Override
    public void legends$setCustomNameplate(Component text) {
        this.legends$customNameplate = text;
    }

    @Override
    public Vec3 legends$getCustomNameplatePos() {
        return this.legends$customNameplatePos;
    }

    @Override
    public void legends$setCustomNameplatePos(Vec3 pos) {
        this.legends$customNameplatePos = pos;
    }

    @Override
    public Component legends$getCustomNameText() {
        return this.legends$customNameText;
    }

    @Override
    public void legends$setCustomNameText(Component text) {
        this.legends$customNameText = text;
    }

    @Override
    public Component legends$getCustomStatsText() {
        return this.legends$customStatsText;
    }

    @Override
    public void legends$setCustomStatsText(Component text) {
        this.legends$customStatsText = text;
    }

    @Override
    public double legends$getHealth() {
        return this.legends$Health;
    }

    @Override
    public void legends$setHealth(double value) {
        this.legends$Health = value;
    }

    @Override
    public double legends$getMaxHealth() {
        return this.legends$MaxHealth;
    }

    @Override
    public void legends$setMaxHealth(double value) {
        this.legends$MaxHealth = value;
    }
}
