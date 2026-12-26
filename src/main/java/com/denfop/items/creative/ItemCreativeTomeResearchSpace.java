package com.denfop.items.creative;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.api.space.IBody;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.fakebody.Data;
import com.denfop.tabs.IItemTab;
import net.minecraft.util.Util;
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
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

public class ItemCreativeTomeResearchSpace extends Item implements IItemTab {
    private String nameItem;

    public ItemCreativeTomeResearchSpace(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemCreativeTomeResearchSpace")).stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        p_41423_.accept(Component.translatable("iu.creative_tome_research.info"));
        p_41423_.accept(Component.translatable("iu.creative_tome_research.info1"));
    }


    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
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
            this.nameItem = "iu.creative_tome_research";
        }

        return this.nameItem;
    }

    @Override
    public InteractionResult use(
            @Nonnull final Level world,
            @Nonnull final Player player,
            @Nonnull final InteractionHand hand
    ) {
        ItemStack stack;
        if (!world.isClientSide()) {
            stack = player.getItemInHand(hand);

            final Map<String, Double> data = new HashMap<>();
            for (IBody body : SpaceNet.instance.getBodyList()) {

                data.put(body.getName(), 100D);
            }
            if (!data.isEmpty()) {
                SpaceNet.instance.getFakeSpaceSystem().copyData(data, player.getUUID());
            }
            return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
        }
        return super.use(world, player, hand);
    }

}
