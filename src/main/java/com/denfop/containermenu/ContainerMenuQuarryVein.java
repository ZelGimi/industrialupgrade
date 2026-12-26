package com.denfop.containermenu;

import com.denfop.blockentity.base.BlockEntityQuarryVein;
import net.minecraft.world.entity.player.Player;

public class ContainerMenuQuarryVein extends ContainerMenuFullInv<BlockEntityQuarryVein> {
    public ContainerMenuQuarryVein(Player player, BlockEntityQuarryVein blockEntity) {
        this(null, blockEntity, 270);
        this.inventory = player.getInventory();
    }

    public ContainerMenuQuarryVein(Player player, BlockEntityQuarryVein blockEntity, int height) {
        super(player, blockEntity, height);

    }
}
