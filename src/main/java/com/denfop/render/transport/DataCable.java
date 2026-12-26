package com.denfop.render.transport;


import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;

public class DataCable {

    private ItemStackRenderState renderState;
    private byte connect;
    private ItemStack itemStack;

    public DataCable(byte connect, ItemStack itemStack, ItemStackRenderState renderState) {
        this.connect = connect;
        this.itemStack = itemStack;
        this.renderState = renderState;
    }

    public ItemStackRenderState getRenderState() {
        return renderState;
    }

    public void setRenderState(final ItemStackRenderState renderState) {
        this.renderState = renderState;
    }

    public byte getConnect() {
        return connect;
    }

    public void setConnect(final byte connect) {
        this.connect = connect;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public void setItemStack(final ItemStack itemStack) {
        this.itemStack = itemStack;
    }


}
