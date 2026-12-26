package com.denfop.blocks;

import com.denfop.datagen.blocktags.BlockTagsProvider;
import com.denfop.datagen.blocktags.IBlockTag;
import com.denfop.dataregistry.DataBlock;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import oshi.util.tuples.Pair;

import javax.annotation.Nonnull;
import java.util.Locale;

public class BlockSpaceCobbleStone<T extends Enum<T> & SubEnum> extends BlockCore<T> implements IBlockTag {
    public BlockSpaceCobbleStone(T[] elements, T element, DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> dataBlock) {
        super(Properties.of().mapColor(MapColor.STONE).destroyTime(1f).sound(SoundType.STONE).requiresCorrectToolForDrops(),
                elements, element, dataBlock);
        BlockTagsProvider.list.add(this);
    }

    @Override
    public int getMetaFromState(BlockState state) {
        return getElement().getId();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_49915_) {
    }

    @Override
    public<T extends Enum<T> & SubEnum> BlockState getStateForPlacement(T element, BlockPlaceContext context) {
        return this.stateDefinition.any();
    }

    @Override
    public<T extends Enum<T> & SubEnum> void fillItemCategory(CreativeModeTab p40569, NonNullList<ItemStack> p40570,
            T element) {
        p40570.add(new ItemStack(this.stateDefinition.any().getBlock()));
    }

    @Override
    public Block getBlock() {
        return this;
    }

    @Override
    public Pair<String, Integer> getHarvestLevel() {
        return new Pair<>("pickaxe", 1);
    }

    public enum Type implements SubEnum {
        ariel_cobblestone(0),
        asteroids_cobblestone(1),
        callisto_cobblestone(2),
        ceres_cobblestone(3),
        charon_cobblestone(4),
        deimos_cobblestone(5),
        dione_cobblestone(6),
        enceladus_cobblestone(7),
        eris_cobblestone(8),
        europe_cobblestone(9),
        ganymede_cobblestone(10),
        haumea_cobblestone(11),
        io_cobblestone(12),
        makemake_cobblestone(13),
        mars_cobblestone(14),
        mercury_cobblestone(15),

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
            return "type=";
        }

        @Nonnull
        public String getName() {
            return this.name;
        }

        @Override
        public String getMainPath() {
            return "spacecobblestone";
        }

        public int getLight() {
            return 0;
        }
    }
}
