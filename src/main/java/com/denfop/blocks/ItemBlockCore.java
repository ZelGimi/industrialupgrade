package com.denfop.blocks;

import com.denfop.IUCore;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.util.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

public class ItemBlockCore<T extends Enum<T> & ISubEnum> extends BlockItem implements IItemTab {
    private final T element;
    private final Identifier registryName;
    private final CreativeModeTab modeTab;

    public ItemBlockCore(Block block, T element, Properties properties, CreativeModeTab modeTab) {
        this(block, element, properties, modeTab, itemKey(block, element), null);
    }

    public ItemBlockCore(Block block, T element, Properties properties) {
        this(block, element, properties, null);
    }

    protected ItemBlockCore(Block block, T element, Properties properties, CreativeModeTab modeTab, String descriptionId) {
        this(block, element, properties, modeTab, itemKey(block, element), descriptionId);
    }

    protected ItemBlockCore(Block block, T element, Properties properties, CreativeModeTab modeTab,
                            ResourceKey<Item> key, String descriptionId) {
        super(block, properties.setId(key).overrideDescription(descriptionId != null
                ? descriptionId : defaultDescriptionId(key.identifier(), element)));
        this.element = element;
        this.modeTab = modeTab;
        this.registryName = Identifier.fromNamespaceAndPath(IUCore.MODID, element.getMainPath() + "/" + element.getSerializedName());
        if (this instanceof IItemTag itemTag) {
            ItemTagProvider.list.add(itemTag);
        }
    }

    private static ResourceKey<Item> itemKey(Block block, ISubEnum variant) {
        Identifier blockId = block.builtInRegistryHolder().key().identifier();
        Identifier itemId = block instanceof BlockCore<?> core && core.getMultiData() != null
                ? Identifier.fromNamespaceAndPath(blockId.getNamespace(), variant.getMainPath() + "/" + variant.getSerializedName())
                : blockId;
        return ResourceKey.create(Registries.ITEM, itemId);
    }

    private static String defaultDescriptionId(Identifier id, ISubEnum variant) {
        return Util.makeDescriptionId("iu", id)
                .replace(IUCore.MODID + "." + variant.getMainPath() + ".", "") + ".name";
    }

    public Identifier getRegistryName() {
        return registryName;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_40569_, NonNullList<ItemStack> p_40570_) {
        if (this.allowedIn(p_40569_) && element.canAddToTab()) {
            p_40570_.add(new ItemStack(this));
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return modeTab;
    }

    public T getElement() {
        return element;
    }

    public void removeFromBlockToItemMap(Map<Block, Item> blockToItemMap, Item itemIn) {
        blockToItemMap.remove(this.getBlock());
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext p_40613_) {

        BlockState blockstate = ((BlockCore) this.getBlock()).getStateForPlacement(this.element, p_40613_);
        return blockstate != null && this.canPlace(p_40613_, blockstate) ? blockstate : null;

    }
}
