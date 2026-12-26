package com.denfop.inventory;


import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.minecraft.world.Container;

import java.util.Objects;

public class HandlerInventory {

    private final ResourceHandler<ItemResource> handler;
    private final Container inventory;

    public HandlerInventory(ResourceHandler<ItemResource> handler, Container inventory) {
        this.handler = handler;
        this.inventory = inventory;
    }

    public Container getInventory() {
        return inventory;
    }

    public ResourceHandler<ItemResource> getHandler() {
        return handler;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        HandlerInventory that = (HandlerInventory) o;
        return handler == that.handler;
    }

    @Override
    public int hashCode() {
        return Objects.hash(handler, inventory);
    }

}
