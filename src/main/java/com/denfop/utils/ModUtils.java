
package com.denfop.utils;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.pollution.radiation.EnumCoefficient;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.quarry.QuarryItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.inventory.Inventory;
import com.denfop.world.WorldBaseGen;
import com.denfop.world.vein.ChanceOre;
import com.denfop.world.vein.VeinType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.*;
import java.util.List;
import java.util.*;


public class ModUtils {


    public static List<ItemStack> getArmorItems(LivingEntity entity) {
        return List.of(entity.getItemBySlot(EquipmentSlot.FEET), entity.getItemBySlot(EquipmentSlot.LEGS),
                entity.getItemBySlot(EquipmentSlot.CHEST), entity.getItemBySlot(EquipmentSlot.HEAD));
    }

    public static final Set<DataComponentType<?>> ignoredNbtKeys = new HashSet<>(Arrays.asList(DataComponents.DAMAGE,
            DataComponentsInit.RADIATION_ENERGY.get(), DataComponentsInit.EXPERIENCE_ENERGY.get(), DataComponentsInit.SOLARIUM_ENERGY
                    .get(), DataComponentsInit.ENERGY.get(), DataComponentsInit.QUANTUM_ENERGY.get(), DataComponentsInit.ACTIVE
                    .get(), DataComponentsInit.MODE.get(), DataComponentsInit.BLACK_LIST.get(), DataComponentsInit.EXPERIENCE.get(),
            DataComponentsInit.GENOME_CROP.get(), DataComponentsInit.GENOME_BEE.get(), DataComponentsInit.SAVE.get()
            , DataComponents.MAX_DAMAGE, DataComponents.MAX_STACK_SIZE, DataComponents.CONTAINER, DataComponents.FOOD,
            DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.TOOL, DataComponents.UNBREAKABLE,
            DataComponents.RARITY, DataComponents.REPAIR_COST, DataComponentsInit.LEVEL.get(), DataComponentsInit.UPGRADE_ITEM
                    .get(), DataComponentsInit.WIND_UPGRADE.get()
            , DataComponentsInit.WATER_UPGRADE.get(), DataComponentsInit.SKIN.get(), DataComponentsInit.FLY.get(),
            DataComponentsInit.JETPACK.get(), DataComponentsInit.DIRECTION.get(), DataComponentsInit.CONTAINER.get(),
            DataComponentsInit.CONTAINER_ADDITIONAL.get(), DataComponentsInit.LIST_STRING.get(), DataComponentsInit.LIST_INTEGER
                    .get(), DataComponentsInit.LIST_STACK.get(), DataComponentsInit.BEE_LIST.get(), DataComponentsInit.MOB.get()
            , DataComponentsInit.NAME.get(), DataComponentsInit.WIRELESS.get(), DataComponentsInit.ORE.get(),
            DataComponentsInit.SWARM.get(), DataComponentsInit.DESCRIPTIONS_CONTAINER.get(), DataComponentsInit.VEIN_INFO
                    .get(), DataComponentsInit.UPGRADE_KIT.get(), DataComponentsInit.REACTOR_DATA.get(), DataComponentsInit.REACTOR_SCHEDULE
                    .get(), DataComponentsInit.TELEPORT.get(), DataComponents.LORE, DataComponents.RARITY, DataComponents.REPAIR_COST,
            DataComponents.ATTRIBUTE_MODIFIERS, DataComponentsInit.DATA.get()));
    private static final Direction[] BY_2D_DATA = Arrays.stream(Direction.values()).filter((p_235685_) -> p_235685_.getAxis().isHorizontal()).sorted(Comparator.comparingInt(Direction::get2DDataValue)).toArray(Direction[]::new);
    public static Logger log;
    public static Direction[] facings = Direction.values();
    public static ItemStack emptyStack = ItemStack.EMPTY;
    public static Set<Direction> noFacings = Collections.emptySet();
    public static Set<Direction> onlyNorth;
    public static Set<Direction> horizontalFacings;
    public static Direction[] HORIZONTALS;
    public static Set<Direction> verticalFacings;
    public static Set<Direction> downSideFacings;
    public static Set<Direction> allFacings;

    static {

        onlyNorth = Collections.unmodifiableSet(EnumSet.of(Direction.NORTH));
        horizontalFacings = Collections.unmodifiableSet(EnumSet.copyOf(Arrays.asList(BY_2D_DATA)));
        HORIZONTALS = BY_2D_DATA;
        verticalFacings = Collections.unmodifiableSet(EnumSet.of(Direction.DOWN, Direction.UP));
        downSideFacings = Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.of(Direction.UP)));
        allFacings = Collections.unmodifiableSet(EnumSet.allOf(Direction.class));
    }

    public static Vec3 getVecFromVec3i(Vec3i vec3i) {
        return new Vec3(vec3i.getX(), vec3i.getY(), vec3i.getZ());
    }

    public static double getEnergyValue(ItemStack stack) {
        if (ModUtils.isEmpty(stack)) {
            return 0.0;
        } else if (ModUtils.checkItemEquality(stack, Items.REDSTONE)) {
            return 800.0;
        } else {
            return 0;
        }
    }

    public static int getFuelValue(ItemStack stack, boolean allowLava, @Nullable Level level) {
        if (level == null || ModUtils.isEmpty(stack)) return 0;
        FluidStack liquid = FluidContainerAccess.previewDrain(stack, Integer.MAX_VALUE);
        boolean lava = !liquid.isEmpty() && liquid.getFluid() == Fluids.LAVA;
        if (lava && !allowLava) return 0;

        int duration = stack.getBurnTime(RecipeType.SMELTING, level.fuelValues());
        return lava ? duration / 10 : duration;
    }

    public static ItemStack get(Player player, InteractionHand hand) {
        return player.getItemInHand(hand);
    }

    public static ItemStack decSize(ItemStack stack) {
        return decSize(stack, 1);
    }

    public static ItemStack decSize(ItemStack stack, int amount) {
        return incSize(stack, -amount);
    }

    public static ItemStack incSize(ItemStack stack, int amount) {
        return setSize(stack, getSize(stack) + amount);
    }

    public static boolean storeInventoryItem(ItemStack stack, Player player, boolean simulate) {
        if (!simulate) {
            return player.getInventory().add(stack);
        } else {
            int sizeLeft = getSize(stack);
            int maxStackSize = Math.min(player.getInventory().getMaxStackSize(), stack.getMaxStackSize());

            for (int i = 0; i < player.getInventory().getNonEquipmentItems().size() && sizeLeft > 0; ++i) {
                ItemStack invStack = player.getInventory().getNonEquipmentItems().get(i);
                if (isEmpty(invStack)) {
                    sizeLeft -= maxStackSize;
                } else if (checkNbtEquality(stack.getComponents(), invStack.getComponents()) && getSize(invStack) < maxStackSize) {
                    sizeLeft -= maxStackSize - getSize(invStack);
                }
            }

            return sizeLeft <= 0;
        }
    }

    public static void dropAsEntity(Level world, BlockPos pos, ItemStack stack, int count) {
        stack = stack.copy();
        stack.setCount(count);
        dropAsEntity(world, pos, stack);
    }

    public static void dropAsEntity(Level world, BlockPos pos, ItemStack stack) {
        if (!isEmpty(stack)) {
            double f = 0.7;
            double dx = (double) world.getRandom().nextFloat() * f + (1.0 - f) * 0.5;
            double dy = (double) world.getRandom().nextFloat() * f + (1.0 - f) * 0.5;
            double dz = (double) world.getRandom().nextFloat() * f + (1.0 - f) * 0.5;
            ItemEntity entityItem = new ItemEntity(
                    world,
                    (double) pos.getX() + dx,
                    (double) pos.getY() + dy,
                    (double) pos.getZ() + dz,
                    stack.copy()
            );
            entityItem.setDefaultPickUpDelay();
            world.addFreshEntity(entityItem);
        }
    }


    public static boolean checkItemEquality(ItemStack a, ItemStack b) {
        if (isEmpty(a) && isEmpty(b)) {
            return true;
        }
        if (isEmpty(a) || isEmpty(b)) {
            return false;
        }
        return a.getItem() == b.getItem()
                && compareNbt(a.getComponents(), b.getComponents(), true);
    }

    public static boolean checkItemEquality(ItemStack a, Item b) {
        return isEmpty(a) && b == null || !isEmpty(a) && b != null && a.getItem() == b;
    }

    public static boolean checkItemEqualityStrict(ItemStack a, ItemStack b) {
        if (isEmpty(a) && isEmpty(b)) {
            return true;
        }
        if (isEmpty(a) || isEmpty(b)) {
            return false;
        }
        return a.is(b.getItem()) && compareNbt(a.getComponents(), b.getComponents(), false);
    }

    private static boolean checkNbtEquality(ItemStack a, ItemStack b) {
        return areAllDataComponentsEqual(a, b);
    }

    public static boolean areAllDataComponentsEqual(ItemStack stack1, ItemStack stack2) {
        if (stack1 == stack2) {
            return true;
        }
        if (stack1 == null || stack2 == null) {
            return false;
        }
        if (stack1.isEmpty() || stack2.isEmpty()) {
            return stack1.isEmpty() && stack2.isEmpty();
        }
        return compareNbt(stack1.getComponents(), stack2.getComponents(), true);
    }

    public static boolean checkNbtEquality(DataComponentMap a, DataComponentMap b) {
        return compareNbt(a, b, true);
    }


    public static boolean isEmpty(ItemStack stack) {
        if (stack == emptyStack || stack == null) return true;

        return stack.getCount() <= 0;
    }

    public static boolean isEmpty(Player player, InteractionHand hand) {
        return isEmpty(player.getItemInHand(hand));
    }

    public static int getSize(ItemStack stack) {
        return isEmpty(stack) ? 0 : stack.getCount();
    }


    public static List<ItemStack> get_blacklist_block() {
        List<ItemStack> list = new ArrayList<>();
        list.add(new ItemStack(Blocks.STONE));
        list.add(new ItemStack(Blocks.DIRT));
        list.add(new ItemStack(Blocks.NETHERRACK));
        list.add(new ItemStack(Blocks.END_STONE));
        list.add(new ItemStack(Blocks.ANDESITE));
        list.add(new ItemStack(Blocks.GRANITE));
        list.add(new ItemStack(Blocks.COBBLESTONE));
        list.add(new ItemStack(Blocks.POLISHED_GRANITE));
        list.add(new ItemStack(Blocks.POLISHED_DIORITE));
        list.add(new ItemStack(Blocks.POLISHED_ANDESITE));
        list.add(new ItemStack(Blocks.COARSE_DIRT));
        list.add(new ItemStack(Blocks.PODZOL));
        return list;
    }

    public static void info(String message) {
        log.info(message);
    }


    public static CompoundTag nbt() {
        return new CompoundTag();
    }

    public static CompoundTag nbt(ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }
        CompoundTag NBTTagCompound = stack.get(DataComponentsInit.DATA);
        if (NBTTagCompound == null) {
            NBTTagCompound = new CompoundTag();
        }
        stack.set(DataComponentsInit.DATA, NBTTagCompound.copy());
        return stack.get(DataComponentsInit.DATA);
    }

    public static CompoundTag nbtOrNull(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return stack.get(DataComponentsInit.DATA);
    }

    public static List<ItemStack> getListFromModule(ItemStack stack) {
        List<ItemStack> stacks = new ArrayList<>();
        if (!stack.isEmpty()) {
            List<String> stringList = stack.getOrDefault(DataComponentsInit.LIST_STRING, Collections.emptyList());
            for (String temp : stringList) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(temp));
                for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                    stacks.add(new ItemStack(item));
                }
            }
        }
        return stacks;
    }

    public static List<QuarryItem> getQuarryListFromModule(ItemStack stack) {
        List<QuarryItem> stacks = new ArrayList<>();
        if (!stack.isEmpty()) {
            List<String> stringList = stack.getOrDefault(DataComponentsInit.LIST_STRING, Collections.emptyList());
            for (String s : stringList) {
                stacks.add(new QuarryItem(s));

            }
        }
        return stacks;
    }

    public static boolean getOre(Block localBlock) {
        ItemStack stack = new ItemStack(localBlock, 1);
        for (ItemStack itemstack : get_blacklist_block()) {
            if (stack.is(itemstack.getItem())) {
                return false;
            }
        }
        return true;
    }

    public static boolean getore(Item localBlock) {
        for (ItemStack itemstack : get_blacklist_block()) {
            if (localBlock == itemstack.getItem()) {
                return false;
            }
        }
        return true;
    }

    public static boolean getore(ItemStack localBlock) {
        for (ItemStack itemstack : get_blacklist_block()) {
            if (localBlock.is(itemstack.getItem())) {
                return false;
            }
        }
        return true;
    }

    public static   TagKey<Block> ORES = TagKey.create(BuiltInRegistries.BLOCK.key(), Identifier.tryBuild("c", "ores/"));

    public static boolean getore(Block stack, Block localBlock) {
        ItemStack stack1 = new ItemStack(localBlock);
        for (ItemStack itemstack : get_blacklist_block()) {
            if (stack1.is(itemstack.getItem())) {
                return false;
            }
        }
        if (stack != localBlock) {
            return false;
        }
        return  stack.builtInRegistryHolder().is(ORES);
    }

    public static List<Double> Time(double time) {
        List<Double> list = new ArrayList<>();

        double temp = 0;

        if (time / 3600 >= 1) {
            temp = (time / (double) 3600);
        }
        temp = Math.floor(temp);
        list.add(Math.floor(temp));
        double temp1 = 0;


        if (((time - temp * 3600) / 60) >= 1) {
            temp1 = ((time - temp * 3600) / 60);
        }
        temp1 = Math.floor(temp1);
        list.add(Math.floor(temp1));
        double temp2;

        temp2 = (time - (temp * 3600 + temp1 * 60));

        list.add(Math.floor(temp2));
        return list;
    }


    public static int getsum1(List<Integer> sum) {
        int sum_sum = 0;
        for (Integer aDouble : sum) {
            sum_sum += aDouble;
        }
        return sum_sum;
    }

    public static void SetDoubleWithoutItem(CompoundTag NBTTagCompound, String name, double amount) {
        if (NBTTagCompound == null) {
            NBTTagCompound = new CompoundTag();
        }
        NBTTagCompound.putDouble(name, amount);

    }

    public static String Boolean(boolean boolean1) {
        if (boolean1) {
            return Localization.translate("iu.yes");
        } else {
            return Localization.translate("iu.no");
        }

    }

    public static void mode(ItemStack stack, List<Component> list) {
        list.add(Component.literal(mode(stack)));
    }

    public static String mode(ItemStack stack) {
        String mode = stack.getOrDefault(DataComponentsInit.SKIN, "");
        if (mode.isEmpty()) {
            return Localization.translate("defaultskin");
        }
        return switch (mode) {
            case "Zelen" -> Localization.translate("camouflageskin");
            case "Demon" -> Localization.translate("demonskin");
            case "Dark" -> Localization.translate("Darkskin");
            case "Cold" -> Localization.translate("Coldskin");
            case "Ender" -> Localization.translate("Enderskin");
            case "Ukraine" -> Localization.translate("Ukraineskin");
            case "Fire" -> Localization.translate("Fireskin");
            case "Emerald" -> Localization.translate("Emeraldskin");
            case "Taiga" -> Localization.translate("Taigaskin");
            case "Desert" -> Localization.translate("Desertskin");
            case "Snow" -> Localization.translate("Snowskin");
            default -> Localization.translate("defaultskin");
        };
    }

    public static ItemStack mode(CompoundTag nbt, ItemStack stack) {
        String mode = nbt.getStringOr("mode", "");
        ItemStack stack1 = stack.copy();
        if (mode.isEmpty()) {
            return stack1;
        }
        stack1.set(DataComponentsInit.SKIN, mode);
        return stack1;
    }

    public static String mode(int meta) {
        if (meta == 0) {
            return Localization.translate("defaultskin");
        }
        switch (meta) {
            case 3:
                return Localization.translate("camouflageskin");
            case 4:
                return Localization.translate("demonskin");
            case 6:
                return Localization.translate("Darkskin");
            case 1:
                return Localization.translate("Coldskin");
            case 7:
                return Localization.translate("Enderskin");
            case 2:
                return Localization.translate("Ukraineskin");
            case 5:
                return Localization.translate("Fireskin");
            case 11:
                return Localization.translate("Emeraldskin");
            case 8:
                return Localization.translate("Taigaskin");
            case 10:
                return Localization.translate("Desertskin");
            case 9:
                return Localization.translate("Snowskin");
        }
        return Localization.translate("defaultskin");
    }

    public static String getString(float number) {
        float gg;
        int i;

        i = (int) Math.log10(number);
        String maxstorage_2 = "0";
        if (i > -3 && i < 0) {
            gg = number * 1000;
            maxstorage_2 = String.format("%.0fm", gg);
        } else if (i <= -3 && i > -6) {
            gg = number * 1000000;
            maxstorage_2 = String.format("%.2fµ", gg);
        } else if (i <= -6 && i > -9) {
            gg = number * 1000000000;
            maxstorage_2 = String.format("%.2fn", gg);
        } else if (i <= -9 && i > -12) {
            gg = number * 1000000000000F;
            maxstorage_2 = String.format("%.2fp", gg);
        } else if (i >= 0 && i < 3 && number <= 1000) {

            gg = number;
            maxstorage_2 = String.format("%.0f", gg);
        } else if (i >= 3 && i < 6) {
            gg = number / (1000);
            maxstorage_2 = String.format("%.2fK", gg);
        } else if (i >= 6 && i < 9) {
            gg = number / (1000000);
            maxstorage_2 = String.format("%.2fM", gg);
        } else if (i >= 9 && i < 12) {
            gg = number / (1000000000);
            maxstorage_2 = String.format("%.2fG", gg);
        }
        return maxstorage_2;

    }

    public static String getUnit(EnumCoefficient coefficient) {
        switch (coefficient) {
            case MICRO:
                return "µ";
            case MILI:
                return "m";
            case KILO:
                return "k";
            case DEFAULT:
                return "";
            default:
                return "n";
        }
    }

    public static String getString1(double number) {
        double gg;
        int i;

        i = (int) Math.log10(number);
        String maxstorage_2 = "0";
        if (i > -3 && i < 0) {
            gg = number * 1000;
            maxstorage_2 = String.format("%.0fm", gg);
        } else if (i <= -3 && i > -6) {
            gg = number * 1000000;
            maxstorage_2 = String.format("%.0fµ", gg);
        } else if (i <= -6 && i > -9) {
            gg = number * 1000000000;
            maxstorage_2 = String.format("%.0fn", gg);
        } else if (i <= -9 && i > -12) {
            gg = number * 1000000000000D;
            maxstorage_2 = String.format("%.0fp", gg);
        } else if (i >= 0 && i < 3 && number <= 1000) {

            gg = number;
            maxstorage_2 = String.format("%.0f", gg);
        } else if (i >= 3 && i < 6 && number >= 1000 && number < 1000000) {
            gg = number / (1000);
            maxstorage_2 = String.format("%.2fK", gg);
        } else if (i >= 6 && i < 9 && number >= 1000000 && number < 1000000000) {
            gg = number / (1000000);
            maxstorage_2 = String.format("%.2fM", gg);
        } else if (i >= 9 && i < 12 && number >= 1000000000 && number < 2100000000) {
            gg = number / (1000000000);
            maxstorage_2 = String.format("%.2fG", gg);
        }
        return maxstorage_2;
    }

    public static String getString(double number) {
        String maxstorage_2 = "0";
        double i = Math.log10(number);
        if (i > -3 && i < 0) {
            maxstorage_2 = String.format("%.0fm", number * 10E2D);
        } else if (i <= -3 && i > -6) {
            maxstorage_2 = String.format("%.0fµ", number * 10E5D);
        } else if (i <= -6 && i > -9) {
            maxstorage_2 = String.format("%.0fn", number * 10E8D);
        } else if (i <= -9 && i > -12) {
            maxstorage_2 = String.format("%.0fp", number * 10E11D);
        } else if (i < 3) {
            maxstorage_2 = String.format("%.0f", number);
        } else if (i < 6) {

            maxstorage_2 = String.format("%.2fK", number / 10E2D);
        } else if (i < 9) {

            maxstorage_2 = String.format("%.2fM", number / 10E5D);
        } else if (i < 12) {

            maxstorage_2 = String.format("%.2fG", number / 10E8D);
        } else if (i < 15) {

            maxstorage_2 = String.format("%.2fT", number / 10E11D);
        } else if (i < 18) {

            maxstorage_2 = String.format("%.2fP", number / 10E14D);
        } else if (i < 21) {

            maxstorage_2 = String.format("%.2fE", number / 10E17D);
        } else if (i < 24) {

            maxstorage_2 = String.format("%.2fZ", number / 10E20D);
        } else if (i < 27) {

            maxstorage_2 = String.format("%.2fY", number / 10E23D);
        }
        return maxstorage_2;

    }

    public static String getStringBukket(double number) {
        String maxstorage_2 = "0";
        double i = Math.log10(number);
        if (i > -3 && i < 0) {
            maxstorage_2 = String.format("%.0fm", number * 10E2D);
        } else if (i <= -3 && i > -6) {
            maxstorage_2 = String.format("%.0fµ", number * 10E5D);
        } else if (i <= -6 && i > -9) {
            maxstorage_2 = String.format("%.0fn", number * 10E8D);
        } else if (i <= -9 && i > -12) {
            maxstorage_2 = String.format("%.0fp", number * 10E11D);
        } else if (i < 3) {
            maxstorage_2 = String.format("%.0fm", number * 1000);
        } else if (i < 6) {

            maxstorage_2 = String.format("%.2fK", number / 10E2D);
        } else if (i < 9) {

            maxstorage_2 = String.format("%.2fM", number / 10E5D);
        } else if (i < 12) {

            maxstorage_2 = String.format("%.2fG", number / 10E8D);
        } else if (i < 15) {

            maxstorage_2 = String.format("%.2fT", number / 10E11D);
        } else if (i < 18) {

            maxstorage_2 = String.format("%.2fP", number / 10E14D);
        } else if (i < 21) {

            maxstorage_2 = String.format("%.2fE", number / 10E17D);
        } else if (i < 24) {

            maxstorage_2 = String.format("%.2fZ", number / 10E20D);
        } else if (i < 27) {

            maxstorage_2 = String.format("%.2fY", number / 10E23D);
        }
        return maxstorage_2;

    }


    public static int slot(List<Integer> list) {
        int meta = 0;
        for (Integer integer : list) {

            if (integer != 0) {
                meta = integer;
            }

        }
        return meta;
    }


    public static int convertRGBcolorToInt(int r, int g, int b) {
        float divColor = 255.0F;
        Color tmpColor = new Color(r / divColor, g / divColor, b / divColor);
        return tmpColor.getRGB();
    }

    public static int convertRGBAcolorToInt(int r, int g, int b) {
        return ((250 & 0xFF) << 24) |
                ((r & 0xFF) << 16) |
                ((g & 0xFF) << 8) |
                (b & 0xFF);
    }

    public static @Nullable ResourceHandler<ItemResource> getItemHandler(@Nullable BlockEntity tile, Direction side) {
        if (tile == null || tile.isRemoved() || tile.getLevel() == null || !tile.getLevel().isLoaded(tile.getBlockPos())) {
            return null;
        }
        var handler = tile.getLevel().getCapability(Capabilities.Item.BLOCK, tile.getBlockPos(), side);
        if (handler != null) {
            return handler;
        }
        if (side != null && tile instanceof WorldlyContainer sided) {
            return new WorldlyContainerWrapper(sided, side);
        }
        return tile instanceof Container container ? VanillaContainerWrapper.of(container) : null;
    }

    public static ItemStack setSize(ItemStack stack, int col) {
        stack = stack.copy();
        stack.setCount(col);
        return stack;
    }

    public static ItemStack setSize(Item item, int col) {
        final ItemStack stack = new ItemStack(item);
        stack.setCount(col);
        return stack;
    }

    public static int limit(int value, int min, int max) {
        if (value <= min) {
            return min;
        } else {
            return Math.min(value, max);
        }
    }

    public static float limit(float value, float min, float max) {
        if (!Float.isNaN(value) && !(value <= min)) {
            return Math.min(value, max);
        } else {
            return min;
        }
    }

    public static double limit(double value, double min, double max) {
        if (!Double.isNaN(value) && !(value <= min)) {
            return Math.min(value, max);
        } else {
            return min;
        }
    }


    public static ItemStack getRecipeFromType(Level world, ItemStack stack1, RecipeType<SmeltingRecipe> type) {
        if (!(world instanceof ServerLevel serverLevel)) {
            return ItemStack.EMPTY;
        }
        var input = new SingleRecipeInput(stack1);
        return serverLevel.recipeAccess().getRecipeFor(type, input, serverLevel)
                .map(holder -> holder.value().assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    @Nonnull
    public static ItemStack insertItem(ResourceHandler<ItemResource> destination, @Nonnull ItemStack stack,
                                       boolean simulate, int slots) {
        if (destination == null || stack.isEmpty() || slots <= 0) return stack;
        ItemResource resource = ItemResource.of(stack);
        int remaining = stack.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            int end = Math.min(slots, destination.size());
            for (int slot = 0; slot < end && remaining > 0; slot++) {
                remaining -= destination.insert(slot, resource, remaining, transaction);
            }
            if (!simulate) transaction.commit();
        }
        return stack.copyWithCount(remaining);
    }

    public static void showFlames(Level level, BlockPos pos, Direction facing) {
        if (level.getRandom().nextInt(8) == 0) {
            double x = pos.getX() + ((facing.getStepX() * 1.04 + 1.0) / 2.0);
            double y = pos.getY() + level.getRandom().nextFloat() * 0.375;
            double z = pos.getZ() + ((facing.getStepZ() * 1.04 + 1.0) / 2.0);

            if (facing.getAxis() == Direction.Axis.X) {
                z += level.getRandom().nextFloat() * 0.625 - 0.3125;
            } else {
                x += level.getRandom().nextFloat() * 0.625 - 0.3125;
            }

            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    public static ItemStack getCellFromFluid(Fluid fluid) {
        return IUItem.fluidCell.getItem().getItemStack(fluid);
    }

    public static void tick(InventoryOutput output, BlockEntityBase tile) {
        var level = tile.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        for (Direction side : facings) {
            BlockPos target = tile.getBlockPos().relative(side);
            if (!level.isLoaded(target)) {
                continue;
            }
            var destination = getItemHandler(level.getBlockEntity(target), side.getOpposite());
            if (destination == null) {
                continue;
            }
            for (int slot = 0; slot < output.size(); slot++) {
                var source = output.getTransferSlot(slot);
                var resource = source.getResource(0);
                if (resource.isEmpty()) {
                    continue;
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    if (ResourceHandlerUtil.moveStacking(source, destination, resource::equals,
                            source.getAmountAsInt(0), transaction) > 0) {
                        transaction.commit();
                    }
                }
            }
        }
    }

    @Nonnull
    public static ItemStack insertItem1(ResourceHandler<ItemResource> destination, @Nonnull ItemStack stack,
                                        boolean simulate, int slots) {
        return insertItem(destination, stack, simulate, slots);
    }

    public static boolean canItemStacksStack(@Nonnull ItemStack a, @Nonnull ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
    }

    @Nonnull
    public static ItemStack insertItem2(ResourceHandler<ItemResource> destination, int slot, @Nonnull ItemStack stack,
                                        boolean simulate) {
        if (destination == null || stack.isEmpty() || slot < 0 || slot >= destination.size()) return stack;
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = destination.insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
            if (!simulate) transaction.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    public static ItemStack copyStackWithSize(@NotNull ItemStack itemStack, int size) {
        if (size == 0)
            return ItemStack.EMPTY;
        ItemStack copy = itemStack.copy();
        copy.setCount(size);
        return copy;
    }

    public static boolean interactWithFluidHandler(
            Player player, InteractionHand hand, ResourceHandler<FluidResource> handler
    ) {
        return handler != null
                && net.neoforged.neoforge.transfer.fluid.FluidUtil.interactWithFluidHandler(player, hand, null, handler, null);
    }

    public static Direction getFacingFromTwoPositions(BlockPos fromPos, BlockPos toPos) {
        int dx = toPos.getX() - fromPos.getX();
        int dy = toPos.getY() - fromPos.getY();
        int dz = toPos.getZ() - fromPos.getZ();
        if (dx > 0) {
            return Direction.EAST;
        } else if (dx < 0) {
            return Direction.WEST;
        } else if (dy > 0) {
            return Direction.DOWN;
        } else if (dy < 0) {
            return Direction.UP;
        } else if (dz > 0) {
            return Direction.SOUTH;
        } else if (dz < 0) {
            return Direction.NORTH;
        }


        return Direction.DOWN;
    }

    public static boolean inChanceOre(VeinType veinType, BlockState state) {
        for (ChanceOre chanceOre : veinType.getOres()) {
            if (chanceOre.getBlock() == state) {
                return true;
            }
        }
        return false;
    }

    public static List<Component> getInformationFromOre(BlockState state) {
        List<Component> stringList = new ArrayList<>();
        for (VeinType vein : WorldBaseGen.veinTypes) {
            if ((vein.getHeavyOre() != null && vein.getHeavyOre().getStateMeta(vein.getMeta()) == state) || inChanceOre(
                    vein,
                    state
            )) {
                final Component s = (vein.getHeavyOre() != null ?
                        new ItemStack(vein.getHeavyOre().getBlock(), 1).getHoverName() :
                        new ItemStack(vein.getOres().get(0).getBlock().getBlock(), 1
                        ).getHoverName());
                stringList.add(s);
            }
        }
        return stringList;
    }









    public static boolean compareNbt(DataComponentMap a, DataComponentMap b, boolean ignoreIgnoredKeys) {
        if (a == b) {
            return true;
        }

        Set<DataComponentType<?>> keysA = a == null ? Collections.emptySet() : a.keySet();
        Set<DataComponentType<?>> keysB = b == null ? Collections.emptySet() : b.keySet();

        for (DataComponentType<?> key : keysA) {
            if (ignoreIgnoredKeys && ignoredNbtKeys.contains(key)) {
                continue;
            }
            if (!keysB.contains(key)) {
                return false;
            }
            if (!Objects.equals(a.get(key), b.get(key))) {
                return false;
            }
        }

        for (DataComponentType<?> key : keysB) {
            if (ignoreIgnoredKeys && ignoredNbtKeys.contains(key)) {
                continue;
            }
            if (!keysA.contains(key)) {
                return false;
            }
        }

        return true;
    }

    public static void setComponents(ItemStack toInsert, PatchedDataComponentMap components) {
        Iterator<DataComponentType<?>> iter = toInsert.getComponents().keySet().stream().iterator();
        while (iter.hasNext()) {
            toInsert.remove(iter.next());
        }
        iter = components.keySet().stream().iterator();
        while (iter.hasNext()) {
            DataComponentType<Object> type = (DataComponentType<Object>) iter.next();
            toInsert.set(type, components.get(type));

        }
    }

    public static String cleanComponentString(String text) {
        if (text == null) {
            return "";
        }
        String result = text;
        String trimmed = result.trim();
        while (isSingleComponentListString(trimmed)) {
            result = trimmed.substring(1, trimmed.length() - 1).trim();
            trimmed = result.trim();
        }
        return result;
    }

    private static boolean isSingleComponentListString(String text) {
        if (text.length() < 3 || text.charAt(0) != '[' || text.charAt(text.length() - 1) != ']') {
            return false;
        }
        String inner = text.substring(1, text.length() - 1).trim();
        return !inner.isEmpty() && inner.indexOf(',') < 0 && inner.indexOf(';') < 0;
    }

}

