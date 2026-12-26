package com.denfop.items;

import com.denfop.api.container.CustomWorldContainer;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuVeinSensor;
import com.denfop.screen.ScreenVeinSensor;
import com.denfop.utils.Vector2;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

public class ItemStackVeinSensor extends ItemStackInventory {


    public final ItemStack itemStack1;
    private final Map<Integer, Map<Vector2, DataOres>> map;
    public Vector2 vector;


    public ItemStackVeinSensor(
            Player player, ItemStack stack, final Map<Integer, Map<Vector2, DataOres>> map,
            final Vector2 vector2
    ) {
        super(player, stack, 0);
        this.itemStack1 = stack;
        this.map = map;
        this.vector = vector2;
    }

    public Vector2 getVector() {
        return vector;
    }

    public Map<Integer, Map<Vector2, DataOres>> getMap() {
        return map;
    }


    public ContainerMenuBase<ItemStackVeinSensor> getGuiContainer(Player player) {
        return new ContainerMenuVeinSensor(player, this);
    }

    public CustomWorldContainer.MenuScreen getGui(Player player, ContainerMenuBase<?> isAdmin) {
        return new ScreenVeinSensor((ContainerMenuVeinSensor) isAdmin, itemStack1);
    }


}
