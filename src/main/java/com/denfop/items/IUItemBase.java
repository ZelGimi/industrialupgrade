package com.denfop.items;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.recipes.ScrapboxRecipeManager;
import com.denfop.tabs.IItemTab;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class IUItemBase extends Item implements IItemTab {
    private CreativeModeTab tabCore;
    private String nameItem;

    public IUItemBase(ResourceKey<Item> key) {
        this(key, null);
    }

    public IUItemBase(ResourceKey<Item> key, CreativeModeTab tabCore) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "IUItemBase")));
        this.tabCore = tabCore;
    }

    @Override
    public InteractionResult use(Level pLevel, Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is(IUItem.doublescrapBox.getItem())) {
            return super.use(pLevel, player, hand);
        } else {
            int i = 0;
            ItemStack stack = player.getItemInHand(hand);
            while (i < 9) {
                if (!pLevel.isClientSide()) {
                    ItemStack drop = ScrapboxRecipeManager.instance.getDrop(IUItem.scrapBox);
                    player.drop(drop, false);
                }
                i++;
            }
            stack.shrink(1);
            return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));

        }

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
            this.nameItem = pathBuilder.toString();
        }

        return this.nameItem + ".name";
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return this.tabCore == null ? IUCore.ItemTab : this.tabCore;
    }
}
