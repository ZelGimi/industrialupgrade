package com.denfop.items;

import com.denfop.IUItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.Repairable;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Supplier;

public enum RepairMaterial {
    RUBY(() -> IUItem.preciousgem.getItemFromMeta(0)),
    SAPPHIRE(() -> IUItem.preciousgem.getItemFromMeta(1)),
    TOPAZ(() -> IUItem.preciousgem.getItemFromMeta(2)),
    BRONZE(() -> IUItem.iuingot.getItemFromMeta(20)),
    IRON_PLATE(() -> IUItem.plate.getItemFromMeta(22)),
    STEEL_PLATE(() -> IUItem.plate.getItemFromMeta(26)),
    IRON_INGOT(() -> Items.IRON_INGOT),
    OBSIDIAN_PLATE(() -> IUItem.plate.getItemFromMeta(25)),
    PROTECTIVE_FABRIC(() -> IUItem.crafting_elements.getItemFromMeta(478)),
    RADIATION_FABRIC(() -> IUItem.crafting_elements.getItemFromMeta(0)),
    CARBON_PLATE(() -> IUItem.crafting_elements.getItemFromMeta(282));

    private final Supplier<Item> ingredient;

    RepairMaterial(Supplier<Item> ingredient) {
        this.ingredient = ingredient;
    }

    private static final Map<Item, RepairMaterial> REPAIR_MATERIALS = new IdentityHashMap<>();

    public void register(ModifyDefaultComponentsEvent event, boolean addDurability, Item... equipment) {
        var material = new Repairable(HolderSet.direct(ingredient.get().builtInRegistryHolder()));
        for (Item item : equipment) {
            REPAIR_MATERIALS.put(item, this);
            event.modify(item, components -> {
                components.set(DataComponents.REPAIRABLE, material);
                if (addDurability) {
                    components.set(DataComponents.MAX_DAMAGE, 64);
                    components.set(DataComponents.DAMAGE, 0);
                }
            });
        }
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        RepairMaterial material = REPAIR_MATERIALS.get(stack.getItem());
        if (material != null && stack.has(DataComponents.REPAIRABLE)) {
            tooltip.add(Component.translatable("iu.repair.material",
                    material.ingredient.get().getDefaultInstance().getHoverName()).withStyle(ChatFormatting.GRAY));
        }
    }
}
