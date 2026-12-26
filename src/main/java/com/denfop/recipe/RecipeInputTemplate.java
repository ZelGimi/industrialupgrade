package com.denfop.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public record RecipeInputTemplate(String type, Identifier id, int amount, DataComponentPatch components, boolean toFluid) {

    public static final MapCodec<RecipeInputTemplate> MAP_CODEC = RecordCodecBuilder.<RecipeInputTemplate>mapCodec(builder -> builder.group(
            Codec.STRING.fieldOf("type").forGetter(RecipeInputTemplate::type),
            Identifier.CODEC.fieldOf("id").forGetter(RecipeInputTemplate::id),
            Codec.INT.optionalFieldOf("amount", 1).forGetter(RecipeInputTemplate::amount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(RecipeInputTemplate::components),
            Codec.BOOL.optionalFieldOf("toFluidRecipe", false).forGetter(RecipeInputTemplate::toFluid)
    ).apply(builder, RecipeInputTemplate::new)).validate(RecipeInputTemplate::validate);
    public static final Codec<RecipeInputTemplate> CODEC = MAP_CODEC.codec();

    public RecipeInputTemplate(String type, Identifier id, int amount) {
        this(type, id, amount, DataComponentPatch.EMPTY, false);
    }

    private DataResult<RecipeInputTemplate> validate() {
        boolean known = switch (type) {
            case "item" -> BuiltInRegistries.ITEM.containsKey(id);
            case "fluid" -> BuiltInRegistries.FLUID.containsKey(id);
            case "tag", "empty", "empty_fluid" -> true;
            default -> false;
        };
        return known ? DataResult.success(this)
                : DataResult.error(() -> "Unknown recipe input " + type + " " + id);
    }

    public boolean isFluid() {
        return type.equals("fluid") || type.equals("empty_fluid");
    }

    public FluidStack createFluid() {
        return type.equals("empty_fluid") ? FluidStack.EMPTY
                : new FluidStack(BuiltInRegistries.FLUID.get(id).orElseThrow(), amount, components);
    }

    public IInputItemStack create() {
        IInputItemStack input = switch (type) {
            case "item" -> new InputItemStack(new ItemStack(BuiltInRegistries.ITEM.get(id).orElseThrow(), amount, components));
            case "fluid", "empty_fluid" -> new InputFluidStack(createFluid());
            case "tag" -> new InputOreDict(id.toString(), amount);
            case "empty" -> new InputItemStack(ItemStack.EMPTY, amount);
            default -> throw new IllegalArgumentException("Unknown recipe input type " + type);
        };
        return input.setToFluid(toFluid);
    }

    public static RecipeInputTemplate of(IInputItemStack input, boolean toFluid) {
        if (input instanceof InputFluidStack fluid) {
            return of(fluid.getFluid(), toFluid);
        }
        if (input.hasTag()) {
            return new RecipeInputTemplate("tag", input.getTag().location(), input.getAmount(), DataComponentPatch.EMPTY, toFluid);
        }
        var stacks = input.getInputs();
        ItemStack stack = stacks.isEmpty() ? ItemStack.EMPTY : stacks.getFirst();
        return new RecipeInputTemplate(stack.isEmpty() ? "empty" : "item",
                BuiltInRegistries.ITEM.getKey(stack.getItem()), input.getAmount(), stack.getComponentsPatch(), toFluid);
    }

    public static RecipeInputTemplate of(FluidStack stack, boolean toFluid) {
        return new RecipeInputTemplate(stack.isEmpty() ? "empty_fluid" : "fluid",
                BuiltInRegistries.FLUID.getKey(stack.getFluid()), stack.getAmount(), stack.getComponentsPatch(), toFluid);
    }
}
