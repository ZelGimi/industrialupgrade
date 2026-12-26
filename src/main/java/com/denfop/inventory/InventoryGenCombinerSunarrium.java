package com.denfop.inventory;

import com.denfop.api.widget.EnumTypeSlot;
import com.denfop.api.widget.ITypeSlot;
import com.denfop.blockentity.base.BlockEntityCombinerSEGenerators;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class InventoryGenCombinerSunarrium extends Inventory implements ITypeSlot {

    private final BlockEntityCombinerSEGenerators tile;

    public InventoryGenCombinerSunarrium(BlockEntityCombinerSEGenerators base1) {
        super(base1, TypeItemSlot.INPUT, 4);
        this.stackSizeLimit = 1;
        this.tile = base1;
    }

    @Override
    public EnumTypeSlot getTypeSlot() {
        return EnumTypeSlot.QUARRY1;
    }

    public boolean canPlaceItem(final int index, ItemStack itemStack) {
        return InventoryGenSunarrium.supportedSolarModule(itemStack) != null;
    }

    @Override
    public ItemStack set(final int index, final ItemStack content) {
        super.set(index, content);
        this.tile.lst = this.coefday();

        this.tile.coef_day = this.tile.lst.get(0);
        this.tile.coef_night = this.tile.lst.get(1);
        this.tile.update_night = this.tile.lst.get(2);
        return content;
    }

    public List<Double> coefday() {
        return InventoryGenSunarrium.solarCoefficients(this);
    }
}
