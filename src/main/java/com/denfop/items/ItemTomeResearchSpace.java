package com.denfop.items;

import net.minecraft.resources.ResourceKey;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.api.space.SpaceNet;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.ModUtils;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.Map;
import java.util.UUID;

public class ItemTomeResearchSpace extends Item implements IItemTab {
    private String nameItem;

    public ItemTomeResearchSpace(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemTomeResearchSpace")).stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("iu.tome_research.transfer"));
        tooltip.accept(Component.translatable("iu.tome_research1"));
        tooltip.accept(Component.translatable("iu.tome_research2"));
        CompoundTag tag = ModUtils.nbtOrNull(stack);
        UUID owner = tag == null ? null : tag.read("uuid", UUIDUtil.CODEC).orElse(null);
        if (owner == null) {
            tooltip.accept(Component.translatable("iu.tome_research.owner.empty"));
            return;
        }
        Level level = context == null ? null : context.level();
        Player source = level == null ? null : level.getPlayerByUUID(owner);
        String name = source == null ? tag.getStringOr("ownerName", "") : source.getGameProfile().name();
        tooltip.accept(name.isEmpty() ? Component.translatable("iu.tome_research.owner.uuid", owner.toString())
                : Component.translatable("iu.tome_research.owner", name));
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
            this.nameItem = "iu.tome_research";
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
            final CompoundTag nbt = ModUtils.nbt(stack);
            if (player.isShiftKeyDown()) {
                nbt.store("uuid", UUIDUtil.CODEC, player.getUUID());
                nbt.putString("ownerName", player.getGameProfile().name());
            } else {
                UUID uuid = nbt.read("uuid", UUIDUtil.CODEC).orElse(null);
                if (uuid == null) return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
                final Map<String, Double> data = SpaceNet.instance
                        .getFakeSpaceSystem()
                        .getDataFromUUID(uuid);
                if (data != null && !data.isEmpty()) {
                    SpaceNet.instance.getFakeSpaceSystem().copyData(data, player.getUUID());
                }
            }
            return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
        }
        return super.use(world, player, hand);
    }

}
