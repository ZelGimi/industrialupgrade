package com.denfop.render.rocketpad;

import com.denfop.IUItem;
import com.denfop.api.space.rovers.api.IRoversItem;
import net.minecraft.world.item.ItemStack;

public class DataRocket {


    private double y;
    private double previousY;
    private final ItemStack item;

    public DataRocket(IRoversItem rover, double y) {
        this.item = modelFor(rover);
        this.y = y;
        this.previousY = y;
    }

    public static ItemStack modelFor(IRoversItem rover) {
        return switch (rover.getLevel()) {
            case ONE -> new ItemStack(IUItem.rocket.getItem());
            case TWO -> new ItemStack(IUItem.adv_rocket.getItem());
            case THREE -> new ItemStack(IUItem.imp_rocket.getItem());
            case FOUR -> new ItemStack(IUItem.per_rocket.getItem());
        };
    }

    public double getPos() {
        return y;
    }

    public void setPos(double pos) {
        this.previousY = this.y;
        this.y = pos;
    }

    public double getRenderY(float partialTicks) {
        return net.minecraft.util.Mth.lerp(partialTicks, previousY, y);
    }

    public ItemStack getItem() {
        return item;
    }

}
