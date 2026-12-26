package com.denfop.items.book;


import com.denfop.containermenu.ContainerMenuHandHeldInventory;

public class ContainerMenuBook extends ContainerMenuHandHeldInventory<ItemStackBook> {


    public int hudTab = -1, hudQuest = -1;

    public ContainerMenuBook(ItemStackBook Toolbox1) {
        super(Toolbox1, Toolbox1.player);


    }

}
