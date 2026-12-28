package com.denfop.screen;

import com.denfop.api.Recipes;
import com.denfop.api.recipe.*;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryCasting;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryController;
import com.denfop.componets.*;
import com.denfop.inventory.Inventory;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputFluidStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.*;

final class MachineRecipeBook {

    private static final Set<String> FLUID_OUTPUT_ONLY =
            Set.of(
                    "fluid_adapter",
                    "single_fluid_adapter",
                    "solid_fluid_mixer",
                    "refractory_furnace",
                    "smeltery",
                    "squeezer",
                    "item_divider_fluid",
                    "genetic_stabilizer",
                    "incubator",
                    "rna_collector",
                    "insulator");
    private static final Set<String> SPLIT_RECIPES =
            Set.of(
                    "fluid_integrator",
                    "primal_fluid_integrator",
                    "solid_electrolyzer",
                    "item_divider",
                    "fluid_adapter",
                    "single_fluid_adapter",
                    "solid_fluid_mixer",
                    "refractory_furnace",
                    "smeltery",
                    "squeezer",
                    "item_divider_fluid",
                    "genetic_stabilizer",
                    "incubator",
                    "rna_collector",
                    "insulator");

    record Entry(BaseMachineRecipe itemRecipe, BaseFluidMachineRecipe fluidRecipe) {}

    record Category(String name, List<Entry> entries) {
        int size() {
            return entries.size();
        }

        Page page(int index) {
            Entry entry = entries.get(index);
            if (entry.itemRecipe() == null) return from(entry.fluidRecipe());
            if (entry.fluidRecipe() == null) return from(entry.itemRecipe());
            return combined(name, entry.itemRecipe(), entry.fluidRecipe());
        }
    }

    private record CachedCategory(
            List<BaseMachineRecipe> items,
            List<BaseFluidMachineRecipe> fluids,
            Category category) {}

    private static final Map<String, CachedCategory> CATEGORY_CACHE = new HashMap<>();
    private static net.minecraft.world.item.crafting.RecipeManager cachedManager;

    @Nullable
    static Category category(
            String name,
            @Nullable List<BaseMachineRecipe> itemRecipes,
            List<BaseFluidMachineRecipe> fluidRecipes,
            net.minecraft.world.item.crafting.RecipeManager manager) {
        List<BaseMachineRecipe> items = itemRecipes == null ? List.of() : List.copyOf(itemRecipes);
        List<BaseFluidMachineRecipe> fluids = List.copyOf(fluidRecipes);
        if (items.isEmpty() && fluids.isEmpty()) return null;

        if (cachedManager != manager) {
            CATEGORY_CACHE.clear();
            cachedManager = manager;
        }
        CachedCategory cached = CATEGORY_CACHE.get(name);
        if (cached != null && cached.items().equals(items) && cached.fluids().equals(fluids))
            return cached.category();

        int[] paired = new int[items.size()];
        Arrays.fill(paired, -1);
        boolean[] used = new boolean[fluids.size()];

        if (!items.isEmpty() && !fluids.isEmpty() && !name.equals("biomass")) {
            if (manager != null) {
                Set<IndustrialRecipe> seen = Collections.newSetFromMap(new IdentityHashMap<>());
                IBaseRecipe itemType = Recipes.recipes.getRecipe(name);
                IBaseRecipe fluidType = Recipes.recipes.getRecipeFluid().getRecipeFromName(name);
                linkSource(manager, itemType, name, items, fluids, paired, used, seen);
                if (fluidType != itemType)
                    linkSource(manager, fluidType, name, items, fluids, paired, used, seen);
            }

            if (SPLIT_RECIPES.contains(name)) {
                for (int i = 0; i < items.size(); i++) {
                    if (paired[i] >= 0) continue;
                    int match = -1;
                    for (int j = 0; j < fluids.size(); j++) {
                        if (used[j] || !sharedInput(items.get(i), fluids.get(j))) continue;
                        if (match >= 0) {
                            match = -1;
                            break;
                        }
                        match = j;
                    }
                    if (match >= 0) {
                        paired[i] = match;
                        used[match] = true;
                    }
                }
            }
        }
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < items.size(); i++)
            entries.add(new Entry(items.get(i), paired[i] < 0 ? null : fluids.get(paired[i])));
        for (int j = 0; j < fluids.size(); j++)
            if (!used[j]) entries.add(new Entry(null, fluids.get(j)));
        Category result = new Category(name, List.copyOf(entries));
        CATEGORY_CACHE.put(name, new CachedCategory(items, fluids, result));
        return result;
    }

    private static void linkSource(
            net.minecraft.world.item.crafting.RecipeManager manager,
            IBaseRecipe type,
            String name,
            List<BaseMachineRecipe> items,
            List<BaseFluidMachineRecipe> fluids,
            int[] paired,
            boolean[] used,
            Set<IndustrialRecipe> seen) {
        if (type == null) return;
        for (var holder : manager.recipeMap().byType(type.getType())) {
            IndustrialRecipe source = holder.value();
            if (!name.equals(source.getName())
                    || !seen.add(source)
                    || source.getRecipe() == null
                    || source.getFluidRecipe() == null) continue;
            int i = findItem(items, paired, source.getRecipe());
            int j = findFluid(fluids, used, source.getFluidRecipe());
            if (i >= 0 && j >= 0) {
                paired[i] = j;
                used[j] = true;
            }
        }
    }

    private static int findItem(
            List<BaseMachineRecipe> items, int[] paired, BaseMachineRecipe source) {

        for (int i = 0; i < items.size(); i++)
            if (paired[i] < 0
                    && source.input != null
                    && items.get(i).input == source.input
                    && sameOutput(items.get(i).getOutput(), source.getOutput())) return i;
        for (int i = 0; i < items.size(); i++) {
            BaseMachineRecipe r = items.get(i);
            if (paired[i] < 0
                    && r.input != null
                    && source.input != null
                    && sameDescriptors(r.input.getInputs(), source.input.getInputs())
                    && sameFluids(itemFluids(r), itemFluids(source))
                    && sameOutput(r.getOutput(), source.getOutput())) return i;
        }
        return -1;
    }

    private static int findFluid(
            List<BaseFluidMachineRecipe> fluids, boolean[] used, BaseFluidMachineRecipe source) {
        for (int i = 0; i < fluids.size(); i++)
            if (!used[i]
                    && source.input != null
                    && fluids.get(i).input == source.input
                    && sameOutput(fluids.get(i).getOutput(), source.getOutput())
                    && sameFluids(fluids.get(i).getOutput_fluid(), source.getOutput_fluid()))
                return i;
        for (int i = 0; i < fluids.size(); i++) {
            BaseFluidMachineRecipe r = fluids.get(i);
            if (!used[i]
                    && r.input != null
                    && source.input != null
                    && sameDescriptor(r.input.getStack(), source.input.getStack())
                    && sameFluids(r.input.getInputs(), source.input.getInputs())
                    && sameFluids(r.getOutput_fluid(), source.getOutput_fluid())
                    && sameOutput(r.getOutput(), source.getOutput())) return i;
        }
        return -1;
    }

    private static List<FluidStack> nonemptyFluids(List<FluidStack> list) {
        if (list == null || list.isEmpty()) return List.of();
        List<FluidStack> result = new ArrayList<>();
        for (FluidStack f : list) if (f != null && !f.isEmpty()) result.add(f);
        return result;
    }

    private static List<FluidStack> itemFluids(BaseMachineRecipe recipe) {
        if (recipe.input == null) return List.of();
        List<FluidStack> list = nonemptyFluids(recipe.input.getFluidInputs());
        if (!list.isEmpty()) return list;
        FluidStack f = recipe.input.getFluid();
        return f == null || f.isEmpty() ? List.of() : List.of(f);
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return a.getAmount() == b.getAmount() && FluidStack.isSameFluidSameComponents(a, b);
    }

    private static boolean sameFluids(List<FluidStack> first, List<FluidStack> second) {
        List<FluidStack> a = nonemptyFluids(first), b = nonemptyFluids(second);
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!sameFluid(a.get(i), b.get(i))) return false;
        return true;
    }

    private static List<ItemStack> nonemptyItems(IInputItemStack input) {
        if (input == null || input.getInputs() == null) return List.of();
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : input.getInputs())
            if (stack != null && !stack.isEmpty()) result.add(stack);
        return result;
    }

    private static boolean sameDescriptor(IInputItemStack a, IInputItemStack b) {
        if (a == b) return true;
        if (a == null || b == null || a.getAmount() != b.getAmount() || a.hasTag() != b.hasTag())
            return false;
        if (a.hasTag()) return Objects.equals(a.getTag(), b.getTag());
        if (a instanceof InputFluidStack || b instanceof InputFluidStack) {
            return a instanceof InputFluidStack fa
                    && b instanceof InputFluidStack fb
                    && sameFluid(fa.getFluid(), fb.getFluid());
        }
        List<ItemStack> first = nonemptyItems(a), second = nonemptyItems(b);
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++)
            if (!ItemStack.matches(first.get(i), second.get(i))) return false;
        return true;
    }

    private static boolean sameDescriptors(List<IInputItemStack> a, List<IInputItemStack> b) {
        if (a == b) return true;
        if (a == null || b == null || a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!sameDescriptor(a.get(i), b.get(i))) return false;
        return true;
    }

    private static boolean sameOutput(RecipeOutput a, RecipeOutput b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        boolean emptyA = a.metadata == null || a.metadata.isEmpty(),
                emptyB = b.metadata == null || b.metadata.isEmpty();
        return (emptyA && emptyB || Objects.equals(a.metadata, b.metadata))
                && sameDescriptors(a.getInputs(), b.getInputs());
    }

    private static boolean sharedInput(BaseMachineRecipe item, BaseFluidMachineRecipe fluid) {
        if (item.input == null || fluid.input == null) return false;
        IInputItemStack stack = fluid.input.getStack();
        List<FluidStack> a = itemFluids(item), b = nonemptyFluids(fluid.input.getInputs());
        boolean itemMatch = false;
        if (stack != null && item.input.getInputs() != null) {
            for (IInputItemStack input : item.input.getInputs())
                if (sameDescriptor(input, stack)) {
                    itemMatch = true;
                    break;
                }
            if (!itemMatch) return false;
        }
        if (!a.isEmpty() && !b.isEmpty() && !sameFluids(a, b)) return false;
        return itemMatch || !a.isEmpty() && !b.isEmpty() && sameFluids(a, b);
    }

    private static Page combined(
            String name, BaseMachineRecipe itemRecipe, BaseFluidMachineRecipe fluidRecipe) {
        Page base = from(itemRecipe);
        List<Ingredient> in = new ArrayList<>(base.input()), out = new ArrayList<>();
        if (fluidRecipe.input != null) {
            IInputItemStack extra = fluidRecipe.input.getStack();
            boolean repeated = false;
            if (extra != null && itemRecipe.input != null && itemRecipe.input.getInputs() != null)
                for (IInputItemStack input : itemRecipe.input.getInputs())
                    if (sameDescriptor(input, extra)) {
                        repeated = true;
                        break;
                    }
            if (!repeated) item(in, extra);

            List<FluidStack> already = itemFluids(itemRecipe);
            boolean[] consumed = new boolean[already.size()];
            for (FluidStack f : nonemptyFluids(fluidRecipe.input.getInputs())) {
                boolean duplicate = false;
                for (int j = 0; j < already.size(); j++)
                    if (!consumed[j] && sameFluid(already.get(j), f)) {
                        consumed[j] = true;
                        duplicate = true;
                        break;
                    }
                if (!duplicate) fluid(in, f);
            }
        }
        if (!FLUID_OUTPUT_ONLY.contains(name)) output(out, itemRecipe.getOutput());
        output(out, fluidRecipe.getOutput());
        if (fluidRecipe.getOutput_fluid() != null)
            for (FluidStack stack : fluidRecipe.getOutput_fluid()) fluid(out, stack);
        return new Page(List.copyOf(in), List.copyOf(out));
    }

    record Ingredient(
            List<ItemStack> alternatives, FluidStack fluid, int amount, boolean container) {
        ItemStack item(long cycle) {
            return alternatives.isEmpty()
                    ? ItemStack.EMPTY
                    : alternatives.get((int) Math.floorMod(cycle, alternatives.size()));
        }
    }

    record Page(List<Ingredient> input, List<Ingredient> output) {}

    static List<Category> categories(BlockEntityInventory machine) {
        if (Recipes.recipes == null) return List.of();
        Set<String> names = new LinkedHashSet<>();
        for (Inventory inv : machine.getInvSlots()) {
            if (inv instanceof InventoryRecipes recipes) add(names, recipes.getRecipe());
            else if (inv instanceof InventoryMultiRecipes recipes) add(names, recipes.getRecipe());
            else if (inv instanceof InventorySteamMultiRecipes recipes)
                add(names, recipes.getRecipe());
            else if (inv instanceof InventoryBioMultiRecipes recipes)
                add(names, recipes.getRecipe());
        }
        for (AbstractComponent component : machine.getComps()) {
            if (component instanceof ProcessMultiComponent process)
                add(names, process.inputSlots.getRecipe());
            else if (component instanceof SteamProcessMultiComponent process)
                add(names, process.inputSlots.getRecipe());
            else if (component instanceof BioProcessMultiComponent process)
                add(names, process.inputSlots.getRecipe());
            else if (component instanceof Fluids fluids) {
                for (FluidHandlerRecipe handler : fluids.getRecipeBookHandlers())
                    add(names, handler.getName());
            }
        }

        if (machine instanceof BlockEntitySmelteryCasting) {
            add(names, "ingot_casting");
            add(names, "gear_casting");
        }
        if (machine instanceof BlockEntitySmelteryController) {
            add(names, "smeltery");
            add(names, "smeltery_mix");
            add(names, "smeltery_separate");
        }
        List<Category> categories = new ArrayList<>();
        var server = Minecraft.getInstance().getSingleplayerServer();
        var manager = server == null ? null : server.getRecipeManager();
        for (String name : names) {
            Category category = category(
                    name,
                    Recipes.recipes.getRecipeList(name),
                    Recipes.recipes.getRecipeFluid().getRecipeList(name),
                    manager);
            if (category != null) categories.add(category);
        }
        return List.copyOf(categories);
    }

    private static void add(Set<String> names, IBaseRecipe recipe) {
        if (recipe != null) add(names, recipe.getName());
    }

    private static void add(Set<String> names, String name) {
        if (name != null && !name.isBlank() && !name.equals("empty")) names.add(name);
    }

    private static void item(List<Ingredient> result, IInputItemStack input) {
        if (input == null) return;
        if (input instanceof InputFluidStack fluidInput) {
            FluidStack stack = fluidInput.getFluid();
            if (stack != null && !stack.isEmpty())
                result.add(new Ingredient(List.of(), stack.copy(), stack.getAmount(), true));
            return;
        }
        List<ItemStack> options = new ArrayList<>();
        List<ItemStack> stacks = input.getInputs();
        if (stacks != null)
            for (ItemStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) options.add(stack.copy());
            }

        result.add(
                new Ingredient(List.copyOf(options), FluidStack.EMPTY, input.getAmount(), false));
    }

    private static void fluid(List<Ingredient> result, FluidStack stack) {
        if (stack != null && !stack.isEmpty())
            result.add(new Ingredient(List.of(), stack.copy(), stack.getAmount(), false));
    }

    private static void output(List<Ingredient> result, RecipeOutput output) {
        if (output == null || output.items == null) return;
        for (ItemStack stack : output.items) {
            if (stack != null && !stack.isEmpty())
                result.add(
                        new Ingredient(
                                List.of(stack.copy()), FluidStack.EMPTY, stack.getCount(), false));
        }
    }

    private static Page from(BaseMachineRecipe recipe) {
        List<Ingredient> in = new ArrayList<>(), out = new ArrayList<>();
        if (recipe.input != null) {
            if (recipe.input.getInputs() != null)
                for (IInputItemStack input : recipe.input.getInputs()) item(in, input);
            var fluids = recipe.input.getFluidInputs();
            if (fluids != null && !fluids.isEmpty())
                for (FluidStack stack : fluids) fluid(in, stack);
            else fluid(in, recipe.input.getFluid());
        }
        output(out, recipe.getOutput());
        return new Page(List.copyOf(in), List.copyOf(out));
    }

    private static Page from(BaseFluidMachineRecipe recipe) {
        List<Ingredient> in = new ArrayList<>(), out = new ArrayList<>();
        if (recipe.input != null) {
            item(in, recipe.input.getStack());
            if (recipe.input.getInputs() != null)
                for (FluidStack stack : recipe.input.getInputs()) fluid(in, stack);
        }
        output(out, recipe.getOutput());
        if (recipe.getOutput_fluid() != null)
            for (FluidStack stack : recipe.getOutput_fluid()) fluid(out, stack);
        return new Page(List.copyOf(in), List.copyOf(out));
    }
}
