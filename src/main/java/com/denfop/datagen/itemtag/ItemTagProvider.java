package com.denfop.datagen.itemtag;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.register.Register;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ItemTagProvider extends ItemTagsProvider {
    public static List<IItemTag> list = new ArrayList<>();
    public static Map<ResourceLocation, List<ItemStack>> mapItems = new HashMap<>();

    public ItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, CompletableFuture<TagsProvider
            .TagLookup<Block>> blockTagProvider, ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTagProvider, Constants.MOD_ID, existingFileHelper);
    }

    public static boolean containsInTag(TagKey<Item> tag, ItemStack input) {
        if (tag == null || input == null || input.isEmpty()) {
            return false;
        }

        return containsInTag(tag.location(), input.getItem());
    }

    public static boolean containsInTag(ResourceLocation requiredTag, Item inputItem) {
        if (requiredTag == null || inputItem == null) {
            return false;
        }

        for (IItemTag itemTag : list) {
            if (itemTag == null) {
                continue;
            }

            Item item = itemTag.getItem();

            if (item != inputItem) {
                continue;
            }

            String[] tags = itemTag.getTags();

            if (tags == null || tags.length == 0) {
                continue;
            }

            for (String tagString : tags) {
                if (matchesTag(requiredTag, tagString)) {
                    return true;
                }
            }
        }

        return false;
    }

    @SafeVarargs
    public static boolean containsInAnyTag(ItemStack input, TagKey<Item>... tags) {
        if (input == null || input.isEmpty() || tags == null) {
            return false;
        }

        for (TagKey<Item> tag : tags) {
            if (containsInTag(tag, input)) {
                return true;
            }
        }

        return false;
    }

    private static boolean matchesTag(ResourceLocation requiredTag, String actualTagString) {
        if (requiredTag == null || actualTagString == null || actualTagString.isBlank()) {
            return false;
        }

        ResourceLocation actualTag = ResourceLocation.tryParse(actualTagString);

        if (actualTag == null) {
            return false;
        }

        if (actualTag.equals(requiredTag)) {
            return true;
        }

        return actualTag.getNamespace().equals(requiredTag.getNamespace())
                && actualTag.getPath().startsWith(requiredTag.getPath() + "/");
    }

    public void addCustom(String tag, Item item) {
        String[] stringTags = new String[]{"c:" + tag};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addPlate(String tag, Item item) {
        String[] stringTags = new String[]{"c:plates/" + tag, "c:plates"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addPlateDense(String tag, Item item) {
        String[] stringTags = new String[]{"c:platedense/" + tag, "c:platedense"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addIngot(String tag, Item item) {
        String[] stringTags = new String[]{"c:ingots/" + tag, "c:ingots"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addDust(String tag, Item item) {
        String[] stringTags = new String[]{"c:dusts/" + tag, "c:dusts"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addCasing(String tag, Item item) {
        String[] stringTags = new String[]{"c:casings/" + tag, "c:casings"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    public void addGem(String tag, Item item) {
        String[] stringTags = new String[]{"c:gems/" + tag, "c:gems"};
        for (String stringTag : stringTags) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag.toLowerCase()));
            this.tag(tagKey).add(item);
        }
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        for (IItemTag iItemTag : list) {
            Item item = iItemTag.getItem();
            String[] stringTags = iItemTag.getTags();
            for (String stringTag : stringTags) {
                TagKey<Item> tagKey = TagKey.create(Registries.ITEM, ResourceLocation.parse(stringTag));
                this.tag(tagKey).add(item);
            }
        }
        addIngot("Lithium", IUItem.crafting_elements.getStack(447));
        addGem("Bor", IUItem.crafting_elements.getStack(448));
        addGem("Beryllium", IUItem.crafting_elements.getStack(449));
        addIngot("Uranium", IUItem.itemiu.getStack(2));
        addPlate("Lithium", IUItem.crafting_elements.getStack(450));
        addPlate("Bor", IUItem.crafting_elements.getStack(451));
        addPlate("Beryllium", IUItem.crafting_elements.getStack(452));
        addPlateDense("Beryllium", IUItem.crafting_elements.getStack(452));
        if (IUItem.machine == null)
            Register.writeItems();
        addCustom("machineBlock", IUItem.machine.getItem());
        addCustom("machineBlockCasing", IUItem.machine.getItem());
        addCustom("machineBlockAdvanced", IUItem.advancedMachine.getItem());
        addCustom("machineBlockAdvancedCasing", IUItem.advancedMachine.getItem());
        addPlate("AdvancedAlloy", IUItem.advancedAlloy.getItem());
        addPlate("Carbon", IUItem.carbonPlate.getItem());
        addCustom("circuitBasic", IUItem.electronicCircuit.getItem());
        addCustom("circuitAdvanced", IUItem.advancedCircuit.getItem());
        addCustom("dusts/redstone", Items.REDSTONE);
        addPlateDense("Steel", IUItem.denseplateadviron.getItem());
        addPlateDense("Iron", IUItem.denseplateiron.getItem());
        addPlateDense("Gold", IUItem.denseplategold.getItem());
        addPlateDense("Copper", IUItem.denseplatecopper.getItem());
        addPlateDense("Tin", IUItem.denseplatetin.getItem());
        addPlateDense("Lead", IUItem.denseplatelead.getItem());
        addPlateDense("Lapis", IUItem.denseplatelapi.getItem());
        addPlateDense("Obsidian", IUItem.denseplateobsidian.getItem());
        addPlateDense("Bronze", IUItem.denseplatebronze.getItem());
        addGem("Americium", IUItem.radiationresources.getStack(0));
        addGem("Neptunium", IUItem.radiationresources.getStack(1));
        addGem("Curium", IUItem.radiationresources.getStack(2));
        addGem("Thorium", IUItem.toriy.getItem());
        addIngot("Uranium", IUItem.itemiu.getStack(2));
        this.tag(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:crystal/proton"))).add(IUItem.proton.getItem());
        this.tag(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:crystal/photon"))).add(IUItem.photoniy.getItem());
        this.tag(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:crystalingot/photon"))).add(IUItem.photoniy_ingot
                .getItem());
        this.tag(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:nuggets/neutron"))).add(IUItem.neutronium.getItem());
        TagKey<Item> logRubber = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:logs/rubber"));
        this.tag(logRubber).add(IUItem.swampRubWood.getItem(0));
        this.tag(logRubber).add(IUItem.rubWood.getItem(0));
        this.tag(logRubber).add(IUItem.tropicalRubWood.getItem(0));
        addGem("Quartz", Items.QUARTZ);
        addGem("Lapis", Items.LAPIS_LAZULI);
    }
}
