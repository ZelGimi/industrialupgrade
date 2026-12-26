package com.denfop.blocks;

import com.denfop.api.collision.MultiCellCollisionShapeHelper;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.collision.BlockEntityCollisionProxy;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class BlockCollisionProxy extends BaseEntityBlock implements EntityBlock {
    public static final MapCodec<BlockCollisionProxy> CODEC =
            simpleCodec(p -> new BlockCollisionProxy());

    public BlockCollisionProxy() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.NONE)
                .strength(-1.0F, 3600000.0F)
                .noOcclusion()
                .sound(SoundType.STONE)
                .forceSolidOn()
                .noLootTable());
    }

    @Override
    public boolean hasDynamicShape() {
        return true;
    }

    private static double snap(double value) {
        double eps = 1.0E-6D;

        if (Math.abs(value) < eps) {
            return 0.0D;
        }

        if (Math.abs(value - 1.0D) < eps) {
            return 1.0D;
        }

        return value;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull
    RenderShape getRenderShape(
            @NotNull BlockState state
    ) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean propagatesSkylightDown(
            BlockState state,
            BlockGetter level,
            BlockPos pos
    ) {
        return true;
    }

    @Override
    public float getExplosionResistance() {
        return 3600000.0F;
    }

    @Override
    public boolean useShapeForLightOcclusion(
            BlockState state
    ) {
        return false;
    }

    @Override
    public @NotNull
    VoxelShape getOcclusionShape(
            @NotNull BlockState state,
            @NotNull BlockGetter level,
            @NotNull BlockPos pos
    ) {
        return Shapes.empty();
    }

    @Override
    public @NotNull
    VoxelShape getShape(
            @NotNull BlockState state,
            @NotNull BlockGetter level,
            @NotNull BlockPos pos,
            @NotNull CollisionContext context
    ) {
        return getDelegatedShape(
                level,
                pos,
                false
        );
    }

    @Override
    public @NotNull
    VoxelShape getCollisionShape(
            @NotNull BlockState state,
            @NotNull BlockGetter level,
            @NotNull BlockPos pos,
            @NotNull CollisionContext context
    ) {
        return getDelegatedShape(
                level,
                pos,
                true
        );
    }

    @Override
    public @NotNull
    VoxelShape getInteractionShape(
            @NotNull BlockState state,
            @NotNull BlockGetter level,
            @NotNull BlockPos pos
    ) {
        return getDelegatedShape(
                level,
                pos,
                false
        );
    }

    @Override
    public @NotNull
    VoxelShape getBlockSupportShape(
            @NotNull BlockState state,
            @NotNull BlockGetter level,
            @NotNull BlockPos pos
    ) {
        return getDelegatedShape(
                level,
                pos,
                true
        );
    }

    @Override
    public boolean isCollisionShapeFullBlock(
            BlockState state,
            BlockGetter level,
            BlockPos pos
    ) {
        return false;
    }

    @Override
    public boolean canBeReplaced(
            BlockState state,
            net.minecraft.world.item.context.BlockPlaceContext useContext
    ) {
        return false;
    }

    @Override
    public boolean canBeReplaced(
            BlockState state,
            Fluid fluid
    ) {
        return false;
    }

    @Override
    public float getDestroyProgress(
            BlockState state,
            Player player,
            BlockGetter level,
            BlockPos pos
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            return masterState.getDestroyProgress(
                    player,
                    level,
                    masterPos
            );
        }

        return 0.0F;
    }

    @Override
    public void attack(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            masterState.attack(
                    level,
                    masterPos,
                    player
            );

            return;
        }

        super.attack(
                state,
                level,
                pos,
                player
        );
    }

    @Override
    public BlockState playerWillDestroy(
            Level level,
            BlockPos pos,
            BlockState state,
            Player player
    ) {
        return state;
    }

    @Override
    public boolean onDestroyedByPlayer(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            boolean willHarvest,
            FluidState fluid
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos == null) {
            return super.onDestroyedByPlayer(
                    state,
                    level,
                    pos,
                    player,
                    willHarvest,
                    fluid
            );
        }

        if (level.isClientSide) {
            return level.setBlock(
                    pos,
                    Blocks.AIR.defaultBlockState(),
                    11
            );
        }

        BlockState masterState =
                level.getBlockState(masterPos);

        if (!masterState.isAir()) {
            return level.destroyBlock(
                    masterPos,
                    true,
                    player
            );
        }

        return level.removeBlock(
                pos,
                false
        );
    }

    @Override
    public List<ItemStack> getDrops(
            BlockState state,
            LootParams.Builder builder
    ) {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getCloneItemStack(
            BlockState state,
            HitResult target,
            LevelReader level,
            BlockPos pos,
            Player player
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            Block masterBlock =
                    masterState.getBlock();

            return masterBlock.getCloneItemStack(
                    masterState,
                    target,
                    level,
                    masterPos,
                    player
            );
        }

        return ItemStack.EMPTY;
    }

    private VoxelShape getDelegatedShape(
            BlockGetter level,
            BlockPos pos,
            boolean collision
    ) {
        BlockEntity be =
                level.getBlockEntity(pos);

        if (!(be instanceof BlockEntityCollisionProxy proxy)) {
            return Shapes.empty();
        }

        BlockPos masterPos =
                proxy.getMasterPos();

        if (masterPos == null) {
            return Shapes.empty();
        }

        if (masterPos.equals(pos)) {
            return Shapes.empty();
        }

        BlockEntity masterBe =
                level.getBlockEntity(masterPos);

        if (!(masterBe instanceof BlockEntityBase master)) {
            return Shapes.empty();
        }

        return MultiCellCollisionShapeHelper
                .buildClippedShapeForCell(
                        master,
                        masterPos,
                        pos,
                        collision
                );
    }

    @Override
    public boolean canHarvestBlock(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            Player player
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            return masterState.getBlock()
                    .canHarvestBlock(
                            masterState,
                            level,
                            masterPos,
                            player
                    );
        }

        return false;
    }

    @Nullable
    public BlockPos getMasterPos(
            BlockGetter level,
            BlockPos pos
    ) {
        BlockEntity be =
                level.getBlockEntity(pos);

        if (be instanceof BlockEntityCollisionProxy proxy) {
            return proxy.getMasterPos();
        }

        return null;
    }

    @Override
    public void onRemove(
            BlockState state,
            Level level,
            BlockPos pos,
            BlockState newState,
            boolean movedByPiston
    ) {
        super.onRemove(
                state,
                level,
                pos,
                newState,
                movedByPiston
        );
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            return masterState.useItemOn(
                    stack,
                    level,
                    player,
                    hand,
                    new BlockHitResult(
                            hit.getLocation(),
                            hit.getDirection(),
                            masterPos,
                            hit.isInside()
                    )
            );
        }

        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit
    ) {
        BlockPos masterPos = getMasterPos(
                level,
                pos
        );

        if (masterPos != null) {
            BlockState masterState =
                    level.getBlockState(masterPos);

            return masterState.useWithoutItem(
                    level,
                    player,
                    new BlockHitResult(
                            hit.getLocation(),
                            hit.getDirection(),
                            masterPos,
                            hit.isInside()
                    )
            );
        }

        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        return new BlockEntityCollisionProxy(
                pos,
                state
        );
    }
}
