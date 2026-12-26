package com.denfop.api.otherenergies.transport;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

public record ItemFluidHandler(@Nullable ResourceHandler<ItemResource> items,
                               @Nullable ResourceHandler<FluidResource> fluids) {
    public static final ItemFluidHandler NONE = new ItemFluidHandler(null, null);

    public boolean hasItems() {
        return items != null;
    }

    public boolean hasFluids() {
        return fluids != null;
    }
}
