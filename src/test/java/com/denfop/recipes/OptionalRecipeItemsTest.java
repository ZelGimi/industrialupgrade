package com.denfop.recipes;

import net.minecraft.world.item.Items;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(EphemeralTestServerProvider.class)
class OptionalRecipeItemsTest {

    @Test
    void resolvesItemsInRecipeOrder() {
        assertEquals(List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.WATER_BUCKET),
                OptionalRecipeItems.resolve("minecraft", "iron_ingot", "copper_ingot", "water_bucket"));
    }

    @Test
    void discardsIncompleteRecipeChainWhenAnIdIsMissing() {
        assertTrue(OptionalRecipeItems.resolve("minecraft", "iron_ingot", "industrialupgrade_missing").isEmpty());
    }

    @Test
    void handlesAnAbsentModNamespace() {
        assertTrue(OptionalRecipeItems.resolve("industrialupgrade_missing", "iron_ingot").isEmpty());
    }
}
