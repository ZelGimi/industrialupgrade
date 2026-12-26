package com.denfop.items;

import net.minecraft.resources.ResourceKey;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidType;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nullable;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Consumer;

public class ItemFluidContainer extends Item implements ItemFluidCapabilities {
    public final int capacity;
    protected String nameItem;

    public ItemFluidContainer(ResourceKey<Item> key, int capacity) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemFluidContainer")).stacksTo(64));
        this.capacity = capacity;
    }

    public ItemFluidContainer(Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
    }

    public ItemFluidContainer(ResourceKey<Item> key, int capacity, int amount) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemFluidContainer")).stacksTo(amount));
        this.capacity = capacity;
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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        var fluids = initTransferCapabilities(ItemAccess.forStack(stack).oneByOne());
        var fluid = fluids.getResource(0);
        if (!fluid.isEmpty()) {
            tooltip.accept(Component.literal("< " + Localization.translate(fluid.getFluid().getFluidType().getDescriptionId())
                    + ", " + fluids.getAmountAsLong(0) + " mB >"));
        } else {
            tooltip.accept(Component.literal(Localization.translate("iu.item.FluidContainer.Empty")));
        }
    }

    @Override
    public @Nullable ItemStackTemplate getCraftingRemainder(ItemInstance input) {
        ItemStackTemplate remainder = super.getCraftingRemainder(input);
        if (remainder == null) return null;

        ItemStack copy = switch (input) {
            case ItemStack stack -> stack.copyWithCount(1);
            case ItemStackTemplate template -> template.withCount(1).create();
            default -> remainder.create();
        };
        if (copy.isEmpty()) return remainder;
        var container = FluidContainerAccess.of(copy);
        if (container == null) {
            return remainder;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            container.drain(resource -> true, Integer.MAX_VALUE, transaction);
            transaction.commit();
        }
        ItemStack emptyContainer = container.result();
        return emptyContainer.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(emptyContainer);
    }

    @Override
    public ResourceHandler<FluidResource> initTransferCapabilities(ItemAccess access) {
        return new ItemAccessFluidHandler(access, DataComponentsInit.FLUID.get(), transferCapacity()) {
            @Override
            public boolean isValid(int index, FluidResource resource) {
                return super.isValid(index, resource) && canfill(resource.getFluid());
            }

            @Override
            public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
                TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                return amount >= minimumFluidTransfer() ? super.insert(index, resource, amount, transaction) : 0;
            }

            @Override
            public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
                TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                int stored = getAmountAsInt(index);
                if (amount < minimumFluidTransfer() || stored < minimumFluidTransfer()
                        || !canfill(resource.getFluid()) || !canDrain(resource.toStack(stored))) {
                    return 0;
                }
                return super.extract(index, resource, amount, transaction);
            }
        };
    }

    protected InteractionResult useFluidCell(Level world, Player player, InteractionHand hand, boolean fillFromAdjacentSource) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;

        int handSlot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        ResourceHandler<FluidResource> tank = ItemAccess.forPlayerSlot(player, handSlot).oneByOne()
                .getCapability(Capabilities.Fluid.ITEM);
        if (tank == null || tank.size() == 0) return InteractionResult.PASS;
        FluidResource contained = tank.getResource(0);
        BlockHitResult hit = getPlayerPOVHitResult(world, player,
                contained.isEmpty() ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;

        BlockPos clicked = hit.getBlockPos();
        Direction direction = hit.getDirection();
        BlockPos adjacent = clicked.relative(direction);
        if (!world.mayInteract(player, clicked) || !player.mayUseItemAt(adjacent, direction, held)) {
            return InteractionResult.FAIL;
        }

        BlockPos pickupPos = contained.isEmpty() ? clicked : adjacent;
        BlockState pickupState = world.getBlockState(pickupPos);
        int volume = FluidType.BUCKET_VOLUME;
        try (Transaction transaction = Transaction.openRoot()) {
            if (!contained.isEmpty() && (!fillFromAdjacentSource || !pickupState.liquid())) {
                BlockPos target = direction == Direction.UP && world.getBlockState(clicked).canBeReplaced() ? clicked : adjacent;
                if (tank.extract(0, contained, volume, transaction) != volume
                        || !tryPlaceContainedLiquid(contained.toStack(volume), player, world, target)) {
                    return InteractionResult.FAIL;
                }
            } else {
                FluidState source = pickupState.getFluidState();
                if (!pickupState.liquid() || !source.isSource()
                        || tank.insert(0, FluidResource.of(source.getType()), volume, transaction) != volume) {
                    return InteractionResult.FAIL;
                }
                if (!world.isClientSide() && !world.setBlock(pickupPos, Blocks.AIR.defaultBlockState(), 3)) {
                    return InteractionResult.FAIL;
                }
            }
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            transaction.commit();
        }
        return InteractionResult.CONSUME.heldItemTransformedTo(player.getItemInHand(hand));
    }

    public boolean tryPlaceContainedLiquid(FluidStack fluid, @Nullable Player player, Level world, BlockPos pos) {
        int volume = FluidType.BUCKET_VOLUME;
        if (fluid.isEmpty() || fluid.getAmount() < volume) return false;
        BlockState replacement = fluid.getFluid().defaultFluidState().createLegacyBlock();
        if (replacement.isAir()) return false;

        BlockState previous = world.getBlockState(pos);
        FluidState present = previous.getFluidState();
        if (present.isSource() || (present.isEmpty() && !previous.canBeReplaced())) return false;
        if (world.isClientSide()) return true;

        if (world.dimension() == Level.NETHER && fluid.getFluid() == Fluids.WATER) {
            var random = world.getRandom();
            world.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                    0.5F, 2.6F + (random.nextFloat() - random.nextFloat()) * 0.8F);
            if (world instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5,
                        pos.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0);
            }
        } else {
            BlockEntity replaced = previous.hasBlockEntity() ? world.getBlockEntity(pos) : null;
            if (!world.setBlock(pos, replacement, 11)) return false;
            if (!previous.isAir() && previous.canBeReplaced() && !previous.liquid()) {
                Block.dropResources(previous, world, pos, replaced);
            }
            var sound = fluid.getFluid() == Fluids.LAVA ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
            world.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        fluid.shrink(volume);
        return true;
    }

    protected int transferCapacity() {
        return capacity;
    }

    protected int minimumFluidTransfer() {
        return 1;
    }


    public boolean canDrain(FluidStack fluid) {
        return true;
    }

    public List<ItemStack> getAllStacks() {
        List<ItemStack> ret = new LinkedList<>();
        ret.add(new ItemStack(this).copy());
        for (final Fluid fluid : BuiltInRegistries.FLUID) {
            ItemStack add = this.getItemStack(fluid);
            if (add != ItemStack.EMPTY && !add.isEmpty() && !initTransferCapabilities(ItemAccess.forStack(add).oneByOne()).getResource(0).isEmpty()) {
                ret.add(add);
            }
        }

        return ret;
    }

    public boolean canfill(Fluid var1) {
        return true;
    }

    ;

    public @Nullable ItemStack getItemStack(ItemStack stack, Fluid fluid) {
        if (fluid == null) {
            return stack;
        }
        if (fluid == Fluids.EMPTY) {
            return null;
        }
        var container = FluidContainerAccess.of(stack);
        if (container == null) {
            return null;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int filled = container.fluids().insert(FluidResource.of(fluid), Integer.MAX_VALUE, transaction);
            if (filled > 0) {
                transaction.commit();
                return container.result();
            }
        }
        return null;
    }

    public ItemStack getItemStack(Fluid fluid) {
        ItemStack stack = new ItemStack(this);
        if (fluid == null || fluid == Fluids.EMPTY || !fluid.isSource(fluid.defaultFluidState())) {
            return stack;
        }
        var filled = getItemStack(stack, fluid);
        return filled == null ? stack : filled;
    }
}
