package com.denfop.api.crafting;

import com.denfop.recipe.CraftingIngredients;
import com.denfop.recipe.CraftingRemainders;
import com.denfop.api.Recipes;
import com.denfop.items.ItemToolCrafting;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.recipe.InputItemStack;
import com.denfop.recipe.InputOreDict;
import com.denfop.register.Register;
import com.denfop.utils.ModUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BaseShapelessRecipe implements CraftingRecipe {

    private final ItemStackTemplate output;
    private final List<IInputItemStack> recipeInputList;
    private final String group;
    private final CraftingBookCategory category;

    public BaseShapelessRecipe(ItemStack output, List<IInputItemStack> recipeInputList) {
        this(output, recipeInputList, "", CraftingBookCategory.MISC);
        Recipes.registerRecipe(this);
    }

    public BaseShapelessRecipe(ItemStack output, List<IInputItemStack> recipeInputList, String group, CraftingBookCategory category) {
        this(ItemStackTemplate.fromNonEmptyStack(output), recipeInputList, group, category);
    }

    public BaseShapelessRecipe(ItemStackTemplate output, List<IInputItemStack> recipeInputList, String group,
                               CraftingBookCategory category) {
        this.output = output;
        this.recipeInputList = new ArrayList<>(recipeInputList);
        this.group = group;
        this.category = category;
    }

    public static BaseShapelessRecipe create(CustomPacketBuffer customPacketBuffer) {
        try {
            ItemStack output = (ItemStack) DecoderHandler.decode(customPacketBuffer);
            List<IInputItemStack> partRecipes = new ArrayList<>();
            int size = (int) customPacketBuffer.readInt();
            for (int i = 0; i < size; i++) {
                partRecipes.add(InputItemStack.create((CompoundTag) DecoderHandler.decode(customPacketBuffer), customPacketBuffer.registryAccess()));
            }
            return new BaseShapelessRecipe(output, partRecipes, "", CraftingBookCategory.MISC);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public List<IInputItemStack> getRecipeInputList() {
        return recipeInputList;
    }

    public ItemStack getOutput() {
        return output.create();
    }

    public ItemStackTemplate getOutputTemplate() {
        return output;
    }

    public ItemStack matches(final CraftingInput inv) {

        for (int i = 0; i < recipeInputList.size(); i++) {
            IInputItemStack input = this.recipeInputList.get(i);
            if (input instanceof InputOreDict && input.hasTag() && input.getInputs().isEmpty())
                recipeInputList.set(i, new InputOreDict(input.getTag(), input.getAmount()));
        }
        List<IInputItemStack> recipeInputList1 = new ArrayList<>(recipeInputList);
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getItem(i);
            final Iterator<IInputItemStack> iter = recipeInputList1.iterator();
            while (iter.hasNext()) {
                IInputItemStack recipeInput = iter.next();
                if (recipeInput.matches(stack)) {
                    iter.remove();
                    break;
                }
            }
        }
        if (!recipeInputList1.isEmpty()) {
            return ItemStack.EMPTY;
        } else {
            int col = 0;
            for (int i = 0; i < inv.size(); i++) {
                ItemStack stack = inv.getItem(i);
                if (!stack.isEmpty()) {
                    col++;
                }
            }
            if (col == recipeInputList.size()) {
                return this.output.create();
            } else {
                return ItemStack.EMPTY;
            }
        }
    }

    @Override
    public boolean matches(CraftingInput p_346065_, Level p_345375_) {
        return matches(p_346065_) != ItemStack.EMPTY;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return this.output.create();
    }

    public boolean canCraftInDimensions(int x, int y) {
        return x * y >= this.recipeInputList.size();
    }

    public ItemStack getResultItem(HolderLookup.Provider p_336125_) {
        return this.output.create();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput p_345383_) {
        final NonNullList<ItemStack> list = NonNullList.withSize(p_345383_.size(), ItemStack.EMPTY);
        for (int i = 0; i < p_345383_.size(); i++) {
            ItemStack stack = p_345383_.getItem(i);
            if (stack.getItem() instanceof ItemToolCrafting) {
                stack = CraftingRemainders.create(stack);
                list.set(i, stack);
            }
        }
        return list;
    }

    public List<Ingredient> getIngredients() {
        return this.recipeInputList.stream().map(CraftingIngredients::fromInput).toList();
    }

    @Override
    public String group() {
        return this.group;
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public CraftingBookCategory category() {
        return this.category;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.create(getIngredients());
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
                getIngredients().stream().map(Ingredient::display).toList(),
                new SlotDisplay.ItemStackSlotDisplay(this.output),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }

    @Override
    public RecipeSerializer<BaseShapelessRecipe> getSerializer() {
        return Register.RECIPE_SERIALIZER_SHAPELESS.get();
    }

    public void toNetwork(RegistryFriendlyByteBuf buf) {
        CustomPacketBuffer packetBuffer = new CustomPacketBuffer(buf);
        try {

            EncoderHandler.encode(packetBuffer, output.create());
            packetBuffer.writeInt(recipeInputList.size());
            for (IInputItemStack part : recipeInputList)
                EncoderHandler.encode(packetBuffer, part.writeNBT(buf.registryAccess()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
