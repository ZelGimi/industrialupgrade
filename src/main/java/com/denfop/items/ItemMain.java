package com.denfop.items;

import com.denfop.Constants;
import com.denfop.blocks.ISubEnum;
import com.denfop.dataregistry.DataItem;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class ItemMain<T extends Enum<T> & ISubEnum> extends Item implements IItemTab {

    private final T element;
    protected String nameItem;

    public ItemMain(Properties properties, T element) {
        this(properties, element, DataItem.keyFor(element), "ItemMain");
    }

    protected ItemMain(Properties properties, T element, String nameKind) {
        this(properties, element, DataItem.keyFor(element), nameKind);
    }

    private ItemMain(Properties properties, T element, ResourceKey<Item> key, String nameKind) {
        super(properties.setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, nameKind)));
        this.element = element;
        if (this instanceof IItemTag itemTag) {
            ItemTagProvider.list.add(itemTag);
        }
    }

    private static String legacyDescription(Identifier id) {
        return Util.makeDescriptionId("iu", id).replace(Constants.MOD_ID + ".", "");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> output, TooltipFlag flag) {
        List<Component> lines = new ArrayList<>();
        appendHoverText(stack, context, lines, flag);
        lines.forEach(output);
    }

    public void appendHoverText(
            ItemStack stack,
            @Nullable TooltipContext worldIn,
            List<Component> tooltip,
            TooltipFlag flagIn
    ) {
        appendHoverText(stack, worldIn == null ? null : worldIn.level(), tooltip, flagIn);
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flagIn) {
    }

    public T getElement() {
        return element;
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            this.nameItem = legacyDescription(BuiltInRegistries.ITEM.getKey(this));
        }

        return this.nameItem;
    }


}
