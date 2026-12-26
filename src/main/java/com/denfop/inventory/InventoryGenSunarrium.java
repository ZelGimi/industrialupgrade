package com.denfop.inventory;

import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntitySolarGeneratorEnergy;
import com.denfop.items.modules.EnumModule;
import com.denfop.items.modules.ItemBaseModules;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class InventoryGenSunarrium extends Inventory {

    private static final EnumModule[] MODULES = EnumModule.values();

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
        return solarCoefficients(this);
    }

    static List<Double> solarCoefficients(Iterable<ItemStack> modules) {
        double day = 0;
        double night = 0;
        double moon = 0;
        for (ItemStack stack : modules) {
            EnumModule module = supportedSolarModule(stack);
            if (module == null) {
                continue;
            }
            switch (module.type) {
                case DAY -> day += module.percent;
                case NIGHT -> night += module.percent;
                case MOON_LINSE -> moon = Math.max(moon, module.percent);
                default -> throw new IllegalStateException("Unexpected solar module " + module);
            }
        }
        List<Double> coefficients = new ArrayList<>(3);
        coefficients.add(day);
        coefficients.add(night);
        coefficients.add(moon);
        return coefficients;
    }

    static EnumModule supportedSolarModule(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBaseModules<?> item)
                || !(item.getElement() instanceof ItemBaseModules.Types)) {
            return null;
        }
        int id = item.getElement().getId();
        if (id < 0 || id >= MODULES.length || IUItem.basemodules.getItemFromMeta(id) != item) {
            return null;
        }
        EnumModule module = MODULES[id];
        return switch (module.type) {
            case DAY, NIGHT, MOON_LINSE -> module;
            default -> null;
        };
    }

    public static List<ItemStack> getSupportedSolarModules() {
        List<ItemStack> modules = new ArrayList<>();
        for (EnumModule module : MODULES) {
            var stack = new ItemStack(IUItem.basemodules.getItemFromMeta(module.meta));
            if (supportedSolarModule(stack) != null) {
                modules.add(stack);
            }
        }
        return modules;
    }
}
