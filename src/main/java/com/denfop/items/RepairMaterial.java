package com.denfop.items;

import com.denfop.IUItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    public boolean matches(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ingredient.get());
    }

    public void appendTooltip(List<Component> tooltip) {
        tooltip.add(Component.translatable("iu.repair.material",
                new ItemStack(ingredient.get()).getHoverName()).withStyle(ChatFormatting.GRAY));
    }

    public static RepairMaterial forTool(String name) {
        int separator = name.indexOf('_');
        return forArmor(separator < 0 ? name : name.substring(0, separator));
    }

    public static RepairMaterial forArmor(String name) {
        return switch (name) {
            case "ruby" -> RUBY;
            case "sapphire" -> SAPPHIRE;
            case "topaz" -> TOPAZ;
            case "bronze" -> BRONZE;
            default -> null;
        };
    }
}
