package com.denfop.blockentity.base;

import com.denfop.config.ModConfig;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import java.io.IOException;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.mechanism.BlockEntityMagnet;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.client.ComponentVisibleArea;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.List;

public class BlockEntityAntiMagnet extends BlockEntityInventory {
    private static final List<AABB> aabbs = Collections.singletonList(new AABB(0, 0.0D, 0, 1, 1.4D, 1));
    private final ComponentVisibleArea visible;
    public String player;
    private long antiMagnetVisualTick = Long.MIN_VALUE;
    private BlockPos antiMagnetVisualTarget;

    public long getAntiMagnetVisualTick() {
        return antiMagnetVisualTick;
    }

    public BlockPos getAntiMagnetVisualTarget() {
        return antiMagnetVisualTarget;
    }

    public void sendBlockingVisual(BlockPos target) {
        if (level != null && !level.isClientSide) {
            new PacketUpdateFieldTile(this, "iu_antimagnet_visual_v1", target.asLong());
        }
    }

    @Override
    public void updateField(String name, CustomPacketBuffer is) {
        if ("iu_antimagnet_visual_v1".equals(name)) {
            try {
                long packed = (Long) DecoderHandler.decode(is);
                if (level != null && level.isClientSide) {
                    antiMagnetVisualTarget = BlockPos.of(packed);
                    antiMagnetVisualTick = level.getGameTime();
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        super.updateField(name, is);
    }

    public BlockEntityAntiMagnet(BlockPos pos, BlockState state) {
        super(BlockBaseMachine3Entity.antimagnet, pos, state);
        this.player = "";
        visible = this.addComponent(new ComponentVisibleArea(this));
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        AABB axisalignedbb = new AABB(
                this.getBlockPos().getX() - ModConfig.mechanicInt("antimagnet_radius", 10),
                this.getBlockPos().getY() - ModConfig.mechanicInt("antimagnet_radius", 10),
                this.getBlockPos().getZ() - ModConfig.mechanicInt("antimagnet_radius", 10),
                this.getBlockPos().getX() + ModConfig.mechanicInt("antimagnet_radius", 10) + 1,
                this.getBlockPos().getY() + ModConfig.mechanicInt("antimagnet_radius", 10) + 1,
                this.getBlockPos().getZ() + ModConfig.mechanicInt("antimagnet_radius", 10) + 1
        );
        visible.aabb = axisalignedbb;
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        return false;
    }

    public List<AABB> getAabbs(boolean forCollision) {
        return aabbs;
    }

    public void addInformation(ItemStack stack, List<String> tooltip) {
        tooltip.add(Localization.translate("iu.antimagnet.info"));
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (placer instanceof Player) {
            Player player = (Player) placer;
            this.player = player.getName().getString();
            for (int x = this.pos.getX() - ModConfig.mechanicInt("antimagnet_radius", 10); x <= this.pos.getX()
                    + ModConfig.mechanicInt("antimagnet_radius", 10); x++) {
                for (int y = this.pos.getY() - ModConfig.mechanicInt("antimagnet_radius", 10); y <= this.pos.getY()
                        + ModConfig.mechanicInt("antimagnet_radius", 10); y++) {
                    for (int z = this.pos.getZ() - ModConfig.mechanicInt("antimagnet_radius", 10); z <= this.pos.getZ()
                            + ModConfig.mechanicInt("antimagnet_radius", 10); z++) {
                        final BlockEntity tileEntity = getWorld().getBlockEntity(new BlockPos(x, y, z));
                        if (tileEntity != null && !(new BlockPos(
                                x,
                                y,
                                z
                        ).equals(this.pos))) {
                            if (tileEntity instanceof BlockEntityMagnet) {
                                BlockEntityMagnet tile = (BlockEntityMagnet) tileEntity;
                                if (!tile.player.equals(this.player)) {
                                    if (tile.work) {
                                        sendBlockingVisual(tile.getBlockPos());
                                    }
                                    tile.work = false;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.antimagnet;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
        this.player = nbttagcompound.getString("player");
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        nbttagcompound.putString("player", this.player);
        return nbttagcompound;
    }
}
