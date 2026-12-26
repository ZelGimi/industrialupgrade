package com.denfop.blockentity.mechanism;

import com.denfop.IUItem;
import com.denfop.IUCore;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IStar;
import com.denfop.api.space.colonies.api.IColony;
import com.denfop.api.space.colonies.enums.EnumProblems;
import com.denfop.network.packet.PacketUpdateFieldTile;
import net.minecraft.server.level.ServerPlayer;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.fakebody.*;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.events.client.GlobalRenderManager;
import com.denfop.events.client.SolarSystemRenderer;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.utils.Localization;
import com.denfop.world.WorldBaseGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public class TileEntityHologramSpace extends BlockEntityBase {
    private CompoundTag tooltipSnapshot = new CompoundTag();
    private long tooltipReceivedAt = Long.MIN_VALUE;
    private CompoundTag lastSentTooltip;
    private long lastTooltipSent = Long.MIN_VALUE;

    public CompoundTag getHologramTooltip(String bodyName) {
        if (level == null || !level.isClientSide || tooltipReceivedAt == Long.MIN_VALUE
                || level.getGameTime() < tooltipReceivedAt || level.getGameTime() - tooltipReceivedAt > 120
                || tooltipSnapshot.getInt("system") != indexSystem)
            return null;
        CompoundTag bodies = tooltipSnapshot.getCompound("bodies");
        return bodies.contains(bodyName, 10) ? bodies.getCompound(bodyName) : null;
    }

    private CompoundTag collectHologramTooltip() {
        CompoundTag snapshot = new CompoundTag();
        snapshot.putInt("system", indexSystem);
        CompoundTag bodies = new CompoundTag();
        var net = SpaceNet.instance;
        if (net == null || indexSystem < 0 || indexSystem >= net.getSystem().size())
            return snapshot;
        var system = net.getSystem().get(indexSystem);
        var research = net.getFakeSpaceSystem().getDataFromUUID(uuid);
        var colonies = net.getColonieNet().getMap().getOrDefault(uuid, Collections.emptyList());
        var missions = net.getFakeSpaceSystem().getBodyMap().getOrDefault(uuid, Collections.emptyList());
        Map<String, IColony> colonyByBody = new HashMap<>();
        for (IColony colony : colonies) {
            if (colony != null && colony.getBody() != null)
                colonyByBody.put(colony.getBody().getName(), colony);
        }
        Map<String, IFakeBody> missionByBody = new HashMap<>();
        for (IFakeBody mission : missions) {
            if (mission != null)
                missionByBody.putIfAbsent(mission.getBody(), mission);
        }
        for (IBody body : net.getBodyList()) {
            if (body == null || !system.equals(body.getSystem()) || body instanceof IStar)
                continue;
            CompoundTag info = new CompoundTag();
            double percent = research.getOrDefault(body.getName(), 0D);
            info.putDouble("research", Double.isFinite(percent) ? Math.max(0D, Math.min(100D, percent)) : 0D);
            IColony colony = colonyByBody.get(body.getName());
            if (colony != null) {
                info.putBoolean("colony", true);
                info.putInt("level", colony.getLevel());
                int population = colony.getWorkers() + colony.getFreeWorkers();
                info.putInt("population", population);
                info.putInt("experience", colony.getExperience());
                info.putInt("maxExperience", colony.getMaxExperience());
                info.putInt("energy", colony.getEnergy());
                info.putInt("maxEnergy", colony.getMaxEnergy());
                info.putInt("oxygen", colony.getOxygen());
                info.putInt("maxOxygen", colony.getMaxOxygen());
                info.putInt("food", colony.getFood());
                info.putInt("maxFood", Math.max(1, population * 15));
                info.putInt("protection", colony.getProtection());
                info.putInt("maxProtection", Math.max(1, colony.getBuildingList().size() * 2));
                int mask = 0;
                for (EnumProblems problem : colony.getProblems())
                    if (problem != null)
                        mask |= 1 << problem.ordinal();
                info.putInt("problems", mask);
            }
            IFakeBody mission = missionByBody.get(body.getName());
            if (mission != null) {
                boolean outbound = mission.getTimerTo().canWork();
                var timer = outbound ? mission.getTimerTo() : mission.getTimerFrom();
                if (timer.canWork()) {
                    info.putBoolean("mission", true);
                    info.putBoolean("outbound", outbound);
                    double progress = timer.getProgressBar();
                    info.putDouble("progress", Double.isFinite(progress) ? Math.max(0D, Math.min(1D, progress))
                            : 0D);
                    info.putInt("remaining", Math.max(0, timer.getTime()));
                }
            }
            bodies.put(body.getName(), info);
        }
        snapshot.put("bodies", bodies);
        return snapshot;
    }

    private void syncHologramTooltip() {
        if (level == null || level.isClientSide || level.getGameTime() % 20 != 0)
            return;
        if (!(level.getPlayerByUUID(uuid) instanceof ServerPlayer owner)
                || owner.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ()
                + .5) > 32D * 32D) {
            lastSentTooltip = null;
            return;
        }
        if (SpaceNet.instance == null || SpaceNet.instance.getFakeSpaceSystem() == null || SpaceNet.instance.getColonieNet() == null
                || IUCore.network == null || IUCore.network.getServer() == null)
            return;
        CompoundTag snapshot = collectHologramTooltip();
        long now = level.getGameTime();
        if (snapshot.equals(lastSentTooltip) && now >= lastTooltipSent && now - lastTooltipSent < 80)
            return;
        try {
            CustomPacketBuffer packet = new CustomPacketBuffer(owner.registryAccess());
            packet.writeByte(12);
            EncoderHandler.encode(packet, getBlockPos(), false);
            packet.writeString("hologram_tooltip_v1");
            EncoderHandler.encode(packet, snapshot);
            new PacketUpdateFieldTile(packet, owner);
            lastSentTooltip = snapshot;
            lastTooltipSent = now;
        } catch (IOException e) {
            IUCore.LOGGER.error("Unable to synchronize hologram tooltip", e);
        }
    }

    public List<IFakeBody> fakeBodyList = new ArrayList<>();
    @OnlyIn(Dist.CLIENT)
    SolarSystemRenderer solarSystemRenderer;
    private UUID uuid = new UUID(WorldBaseGen.random.nextLong(), WorldBaseGen.random.nextLong());
    int indexSystem = 0;

    public TileEntityHologramSpace(BlockPos p_155229_, BlockState p_155230_) {
        super(BlockBaseMachine3Entity.hologram_space, p_155229_, p_155230_);
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.hologram.info"));
        tooltip.add(Localization.translate("iu.hologram.info.switch"));
        tooltip.add(Localization.translate("iu.hologram.info.aim"));
        tooltip.add(Localization.translate("iu.hologram.info.details"));
        tooltip.add(Localization.translate("iu.hologram.info.owner"));
        tooltip.add(Localization.translate("iu.hologram.info.power"));
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (this.getWorld().isClientSide) {
            solarSystemRenderer = new SolarSystemRenderer(indexSystem);
            GlobalRenderManager.addRender(level, pos, createFunction(this));
        }
    }

    @OnlyIn(Dist.CLIENT)
    public Function<RenderLevelStageEvent, Void> createFunction(TileEntityHologramSpace te) {
        Function<RenderLevelStageEvent, Void> function = o -> {
            solarSystemRenderer.render(te, o);
            return null;
        };
        return function;
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (placer instanceof Player) {
            this.uuid = placer.getUUID();
        }
    }

    @Override
    public void onUnloaded() {
        super.onUnloaded();
        if (this.getWorld().isClientSide) {
            GlobalRenderManager.removeRender(level, pos);
        }
    }

    @Override
    public CustomPacketBuffer writeUpdatePacket() {
        this.fakeBodyList = SpaceNet.instance.getFakeSpaceSystem().getBodyMap().get(uuid);
        CustomPacketBuffer packetBuffer = new CustomPacketBuffer(this.level.registryAccess());

        packetBuffer.writeInt(indexSystem);
        if (this.fakeBodyList != null) {
            packetBuffer.writeInt(fakeBodyList.size());
            for (IFakeBody fakeBody : fakeBodyList) {
                if (fakeBody instanceof IFakePlanet) {
                    packetBuffer.writeByte(0);
                }
                if (fakeBody instanceof IFakeSatellite) {
                    packetBuffer.writeByte(1);
                }
                if (fakeBody instanceof IFakeAsteroid) {
                    packetBuffer.writeByte(2);
                }
                if (fakeBody != null) {
                    try {
                        EncoderHandler.encode(packetBuffer, fakeBody.writeNBTTagCompound(new CompoundTag(),
                                this.level.registryAccess()));
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
            return packetBuffer;
        } else {
            packetBuffer.writeInt(0);
            return packetBuffer;
        }
    }

    @Override
    public void readFromNBT(final CompoundTag nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        this.uuid = nbtTagCompound.getUUID("player");
        this.indexSystem = nbtTagCompound.getInt("indexSystem");
    }

    @Override
    public CompoundTag writeToNBT(final CompoundTag nbt) {
        CompoundTag nbtTagCompound = super.writeToNBT(nbt);
        nbtTagCompound.putUUID("player", uuid);
        nbtTagCompound.putInt("indexSystem", indexSystem);
        return nbtTagCompound;
    }

    @Override
    public boolean onSneakingActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (!player.level().isClientSide()) {
            indexSystem++;
            if (indexSystem >= SpaceNet.instance.getSystem().size())
                indexSystem = 0;
            setChanged();
            lastSentTooltip = null;
        }
        return true;
    }

    @Override
    public void readUpdatePacket(final CustomPacketBuffer is) {
        super.readUpdatePacket(is);
        int index = is.readInt();
        if (this.indexSystem != index)
            this.solarSystemRenderer = new SolarSystemRenderer(index);
        indexSystem = index;
        int size = is.readInt();
        this.fakeBodyList.clear();
        for (int i = 0; i < size; i++) {
            byte id = is.readByte();
            try {
                if (id == 0) {
                    CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                    FakePlanet fakePlanet = new FakePlanet(nbt, is.registryAccess());
                    this.fakeBodyList.add(fakePlanet);
                }
                if (id == 1) {
                    CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                    FakeSatellite fakePlanet = new FakeSatellite(nbt, is.registryAccess());
                    this.fakeBodyList.add(fakePlanet);
                }
                if (id == 2) {
                    CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                    FakeAsteroid fakePlanet = new FakeAsteroid(nbt, is.registryAccess());
                    this.fakeBodyList.add(fakePlanet);
                }
            } catch (Exception e) {
            }
            ;
        }
    }

    @Override
    public void updateField(final String name, final CustomPacketBuffer is) {
        if (name.equals("hologram_tooltip_v1")) {
            try {
                Object decoded = DecoderHandler.decode(is);
                if (decoded instanceof CompoundTag tag && level != null && level.isClientSide) {
                    tooltipSnapshot = tag;
                    tooltipReceivedAt = level.getGameTime();
                }
            } catch (Exception e) {
                tooltipSnapshot = new CompoundTag();
                tooltipReceivedAt = Long.MIN_VALUE;
            }
            return;
        }
        super.updateField(name, is);
        if (name.equals("fakebody")) {
            int size = is.readInt();
            this.fakeBodyList.clear();
            for (int i = 0; i < size; i++) {
                byte id = is.readByte();
                try {
                    if (id == 0) {
                        CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                        FakePlanet fakePlanet = new FakePlanet(nbt, is.registryAccess());
                        this.fakeBodyList.add(fakePlanet);
                    }
                    if (id == 1) {
                        CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                        FakeSatellite fakePlanet = new FakeSatellite(nbt, is.registryAccess());
                        this.fakeBodyList.add(fakePlanet);
                    }
                    if (id == 2) {
                        CompoundTag nbt = (CompoundTag) DecoderHandler.decode(is);
                        FakeAsteroid fakePlanet = new FakeAsteroid(nbt, is.registryAccess());
                        this.fakeBodyList.add(fakePlanet);
                    }
                } catch (Exception e) {
                }
                ;
            }
        }
    }

    @Override
    public boolean needUpdate() {
        return true;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        syncHologramTooltip();
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.hologram_space;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }
}
