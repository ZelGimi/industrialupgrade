package com.denfop.blocks;

import com.denfop.Constants;
import com.denfop.dataregistry.DataBlock;
import com.denfop.dataregistry.DataMultiBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;

import javax.annotation.Nonnull;
import java.util.List;

import static net.minecraft.world.level.storage.loot.parameters.LootContextParams.*;

public abstract class BlockCore<T extends Enum<T> & ISubEnum> extends Block {
    final String modName;
    private final T[] elements;
    private final DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> data;
    private final DataMultiBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> multiData;
    private final T element;
    String descriptionId;

    public BlockCore(MapColor material, T[] elements, T element, DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> dataBlock) {
        super(Properties.of().mapColor(material).setId(dataBlock.getBlock(element).getKey()));
        this.elements = elements;
        this.data = dataBlock;
        this.element = element;
        this.multiData = null;
        this.modName = Constants.MOD_ID;
    }

    public BlockCore(Properties properties, T[] elements, DataMultiBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> dataBlock) {
        super(properties.setId(dataBlock.getBlock().getKey()));
        this.elements = elements;
        this.multiData = dataBlock;
        this.data = null;
        this.element = elements[0];
        this.modName = Constants.MOD_ID;
    }

    public BlockCore(Properties properties, T[] elements, T element, DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> dataBlock) {
        super(properties.setId(dataBlock.getBlock(element).getKey()));
        this.elements = elements;
        this.data = dataBlock;
        this.element = element;
        this.modName = Constants.MOD_ID;
        this.multiData = null;
    }

    public DataBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> getData() {
        return data;
    }

    public T getElement() {
        return this.element;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        if (data != null)
            return new ItemStack(this.data.getItem(getMetaFromState(state)));
        if (multiData != null)
            return new ItemStack(this.multiData.getItem(getMetaFromState(state)));
        return ItemStack.EMPTY;
    }

    @Override
    public MutableComponent getName() {
        if (this.descriptionId == null) {
            if (data != null)
                this.descriptionId = this.data.getItem(getMetaFromState(this.defaultBlockState())).getDescriptionId();
            if (multiData != null)
                this.descriptionId = this.multiData.getItem(getMetaFromState(this.defaultBlockState())).getDescriptionId();
        }

        return Component.translatable(this.descriptionId == null ? getDescriptionId() : this.descriptionId);
    }

    public DataMultiBlock<T, ? extends BlockCore<T>, ? extends ItemBlockCore<T>> getMultiData() {
        return multiData;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder p_60538_) {
        ItemInstance tool = p_60538_.getParameter(TOOL);
        BlockPos pos = BlockPos.containing(p_60538_.getParameter(ORIGIN));
        List<ItemStack> drops = NonNullList.create();
        if ((tool.count() <= 0 || tool.is(net.minecraft.world.item.Items.AIR)) && (p_60538_.getOptionalParameter(THIS_ENTITY) instanceof Player player))
            tool = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (EnchantmentHelper.getItemEnchantmentLevel(p_60538_.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) != 0)
            return this.getSilkDrops(p_60538_.getLevel(), pos, state);
        drops = getDrops(p_60538_.getLevel(), pos, state, EnchantmentHelper.getItemEnchantmentLevel(p_60538_.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), tool));
        return drops;
    }

    public List<ItemStack> getSilkDrops(
            @Nonnull final Level world,
            @Nonnull final BlockPos pos,
            @Nonnull final BlockState state
    ) {
        if (data != null) {
            return List.of(new ItemStack(this.getData().getItem(getMetaFromState(state))));

        }
        if (multiData != null) {
            return List.of(new ItemStack(this.getMultiData().getItem(getMetaFromState(state))));

        }
        return List.of(ItemStack.EMPTY);
    }

    public List<ItemStack> getDrops(
            @Nonnull final Level world,
            @Nonnull final BlockPos pos,
            @Nonnull final BlockState state,
            final int fortune
    ) {
        if (data != null) {
            return List.of(new ItemStack(this.getData().getItem(getMetaFromState(state))));

        }
        if (multiData != null) {
            return List.of(new ItemStack(this.getMultiData().getItem(getMetaFromState(state))));

        }
        return List.of(ItemStack.EMPTY);
    }

    int getMetaFromState(BlockState state) {
        return getElement().getId();
    }

    public T[] getElements() {
        return elements;
    }


    public abstract <T extends Enum<T> & ISubEnum> BlockState getStateForPlacement(T element, BlockPlaceContext context);

    public abstract <T extends Enum<T> & ISubEnum> void fillItemCategory(CreativeModeTab p40569, NonNullList<ItemStack> p40570, T element);
}
