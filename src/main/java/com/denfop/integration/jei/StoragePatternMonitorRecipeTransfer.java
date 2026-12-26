package com.denfop.integration.jei;

import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerPatternMonitor;
import com.denfop.containermenu.SlotVirtualMonitor;
import com.denfop.network.packet.PacketClearUpdatePatternMonitor;
import com.denfop.network.packet.PacketSetFluid;
import com.denfop.network.packet.PacketUpdateMonitor;
import com.denfop.network.packet.PacketUpdatePatternMonitor;
import com.denfop.register.Register;
import com.denfop.utils.ModUtils;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IUniversalRecipeTransferHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;

import static mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK;

public class StoragePatternMonitorRecipeTransfer implements IUniversalRecipeTransferHandler<ContainerMenuBase<?>> {

    private static final String PREFERRED_MODID = Constants.MOD_ID;
    private final IRecipeTransferHandlerHelper handlerHelper;

    public StoragePatternMonitorRecipeTransfer(
            IRecipeTransferHandlerHelper handlerHelper
    ) {
        this.handlerHelper = handlerHelper;
    }

    @Override
    public Class<? extends ContainerMenuBase<?>> getContainerClass() {
        return ContainerPatternMonitor.class;
    }

    @Override
    public Optional<MenuType<ContainerMenuBase<?>>> getMenuType() {
        return Optional.of(Register.containerBase.get());

    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(ContainerMenuBase<?> containerBase, Object object, IRecipeSlotsView recipeSlots, Player player, boolean maxTransfer, boolean doTransfer) {
        ContainerPatternMonitor container = (ContainerPatternMonitor) containerBase;
        if (object instanceof CraftingRecipe recipe) {
            var inputs = recipeSlots.getSlotViews(RecipeIngredientRole.INPUT);
            List<ItemStack> grid = craftingGrid(recipe, inputs);
            if (grid.isEmpty()) {
                return handlerHelper.createUserErrorWithTooltip(Component.translatable("iu.jei.recipe_transfer.error"));
            }
            CraftingInput crafting = CraftingInput.of(3, 3, grid);
            if (!recipe.matches(crafting, player.level())) {
                return handlerHelper.createUserErrorWithTooltip(Component.translatable("iu.jei.recipe_transfer.error"));
            }
            ItemStack output = recipe.assemble(crafting);
            if (output.isEmpty()) {
                return handlerHelper.createUserErrorWithTooltip(Component.translatable("iu.jei.recipe_transfer.error"));
            }
            if (doTransfer) {
                List<Slot> slots = container.slots.stream().filter(slot -> slot instanceof SlotVirtualMonitor).toList();
                new PacketClearUpdatePatternMonitor(container.base);
                for (int i = 0; i < grid.size(); i++) {
                    ItemStack input = grid.get(i);
                    slots.get(i).set(input.copy());
                    new PacketUpdatePatternMonitor(container.base, input, i, true);
                }
                slots.get(36).set(output.copy());
                new PacketUpdatePatternMonitor(container.base, output, 0, false);
                if (container.base.modeCraft != 0) {
                    new PacketUpdateMonitor(container.player, container.base.pos, 10);
                }
                container.base.modeCraft = 0;
            }
            return null;
        } else {
            if (doTransfer) {
                if (container.base.modeCraft != 1) {
                    new PacketUpdateMonitor(container.player, container.base.pos, 10);
                }
                container.base.modeCraft = 1;
                List<ItemStack> listInputStack = getItemsInput(recipeSlots);
                List<ItemStack> listOutputStack = getItemsOutput(recipeSlots);
                List<FluidStack> listInputFluid = getFluidsInput(recipeSlots);
                List<FluidStack> listOutputFluid = getFluidsOutput(recipeSlots);
                List<Slot> slotVirtuals = container.slots.stream().filter(slot -> slot instanceof SlotVirtualMonitor).toList();
                slotVirtuals.forEach(slot -> slot.set(ItemStack.EMPTY));
                new PacketClearUpdatePatternMonitor(container.base);

                for (int i = 0; i < Math.min(36, listInputStack.size() + listInputFluid.size()); i++) {
                    if (i < listInputStack.size()) {
                        slotVirtuals.get(i).set(listInputStack.get(i).copy());
                        new PacketUpdatePatternMonitor(container.base, listInputStack.get(i), i, true);
                    }else {
                        ItemStack stack = new ItemStack(IUItem.reinforcedFluidCell.getItem());
                        ModUtils.nbt(stack).putBoolean("type_recipe", true);
                        stack = FluidContainerAccess.filledCopy(stack, listInputFluid.get(i - listInputStack.size()).copy());
                        slotVirtuals.get(i).set(stack);
                        new PacketUpdatePatternMonitor(container.base, stack, i, true);
                        SameStack sameStack = new SameStack(listInputFluid.get(i - listInputStack.size()));
                        sameStack.setStack(stack);
                        ((SlotVirtualMonitor) slotVirtuals.get(i)).setFluid(sameStack);

                        new PacketSetFluid(container.base, true, i, sameStack, true);
                    }

                }
                for (int i = 0; i < Math.min(36, listOutputStack.size() + listOutputFluid.size()); i++) {
                    if (i < listOutputStack.size()) {
                        slotVirtuals.get(36 + i).set(listOutputStack.get(i).copy());
                        new PacketUpdatePatternMonitor(container.base, listOutputStack.get(i), i, false);
                    }else {
                        ItemStack stack = new ItemStack(IUItem.reinforcedFluidCell.getItem());
                        ModUtils.nbt(stack).putBoolean("type_recipe", true);
                        stack = FluidContainerAccess.filledCopy(stack, listOutputFluid.get(i - listOutputStack.size()).copy());
                        ((SlotVirtualMonitor) slotVirtuals.get(36 + i)).set(stack);
                        SameStack sameStack = new SameStack(listOutputFluid.get(i - listOutputStack.size()));
                        sameStack.setStack(stack);
                        new PacketUpdatePatternMonitor(container.base, stack, i, false);
                        ((SlotVirtualMonitor) slotVirtuals.get(36 + i)).setFluid(sameStack);

                        new PacketSetFluid(container.base, false, i, sameStack, true);
                    }

                }

            }
            return null;
        }


    }

    private ItemStack pickPreferred(List<ItemStack> list) {
        if (list == null || list.isEmpty()) return ItemStack.EMPTY;


        for (ItemStack s : list) {
            if (s == null || s.isEmpty()) continue;
            var key = BuiltInRegistries.ITEM.getKey(s.getItem());
            if (key != null && PREFERRED_MODID.equals(key.getNamespace())) {
                return s;
            }
        }


        for (ItemStack s : list) {
            if (s != null && !s.isEmpty()) return s;
        }

        return list.get(0);
    }

    private List<ItemStack> craftingGrid(CraftingRecipe recipe, List<IRecipeSlotView> inputs) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        if (!(recipe instanceof ShapedRecipe shaped)) {
            if (recipe.placementInfo().ingredients().size() > 9 || inputs.size() > 9) {
                return List.of();
            }
            for (int i = 0; i < inputs.size(); i++) {
                grid.set(i, selectIngredient(inputs.get(i), stack -> !stack.isEmpty()).copyWithCount(1));
            }
            return grid;
        }

        int width = shaped.getWidth();
        int height = shaped.getHeight();
        if (width < 1 || width > 3 || height < 1 || height > 3) {
            return List.of();
        }
        var ingredients = shaped.getIngredients();
        for (int index = 0; index < ingredients.size(); index++) {
            var optional = ingredients.get(index);
            if (optional.isEmpty()) {
                continue;
            }

            int gridSlot = CraftingPatternGrid.slot(index, width, height);
            Ingredient ingredient = optional.get();
            int jeiSlot = inputs.size() == 9 ? gridSlot : index;
            ItemStack selected = jeiSlot < inputs.size()
                    ? selectIngredient(inputs.get(jeiSlot), ingredient)
                    : ItemStack.EMPTY;
            if (selected.isEmpty()) {
                selected = pickPreferred(inputs.stream().flatMap(slot -> slot.getIngredients(VanillaTypes.ITEM_STACK))
                        .filter(Objects::nonNull).filter(ingredient).toList());
            }
            if (selected.isEmpty()) {
                selected = pickPreferred(ingredient.items().map(item -> new ItemStack(item.value()))
                        .filter(ingredient).toList());
            }
            if (selected.isEmpty()) {
                return List.of();
            }
            grid.set(gridSlot, selected.copyWithCount(1));
        }
        return grid;
    }

    private ItemStack selectIngredient(IRecipeSlotView slot, java.util.function.Predicate<ItemStack> accepts) {
        ItemStack displayed = slot.getDisplayedIngredient(VanillaTypes.ITEM_STACK).orElse(ItemStack.EMPTY);
        if (!displayed.isEmpty() && accepts.test(displayed)) {
            return displayed;
        }
        return pickPreferred(slot.getIngredients(VanillaTypes.ITEM_STACK)
                .filter(Objects::nonNull).filter(accepts).toList());
    }

    private List<FluidStack> getFluidsOutput(IRecipeSlotsView recipeLayout) {
        @Unmodifiable List<IRecipeSlotView> recipeSlots = recipeLayout.getSlotViews(RecipeIngredientRole.OUTPUT);

        List<FluidStack> result = new LinkedList<>();
        for (IRecipeSlotView slot : recipeSlots) {

            List<FluidStack> list = slot.getIngredients(FLUID_STACK)
                    .filter(Objects::nonNull)
                    .toList();
            if (!list.isEmpty()) {
                result.add(list.get(0));
            }


        }

        return new ArrayList<>(result);
    }

    private List<FluidStack> getFluidsInput(IRecipeSlotsView recipeLayout) {
        @Unmodifiable List<IRecipeSlotView> recipeSlots = recipeLayout.getSlotViews(RecipeIngredientRole.INPUT);

        List<FluidStack> result = new LinkedList<>();
        for (IRecipeSlotView slot : recipeSlots) {

            List<FluidStack> list = slot.getIngredients(FLUID_STACK)
                    .filter(Objects::nonNull)
                    .toList();
            if (!list.isEmpty()) {
                result.add(list.get(0));
            }


        }

        return new ArrayList<>(result);
    }

    private List<ItemStack> getItemsInput(IRecipeSlotsView recipeLayout) {
        @Unmodifiable List<IRecipeSlotView> recipeSlots = recipeLayout.getSlotViews(RecipeIngredientRole.INPUT);

        List<ItemStack> result = new LinkedList<>();
        for (IRecipeSlotView slot : recipeSlots) {

            List<ItemStack> list = slot.getIngredients(VanillaTypes.ITEM_STACK)
                    .filter(Objects::nonNull)
                    .toList();
            if (!list.isEmpty()) {

                result.add(pickPreferred(list));
            }


        }

        return new ArrayList<>(result);
    }

    private List<ItemStack> getItemsOutput(IRecipeSlotsView recipeLayout) {
        @Unmodifiable List<IRecipeSlotView> recipeSlots = recipeLayout.getSlotViews(RecipeIngredientRole.OUTPUT);

        List<ItemStack> result = new LinkedList<>();
        for (IRecipeSlotView slot : recipeSlots) {

            List<ItemStack> list = slot.getIngredients(VanillaTypes.ITEM_STACK)
                    .filter(Objects::nonNull)
                    .toList();
            if (!list.isEmpty()) {
                result.add(pickPreferred(list));
            }


        }

        return new ArrayList<>(result);
    }
}