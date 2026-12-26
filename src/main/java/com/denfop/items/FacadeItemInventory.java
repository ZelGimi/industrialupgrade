package com.denfop.items;

import com.denfop.api.container.CustomWorldContainer;
import com.denfop.containermenu.ContainerMenuBase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class FacadeItemInventory extends ItemStackInventory {

    public final int inventorySize;
    public final ItemStack itemStack1;


    public FacadeItemInventory(Player player, ItemStack stack, int inventorySize) {
        super(player, stack, inventorySize);
        this.inventorySize = inventorySize;
        this.itemStack1 = stack;
    }


    @Override
    public CustomWorldContainer.MenuScreen getGui(Player var1, ContainerMenuBase<?> menu) {
        ContainerMenuFacadeItem containerLeadBox = (ContainerMenuFacadeItem) menu;
        return new ScreenFacadeItem(containerLeadBox, this.itemStack1);
    }

    public ContainerMenuFacadeItem getGuiContainer(Player player) {
        return new ContainerMenuFacadeItem(player, this);
    }


}
