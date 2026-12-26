package com.denfop.items.bee;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.bee.Bee;
import com.denfop.api.bee.BeeNetwork;
import com.denfop.api.bee.genetics.Genome;
import com.denfop.blocks.ISubEnum;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.IProperties;
import com.denfop.items.ItemMain;
import com.denfop.utils.Localization;
import com.denfop.world.WorldBaseGen;
import net.minecraft.world.level.Level;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class ItemJarBees<T extends Enum<T> & ISubEnum> extends ItemMain<T> implements IProperties {
    public ItemJarBees(T element) {
        super(new Item.Properties(), element);
        IUCore.proxy.addProperties(this);
    }

    public static Bee getBee(final ItemStack stack) {
        Bee bee = BeeNetwork.instance.getBee(stack.getOrDefault(DataComponentsInit.BEE, 0));
        if (bee == null) {
            return null;
        }
        return bee.copy();
    }

    public ItemStack getStackFromId(int id) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponentsInit.BEE, id);
        return stack;
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (allowedIn(tab)) {
            BeeNetwork.instance.getBeeMap().forEach((id, crop) -> {
                ItemStack stack = new ItemStack(this);
                stack.set(DataComponentsInit.BEE, id);
                items.add(stack);
            });
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.BeesTab;
    }


    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable TooltipContext world,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        tooltip.accept(Component.translatable("iu.use_bee_analyzer").append(Component.translatable(IUItem.bee_analyzer.getItem().getDescriptionId())));
        Bee bee = getBee(stack);


        if (bee != null) {
            tooltip.accept(Component.literal(Localization.translate("iu.bee_analyzer.main_crop") + " " + Localization.translate("crop." + bee
                    .getCropFlower()
                    .getName())));
            tooltip.accept(Component.translatable("iu.bee_negative"));
            List<Bee> unCompatibleBees = bee.getUnCompatibleBees();
            for (Bee bee1 : unCompatibleBees) {
                tooltip.accept(Component.translatable("bee_" + bee1.getName()));
            }
        }
        if (stack.has(DataComponentsInit.SWARM)) {
            int swarm = stack.get(DataComponentsInit.SWARM);
            tooltip.accept(Component.literal(Localization.translate("iu.bee.swarm.info") + String.valueOf(swarm)));
        }
        Genome genome = new Genome(stack);
        if (!genome.getGeneticTraitsMap().isEmpty()) {
            tooltip.accept(Component.literal(Localization.translate("iu.genomes.info")));
            genome.getGeneticTraitsMap().values().forEach(value -> tooltip.accept(Component.literal(Localization.translate("iu.info.bee_genome_" + value.name().toLowerCase()))));

        }
    }

    @Override
    public Component getName(ItemStack stack) {
        if (getBee(stack) != null) {
            Bee crop = BeeNetwork.instance.getBee(stack.getOrDefault(DataComponentsInit.BEE, 0));
            return Component.translatable(getOrCreateDescriptionId())
                    .append(": ")
                    .append(Component.translatable("bee_" + crop.getName()));
        } else {
            return Component.translatable(getOrCreateDescriptionId());
        }
    }


    @Override
    public String[] properties() {
        return new String[]{"mode"};
    }


    @Override
    public float getItemProperty(ItemStack itemStack, Level level, LivingEntity entity, int p174679, String property) {

        return itemStack.getOrDefault(DataComponentsInit.BEE, 0);
    }

    public ItemStack getBeeStack(final int meta) {
        ItemStack stack = getStackFromId(meta);
        Bee bee = getBee(stack);
        stack.set(DataComponentsInit.SWARM, WorldBaseGen.random.nextInt(bee.getMaxSwarm() / 2) + 15);
        return stack;
    }


    public enum Types implements ISubEnum {
        bees;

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
            return "jar_bee";
        }

        public int getId() {
            return this.ID;
        }
    }
}
