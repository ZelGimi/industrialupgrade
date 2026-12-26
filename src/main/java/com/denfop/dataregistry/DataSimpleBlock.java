package com.denfop.dataregistry;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.function.Function;

import static com.denfop.dataregistry.DataBlock.objects;
import static com.denfop.register.Register.BLOCKS;
import static com.denfop.register.Register.ITEMS;

public class DataSimpleBlock<E extends Block, F extends BlockItem> {
    private final DeferredHolder<Block, E> block;
    private final DeferredHolder<Item, F> itemBlock;


    public DataSimpleBlock(Function<Identifier, E> makeBlock, Function<Block, F> makeItem, String mainPath, String name) {
        String path = mainPath + "/" + name.toLowerCase(java.util.Locale.ROOT);
        this.block = BLOCKS.register(path, makeBlock);
        this.itemBlock = ITEMS.register(path, () -> makeItem.apply(block.get()));
        objects.add(itemBlock);
    }

    public DeferredHolder<Block, E> getBlock() {
        return block;
    }

    public BlockState getBlockState(int meta) {
        return block.get().defaultBlockState();
    }

    public BlockState getStateFromMeta(int meta) {
        return block.get().defaultBlockState();
    }

    public BlockState getDefaultState() {
        return block.get().defaultBlockState();
    }


    public F getItem() {
        return itemBlock.get();
    }

    public ItemStack getItemStack() {
        return new ItemStack(itemBlock.get());
    }


}
