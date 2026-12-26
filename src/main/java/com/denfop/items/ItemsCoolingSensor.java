package com.denfop.items;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.componets.CoolComponent;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;


public class ItemsCoolingSensor extends Item implements IItemTab {
    private String nameItem;

    public ItemsCoolingSensor(ResourceKey<Item> key) {
        super(new Item.Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemsCoolingSensor")).stacksTo(1).setNoCombineRepair());
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.cool_sensor.info")));
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", BuiltInRegistries.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "iu.cooling_sensor";
        }

        return this.nameItem;
    }


    @Override
    public InteractionResult onItemUseFirst(ItemStack stack,
                                            UseOnContext p_41427_) {
        Player player = p_41427_.getPlayer();
        Level world = p_41427_.getLevel();
        BlockPos pos = p_41427_.getClickedPos();
        InteractionHand hand = p_41427_.getHand();
        if (!world.isClientSide()) {
            BlockEntity tileEntity = world.getBlockEntity(pos);
            if (tileEntity instanceof BlockEntityInventory) {
                BlockEntityInventory tileEntityInventory = (BlockEntityInventory) tileEntity;
                CoolComponent component = tileEntityInventory.getComp(CoolComponent.class);
                if (component == null) {
                    return InteractionResult.PASS;
                }
                IUCore.proxy.messagePlayer(
                        player,
                        Localization.translate("iu.temperature") + String.format(
                                "%.2f",
                                component.getEnergy()
                        ) + "°C" + "/" + component.getCapacity() + "°C"
                );
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

}
