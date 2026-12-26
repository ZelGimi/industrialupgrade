package com.denfop.inventory;

import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntitySolarGeneratorEnergy;
import com.denfop.items.modules.EnumBaseType;
import com.denfop.items.modules.EnumModule;
import com.denfop.items.modules.ItemBaseModules;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class InventoryGenSunarrium extends Inventory {
    private final BlockEntitySolarGeneratorEnergy tile;

    public InventoryGenSunarrium(BlockEntitySolarGeneratorEnergy base1) {
        super(base1, TypeItemSlot.INPUT, 4);
        this.stackSizeLimit = 1;
        this.tile = base1;
    }

    public boolean canPlaceItem(final int index, ItemStack itemStack) {
        return supportedSolarModule(itemStack) != null;
    }

    @Override
    public ItemStack set(final int index, final ItemStack content) {
        super.set(index, content);
        this.tile.lst = this.coefday();
        return content;
    }

    public List<Double> coefday() {
        double coef = 0;
        double coef1 = 0;
        double coef2 = 0;
        List<Double> lst = new ArrayList<>();
        for (int i = 0; i < this.size(); i++) {
            EnumModule module = supportedSolarModule(this.get(i));
            if (module != null) {
                EnumBaseType type = module.type;
                double percent = module.percent;
                switch (type) {
                    case DAY:
                        coef += percent;
                        break;
                    case NIGHT:
                        coef1 += percent;
                        break;
                    case MOON_LINSE:
                        coef2 = Math.max(coef2, percent);
                        break;
                }
            }
        }
        lst.add(coef);
        lst.add(coef1);
        lst.add(coef2);
        return lst;
    }

    public int getStackSizeLimit() {
        return this.stackSizeLimit;
    }

    public void setStackSizeLimit(int stackSizeLimit) {
        this.stackSizeLimit = stackSizeLimit;
    }

    public static EnumModule supportedSolarModule(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBaseModules item))
            return null;
        int id = IUItem.basemodules.getMeta(item);
        if (id < 0 || id >= EnumModule.values().length || IUItem.basemodules.getItemFromMeta(id) != stack.getItem())
            return null;
        EnumModule module = EnumModule.getFromID(id);
        return switch (module.type) {
            case DAY, NIGHT, MOON_LINSE -> module;
            default -> null;
        };
    }
    public static List<ItemStack> getSupportedSolarModules() {
        List<ItemStack> result = new ArrayList<>();
        for (EnumModule module : EnumModule.values()) {
            ItemStack stack = new ItemStack(IUItem.basemodules.getItemFromMeta(module.meta), 1);
            if (supportedSolarModule(stack) != null)
                result.add(stack);
        }
        return result;
    }
}
