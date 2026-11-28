package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.util.ContainerValueScanner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackTooltipMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true, require = 0)
    private void legends$addStackSellValueTotal(
            Item.TooltipContext context,
            Player player,
            TooltipFlag type,
            CallbackInfoReturnable<List<Component>> cir
    ) {
        cir.setReturnValue(ContainerValueScanner.withTotalSellValue(
                (ItemStack) (Object) this,
                cir.getReturnValue()
        ));
    }
}
