package com.denfop.api.storage;

import com.denfop.inventory.InventoryPatternOutput;

public interface ICraftMonitor {
    int getMode();

    InventoryPatternOutput getInventoryOutput();
}
