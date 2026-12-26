package com.denfop.blockentity.mechanism;

import com.denfop.render.animation.ShieldFieldRenderer;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.Energy;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuShield;
import com.denfop.events.client.GlobalRenderManager;
import com.denfop.inventory.Inventory;
import com.denfop.items.modules.ItemEntityModule;
import com.denfop.network.DecoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.screen.ScreenShield;
import com.denfop.utils.CapturedMobUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Function;

public class BlockEntityShield extends BlockEntityInventory implements IUpdatableTileEvent {

    private final Inventory slot;
    public boolean visibleShield = false;
    public boolean visibleLaser = false;
    Energy energy;
    List<Integer> integerList = new LinkedList<>();
    AABB shieldBox;
    Vec3i center;
    LinkedList<LevelChunk> chunks = new LinkedList<>();
    private Function<RenderLevelStageEvent, Void> render;
    private byte mode = 0;
    private long lastVisualSent = Long.MIN_VALUE;
    private boolean lastVisualPower, lastVisualShield, lastVisualLaser, lastVisualAttack;
    private long shieldVisualTime = Long.MIN_VALUE;
    private boolean shieldVisualPowered;
    private int[] shieldVisualTargets = new int[0];

    public long getShieldVisualTime() {
        return shieldVisualTime;
    }

    public boolean isShieldVisualPowered() {
        return shieldVisualPowered;
    }

    public int[] getShieldVisualTargets() {
        return shieldVisualTargets;
    }

    public BlockEntityShield(BlockPos pos, BlockState state) {
        super(BlockBaseMachine3Entity.shield, pos, state);
        energy = this.addComponent(Energy.asBasicSink(this, 10000, 14));
        slot =
                new Inventory(this, Inventory.TypeItemSlot.INPUT, 9) {
                    @Override
                    public boolean canPlaceItem(final int index, final ItemStack stack) {
                        if (!(stack.getItem() instanceof ItemEntityModule)) {
                            return false;
                        }
                        if (((ItemEntityModule<?>) stack.getItem()).getElement().getId() == 0) {
                            return false;
                        }

                        return CapturedMobUtils.containsSoul(stack);
                    }

                    @Override
                    public void update() {
                        super.update();
                        integerList.clear();
                        for (int i = 0; i < this.size(); i++) {
                            if (!this.get(i).isEmpty()) {
                                final CapturedMobUtils captured =
                                        CapturedMobUtils.create(
                                                this.get(i), level.registryAccess());
                                assert captured != null;
                                LivingEntity entityLiving =
                                        (LivingEntity)
                                                captured.getEntity(
                                                        ((BlockEntityShield) base).getWorld(),
                                                        true);
                                integerList.add(entityLiving.getId());
                            }
                        }
                    }
                };
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag compound) {
        super.writeToNBT(compound);
        compound.putBoolean("VisibleShield", this.visibleShield);
        compound.putBoolean("VisibleLaser", this.visibleLaser);
        compound.putByte("Mode", this.mode);

        return compound;
    }

    @Override
    public void readFromNBT(CompoundTag compound) {
        super.readFromNBT(compound);
        this.visibleShield = compound.getBooleanOr("VisibleShield", false);
        this.visibleLaser = compound.getBooleanOr("VisibleLaser", false);
        this.mode = compound.getByteOr("Mode", (byte) 0);
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        this.slot.update();
        shieldBox =
                new AABB(
                        Vec3.atCenterOf(this.getPos().offset(-8, -8, -8)),
                        Vec3.atCenterOf(this.getPos().offset(8, 8, 8)));
        center = this.getPos().offset(new Vec3i(0, 0, 0));
        int j2 = Mth.floor((shieldBox.minX - 2) / 16.0D);
        int k2 = Mth.ceil((shieldBox.maxX + 2) / 16.0D);
        int l2 = Mth.floor((shieldBox.minZ - 2) / 16.0D);
        int i3 = Mth.ceil((shieldBox.maxZ + 2) / 16.0D);
        for (int j3 = j2; j3 < k2; ++j3) {
            for (int k3 = l2; k3 < i3; ++k3) {
                final LevelChunk chunk = level.getChunk(j3, k3);
                if (!chunks.contains(chunk)) {
                    chunks.add(chunk);
                }
            }
        }
        if (this.getWorld().isClientSide()) {
            this.render = createFunction();
            GlobalRenderManager.addRender(this.getWorld(), pos, render);
        }
    }

    @Override
    public void onUnloaded() {
        super.onUnloaded();
        if (this.getWorld().isClientSide()) {
            GlobalRenderManager.removeRender(level, pos);
        }
    }

    @Override
    public void updateField(final String name, final CustomPacketBuffer is) {
        if (name.equals("iu_shield_visual_v1")) {
            if (level == null || !level.isClientSide()) return;
            try {
                CompoundTag visual = (CompoundTag) DecoderHandler.decode(is);
                shieldVisualPowered = visual.getBooleanOr("power", false);
                visibleShield = visual.getBooleanOr("shield", false);
                visibleLaser = visual.getBooleanOr("laser", false);
                shieldVisualTargets = visual.getIntArray("targets").orElseGet(() -> new int[0]);
                shieldVisualTime = level.getGameTime();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        super.updateField(name, is);
        if (name.equals("visibleShield")) {
            try {
                visibleShield = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("visibleLaser")) {
            try {
                visibleLaser = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("mode")) {
            try {
                mode = (byte) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private Function<RenderLevelStageEvent, Void> createFunction() {
        return event -> {
            ShieldFieldRenderer.render(this, event);
            return null;
        };
    }

    public Inventory getSlot() {
        return slot;
    }

    public byte getMode() {
        return mode;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        boolean powered = this.energy.getEnergy() >= 25;
        long now = level.getGameTime();
        boolean visible = visibleShield || visibleLaser;
        boolean wasVisible = lastVisualShield || lastVisualLaser;
        boolean changed =
                visibleShield != lastVisualShield
                        || visibleLaser != lastVisualLaser
                        || powered != lastVisualPower;
        boolean sendVisual =
                (visible || wasVisible || powered || lastVisualPower)
                        && (changed
                                || lastVisualSent == Long.MIN_VALUE
                                || now - lastVisualSent
                                        >= (powered ? (lastVisualAttack ? 4 : 15) : 20));
        boolean attacking = false;
        int[] targets = null;
        int targetCount = 0;
        if (powered) {

            List<Entity> mobs =
                    level.getEntitiesOfClass(
                            Entity.class,
                            shieldBox,
                            e -> {
                                boolean hasmob = (e instanceof Mob);
                                if (mode == 0) {
                                    return hasmob && !integerList.contains(e.getId());
                                } else {
                                    return hasmob && integerList.contains(e.getId());
                                }
                            });

            boolean mobNearby = !mobs.isEmpty();
            if (mobNearby) {
                for (Entity entity : mobs) {
                    if (this.energy.getEnergy() >= 25) {

                        attacking = true;
                        if (sendVisual || !lastVisualAttack) {
                            if (targets == null) targets = new int[12];
                            if (targetCount < targets.length)
                                targets[targetCount++] = entity.getId();
                        }
                        entity.hurt(entity.damageSources().magic(), 4F);
                        this.energy.useEnergy(25);
                    } else {
                        break;
                    }
                }
            }
        }
        if (sendVisual || attacking != lastVisualAttack) {
            CompoundTag visual = new CompoundTag();
            visual.putBoolean("power", powered);
            visual.putBoolean("shield", visibleShield);
            visual.putBoolean("laser", visibleLaser);
            visual.putIntArray(
                    "targets",
                    targets == null ? new int[0] : java.util.Arrays.copyOf(targets, targetCount));
            new PacketUpdateFieldTile(this, "iu_shield_visual_v1", visual);
            lastVisualSent = now;
            lastVisualPower = powered;
            lastVisualShield = visibleShield;
            lastVisualLaser = visibleLaser;
            lastVisualAttack = attacking;
        }
    }

    @Override
    public ContainerMenuShield getGuiContainer(final Player var1) {
        return new ContainerMenuShield(this, var1);
    }

    @Override
    public CustomWorldContainer.MenuScreen getGui(
            Player var1, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenShield((ContainerMenuShield) menu);
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.shield;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public void updateTileServer(final Player var1, final double var2) {
        if (var2 == 0) {
            visibleLaser = true;
            new PacketUpdateFieldTile(this, "visibleLaser", visibleLaser);
        }
        if (var2 == 1) {
            visibleShield = true;

            new PacketUpdateFieldTile(this, "visibleShield", visibleShield);
        }
        if (var2 == -1) {
            visibleLaser = false;
            new PacketUpdateFieldTile(this, "visibleLaser", visibleLaser);
        }
        if (var2 == -2) {
            visibleShield = false;
            new PacketUpdateFieldTile(this, "visibleShield", visibleShield);
        }
        if (var2 == 2) {
            mode = 0;
            new PacketUpdateFieldTile(this, "mode", mode);
        }
        if (var2 == 3) {
            mode = 1;
            new PacketUpdateFieldTile(this, "mode", mode);
        }
    }
}
