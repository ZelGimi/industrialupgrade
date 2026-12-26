package com.denfop.api.container;

import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.inventory.Inventory;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;

public interface CustomWorldContainer extends Container, MenuProvider {

    Level getWorld();

    void addInventorySlot(Inventory var1);

    MenuType<?> getMenuType();

    int getContainerId();

    ContainerMenuBase<?> getGuiContainer(Player var1);

    MenuScreen getGui(Player var1, ContainerMenuBase<? extends CustomWorldContainer> var2);


    interface MenuScreen {}

}
