package com.denfop.items;


import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.blocks.BlockRubWood;
import com.denfop.blocks.BlockSwampRubWood;
import com.denfop.blocks.BlockTropicalRubWood;
import com.denfop.blocks.FluidName;
import com.denfop.sound.EnumSound;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class ItemLatexPipette extends ItemFluidContainer implements IItemTab {

    public ItemLatexPipette(ResourceKey<Item> key) {
        super(key, 100 * 20, ModConfig.itemInt("latex_pipette_capacity", 1));

    }

    public static boolean attemptExtract(Player player, Level world, BlockPos pos, Direction side, BlockState state,
                                         List<ItemStack> stacks, ItemStack stack) {
        if (state.getBlock() != IUItem.rubWood.getBlock().get()) return false;
        var rubber = state.getValue(BlockRubWood.stateProperty);
        return !rubber.isPlain() && rubber.facing == side
                && collectLatex(player, world, pos, stack, rubber.wet, stacks == null,
                rubber.wet ? state.setValue(BlockRubWood.stateProperty, rubber.getDry()) : state,
                state.setValue(BlockRubWood.stateProperty, BlockRubWood.RubberWoodState.plain_y));
    }

    public static boolean attemptTropicalExtract(Player player, Level world, BlockPos pos, Direction side, BlockState state,
                                                 List<ItemStack> stacks, ItemStack stack) {
        if (state.getBlock() != IUItem.tropicalRubWood.getBlock().get()) return false;
        var rubber = state.getValue(BlockTropicalRubWood.stateProperty);
        return !rubber.isPlain() && rubber.facing == side
                && collectLatex(player, world, pos, stack, rubber.wet, stacks == null,
                rubber.wet ? state.setValue(BlockTropicalRubWood.stateProperty, rubber.getDry()) : state,
                state.setValue(BlockTropicalRubWood.stateProperty, BlockTropicalRubWood.RubberWoodState.plain_y));
    }

    public static boolean attemptSwampExtract(Player player, Level world, BlockPos pos, Direction side, BlockState state,
                                              List<ItemStack> stacks, ItemStack stack) {
        if (state.getBlock() != IUItem.swampRubWood.getBlock().get()) return false;
        var rubber = state.getValue(BlockSwampRubWood.stateProperty);
        return !rubber.isPlain() && rubber.facing == side
                && collectLatex(player, world, pos, stack, rubber.wet, stacks == null,
                rubber.wet ? state.setValue(BlockSwampRubWood.stateProperty, rubber.getDry()) : state,
                state.setValue(BlockSwampRubWood.stateProperty, BlockSwampRubWood.RubberWoodState.plain_y));
    }

    private static boolean collectLatex(Player player, Level world, BlockPos pos, ItemStack stack, boolean wet,
                                        boolean fillPipette, BlockState dryState, BlockState plainState) {
        if (stack.isEmpty()) return false;
        ItemAccess access = ItemAccess.forStack(stack);
        if (player != null) {
            if (player.getMainHandItem() == stack) {
                access = ItemAccess.forPlayerSlot(player, player.getInventory().getSelectedSlot());
            } else if (player.getOffhandItem() == stack) {
                access = ItemAccess.forPlayerSlot(player, Inventory.SLOT_OFFHAND);
            }
        }
        ResourceHandler<FluidResource> tank = access.oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (tank == null || tank.size() == 0) return false;
        FluidResource latex = FluidResource.of(FluidName.fluidrawlatex.getInstance().get());
        try (Transaction probe = Transaction.openRoot()) {
            if (tank.insert(0, latex, 100, probe) != 100) return false;
        }

        if (wet) {
            if (world.isClientSide()) {
                if (player != null) player.playSound(EnumSound.Treetap.getSoundEvent(), 1F, 1F);
                return true;
            }
            if (!fillPipette) return world.setBlock(pos, dryState, 3);
            int amount = 100 * (world.getRandom().nextInt(3) + 1);
            try (Transaction transaction = Transaction.openRoot()) {
                if (tank.insert(0, latex, amount, transaction) < 100 || !world.setBlock(pos, dryState, 3)) return false;
                transaction.commit();
                return true;
            }
        }

        if (!world.isClientSide() && world.getRandom().nextInt(5) == 0) {
            world.setBlock(pos, plainState, 3);
        }
        if (world.getRandom().nextInt(5) != 0) return false;
        if (world.isClientSide()) return true;
        try (Transaction transaction = Transaction.openRoot()) {
            if (tank.insert(0, latex, 100, transaction) != 100) return false;
            transaction.commit();
            return true;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Item.TooltipContext level, TooltipDisplay display, Consumer<Component> list, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, level, display, list, tooltipFlag);
        list.accept(Component.literal(Localization.translate("iu.latex_pipette.info")));
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this));
        }
    }

    @Override
    public InteractionResult useOn(
            UseOnContext context
    ) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState state = world.getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        if (state.getBlock() == IUItem.rubWood.getBlock().get()) {
            if (attemptExtract(player, world, pos, side, state, null, stack)) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }
        if (state.getBlock() == IUItem.swampRubWood.getBlock().get()) {
            if (attemptSwampExtract(player, world, pos, side, state, null, stack)) {

                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }
        if (state.getBlock() == IUItem.tropicalRubWood.getBlock().get()) {
            if (attemptTropicalExtract(player, world, pos, side, state, null, stack)) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }


    public boolean canfill(Fluid fluid) {
        return fluid == FluidName.fluidrawlatex.getInstance().get();
    }


}
