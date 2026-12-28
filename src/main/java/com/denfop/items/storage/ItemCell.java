package com.denfop.items.storage;

import net.minecraft.resources.ResourceKey;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.client.Minecraft;

import com.denfop.IUCore;
import com.denfop.api.storage.cell.CellInfo;
import com.denfop.api.storage.cell.ICellItem;
import com.denfop.api.storage.cell.ItemStackCell;
import com.denfop.api.storage.cell.TypeCell;
import com.denfop.datacomponent.ContainerItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.datacomponent.StorageCellData;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.ModUtils;
import net.minecraft.util.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.fml.loading.FMLEnvironment;


public class ItemCell extends Item implements ICellItem, IItemTab {

    public final CellInfo cellInfo;
    protected String nameItem;

    public ItemCell(ResourceKey<Item> key, CellInfo cellInfo) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemCell")).setNoCombineRepair().stacksTo(1));
        this.cellInfo = cellInfo;

    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        ItemStackCell cell = getCell(p_41421_.copy());
        String key = cellInfo.typeCell() == com.denfop.api.storage.cell.TypeCell.FLUID
                ? "iu.cell.capacity.fluid" : "iu.cell.capacity.bytes";
        p_41423_.accept(Component.translatable(key,
                ModUtils.getString(cell.getStorage()), ModUtils.getString(cellInfo.capacity())));
        if (!isShowingContents()) {
            p_41423_.accept(Component.translatable("iu.tooltip.shift_contents"));
        }
    }


    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (!isShowingContents()) return Optional.empty();

        var contents = cellInfo.typeCell() == TypeCell.FLUID
                ? ItemGridTooltipComponent.fromContents(
                        List.of(), stack.getOrDefault(DataComponentsInit.STORAGE_CELL, StorageCellData.EMPTY).fluids())
                : ItemGridTooltipComponent.fromContents(
                        stack.getOrDefault(DataComponentsInit.CONTAINER, ContainerItem.EMPTY).listItem(), List.of());
        return contents.entries().isEmpty() ? Optional.empty() : Optional.of(contents);
    }

    private static boolean isShowingContents() {
        return FMLEnvironment.getDist().isClient() && Minecraft.getInstance().hasShiftDown();
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this, 1));
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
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
            this.nameItem = "iu." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }


    @Override
    public CellInfo getCellInfo() {
        return cellInfo;
    }

    @Override
    public ItemStackCell getCell(ItemStack itemStack) {
        return new ItemStackCell(itemStack, cellInfo);
    }

}
