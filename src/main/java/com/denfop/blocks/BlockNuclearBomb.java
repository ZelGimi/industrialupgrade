package com.denfop.blocks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.redstone.Orientation;
import com.denfop.dataregistry.DataBlock;
import com.denfop.entity.EntityNuclearBombPrimed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

public class BlockNuclearBomb<T extends Enum<T> & ISubEnum> extends BlockCore<T> {
    public static final BooleanProperty UNSTABLE = BlockStateProperties.UNSTABLE;


    public BlockNuclearBomb(T[] elements, T element, DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> dataBlock) {

        super(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).instabreak().sound(SoundType.GRASS), elements, element, dataBlock);
        this.registerDefaultState(this.defaultBlockState().setValue(UNSTABLE, Boolean.valueOf(false)));
    }

    @Deprecated
    public static void explode(Level p_57434_, BlockPos p_57435_) {
        explode(p_57434_, p_57435_, (LivingEntity) null);
    }

    @Deprecated
    private static void explode(Level p_57437_, BlockPos p_57438_, @Nullable LivingEntity p_57439_) {
        if (!p_57437_.isClientSide()) {
            EntityNuclearBombPrimed primedtnt = new EntityNuclearBombPrimed(p_57437_, (double) p_57438_.getX() + 0.5D, (double) p_57438_.getY(), (double) p_57438_.getZ() + 0.5D, p_57439_);
            p_57437_.addFreshEntity(primedtnt);
            p_57437_.playSound((Player) null, primedtnt.getX(), primedtnt.getY(), primedtnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            p_57437_.gameEvent(p_57439_, GameEvent.PRIME_FUSE, p_57438_);
        }
    }

    @Override
    int getMetaFromState(BlockState state) {
        return getElement().getId();
    }

    @Override
    public boolean onCaughtFire(BlockState state, Level world, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (!(world instanceof ServerLevel)) {
            return false;
        }
        explode(world, pos, igniter);
        return true;
    }

    public void onPlace(BlockState p_57466_, Level p_57467_, BlockPos p_57468_, BlockState p_57469_, boolean p_57470_) {
        if (!p_57469_.is(p_57466_.getBlock())) {
            if (p_57467_.hasNeighborSignal(p_57468_) && onCaughtFire(p_57466_, p_57467_, p_57468_, null, null)) {
                p_57467_.removeBlock(p_57468_, false);
            }

        }
    }

    @Override
    public void neighborChanged(BlockState p_57457_, Level p_57458_, BlockPos p_57459_, Block p_57460_,
                                @Nullable Orientation orientation, boolean p_57462_) {
        if (p_57458_.hasNeighborSignal(p_57459_) && onCaughtFire(p_57457_, p_57458_, p_57459_, null, null)) {
            p_57458_.removeBlock(p_57459_, false);
        }

    }

    public BlockState playerWillDestroy(Level p_57445_, BlockPos p_57446_, BlockState p_57447_, Player p_57448_) {
        if (!p_57445_.isClientSide() && !p_57448_.isCreative() && p_57447_.getValue(UNSTABLE)) {
            onCaughtFire(p_57447_, p_57445_, p_57446_, null, null);
        }

        return super.playerWillDestroy(p_57445_, p_57446_, p_57447_, p_57448_);
    }

    @Override
    public void wasExploded(ServerLevel p_57441_, BlockPos p_57442_, Explosion p_57443_) {
        if (!p_57441_.isClientSide()) {
            PrimedTnt primedtnt = new PrimedTnt(p_57441_, (double) p_57442_.getX() + 0.5D, (double) p_57442_.getY(), (double) p_57442_.getZ() + 0.5D, p_57443_.getIndirectSourceEntity());
            int i = primedtnt.getFuse();
            primedtnt.setFuse((short) (p_57441_.getRandom().nextInt(i / 4) + i / 8));
            p_57441_.addFreshEntity(primedtnt);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack p_316304_, BlockState p_57450_, Level p_57451_, BlockPos p_57452_, Player p_57453_, InteractionHand p_57454_, BlockHitResult p_57455_) {
        ItemStack itemstack = p_57453_.getItemInHand(p_57454_);
        if (!itemstack.is(Items.FLINT_AND_STEEL) && !itemstack.is(Items.FIRE_CHARGE)) {
            return super.useItemOn(p_316304_, p_57450_, p_57451_, p_57452_, p_57453_, p_57454_, p_57455_);
        } else {
            if (!onCaughtFire(p_57450_, p_57451_, p_57452_, p_57455_.getDirection(), p_57453_)) {
                return InteractionResult.SUCCESS;
            }
            p_57451_.setBlock(p_57452_, Blocks.AIR.defaultBlockState(), 11);
            Item item = itemstack.getItem();
            if (!p_57453_.isCreative()) {
                if (itemstack.is(Items.FLINT_AND_STEEL)) {
                    itemstack.hurtAndBreak(1, p_57453_, p_57454_.asEquipmentSlot());
                } else {
                    itemstack.shrink(1);
                }
            }

            p_57453_.awardStat(Stats.ITEM_USED.get(item));
            return p_57451_.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
    }


    @Override
    public void onProjectileHit(Level p_57429_, BlockState p_57430_, BlockHitResult p_57431_, Projectile p_57432_) {
        if (p_57429_ instanceof ServerLevel server) {
            BlockPos blockpos = p_57431_.getBlockPos();
            Entity entity = p_57432_.getOwner();
            if (p_57432_.isOnFire() && p_57432_.mayInteract(server, blockpos)) {
                onCaughtFire(p_57430_, p_57429_, blockpos, null, entity instanceof LivingEntity ? (LivingEntity) entity : null);
                p_57429_.removeBlock(blockpos, false);
            }
        }

    }

    public boolean dropFromExplosion(Explosion p_57427_) {
        return false;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_57464_) {
        p_57464_.add(UNSTABLE);
    }

    @Override
    public <T extends Enum<T> & ISubEnum> BlockState getStateForPlacement(T element, BlockPlaceContext context) {
        return this.defaultBlockState();
    }

    @Override
    public <T extends Enum<T> & ISubEnum> void fillItemCategory(CreativeModeTab p40569, NonNullList<ItemStack> p40570, T element) {
        p40570.add(new ItemStack(this.stateDefinition.any().getBlock()));
    }


    public enum Type implements ISubEnum {
        nuclear_bomb(0),
        ;

        private final int metadata;
        private final String name;

        Type(int metadata) {
            this.metadata = metadata;
            this.name = this.name().toLowerCase(Locale.US);
        }

        public static Type getFromID(final int ID) {
            return values()[ID % values().length];
        }

        public int getMetadata() {
            return this.metadata;
        }

        @Override
        public int getId() {
            return this.metadata;
        }


        @Override
        public String getOtherPart() {
            return "explode=";
        }

        @Nonnull
        public String getName() {
            return this.name;
        }

        @Override
        public String getMainPath() {
            return "nuclear_bomb";
        }

        public int getLight() {
            return 0;
        }


    }
}
