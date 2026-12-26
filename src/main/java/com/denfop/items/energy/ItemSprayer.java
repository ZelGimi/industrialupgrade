package com.denfop.items.energy;


import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.blocks.FluidName;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.ItemFluidContainer;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ItemSprayer extends ItemFluidContainer implements IItemTab {

    public ItemSprayer(ResourceKey<Item> key) {
        super(key, 8000, ModConfig.itemInt("sprayer_capacity", 1));
    }

    private static boolean canPlaceFoam(Level world, BlockPos pos, Target target) {
        if (target == Target.Any) {
            return world.getBlockState(pos).canBeReplaced();
        } else {
            return false;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Item.TooltipContext level, TooltipDisplay display, Consumer<Component> list, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, level, display, list, tooltipFlag);
        list.accept(Component.literal(Localization.translate("iu.sprayer.info")));
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (!world.isClientSide() && IUCore.keyboard.isChangeKeyDown(player)) {
            ItemStack stack = player.getItemInHand(hand);
            int mode = stack.getOrDefault(DataComponentsInit.MODE, 0);
            mode = mode == 0 ? 1 : 0;
            stack.set(DataComponentsInit.MODE, mode);
            String sMode = mode == 0 ? "iu.tooltip.mode.normal" : "iu.tooltip.mode.single";
            player.sendOverlayMessage(Component.translatable("iu.tooltip.mode", sMode));
        }
        return super.use(world, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (player == null) {
            return InteractionResult.PASS;
        }
        int slot = context.getHand() == InteractionHand.MAIN_HAND
                ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        var access = ItemAccess.forPlayerSlot(player, slot).oneByOne();
        var tank = access.getCapability(Capabilities.Fluid.ITEM);
        if (tank == null || tank.size() == 0 || tank.getResource(0).isEmpty()) {
            return InteractionResult.FAIL;
        }

        int cost = this.getFluidPerFoam();
        int maxFoamBlocks = Math.min(tank.getAmountAsInt(0) / cost, this.getMaxFoamBlocks(stack));
        if (maxFoamBlocks <= 0) {
            return InteractionResult.FAIL;
        }
        Target target = canPlaceFoam(world, pos, Target.Scaffold) ? Target.Scaffold : Target.Any;

        if (target == Target.Any) {
            pos = pos.relative(side);
        }

        Vec3 viewVec = player.getLookAngle();
        Direction playerViewFacing = Direction.getApproximateNearest(viewVec.x, viewVec.y, viewVec.z);

        int placed = sprayFoam(world, pos, playerViewFacing.getOpposite(), target, maxFoamBlocks, targetPos -> {
            try (Transaction transaction = Transaction.openRoot()) {
                var fluid = tank.getResource(0);
                if (fluid.isEmpty() || tank.extract(0, fluid, cost, transaction) != cost) {
                    return false;
                }
                if (!world.setBlock(targetPos, IUItem.foam.getDefaultState(), 3)) {
                    return false;
                }
                transaction.commit();
                return true;
            }
        });
        return placed > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public int sprayFoam(Level world, BlockPos pos, Direction excludedDir, Target target, int maxFoamBlocks) {
        return sprayFoam(world, pos, excludedDir, target, maxFoamBlocks,
                targetPos -> world.setBlock(targetPos, IUItem.foam.getDefaultState(), 3));
    }

    private int sprayFoam(Level world, BlockPos pos, Direction excludedDir, Target target, int maxFoamBlocks,
                          Predicate<BlockPos> place) {
        if (!canPlaceFoam(world, pos, target)) {
            return 0;
        }

        Queue<BlockPos> toCheck = new ArrayDeque<>();
        Set<BlockPos> positions = new HashSet<>();
        toCheck.add(pos);

        BlockPos cPos;
        while ((cPos = toCheck.poll()) != null && positions.size() < maxFoamBlocks) {
            if (canPlaceFoam(world, cPos, target) && positions.add(cPos)) {
                for (Direction dir : Direction.values()) {
                    if (dir != excludedDir) {
                        toCheck.add(cPos.relative(dir));
                    }
                }
            }
        }

        int failedPlacements = 0;
        for (BlockPos targetPos : positions) {
            if (!place.test(targetPos)) {
                failedPlacements++;
            }
        }

        return positions.size() - failedPlacements;
    }

    protected int getMaxFoamBlocks(ItemStack stack) {
        return stack.getOrDefault(DataComponentsInit.MODE, 0) == 0 ? 10 : 1;
    }

    protected int getFluidPerFoam() {
        return 100;
    }


    public boolean canfill(Fluid fluid) {
        return fluid == FluidName.fluidconstruction_foam.getInstance().get();
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this));
            p_41392_.add(this.getItemStack(FluidName.fluidconstruction_foam.getInstance().get()));
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }


    private enum Target {
        Any,
        Scaffold;

        Target() {
        }
    }


}
