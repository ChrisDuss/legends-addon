package legends.ultra.cool.addons.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public interface CustomNameplateState {
    Component legends$getCustomNameplate();
    void legends$setCustomNameplate(Component text);

    Vec3 legends$getCustomNameplatePos();
    void legends$setCustomNameplatePos(Vec3 pos);

    Component legends$getCustomNameText();
    void legends$setCustomNameText(Component text);

    Component legends$getCustomStatsText();
    void legends$setCustomStatsText(Component text);

    double legends$getHealth();
    void legends$setHealth(double value);

    double legends$getMaxHealth();
    void legends$setMaxHealth(double value);
}
