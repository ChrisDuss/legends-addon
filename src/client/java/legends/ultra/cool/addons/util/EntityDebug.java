package legends.ultra.cool.addons.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueOutput;

public class EntityDebug {
    private static final Pattern HEALTH_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*/\\s*(\\d+(?:[.,]\\d+)?)");

    public static String dumpTargetFiltered(LivingEntity e) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return null;
        if (!(e instanceof LivingEntity mob)) {
            client.player.sendSystemMessage(Component.literal("[LegendsAddon] Target is not a LivingEntity"));
            return null;
        }

        String mobName = mob.getDisplayName().getString();
        double[] mobStats = getMobStats(mob);
        double maxHp = mobStats[1];
        double itemDef = mobStats[2];
        double itemDmg = mobStats[3];

        return "\nMob: " + mobName + "\nMaxHP: " + maxHp + "\ndef: " + itemDef + "\ndmg: " + itemDmg;
    }

    public static double[] getMobStats(LivingEntity e) {
        ItemStack main = e.getMainHandItem();
        String mobName = e.getDisplayName().getString();

        double maxHp = e.getMaxHealth();
        double currentHp = e.getHealth();
        int itemDef = readCustomInt(main, "def");
        int itemDmg = readCustomInt(main, "dmg");

        Matcher matcher = HEALTH_PATTERN.matcher(mobName);
        if (matcher.find()) {
            currentHp = parseNumber(matcher.group(1));
            maxHp = parseNumber(matcher.group(2));
        }

        return new double[]{currentHp, maxHp, itemDef, itemDmg};
    }

    private static int readCustomInt(ItemStack stack, String key) {
        if (stack.isEmpty()) return 0;

        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.isEmpty()) return 0;

        CompoundTag nbt = custom.copyTag();
        return nbt.getInt(key).orElse(0);
    }

    private static double parseNumber(String value) {
        return Double.parseDouble(value.replace(',', '.'));
    }

    public static CompoundTag getEntityFullNbt(LivingEntity entity) {
        if (entity == null) {
            return new CompoundTag();
        }
        try {
            TagValueOutput writeView = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
            entity.saveWithoutId(writeView);
            CompoundTag nbt = writeView.buildResult();
            if (!nbt.contains("id")) {
                Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
                if (id != null) {
                    nbt.putString("id", id.toString());
                }
            }
            return nbt;
        } catch (Exception e) {
            return new CompoundTag();
        }
    }
}
