package com.denfop.recipe;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.denfop.datagen.itemtag.ItemTagProvider.mapItems;

public class InputOreDict implements IInputItemStack {
    private final TagKey<Item> tag;
    public int amount;
    private List<ItemStack> ores;

    public InputOreDict(String input) {
        this(input.toLowerCase(), 1);
    }

    public InputOreDict(String input, int amount) {
        ResourceLocation input1 = new ResourceLocation(input.toLowerCase());
        this.amount = amount;
        this.tag = ItemTags.create(input1);
    }

    public InputOreDict(CompoundTag tagCompound) {
        this.amount = tagCompound.getInt("Amount");

        this.tag = TagKey.create(Registries.ITEM, new ResourceLocation(tagCompound.getString("ItemTag")));
    }

    public InputOreDict(TagKey<Item> tag, int amount) {
        this.amount = amount;
        this.tag = tag;
    }

    public InputOreDict(int amount, TagKey<Item> tag) {
        this.amount = amount;
        this.tag = tag;
    }

    public InputOreDict(FriendlyByteBuf buffer) {
        this(buffer.readInt(), TagKey.create(Registries.ITEM, buffer.readResourceLocation()));
    }

    public static ItemStack setSize(ItemStack stack, int col) {
        stack = stack.copy();
        stack.setCount(col);
        return stack;
    }

    @Override
    public void growAmount(final int col) {
        amount += col;
        for (ItemStack stack : getOres()) {
            stack.setCount(this.getAmount());
        }
    }

    public boolean matches(ItemStack subject) {
        return subject.is(tag);
    }

    public boolean matches(IInputItemStack subject) {
        if (subject instanceof InputItemStack inputItemStack) {
            if (!this.getInputs().isEmpty())
                return inputItemStack.matches(this.getInputs().get(0));
            return inputItemStack.input.is(tag);
        }
        if (subject instanceof InputOreDict inputOreDict)
            return inputOreDict.tag.equals(tag);
        return false;
    }

    public int getAmount() {
        return this.amount;
    }
    boolean isToFluid = false;

    public boolean isToFluid() {
        return isToFluid;
    }

    @Override
    public void reload() {
        ores = null;
    }
    public IInputItemStack setToFluid(boolean toFluid) {
        isToFluid = toFluid;
        return this;
    }
    public List<ItemStack> getInputs() {
        List<ItemStack> ores = this.getOres();
        boolean allSuitableEntries = ores.stream().allMatch(stack -> stack.getCount() == this.getAmount());

        if (allSuitableEntries) {
            return ores;
        } else {
            return ores.stream()
                    .filter(stack -> stack.getItem() != ItemStack.EMPTY.getItem())
                    .map(stack -> stack.getCount() == this.getAmount() ? stack : setSize(
                            stack,
                            this.getAmount()
                    )).toList();
        }
    }

    @Override
    public boolean hasTag() {
        return true;
    }

    @Override
    public TagKey<Item> getTag() {
        return this.tag;
    }

    @Override
    public CompoundTag writeNBT() {
        CompoundTag tagCompound = new CompoundTag();
        tagCompound.putByte("id",(byte) 1);
        tagCompound.putInt("Amount", amount);
        if (tag != null) {
            tagCompound.putString("ItemTag", tag.location().toString());
        }
        return tagCompound;
    }

    public boolean equals(Object obj) {
        InputOreDict other;
        return obj != null && this.getClass() == obj.getClass() && this.tag.equals((other = (InputOreDict) obj).tag)
                && other.amount == this.amount;
    }

    private List<ItemStack> getOres() {
        if (ores == null || this.ores.isEmpty()) {
            ores = new ArrayList<>();
            Iterable<Holder<Item>> holder = BuiltInRegistries.ITEM.getTagOrEmpty(this.tag);
            holder.forEach(itemHolder -> ores.add(new ItemStack(itemHolder)));
            if (ores.isEmpty()) {
                if (mapItems.containsKey(tag.location())) {
                    mapItems.get(tag.location()).forEach(items -> ores.add(items.copy()));
                }
            }
            for (ItemStack stack : ores) {
                stack.setCount(this.getAmount());
            }
        }
        return this.ores;
    }
}
