package com.denfop.screen;

import com.denfop.api.recipe.BaseFluidMachineRecipe;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class MachineRecipeBookTest {

    @Test
    void smelteryFluidCategoriesWorkWithoutAnItemRecipeList() {
        var recipe = new BaseFluidMachineRecipe(null, List.of());
        for (String name : List.of("smeltery_mix", "smeltery_separate")) {
            var fluids = new ArrayList<>(List.of(recipe));
            var category = MachineRecipeBook.category(name, null, fluids, null);
            fluids.clear();

            assertNotNull(category, name);
            assertEquals(1, category.size(), name);
            assertNull(category.entries().getFirst().itemRecipe(), name);
            assertSame(recipe, category.entries().getFirst().fluidRecipe(), name);
        }
    }

    @Test
    void omitsCategoryWithoutRecipes() {
        assertNull(MachineRecipeBook.category("smeltery_mix", null, List.of(), null));
    }
}
