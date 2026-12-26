package com.denfop.villager;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(EphemeralTestServerProvider.class)
class MerchantOfferTest {
    @Test
    void carriesBothPricesAndPreservesLegacyItemMatching() {
        var price = new ItemStack(Items.EMERALD, 7);
        var second = new ItemStack(Items.COPPER_INGOT, 3);
        second.set(DataComponents.CUSTOM_NAME, Component.literal("Trade display"));
        var output = new ItemStack(Items.REDSTONE, 2);
        var template = new MerchantOffer(price, second, output, 4, 6, 0.05F);

        var offer = template.toVanilla();
        assertEquals(7, offer.getBaseCostA().getCount());
        assertEquals(3, offer.getCostB().getCount());
        assertEquals(second.get(DataComponents.CUSTOM_NAME), offer.getCostB().get(DataComponents.CUSTOM_NAME));
        assertTrue(offer.satisfiedBy(new ItemStack(Items.EMERALD, 7), new ItemStack(Items.COPPER_INGOT, 3)));
        assertEquals(4, offer.getMaxUses());
        assertEquals(6, offer.getXp());
        assertEquals(0.05F, offer.getPriceMultiplier());

        output.setCount(1);
        second.remove(DataComponents.CUSTOM_NAME);
        assertEquals(2, offer.getResult().getCount());
        assertEquals(Component.literal("Trade display"), offer.getCostB().get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void buildsASinglePriceOfferWhenThereIsNoSecondCost() {
        var offer = new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.COAL), 4, 3, 0.05F).toVanilla();
        assertTrue(offer.getCostB().isEmpty());
        assertTrue(offer.satisfiedBy(new ItemStack(Items.EMERALD, 2), ItemStack.EMPTY));
    }
}
