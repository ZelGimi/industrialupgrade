package com.denfop.integration.jei;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import com.denfop.api.crafting.BaseRecipe;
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
import com.denfop.utils.FluidHandlerFix;
import com.denfop.utils.ModUtils;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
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
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;

public class StoragePatternMonitorRecipeTransfer implements IUniversalRecipeTransferHandler<ContainerMenuBase<
        ?>> {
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
    public @Nullable
    IRecipeTransferError transferRecipe(ContainerMenuBase<?> containerBase, Object object, IRecipeSlotsView recipeSlots,
            Player player, boolean maxTransfer, boolean doTransfer) {
        ContainerPatternMonitor container = (ContainerPatternMonitor) containerBase;
        if (object instanceof CraftingRecipe recipe) {
            if (!recipe.canCraftInDimensions(3, 3))
                return transferError();
            if (!doTransfer)
                return null;
            Level level = player.level();
            List<ItemStack> grid = createCraftingGrid(recipe, recipeSlots, level);
            if (grid == null)
                return transferError();
            ResourceLocation recipeId = recipe.getId();
            if (recipeId == null)
                return transferError();
            ItemStack output = assemble(recipe, grid, level);
            if (output.isEmpty())
                return transferError();

            new PacketClearUpdatePatternMonitor(container.base, recipeId, grid);
            container.base.modeCraft = 0;
            container.base.value = 0;
            container.base.value1 = 0;
            container.base.inputItems.clear();
            container.base.outputItems.clear();
            for (int i = 0; i < 9; i++)
                container.base.inputItems.set(i, grid.get(i).copy());
            container.base.outputItems.set(0, output.copy());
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
                    } else {
                        ItemStack stack = new ItemStack(IUItem.reinforcedFluidCell.getItem());
                        ModUtils.nbt(stack).putBoolean("type_recipe", true);
                        FluidHandlerFix.getFluidHandler(stack).fill(listInputFluid.get(i - listInputStack.size()).copy(),
                                IFluidHandler.FluidAction.EXECUTE);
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
                    } else {
                        ItemStack stack = new ItemStack(IUItem.reinforcedFluidCell.getItem());
                        ModUtils.nbt(stack).putBoolean("type_recipe", true);
                        FluidHandlerFix.getFluidHandler(stack).fill(listOutputFluid.get(i - listOutputStack.size()).copy(),
                                IFluidHandler.FluidAction.EXECUTE);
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
        if (list == null || list.isEmpty())
            return ItemStack.EMPTY;

        for (ItemStack s : list) {
            if (s == null || s.isEmpty())
                continue;
            var key = BuiltInRegistries.ITEM.getKey(s.getItem());
            if (key != null && PREFERRED_MODID.equals(key.getNamespace())) {
                return s;
            }
        }

        for (ItemStack s : list) {
            if (s != null && !s.isEmpty())
                return s;
        }

        return list.get(0);
    }

    private IRecipeTransferError transferError() {
        return handlerHelper.createUserErrorWithTooltip(Component.translatable("iu.jei.recipe_transfer.error"));
    }

    private List<ItemStack> createCraftingGrid(CraftingRecipe recipe, IRecipeSlotsView views, Level level) {
        List<IRecipeSlotView> inputs = views.getSlotViews(RecipeIngredientRole.INPUT);
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        if (inputs.size() == 9) {
            for (int i = 0; i < 9; i++)
                grid.set(i, single(selectSlot(inputs.get(i))));
            if (matches(recipe, grid, level))
                return grid;
        }

        List<Ingredient> ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.size() > 9)
            return null;
        int width = 0, height = 0;
        if (recipe instanceof BaseRecipe) {
            width = height = 3;
        }
        else if (recipe instanceof IShapedRecipe<?> shaped) {
            width = shaped.getRecipeWidth();
            height = shaped.getRecipeHeight();
        }
        if (width <= 0 || height <= 0) {
            width = height = ingredients.size() > 4 ? 3 : ingredients.size() > 1 ? 2 : 1;
        }
        if (width > 3 || height > 3 || ingredients.size() > width * height)
            return null;
        grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            if (ingredient.isEmpty())
                continue;
            int index = CraftingPatternGrid.slot(i, width, height);
            ItemStack chosen = ItemStack.EMPTY;
            if (inputs.size() == 9) {
                ItemStack candidate = selectSlot(inputs.get(index));
                if (!candidate.isEmpty() && ingredient.test(candidate))
                    chosen = candidate;
            }
            if (chosen.isEmpty())
                chosen = pickPreferred(Arrays.asList(ingredient.getItems()));
            if (chosen.isEmpty() || !ingredient.test(chosen))
                return null;
            grid.set(index, single(chosen));
        }
        return matches(recipe, grid, level) ? grid : null;
    }

    private ItemStack selectSlot(IRecipeSlotView slot) {
        ItemStack shown = slot.getDisplayedIngredient(VanillaTypes.ITEM_STACK).orElse(ItemStack.EMPTY);
        return shown.isEmpty() ? pickPreferred(slot.getIngredients(VanillaTypes.ITEM_STACK).toList()) : shown;
    }

    private static ItemStack single(ItemStack stack) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    private static TransientCraftingContainer input(List<ItemStack> grid) {
        AbstractContainerMenu dummy = new AbstractContainerMenu(null, -1)

        {
            @Override
            public boolean stillValid(Player player) {
                return false;
            }

            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }
        };
        TransientCraftingContainer input = new TransientCraftingContainer(dummy, 3, 3);
        for (int i = 0; i < 9; i++)
            input.setItem(i, grid.get(i).copy());
        return input;
    }

    private static boolean matches(CraftingRecipe recipe, List<ItemStack> grid, Level level) {
        return recipe.matches(input(grid), level);
    }

    private static ItemStack assemble(CraftingRecipe recipe, List<ItemStack> grid, Level level) {
        return recipe.assemble(input(grid), level.registryAccess());
    }

    private List<FluidStack> getFluidsOutput(IRecipeSlotsView recipeLayout) {
        @Unmodifiable List<IRecipeSlotView> recipeSlots = recipeLayout.getSlotViews(RecipeIngredientRole.OUTPUT);

        List<FluidStack> result = new LinkedList<>();
        for (IRecipeSlotView slot : recipeSlots) {
            List<FluidStack> list = slot.getIngredients(ForgeTypes.FLUID_STACK)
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
            List<FluidStack> list = slot.getIngredients(ForgeTypes.FLUID_STACK)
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
