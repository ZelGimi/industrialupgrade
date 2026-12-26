package com.denfop.blocks;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.blockentity.Wrenchable;
import com.denfop.api.collision.IMultiCellCollisionProvider;
import com.denfop.api.collision.MultiCellCollisionShapeHelper;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blocks.blockitem.ItemBlockTileEntity;
import com.denfop.blocks.mechanism.BlockCropEntity;
import com.denfop.blocks.state.HarvestTool;
import com.denfop.blocks.state.TypeProperty;
import com.denfop.datagen.blocktags.BlockTagsProvider;
import com.denfop.datagen.blocktags.IBlockTag;
import com.denfop.items.energy.ItemGraviTool;
import com.denfop.items.energy.ItemToolWrench;
import com.denfop.utils.ModUtils;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import oshi.util.tuples.Pair;

import java.lang.reflect.InvocationTargetException;
import java.util.*;

import static com.denfop.api.blockentity.MultiBlockEntity.CABLE;

public class BlockTileEntity<T extends Enum<T> & MultiBlockEntity> extends Block implements EntityBlock, Wrenchable,
        IBlockTag {
    private static final VoxelShape CROP_SELECTION_SHAPE =
            Shapes.box(0.2D, 0.0D, 0.2D, 0.8D, 0.85D, 0.8D);

    public static final Property<Direction> ALL_FACING_PROPERTY = DirectionProperty.create("facing", ModUtils.allFacings);
    public static final Property<Direction> HORIZONTAL_FACING_PROPERTY = DirectionProperty.create("facing",
            ModUtils.horizontalFacings);
    public static final Property<Direction> VERTICAL_FACING_PROPERTY = DirectionProperty.create("facing", ModUtils.verticalFacings);
    public static final Property<Direction> DOWN_FACING_PROPERTY = DirectionProperty.create("facing", ModUtils.downSideFacings);

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = ImmutableMap.copyOf(Util.make(Maps.newEnumMap(Direction
            .class),(p_55164_) -> {
        p_55164_.put(Direction.NORTH, NORTH);
        p_55164_.put(Direction.EAST, EAST);
        p_55164_.put(Direction.SOUTH, SOUTH);
        p_55164_.put(Direction.WEST, WEST);
        p_55164_.put(Direction.UP, UP);
        p_55164_.put(Direction.DOWN, DOWN);
    }));
    private static final BlockEntityTicker<BlockEntityBase> TICKER = (level, blockPos, blockState, tileEntityBlock)
            -> {
        tileEntityBlock.tick();
    };
    public static TypeProperty currentTypeProperty;
    private static MultiBlockEntity preValue;
    public final Property<Direction> facingProperty;
    public final com.denfop.blocks.TileBlockCreator.InfoAboutTile<?> teInfo;
    private final ResourceLocation identifier;
    private final T value;
    public ItemBlockTileEntity<T> item;
    String descriptionId;

    public BlockTileEntity(BlockBehaviour.Properties properties, T value,
            ResourceLocation identifier,
            com.denfop.blocks.TileBlockCreator.InfoAboutTile<T> teInfo) {
        super(properties);
        this.value = value;
        this.teInfo = teInfo;
        this.identifier = identifier;
        this.facingProperty = (Property<Direction>) this.stateDefinition.getProperty("facing");
        BlockState state = this.defaultBlockState()
                .setValue(this.typeProperty, this.typeProperty.getState(value, ""));
        if (facingProperty != null)
            state = state.setValue(facingProperty, getPlacementFacing(null, Direction.SOUTH));
        if (value.getMaterial() == CABLE) {
            state.setValue(NORTH, false)
                    .setValue(SOUTH, false)
                    .setValue(WEST, false)
                    .setValue(EAST, false)
                    .setValue(UP, false)
                    .setValue(DOWN, false);
        }

        this.registerDefaultState(state);
        value.setDefaultState(this.defaultBlockState());
        BlockTagsProvider.list.add(this);
    }

    public static<T extends Enum<T> & MultiBlockEntity> BlockTileEntity<T> create(
            T value,
            ResourceLocation identifier,
            com.denfop.blocks.TileBlockCreator.InfoAboutTile<T> infoAboutTile
    ) {
        currentTypeProperty = new TypeProperty(identifier, value);
        preValue = value;
        Properties prop = Properties.of().mapColor(value.getMaterial()).instrument(NoteBlockInstrument.FLUTE).strength(value
                .getHardness()).isRedstoneConductor((p_61036_, p_61037_, p_61038_) -> {
            BlockEntityBase te = getTe(p_61037_, p_61038_);
            return te != null && te.canConnectRedstone();
        }).noOcclusion().sound(value.getMaterial() == MapColor.WOOL ? SoundType.WOOL : SoundType.STONE);
        if (value.getMaterial() == MapColor.PLANT)
            prop = prop.noCollission();
        else {
            prop = prop.forceSolidOn();
        }
        if (value.getMaterial() == MapColor.WOOL)
            prop = prop.explosionResistance(300);
        if (value.getHarvestTool() != HarvestTool.None)
            prop = prop.requiresCorrectToolForDrops();
        BlockTileEntity<T> ret = new BlockTileEntity<>(prop, value, identifier, infoAboutTile);
        currentTypeProperty = null;
        return ret;
    }

    @Override
    protected boolean canBeReplaced(BlockState p_60470_, BlockPlaceContext p_60471_) {
        return false;
    }

    @Override
    protected boolean canBeReplaced(BlockState p_60535_, Fluid p_60536_) {
        return false;
    }

    private static BlockEntityBase getTe(Level world, BlockPos pos) {
        BlockEntity te = world.getBlockEntity(pos);
        return te instanceof BlockEntityBase ? (BlockEntityBase) te : null;
    }

    private static VoxelShape buildShapeFromAabbs(@Nullable List<AABB> boxes) {
        if (boxes == null || boxes.isEmpty()) {
            return Shapes.empty();
        }

        VoxelShape shape = Shapes.empty();
        for (AABB box : boxes) {
            if (box == null) {
                continue;
            }
            shape = Shapes.or(shape, Shapes.create(box));
        }
        return shape.optimize();
    }

    private static BlockEntityBase getTe(BlockGetter getter, BlockPos pos) {
        BlockEntity blockEntity = getter.getBlockEntity(pos);
        if (blockEntity instanceof BlockEntityBase te) {
            return te;
        }
        return null;
    }

    private VoxelShape getTileShape(BlockGetter level, BlockPos pos, boolean collision) {
        BlockEntityBase te = getTe(level, pos);
        if (te == null) {
            return Shapes.empty();
        }
        return buildShapeFromAabbs(te.getAabbs(collision));
    }

    public float getShadeBrightness(BlockState p_48731_, BlockGetter p_48732_, BlockPos p_48733_) {
        return 1.0F;
    }

    public boolean propagatesSkylightDown(BlockState p_48740_, BlockGetter p_48741_, BlockPos p_48742_) {
        return true;
    }

    public boolean skipRendering(BlockState p_53972_, BlockState p_53973_, Direction p_53974_) {
        if (!p_53973_.hasProperty(this.typeProperty))
            return super.skipRendering(p_53972_, p_53973_, p_53974_);
        MultiBlockEntity type = p_53973_.getValue(this.typeProperty).teBlock;
        return this.value == type || super.skipRendering(p_53972_, p_53973_, p_53974_);
    }
    public TypeProperty typeProperty = this.getTypeProperty();

    public void setItem(ItemBlockTileEntity<T> item) {
        this.item = item;
    }

    public T getValue() {
        return value;
    }

    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BlockEntityBase te) {
            te.onEntityCollision(entity);
        }
    }

    public void setPlacedBy(Level level, BlockPos blockPos, BlockState blockState, LivingEntity livingEntity,
            ItemStack itemStack) {
        BlockEntityBase blockEntityBase = getTe(level, blockPos);
        if (blockEntityBase != null) {
            blockEntityBase.onPlaced(itemStack, livingEntity, blockEntityBase.getFacing());
        }
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
        BlockEntity te = world.getBlockEntity(pos);
        if (te instanceof BlockEntityBase) {
            return ((BlockEntityBase) te).getLightOpacity();
        }
        return 0;
    }

    public String getDescriptionId() {
        if (this.descriptionId == null) {
            this.descriptionId = this.item.getDescriptionId();
        }

        return this.descriptionId;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        BlockEntity te = world.getBlockEntity(pos);
        if (te instanceof BlockEntityBase) {
            return ((BlockEntityBase) te).getComparatorInputOverride();
        }
        return 0;
    }

    @Override
    public @NotNull
    VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext collisionContext) {
        if (BlockCropEntity.crop.equals(this.value)) {
            return CROP_SELECTION_SHAPE;
        }
        BlockEntityBase te = getTe(world, pos);
        if (te != null) {
            if (useMultiCellCollision(world, pos)) {
                VoxelShape local = MultiCellCollisionShapeHelper.buildClippedShapeForCell(te, pos, pos, false);
                return local.isEmpty() ? Shapes.empty() : local;
            }

            return te.getShape();
        }
        return super.getShape(state, world, pos, collisionContext);
    }

    @Override
    public boolean hasDynamicShape() {
        return true;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter world, BlockPos pos) {
        if (BlockCropEntity.crop.equals(this.value)) {
            return CROP_SELECTION_SHAPE;
        }
        BlockEntityBase te = getTe(world, pos);
        if (te != null) {
            if (useMultiCellCollision(world, pos)) {
                VoxelShape local = MultiCellCollisionShapeHelper.buildClippedShapeForCell(te, pos, pos, false);
                return local.isEmpty() ? Shapes.empty() : local;
            }

            return te.getShape();
        }
        return super.getInteractionShape(state, world, pos);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (!this.hasCollision) {
            return Shapes.empty();
        }

        BlockEntityBase te = getTe(world, pos);
        if (te != null) {
            if (useMultiCellCollision(world, pos)) {
                VoxelShape local = MultiCellCollisionShapeHelper.buildClippedShapeForCell(te, pos, pos, false);
                return local.isEmpty() ? Shapes.empty() : local;
            }

            return te.getShape();
        }

        return super.getCollisionShape(state, world, pos, context);
    }

    @Override
    public @NotNull
    VoxelShape getOcclusionShape(@NotNull BlockState state, @NotNull BlockGetter world, @NotNull BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return false;
    }

    private boolean useMultiCellCollision(BlockGetter level, BlockPos pos) {
        BlockEntityBase te = getTe(level, pos);
        if (te instanceof IMultiCellCollisionProvider) {
            return ((IMultiCellCollisionProvider) te).useMultiCellCollision();
        }
        return false;
    }

    @Override
    public @NotNull
    VoxelShape getBlockSupportShape(BlockState state, BlockGetter world, BlockPos pos) {
        BlockEntityBase te = getTe(world, pos);
        if (te != null) {
            if (useMultiCellCollision(world, pos)) {
                VoxelShape local = MultiCellCollisionShapeHelper.buildClippedShapeForCell(te, pos, pos, false);
                return local.isEmpty() ? Shapes.empty() : local;
            }

            return te.getShape();
        }
        return super.getBlockSupportShape(state, world, pos);
    }

    @Override
    public boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private TypeProperty getTypeProperty() {
        if (this.typeProperty != null)
            return this.typeProperty;
        this.typeProperty = currentTypeProperty;
        return typeProperty;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_49915_) {
        super.createBlockStateDefinition(p_49915_);
        Set<Direction> set = preValue.getSupportedFacings();
        if (set.equals(ModUtils.allFacings)) {
            p_49915_.add(ALL_FACING_PROPERTY);
        } else if (set.equals(ModUtils.horizontalFacings)) {
            p_49915_.add(HORIZONTAL_FACING_PROPERTY);
        } else if (set.equals(ModUtils.verticalFacings)) {
            p_49915_.add(VERTICAL_FACING_PROPERTY);
        } else if (set.equals(ModUtils.downSideFacings)) {
            p_49915_.add(DOWN_FACING_PROPERTY);
        }
        p_49915_.add(this.getTypeProperty());
        if (preValue.getMaterial() == CABLE)
            PROPERTY_BY_DIRECTION.values().forEach(p_49915_::add);
    }

    @Override
    public Direction getFacing(Level world, BlockPos pos) {
        BlockEntityBase te = getTe(world, pos);
        return te == null ? Direction.DOWN : te.getFacing();
    }

    @Override
    public boolean setFacing(Level world, BlockPos pos, Direction newDirection, Player player) {
        BlockEntityBase te = getTe(world, pos);
        return te != null && te.canSetFacingWrench(newDirection, player);
    }

    @Override
    public boolean wrenchCanRemove(Level world, BlockPos pos, Player player) {
        BlockEntityBase te = getTe(world, pos);
        return te != null && te.wrenchCanRemove(player);
    }

    @Override
    public List<ItemStack> getWrenchDrops(Level var1, BlockPos var2, BlockState var3, BlockEntity te, Player player,
            int fortune) {
        final List<ItemStack> list = ((BlockEntityBase) te).getWrenchDrops(
                player,
                fortune
        );
        return list;
    }

    @Override
    public void wrenchBreak(Level world, BlockPos pos) {
        BlockEntityBase blockEntityBase = (BlockEntityBase) world.getBlockEntity(pos);
        if (blockEntityBase != null) {
            blockEntityBase.wrenchBreak();
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        try {
            return Objects.requireNonNull(this.value.getTeClass()).getConstructor(BlockPos.class, BlockState.class).newInstance(blockPos,
                    blockState);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public void destroy(LevelAccessor p_49860_, BlockPos p_49861_, BlockState p_49862_) {
    }

    @Override
    public BlockState playerWillDestroy(Level p_176208_1_, BlockPos p_176208_2_, BlockState p_176208_3_, Player p_176208_4_) {
        this.spawnDestroyParticles(p_176208_1_, p_176208_4_, p_176208_2_, p_176208_3_);
        p_176208_1_.playSound(p_176208_4_, p_176208_2_, this.soundType.getBreakSound(), SoundSource.BLOCKS,
                this.soundType.getVolume() * 0.5F, this.soundType.getPitch() * 0.75F);
        return p_176208_3_;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState p_60457_) {
        return true;
    }

    @Override
    public int getSignal(BlockState p_60483_, BlockGetter p_60484_, BlockPos p_60485_, Direction p_60486_) {
        BlockEntity te = p_60484_.getBlockEntity(p_60485_);
        if (te instanceof BlockEntityBase) {
            return ((BlockEntityBase) te).getWeakPower(p_60486_);
        }
        return 0;
    }

    @Override
    public void playerDestroy(Level p_49827_, Player p_49828_, BlockPos p_49829_, BlockState p_49830_, @Nullable BlockEntity p_49831_,
            ItemStack p_49832_) {
        super.playerDestroy(p_49827_, p_49828_, p_49829_, p_49830_, p_49831_, p_49832_);
        BlockEntityBase te = (BlockEntityBase) p_49831_;
        if (te != null) {
            List<ItemStack> ret = new ArrayList<>();
            boolean wasWrench = false;
            if (p_49828_ instanceof Player) {
                ItemStack stack = p_49828_.getMainHandItem();
                if (!stack.isEmpty()) {
                    wasWrench = stack.is(ItemTags.create(ResourceLocation.tryBuild("c", "tools/wrench")));
                }
            }
            final int chance = te.getLevel().random.nextInt(100);
            ret.addAll(te.getSelfDrops(chance, wasWrench));
            ret.addAll(te.getAuxDrops(chance));
            for (ItemStack stack : ret) {
                if (!stack.isEmpty()) {
                    popResource(p_49827_, p_49829_, stack);
                }
            }
        }
    }

    public boolean onDestroyedByPlayer(BlockState state, Level world, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        BlockEntityBase te = getTe(world, pos);
        if (te != null) {
            if (!te.onRemovedByPlayer(player, willHarvest)) {
                return false;
            }
        }

        return super.onDestroyedByPlayer(state, world, pos, player, willHarvest, fluid);
    }

    public ItemStack getItemStack() {
        return new ItemStack(this.item, 1);
    }

    public void neighborChanged(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Block block,
            @NotNull BlockPos neighbor, boolean p_60514_) {
        this.onNeighborChange(state, level, pos, neighbor);
    }

    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BlockEntityBase te) {
            te.onNeighborChange(level.getBlockState(neighbor), neighbor);
        }
    }

    public<E extends BlockEntity> BlockEntityTicker<E> getTicker(@NotNull Level level, @NotNull BlockState blockState,
            @NotNull BlockEntityType<E> blockEntityType) {
        return (BlockEntityTicker<E>) TICKER;
    }

    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BlockEntityBase te) {
            return te.getLightValue();
        } else {
            return super.getLightEmission(state, level, pos);
        }
    }

    private Direction getPlacementFacing(LivingEntity livingEntity, Direction direction) {
        Set<Direction> set = this.value.getSupportedFacings();
        if (set.isEmpty()) {
            return Direction.DOWN;
        } else if (livingEntity != null) {
            Vec3 vec3 = livingEntity.getLookAngle();
            Direction direction2 = null;
            double d = Double.NEGATIVE_INFINITY;

            for (Direction direction3 : set) {
                double d2 = vec3.dot(Vec3.atLowerCornerOf(direction3.getOpposite().getNormal()));
                if (d2 > d) {
                    d = d2;
                    direction2 = direction3;
                }
            }

            return direction2;
        } else {
            return direction != null && set.contains(direction.getOpposite()) ? direction.getOpposite() : (Direction) this
                    .value.getSupportedFacings().iterator().next();
        }
    }

    public BlockState getStateForPlacement(@NotNull BlockPlaceContext blockPlaceContext) {
        BlockState blockState = super.getStateForPlacement(blockPlaceContext);
        if (facingProperty != null)
            blockState = blockState.setValue(facingProperty, this.getPlacementFacing(blockPlaceContext.getPlayer(),
                    blockPlaceContext.getNearestLookingDirection()));
        blockState = blockState.setValue(typeProperty, typeProperty.getState(value));
        if (value.getMaterial() == CABLE) {
            blockState = blockState.setValue(NORTH, Boolean.valueOf(false))
                    .setValue(SOUTH, Boolean.valueOf(false))
                    .setValue(WEST, Boolean.valueOf(false))
                    .setValue(EAST, Boolean.valueOf(false))
                    .setValue(UP, Boolean.valueOf(false))
                    .setValue(DOWN, Boolean.valueOf(false));
        }
        return blockState;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack p_316304_, BlockState p_316362_, Level level, BlockPos blockPos,
            Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        if (player.isSecondaryUseActive()) {
            BlockEntityBase te = getTe(level, blockPos);
            return te == null || isWrench(player, interactionHand) ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : getResult(te.onSneakingActivated(player, interactionHand, blockHitResult.getDirection(),
                    blockHitResult.getLocation()));
        } else {
            BlockEntityBase te = getTe(level, blockPos);
            return te == null || isWrench(player, interactionHand) ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : te.getCooldownTracker().getTick() == 0 ? getResult(te.onActivated(player, interactionHand,
                    blockHitResult.getDirection(), blockHitResult.getLocation())) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
    }

    private boolean isWrench(Player player, InteractionHand interactionHand) {
        ItemStack stack = player.getItemInHand(interactionHand);
        return stack.getItem() instanceof ItemToolWrench || stack.getItem() instanceof ItemGraviTool;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState p_60503_, Level level, BlockPos blockPos, Player player,
            BlockHitResult blockHitResult) {
        if (player.isSecondaryUseActive()) {
            BlockEntityBase te = getTe(level, blockPos);
            return te == null ? InteractionResult.PASS : te.getCooldownTracker().getTick() == 0 ? getResult1(te.onSneakingActivated(player,
                    InteractionHand.MAIN_HAND, blockHitResult.getDirection(), blockHitResult.getLocation()))
                    : InteractionResult.PASS;
        } else {
            BlockEntityBase te = getTe(level, blockPos);
            return te == null ? InteractionResult.PASS : te.getCooldownTracker().getTick() == 0 ? getResult1(te.onActivated(player,
                    InteractionHand.MAIN_HAND, blockHitResult.getDirection(), blockHitResult.getLocation()))
                    : InteractionResult.PASS;
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos,
            Player player) {
        BlockEntityBase te = getTe(level, pos);

        return te == null ? ModUtils.emptyStack : te.getPickBlock(player, target);
    }

    @Override
    public List<ItemStack> getDrops(BlockState p_60537_, LootParams.Builder p_60538_) {
        BlockEntity blockEntity = null;
        try {
            blockEntity = p_60538_.getParameter(LootContextParams.BLOCK_ENTITY);
        } catch (Exception e) {
        }
        ;
        if (blockEntity == null) {
            Vec3 vec3 = p_60538_.getParameter(LootContextParams.ORIGIN);
            return this.getDrops(p_60538_.getLevel(), new BlockPos((int) vec3.x,(int) vec3.y,(int) vec3.z),
                    p_60537_, p_60538_.getParameter(LootContextParams.THIS_ENTITY));
        }
        Entity entity = null;
        try {
            entity = p_60538_.getParameter(LootContextParams.THIS_ENTITY);
        } catch (Exception e) {
        }
        ;
        return this.getDrops(p_60538_.getLevel(), blockEntity.getBlockPos(), p_60537_, entity);
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter world, BlockPos pos, Player player) {
        boolean ret = super.canHarvestBlock(state, world, pos, player);

        BlockEntityBase te = getTe(world, pos);
        if (te == null) {
            return false;
        } else {
            if (te.canEntityDestroy(player)) {
                switch (te.teBlock.getHarvestTool()) {
                    case None:
                        return true;
                    case Axe:
                        ItemStack stack = player.getMainHandItem();
                        if (!stack.isEmpty()) {
                            return (stack.canPerformAction(ItemAbilities.AXE_DIG)
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("minecraft", "axes")))
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("c", "tools/axes")))
                                    || (state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE)
                                    && stack.isCorrectToolForDrops(state))) && ret;
                        }
                        break;
                    case Pickaxe:
                        stack = player.getMainHandItem();
                        if (!stack.isEmpty()) {
                            return (stack.canPerformAction(ItemAbilities.PICKAXE_DIG)
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("minecraft", "pickaxes")))
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("c", "tools/pickaxes")))
                                    || (state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                                    && stack.isCorrectToolForDrops(state))) && ret;
                        }
                        break;
                    case Shovel:
                        stack = player.getMainHandItem();
                        if (!stack.isEmpty()) {
                            return (stack.canPerformAction(ItemAbilities.SHOVEL_DIG)
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("minecraft", "shovels")))
                                    || stack.is(ItemTags.create(ResourceLocation.tryBuild("c", "tools/shovels")))
                                    || (state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL)
                                    && stack.isCorrectToolForDrops(state))) && ret;
                        }
                        break;
                    case Wrench:
                        stack = player.getMainHandItem();
                        if (!stack.isEmpty()) {
                            return stack.is(ItemTags.create(ResourceLocation.tryBuild("minecraft", "wrench")))
                                    && ret;
                        }
                        break;
                    default:
                        return false;
                }
            }
        }

        return false;
    }

    @Override
    protected float getDestroyProgress(BlockState p_60466_, Player p_60467_, BlockGetter p_60468_, BlockPos p_60469_) {
        if (!this.canHarvestBlock(p_60466_, p_60468_, p_60469_, p_60467_))
            return 0;
        return super.getDestroyProgress(p_60466_, p_60467_, p_60468_, p_60469_);
    }

    public List<ItemStack> getDrops(Level world, BlockPos pos, BlockState state, Entity player) {
        BlockEntityBase te = getTe(world, pos);
        if (te == null) {
            return new ArrayList<>();
        }
        List<ItemStack> ret = new ArrayList<>();
        boolean wasWrench = false;
        if (player instanceof Player) {
            ItemStack stack = ((Player) player).getMainHandItem();
            if (!stack.isEmpty()) {
                wasWrench = stack.is(ItemTags.create(ResourceLocation.tryBuild("c", "tools/wrench")));
            }
        }
        final int chance = te.getLevel().random.nextInt(100);
        ret.addAll(te.getSelfDrops(chance, wasWrench));
        ret.addAll(te.getAuxDrops(chance));
        return ret;
    }

    public void onRemove(BlockState blockState, @NotNull Level level, @NotNull BlockPos blockPos, BlockState blockState2,
            boolean b) {
        BlockEntityBase te = getTe(level, blockPos);
        if (te != null && blockState2.getBlock() != blockState.getBlock()) {
            te.onBlockBreak(false);
        }

        super.onRemove(blockState, level, blockPos, blockState2, b);
    }

    @Override
    public void attack(BlockState p_60499_, Level world, BlockPos pos, Player player) {
        super.attack(p_60499_, world, pos, player);
        BlockEntityBase te = getTe(world, pos);
        if (te != null)
            te.onClicked(player);
    }

    public ItemInteractionResult getResult(boolean result) {
        return result ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public InteractionResult getResult1(boolean result) {
        return result ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public Block getBlock() {
        return this;
    }

    @Override
    public Pair<String, Integer> getHarvestLevel() {
        return new Pair<>(value.getHarvestTool().toolClass, 1);
    }
}
