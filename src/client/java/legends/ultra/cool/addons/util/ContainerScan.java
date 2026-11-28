package legends.ultra.cool.addons.util;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ContainerScan {
    public static boolean containerHasItem(Item target) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return false;

        NonNullList<Slot> slots = screen.getMenu().slots;
        int containerSlotCount = getContainerSlotCount(slots);
        for (int i = 0; i < containerSlotCount; i++) {
            Slot slot = slots.get(i);
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && stack.is(target)) {
                return true;
            }
        }
        return false;
    }

    public static boolean containerHasName(String name) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return false;

        NonNullList<Slot> slots = screen.getMenu().slots;
        int containerSlotCount = getContainerSlotCount(slots);
        for (int i = 0; i < containerSlotCount; i++) {
            Slot slot = slots.get(i);
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && Objects.equals(stack.getHoverName().toString().toLowerCase().replace(" ", "_"), "literal{"+name.toLowerCase()+"}")) {
                return true;
            }
        }
        return false;
    }

    public static boolean containerHasNameAndLore(String name, String lore) {

        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
            return false;
        }

        NonNullList<Slot> slots = screen.getMenu().slots;
        int containerSlotCount = getContainerSlotCount(slots);
        for (int i = 0; i < containerSlotCount; i++) {
            Slot slot = slots.get(i);
            ItemStack stack = slot.getItem();
            var loreComponent = stack.get(DataComponents.LORE);
            if (!stack.isEmpty() && stack.getHoverName().getString().toLowerCase().replace(" ", "_").equals(name.toLowerCase().replace(" ", "_")) &&
                    loreComponent != null && loreComponent.toString().contains(lore)) {
                return true;
            }
        }
        return false;
    }

    public static Pair<Integer, ItemStack> findFirst(Item target) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return null;

        int i = 0;
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && stack.is(target)) {
                return new Pair<>(i, stack.copy());
            }
            i++;
        }
        return null;
    }

    public static boolean containerHasMatching(Predicate<ItemStack> matcher) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return false;

        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && matcher.test(stack)) return true;
        }
        return false;
    }

    private static int getContainerSlotCount(NonNullList<Slot> slots) {
        return Math.max(0, slots.size() - 36);
    }

}
