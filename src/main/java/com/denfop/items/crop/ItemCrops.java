package com.denfop.items.crop;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.crop.Crop;
import com.denfop.api.crop.CropItem;
import com.denfop.api.crop.CropNetwork;
import com.denfop.api.crop.genetics.Genome;
import com.denfop.blocks.SubEnum;
import com.denfop.items.IProperties;
import com.denfop.items.ItemMain;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class ItemCrops<T extends Enum<T> & SubEnum> extends ItemMain<T> implements CropItem, IProperties {
    public ItemCrops(T element) {
        super(new Item.Properties(), element);
        IUCore.proxy.addProperties(this);
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", BuiltInRegistries.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "iu.crops.seeds";
        }

        return this.nameItem;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable Level level,
            List<Component> tooltip,
            TooltipFlag flag
    ) {
        tooltip.add(Component.translatable("iu.use_agriculture_analyzer").append(Component.translatable(IUItem.agricultural_analyzer
                .getItem().getDescriptionId())));

        super.appendHoverText(stack, level, tooltip, flag);

        Crop crop = getCrop(0, stack);
        if (crop == null)
            return;
        if (crop.getId() != 3) {
            ItemStack soil = crop.getSoil().getStack();
            if (!soil.isEmpty()) {
                tooltip.add(Component.translatable("iu.crop.oneprobe.soil")
                        .append(" ")
                        .append(soil.getHoverName())
                        .withStyle(ChatFormatting.YELLOW));
            }

            if (!crop.getDrops().isEmpty()) {
                ItemStack drop = crop.getDrops().get(0);
                if (!drop.isEmpty()) {
                    tooltip.add(Component.translatable("iu.crop.oneprobe.drop")
                            .append(" ")
                            .append(drop.getHoverName())
                            .withStyle(ChatFormatting.AQUA));
                }
            }

            if (!crop.getCropCombine().isEmpty()) {
                tooltip.add(Component.translatable("iu.crop.breeding").withStyle(ChatFormatting.GREEN));
                for (Crop crop1 : crop.getCropCombine()) {
                    tooltip.add(Component.translatable("crop." + crop1.getName()));
                }
            }
        }
        Genome genome = new Genome(stack);
        if (!genome.getGeneticTraitsMap().isEmpty()) {
            tooltip.add(Component.literal(Localization.translate("iu.genomes.info")));
            genome.getGeneticTraitsMap().values().forEach(value -> tooltip.add(Component.literal(Localization.translate("iu.info.crop_genome_"
                    + value.name().toLowerCase()))));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = ModUtils.nbt(stack);
        Crop crop = CropNetwork.instance.getCrop(tag.getInt("crop_id"));
        if (crop == null)
            return super.getName(stack);
        return Component.translatable(super.getDescriptionId(stack)).append(Component.literal(": "))
                .append(Component.translatable("crop." + crop.getName()));
    }

    public Crop getCrop(int meta, ItemStack stack) {
        CompoundTag tag = ModUtils.nbt(stack);
        return CropNetwork.instance.getCrop(tag.getInt("crop_id"));
    }

    public ItemStack getCrop(int meta) {
        ItemStack stack = new ItemStack(this);
        CompoundTag tag = ModUtils.nbt(stack);
        tag.putInt("crop_id", meta);
        new Genome(stack);
        return stack;
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (allowedIn(tab)) {
            CropNetwork.instance.getCropMap().forEach((id, crop) -> {
                if (id != 3) {
                    ItemStack stack = new ItemStack(this);
                    CompoundTag tag = ModUtils.nbt(stack);
                    tag.putInt("crop_id", id);
                    new Genome(stack);
                    items.add(stack);
                }
            });
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.CropsTab;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public String[] properties() {
        return new String[]{"id"};
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public float getItemProperty(ItemStack itemStack, ClientLevel level, LivingEntity entity, int p174679,
            String property) {
        Crop crop = getCrop(0, itemStack);
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT))
            return crop.getId() == 3 ? -1 : crop.getId();
        return -1;
    }

    public enum Types implements SubEnum {
        crop;

        private final String name;
        private final int ID;

        Types(final int ID) {
            this.name = this.name().toLowerCase(Locale.US);
            this.ID = ID;
        }

        Types() {
            this.name = this.name().toLowerCase(Locale.US);
            this.ID = this.ordinal();
        }

        public static Types getFromID(final int ID) {
            return values()[ID % values().length];
        }

        public String getName() {
            return this.name;
        }

        @Override
        public String getMainPath() {
            return "crops";
        }

        public int getId() {
            return this.ID;
        }
    }
}
