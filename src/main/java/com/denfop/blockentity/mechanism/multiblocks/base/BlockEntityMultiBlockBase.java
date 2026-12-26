package com.denfop.blockentity.mechanism.multiblocks.base;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Matrix4f;
import java.util.function.BiConsumer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;

import com.denfop.IUCore;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.api.multiblock.MultiBlockStructure;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.events.client.GlobalRenderManager;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public abstract class BlockEntityMultiBlockBase extends BlockEntityInventory
        implements IMainMultiBlock, IUpdatableTileEvent {

    public boolean full;
    public boolean activate;
    public List<Player> entityPlayerList;
    private MultiBlockStructure multiBlockStructure;
    private BiConsumer<PoseStack, List<PreviewItem>> render;
    private boolean visible = true;

    public BlockEntityMultiBlockBase(
            MultiBlockStructure multiBlockStructure,
            MultiBlockEntity multiTileBlock,
            BlockPos pos,
            BlockState state) {
        super(multiTileBlock, pos, state);
        this.multiBlockStructure = multiBlockStructure;
        this.full = false;
        this.entityPlayerList = new ArrayList<>();
        this.activate = false;
    }

    public static BiConsumer<PoseStack, List<PreviewItem>> createFunction(
            BlockEntityMultiBlockBase te) {
        return (pose, commands) -> {
            pose.pushPose();
            try {
                pose.translate(
                        te.getBlockPos().getX() + 0.5f,
                        te.getBlockPos().getY(),
                        te.getBlockPos().getZ() + 0.5f);
                te.render(te, pose, commands);
            } finally {
                pose.popPose();
            }
        };
    }

    @Override
    public boolean onSneakingActivated(
            Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (this.level.isClientSide()) return true;
        this.getCooldownTracker().setTick(20);
        visible = !visible;
        new PacketUpdateFieldTile(this, "visible", visible);
        return super.onSneakingActivated(player, hand, side, vec3);
    }

    @Override
    public int getBlockLevel() {
        return 0;
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        if (!this.isFull()) {
            this.updateFull();
            this.full = true;
            this.activate = true;
        }
    }

    @Override
    public boolean isMain() {
        return true;
    }

    @Override
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.multiblock.info_visible_structure"));
        if (level == null) {
            tooltip.add(Localization.translate("multiblock.jei1"));
            if (getMultiBlockStucture() != null) {
                for (ItemStack stack1 : getMultiBlockStucture().itemStackList) {
                    if (!stack1.isEmpty()) {
                        tooltip.add(
                                ChatFormatting.GREEN
                                        + ""
                                        + stack1.getCount()
                                        + "x"
                                        + ChatFormatting.GRAY
                                        + com.denfop.utils.ModUtils.cleanComponentString(
                                                stack1.getDisplayName().getString()));
                    }
                }
            } else {
                try {
                    this.multiBlockStructure =
                            ((BlockEntityMultiBlockBase)
                                            this.getTeBlock()
                                                    .getTeClass()
                                                    .getConstructors()[0]
                                                    .newInstance(
                                                            BlockPos.ZERO, this.getBlockState()))
                                    .multiBlockStructure;
                } catch (InstantiationException e) {
                    throw new RuntimeException(e);
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                } catch (InvocationTargetException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private Direction rotateFacing(Direction original, Direction baseRotation) {
        if (original == Direction.UP || original == Direction.DOWN) {
            return original;
        }

        switch (baseRotation) {
            case EAST:
                return rotate90(original);
            case WEST:
                return rotate90(rotate90(rotate90(original)));
            case SOUTH:
                return rotate90(rotate90(original));
            default:
                return original;
        }
    }

    private Direction rotate90(Direction facing) {
        switch (facing) {
            case NORTH:
                return Direction.EAST;
            case EAST:
                return Direction.SOUTH;
            case SOUTH:
                return Direction.WEST;
            case WEST:
                return Direction.NORTH;
            default:
                return facing;
        }
    }

    public MultiBlockStructure getMultiBlockStructure() {
        return multiBlockStructure;
    }

    public CustomPacketBuffer writePacket() {
        final CustomPacketBuffer packet = super.writePacket();
        try {
            EncoderHandler.encode(packet, full);
            EncoderHandler.encode(packet, activate);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public boolean onRemovedByPlayer(Player player, boolean willHarvest) {

        return true;
    }

    public void readPacket(CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            full = (boolean) DecoderHandler.decode(customPacketBuffer);
            activate = (boolean) DecoderHandler.decode(customPacketBuffer);
            if (full && activate) {
                updateFull();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public abstract void updateAfterAssembly();

    public abstract void usingBeforeGUI();

    public void render(
            BlockEntityMultiBlockBase tileEntityMultiBlockBase,
            PoseStack pose,
            List<PreviewItem> commands) {
        if (!this.isFull()) {
            renderBlock(tileEntityMultiBlockBase, pose, commands);
        } else if (this.getMultiBlockStucture().hasUniqueModels) {
            renderUniqueMultiBlock(pose, commands);
        }
    }

    private void rotateBlocks() {
        for (Map.Entry<BlockPos, Direction> entry :
                this.multiBlockStructure.RotationMap.entrySet()) {
            BlockPos pos1;
            Direction rotation = entry.getValue();
            pos1 =
                    switch (this.getFacing()) {
                        case NORTH -> entry.getKey();
                        case EAST ->
                                new BlockPos(
                                        -entry.getKey().getZ(),
                                        entry.getKey().getY(),
                                        entry.getKey().getX());
                        case WEST ->
                                new BlockPos(
                                        entry.getKey().getZ(),
                                        entry.getKey().getY(),
                                        -entry.getKey().getX());
                        case SOUTH ->
                                new BlockPos(
                                        -entry.getKey().getX(),
                                        entry.getKey().getY(),
                                        -entry.getKey().getZ());
                        default ->
                                throw new IllegalStateException(
                                        "Unexpected value: " + this.getFacing());
                    };
            Direction facing = this.getFacing();
            pos1 = pos.offset(pos1);
            if (pos1.equals(pos)) {
                continue;
            }
            if (facing == Direction.NORTH) {
                if (rotation == Direction.EAST || rotation == Direction.WEST) {
                    rotation = rotation.getOpposite();
                }
            } else if (facing == Direction.SOUTH) {
                if (rotation == Direction.SOUTH || rotation == Direction.NORTH) {
                    rotation = rotation.getOpposite();
                }
            } else if (facing == Direction.EAST) {
                if (rotation == Direction.EAST || rotation == Direction.WEST) {
                    if (rotation == Direction.EAST) {
                        rotation = Direction.NORTH;
                    } else {
                        rotation = Direction.SOUTH;
                    }
                } else {
                    if (rotation == Direction.SOUTH) {
                        rotation = Direction.WEST;
                    } else {
                        rotation = Direction.EAST;
                    }
                }
            } else if (facing == Direction.WEST) {
                if (rotation == Direction.EAST || rotation == Direction.WEST) {
                    if (rotation == Direction.WEST) {
                        rotation = Direction.NORTH;
                    } else {
                        rotation = Direction.SOUTH;
                    }
                } else {
                    if (rotation == Direction.SOUTH) {
                        rotation = Direction.EAST;
                    } else {
                        rotation = Direction.WEST;
                    }
                }
            }

            BlockEntityMultiBlockElement multiBlockElement =
                    (BlockEntityMultiBlockElement) this.getWorld().getBlockEntity(pos1);
            if (multiBlockElement != null) {
                multiBlockElement.setFacing(rotation);
            }
        }
    }

    private void renderBlock(
            BlockEntityMultiBlockBase tile, PoseStack poseStack, List<PreviewItem> commands) {
        if (facing == 0 || facing == 1 || !this.visible) {
            return;
        }
        for (Map.Entry<BlockPos, ItemStack> entry :
                this.multiBlockStructure.ItemStackMap.entrySet()) {
            BlockPos pos1;
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Direction rotation = this.multiBlockStructure.RotationMap.get(entry.getKey());
            switch (this.getFacing()) {
                case NORTH:
                    pos1 =
                            new BlockPos(
                                    entry.getKey().getX(),
                                    entry.getKey().getY(),
                                    entry.getKey().getZ());
                    break;
                case EAST:
                    pos1 =
                            new BlockPos(
                                    entry.getKey().getZ() * -1,
                                    entry.getKey().getY(),
                                    entry.getKey().getX());
                    break;
                case WEST:
                    pos1 =
                            new BlockPos(
                                    entry.getKey().getZ(),
                                    entry.getKey().getY(),
                                    entry.getKey().getX() * -1);
                    break;
                case SOUTH:
                    pos1 =
                            new BlockPos(
                                    entry.getKey().getX() * -1,
                                    entry.getKey().getY(),
                                    entry.getKey().getZ() * -1);
                    break;
                default:
                    throw new IllegalStateException("Unexpected value: " + this.getFacing());
            }

            final ItemStack item = entry.getValue();
            if (item.isEmpty()) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(pos1.getX(), 0.25 + pos1.getY(), pos1.getZ());
            if (rotation != null) {
                switch (this.getFacing()) {
                    case NORTH:
                        switch (rotation) {
                            case SOUTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                                break;
                            case NORTH:
                                break;
                            case WEST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(-90));
                                break;
                            case EAST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(90));
                                break;
                        }
                        break;
                    case SOUTH:
                        switch (rotation) {
                            case SOUTH:
                                break;
                            case NORTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                                break;
                            case WEST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(90));
                                break;
                            case EAST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(-90));
                                break;
                        }
                        break;
                    case WEST:
                        switch (rotation) {
                            case SOUTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(-90));
                                break;
                            case NORTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(90));
                                break;
                            case WEST:
                                break;
                            case EAST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                                break;
                        }
                        break;
                    case EAST:
                        switch (rotation) {
                            case SOUTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(90));
                                break;
                            case NORTH:
                                poseStack.mulPose(Axis.YP.rotationDegrees(-90));
                                break;
                            case WEST:
                                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                                break;
                            case EAST:
                                break;
                        }
                        break;
                }
            }

            poseStack.scale(1f, 1f, 1f);
            int light =
                    level == null
                            ? LightCoordsUtil.FULL_BRIGHT
                            : LightCoordsUtil.pack(
                                    level.getBrightness(LightLayer.BLOCK, getBlockPos()),
                                    level.getBrightness(LightLayer.SKY, getBlockPos()));
            var model = new ItemStackRenderState();
            Minecraft.getInstance()
                    .getItemModelResolver()
                    .updateForTopItem(
                            model, item, ItemDisplayContext.FIXED, tile.getWorld(), null, 0);
            if (!model.isEmpty())
                commands.add(new PreviewItem(model, new Matrix4f(poseStack.last().pose()), light));
            poseStack.popPose();
        }
    }

    public void renderUniqueMultiBlock(PoseStack pose, List<PreviewItem> commands) {}

    @Override
    public boolean isFull() {
        return this.full;
    }

    @Override
    public void setFull(final boolean full) {
        if (!full) {
            if (!this.entityPlayerList.isEmpty()) {
                this.entityPlayerList.forEach(Player::closeContainer);
            }
        }
        this.full = full;
        if (full) {
            rotateBlocks();
        }
        if (!this.getWorld().isClientSide()) {
            new PacketUpdateFieldTile(this, "full", full);
        }
    }

    @Override
    public MultiBlockStructure getMultiBlockStucture() {
        return multiBlockStructure;
    }

    @Override
    public boolean wasActivated() {
        return this.activate;
    }

    @Override
    public void setActivated(final boolean active) {
        this.activate = active;
        new PacketUpdateFieldTile(this, "activate", activate);
    }

    public void updateField(String name, CustomPacketBuffer is) {

        if (name.equals("full")) {
            try {
                this.full = (boolean) DecoderHandler.decode(is);
                if (this.full) {
                    this.updateAfterAssembly();
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("visible")) {
            try {
                this.visible = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("activate")) {
            try {
                this.activate = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        super.updateField(name, is);
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.full && !this.activate) {
            this.setFull(false);
        }
    }

    public void updateFull() {
        setFull(getMultiBlockStucture().getFull(getFacing(), getBlockPos(), getLevel()));
        if (isFull()) {
            setActivated(true);
        }
    }

    @Override
    public void loadBeforeFirstClientUpdate() {
        super.loadBeforeFirstClientUpdate();
        if (this.activate) {
            this.updateFull();
            if (full) {
                this.updateAfterAssembly();
            } else {
                activate = false;
            }
        }
    }

    @Override
    public void loadBeforeFirstUpdate() {
        super.loadBeforeFirstUpdate();
        if (this.activate) {
            this.updateFull();
            if (full) {
                this.updateAfterAssembly();
            } else {
                activate = false;
            }
        }
    }

    public void updateFull(Player player) {
        setFull(getMultiBlockStucture().getFull(getFacing(), getBlockPos(), getLevel(), player));
        if (isFull()) {
            setActivated(true);
        }
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {

        if (!this.full || !this.activate) {
            this.getCooldownTracker().setTick(1);

            if (!this.getMultiBlockStucture().isHasActivatedItem()) {
                this.updateFull(player);
                if (full) {
                    this.updateAfterAssembly();
                }
                return true;
            }
            if (this.getMultiBlockStucture().isActivateItem(player.getItemInHand(hand))) {
                this.updateFull(player);
                if (!this.full) {
                    return false;
                } else {
                    this.updateAfterAssembly();
                }
            } else {
                if (!this.getWorld().isClientSide()) {
                    IUCore.proxy.messagePlayer(
                            player,
                            Localization.translate("iu.activate_multiblock")
                                    + " "
                                    + com.denfop.utils.ModUtils.cleanComponentString(
                                            this.getMultiBlockStucture()
                                                    .getActivateItem()
                                                    .getDisplayName()
                                                    .getString()));
                }
            }
            return false;
        } else {
            this.usingBeforeGUI();
        }

        return super.onActivated(player, hand, side, vec3);
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (this.getLevel().isClientSide()) {
            this.render = createFunction(this);
            GlobalRenderManager.addFeatureRender(this.getWorld(), pos, render);
        }
    }

    @Override
    public void onUnloaded() {
        if (this.getLevel().isClientSide()) {
            GlobalRenderManager.removeRender(this.getWorld(), pos);
        }
        if (this.isFull()) {
            if (this.multiBlockStructure != null) {
                List<BlockPos> blockPosList =
                        this.multiBlockStructure.getPoses(this.getFacing(), this.getBlockPos());
                for (BlockPos pos1 : blockPosList) {
                    BlockEntity tileentity = this.getLevel().getBlockEntity(pos1);
                    if (tileentity instanceof BlockEntityMultiBlockElement) {
                        BlockEntityMultiBlockElement te = (BlockEntityMultiBlockElement) tileentity;
                        te.setMainMultiElement(null);
                    }
                }
            }
        }
        super.onUnloaded();
    }

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
        this.activate = nbttagcompound.getBooleanOr("activate", false);
        this.visible = nbttagcompound.getBooleanOr("visible", false);
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        nbttagcompound.putBoolean("activate", this.activate);
        nbttagcompound.putBoolean("visible", this.visible);
        return nbttagcompound;
    }

    @Override
    public IMainMultiBlock getMain() {
        return this;
    }

    @Override
    public void setMainMultiElement(final IMainMultiBlock main) {}

    public record PreviewItem(ItemStackRenderState model, Matrix4f transform, int light) {}
}
