package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.componets.ComponentBioFuelEnergy;
import com.denfop.componets.ComponentSteamEnergy;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuAdvCokeOven;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuBlastFurnace;
import com.denfop.containermenu.ContainerMenuCokeOven;
import com.denfop.items.ItemPipette;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class PacketDrainFluidPipette implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketDrainFluidPipette() {}

    public PacketDrainFluidPipette(BlockEntityBase tile, String tank, int amount) {
        var level = tile.getLevel();
        Player player = IUCore.proxy.getPlayerInstance();
        if (level == null || amount <= 0 || player == null
                || !(player.containerMenu instanceof ContainerMenuBase<?> menu) || menu.base != tile) {
            return;
        }

        CustomPacketBuffer buffer = new CustomPacketBuffer(64, level.registryAccess());
        buffer.writeByte(getId());
        new MenuTileAddress(menu.containerId, level.dimension(), tile.getBlockPos()).write(buffer);
        buffer.writeString(tank);
        buffer.writeInt(amount);
        this.buffer = buffer;
        IUCore.network.getClient().sendPacket(this);
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return this.buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer buffer) {
        this.buffer = buffer;
    }

    @Override
    public byte getId() {
        return 103;
    }

    @Override
    public void readPacket(CustomPacketBuffer input, Player entityPlayer) {
        MenuTileAddress address = MenuTileAddress.read(input);
        String name = input.readString();
        int amount = input.readInt();
        if (amount <= 0 || input.isReadable()
                || !(entityPlayer instanceof ServerPlayer player)
                || !(player.containerMenu instanceof ContainerMenuBase<?> menu)
                || !(menu.base instanceof BlockEntityBase tile) || !menu.stillValid(player)
                || !(menu.getCarried().getItem() instanceof ItemPipette)
                || menu instanceof ContainerMenuBlastFurnace || menu instanceof ContainerMenuCokeOven
                || menu instanceof ContainerMenuAdvCokeOven) {
            return;
        }
        var level = player.level();
        if (tile.getLevel() != level || !address.matches(menu.containerId, level.dimension(), tile.getBlockPos())
                || !level.hasChunkAt(tile.getBlockPos()) || level.getBlockEntity(tile.getBlockPos()) != tile) {
            return;
        }
        Fluids fluids = tile.getComp(Fluids.class);
        if (fluids == null) {
            return;
        }
        ComponentSteamEnergy steam = tile.getComp(ComponentSteamEnergy.class);
        ComponentBioFuelEnergy bio = tile.getComp(ComponentBioFuelEnergy.class);
        var pipette = ItemAccess.forPlayerCursor(player, menu).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        for (Fluids.InternalFluidTank tank : fluids.getAllTanks()) {
            if (!tank.getIdentifier().equals(name)) {
                continue;
            }
            if ((steam != null && steam.getFluidTank() == tank) || (bio != null && bio.getFluidTank() == tank)) {
                return;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int moved = ResourceHandlerUtil.move(tank.getMenuTransferHandler(), pipette, fluid -> true,
                        amount, transaction);
                if (moved > 0) {
                    transaction.commit();
                    menu.broadcastChanges();
                }
            }
            return;
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
