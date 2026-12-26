package com.denfop.events;

import com.denfop.Constants;
import com.denfop.api.item.energy.EnergyItem;
import com.denfop.items.armour.BaseArmor;
import com.denfop.items.armour.ItemArmorBase;
import com.denfop.items.armour.special.ItemSpecialArmor;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.KeyboardIU;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class ElectricItemTooltipHandler {
    public ElectricItemTooltipHandler() {
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void drawTooltips(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        final int firstAdded = event.getToolTip().size();
        if (!stack.isEmpty() && stack.getItem() instanceof EnergyItem) {
            String tooltip = ElectricItem.manager.getToolTip(stack);
            if (!tooltip.isEmpty()) {
                event.getToolTip().add(Component.literal(tooltip));
                if (KeyboardIU.isKeyDown(42)) {
                    event.getToolTip().add(Component.literal(Localization.translate(
                            Constants.ABBREVIATION + ".item.tooltip.PowerTier",
                            ElectricItem.manager.getTier(stack)
                    )));
                }
            }
        }

        moveArmorTooltipBeforeAttributes(stack, event.getToolTip(), firstAdded);
    }

    static void moveArmorTooltipBeforeAttributes(ItemStack stack, List<Component> tooltip, int firstAdded) {
        if (firstAdded < 1 || firstAdded >= tooltip.size()
                || !(stack.getItem() instanceof ItemArmorBase
                || stack.getItem() instanceof BaseArmor
                || stack.getItem() instanceof ItemSpecialArmor)) {
            return;
        }

        int insertAt = -1;
        for (int i = 1; i < firstAdded; i++) {
            if (tooltip.get(i).getContents() instanceof TranslatableContents contents
                    && contents.getKey().startsWith("item.modifiers.")) {
                insertAt = i;
                break;
            }
        }
        if (insertAt < 0) {
            return;
        }

        while (insertAt > 1 && tooltip.get(insertAt - 1).getString().isBlank()) {
            insertAt--;
        }
        List<Component> added = new ArrayList<>(tooltip.subList(firstAdded, tooltip.size()));
        tooltip.subList(firstAdded, tooltip.size()).clear();
        tooltip.addAll(insertAt, added);
    }
}
