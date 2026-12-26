package com.denfop.dataregistry;

import com.denfop.Constants;
import com.denfop.mixin.access.DeferredRegisterAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;
import java.util.function.Function;

import static com.denfop.dataregistry.DataItem.objects;
import static com.denfop.register.Register.ITEMS;

public class DataSimpleItem<E extends Item, T extends Identifier> {

    DeferredHolder<Item, E> registryObject;

    public DataSimpleItem(T resource, Supplier<E> supplier) {
        this(resource, supplier, Constants.MOD_ID, ITEMS);
    }

    public DataSimpleItem(T resource, Function<ResourceKey<Item>, E> factory) {
        this(resource, factory, Constants.MOD_ID, ITEMS);
    }

    public DataSimpleItem(T resource, Supplier<E> supplier, String id, DeferredRegister<Item> items) {
        this(resource, ignored -> supplier.get(), id, items);
    }

    private DataSimpleItem(T resource, Function<ResourceKey<Item>, E> factory, String id, DeferredRegister<Item> items) {
        String namespace = resource.getNamespace().isEmpty() ? "" : resource.getNamespace() + "/";
        final Identifier key = Identifier.tryBuild(id, namespace + resource.getPath());
        DeferredHolder<Item, E> ret = DeferredHolder.create(items.getRegistryKey(), key);

        objects.add((DeferredHolder<Item, Item>) ret);
        var entries = ((DeferredRegisterAccessor) items).getEntries();
        Supplier<E> supplier = () -> factory.apply(ret.getKey());
        if (entries.putIfAbsent(ret, supplier) != null) {
            throw new IllegalArgumentException("Duplicate registration " + resource);
        }

        registryObject = ret;

    }

    public DeferredHolder<Item, E> getRegistryObject() {
        return registryObject;
    }

    public ItemStack getItemStack() {
        return new ItemStack(registryObject.get());
    }

    public ItemStack getItem(int count) {
        return new ItemStack(registryObject.get(), count);
    }

    public E getItem() {
        return registryObject.get();
    }
}
