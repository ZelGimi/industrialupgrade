package com.denfop.items;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockBase;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ItemDeplanner extends Item implements IItemTab {
    private String nameItem;

    public ItemDeplanner(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemDeplanner")).stacksTo(1).setNoCombineRepair());
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.deplanner.info")));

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
            this.nameItem = "item." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {

        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();

        BlockEntity tile = world.getBlockEntity(pos);

        if (tile instanceof IMainMultiBlock && !world.isClientSide()) {
            IMainMultiBlock mainMultiBlock = (IMainMultiBlock) tile;
            List<ItemStack> itemStackList = new ArrayList<>();

            if (mainMultiBlock.isFull()) {
                for (Map.Entry<BlockPos, ItemStack> entry : mainMultiBlock.getMultiBlockStucture().ItemStackMap.entrySet()) {
                    BlockPos pos1;
                    if (entry.getKey().equals(BlockPos.ZERO)) {
                        continue;
                    }
                    if (entry.getValue().isEmpty()) {
                        continue;
                    }


                    pos1 = switch (((BlockEntityMultiBlockBase) mainMultiBlock).getFacing()) {
                        case NORTH -> new BlockPos(entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ());
                        case EAST ->
                                new BlockPos(entry.getKey().getZ() * -1, entry.getKey().getY(), entry.getKey().getX());
                        case WEST ->
                                new BlockPos(entry.getKey().getZ(), entry.getKey().getY(), entry.getKey().getX() * -1);
                        case SOUTH ->
                                new BlockPos(entry.getKey().getX() * -1, entry.getKey().getY(), entry.getKey().getZ() * -1);
                        default -> throw new IllegalStateException("Unexpected value: ");
                    };
                    BlockEntityBase block = (BlockEntityBase) world.getBlockEntity(pos.offset(pos1));
                    itemStackList.add(block.getPickBlock(null, null));
                    world.removeBlockEntity(pos.offset(pos1));
                    world.setBlock(pos.offset(pos1), Blocks.AIR.defaultBlockState(), 3);

                }
                itemStackList.add(mainMultiBlock.getMultiBlockStucture().ItemStackMap.get(BlockPos.ZERO).copy());

                ((BlockEntityMultiBlockBase) mainMultiBlock).onUnloaded();
                world.removeBlockEntity(pos);
                world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

                if (!world.isClientSide()) {
                    for (ItemStack stack1 : itemStackList) {
                        ItemEntity entityItem = new ItemEntity(world, player.getX(), player.getY(), player.getZ(), stack1);
                        entityItem.setPickUpDelay(0);
                        world.addFreshEntity(entityItem);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }


}
