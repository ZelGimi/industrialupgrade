package com.denfop.items;


import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;


public class ItemPipette extends ItemFluidContainer implements IItemTab {

    public ItemPipette(ResourceKey<Item> key) {
        super(key, 10000, ModConfig.itemInt("pipette_capacity", 1));

    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Item.TooltipContext level, TooltipDisplay display, Consumer<Component> list, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, level, display, list, tooltipFlag);
        list.accept(Component.literal(Localization.translate("iu.pipette.info")));
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this));
        }
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (!world.isClientSide() && player.isShiftKeyDown()) {
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
            var handler = ItemAccess.forPlayerSlot(player, slot).oneByOne().getCapability(Capabilities.Fluid.ITEM);
            if (handler != null && handler.size() > 0) {
                var fluid = handler.getResource(0);
                if (!fluid.isEmpty()) {
                    try (Transaction transaction = Transaction.openRoot()) {
                        int amount = handler.extract(0, fluid, handler.getAmountAsInt(0), transaction);
                        if (amount > 0) {
                            transaction.commit();
                            return InteractionResult.SUCCESS_SERVER;
                        }
                    }
                }
            }
        }

        return InteractionResult.PASS;
    }


    public boolean canfill(Fluid fluid) {
        return true;
    }


}
