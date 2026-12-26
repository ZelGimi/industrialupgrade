package com.denfop.runtime;

import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.crop.CropNetwork;
import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.api.multiblock.MultiBlockSystem;
import com.denfop.api.recipe.CommonSerializer;
import com.denfop.api.recipe.RecipeInputStack;
import com.denfop.recipe.InputOreDict;
import com.denfop.datacomponent.UpgradeKit;
import com.denfop.items.space.ItemSpace;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(EphemeralTestServerProvider.class)
class RuntimeRecipeBootstrapTest {

    @Test
    void recipeInputsMatchCurrentItemTags(MinecraftServer server) {
        var recipeInput = new RecipeInputStack(new InputOreDict(ItemTags.PLANKS, 1));
        assertTrue(recipeInput.matched(new ItemStack(Items.OAK_PLANKS)));
        assertTrue(recipeInput.matched(new ItemStack(Items.BIRCH_PLANKS)));
        assertFalse(recipeInput.matched(new ItemStack(Items.STONE)));
        assertFalse(recipeInput.matched(ItemStack.EMPTY));
    }

    @Test
    void loadsMachineRecipesAfterBindingTheModCatalogs(MinecraftServer server) {
        assertFalse(IUItem.machine.isEmpty());
        assertTrue(IUItem.machine.typeHolder().areComponentsBound());
        assertFalse(CropNetwork.instance.getCropMap().isEmpty());
        assertFalse(GuideBookCore.instance.getGuideTabs().isEmpty());
        assertFalse(MultiBlockSystem.instance.getMapMultiBlocks().isEmpty());

        var key = Identifier.parse("industrialupgrade:macerator/redstone");
        var type = Recipes.recipes.getRecipe("macerator").getType();
        var recipe = server.getRecipeManager().recipeMap().byType(type).stream()
                .filter(entry -> entry.id().identifier().equals(key))
                .findFirst().orElseThrow().value().getRecipe();
        assertTrue(recipe.input.getStackInputs().getFirst().is(Items.REDSTONE_BLOCK));
        var output = recipe.output.items.getFirst();
        assertTrue(output.is(Items.REDSTONE));
        assertEquals(9, output.getCount());
        assertEquals(64, output.getMaxStackSize());
    }

    @Test
    void machineRecipeKeepsAnExplicitPatchAndAnOversizedBatch(MinecraftServer server) {
        var data = JsonParser.parseString("""
                {
                  "type": "industrialupgrade:macerator",
                  "inputs": [{"type": "item", "id": "minecraft:iron_ingot", "amount": 73}],
                  "outputs": [{
                    "type": "item", "id": "minecraft:iron_nugget", "amount": 96,
                    "components": {"minecraft:custom_name": {"text": "Batch"}}
                  }]
                }
                """);
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var codec = CommonSerializer.MAP_CODEC.codec();
        var recipe = codec.parse(ops, data).getOrThrow();
        var decoded = codec.parse(ops, codec.encodeStart(ops, recipe).getOrThrow()).getOrThrow().getRecipe();

        assertEquals(73, decoded.input.getInputs().getFirst().getAmount());
        var output = decoded.output.items.getFirst();
        assertEquals(96, output.getCount());
        assertEquals("Batch", output.get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(64, output.getMaxStackSize());
    }

    @Test
    void materialNameRetainsItsLegacyTranslationKey() {
        var arielBoulder = IUItem.spaceItem.getStack(ItemSpace.Types.ariel_boulder);
        assertEquals("iu.itemspace.ariel_boulder", arielBoulder.getDescriptionId());
    }

    @Test
    void standaloneItemsUseLegacyDisplayTranslations(MinecraftServer server) {
        var tool = IUItem.facadeItem.getItemStack();
        assertEquals("iu.facadeitem", ((TranslatableContents) tool.getHoverName().getContents()).getKey());
        assertEquals(Identifier.parse("industrialupgrade:facadeitem"), BuiltInRegistries.ITEM.getKey(tool.getItem()));

        var battery = IUItem.reBattery.getItemStack();
        assertEquals("item.re_battery", ((TranslatableContents) battery.getHoverName().getContents()).getKey());
        battery.set(DataComponents.ITEM_NAME, Component.literal("Custom battery"));
        assertEquals("Custom battery", battery.getHoverName().getString());
    }

    @Test
    void sharedMachineKitMetadataResolvesToTheHistoricalItem() {
        var item = IUItem.machinekit.getItemFromMeta(3);
        assertEquals(Identifier.parse("industrialupgrade:upgradekitmachine/upgradekitmachine4"),
                BuiltInRegistries.ITEM.getKey(item));
    }

    @Test
    void upgradeKitKeepsItsLegacyCountAndReturnsIndependentStacks(MinecraftServer server) {
        var source = new ItemStack(Items.REDSTONE, 128);
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Upgrade input"));
        var kit = new UpgradeKit(source, ItemStack.EMPTY);
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var saved = UpgradeKit.CODEC.encodeStart(ops, kit).getOrThrow();
        var restored = UpgradeKit.CODEC.parse(ops, saved).getOrThrow();

        assertEquals(kit, restored);
        assertEquals(kit.hashCode(), restored.hashCode());
        assertEquals(128, restored.input().getCount());
        assertEquals("Upgrade input", restored.input().get(DataComponents.CUSTOM_NAME).getString());
        assertTrue(restored.output().isEmpty());
        restored.input().setCount(1);
        assertEquals(128, restored.input().getCount());
        assertEquals(128, source.getCount());
    }
}
