package com.denfop.blockentity.mechanism;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.api.pollution.radiation.RadiationSystem;
import com.denfop.api.reactors.IAdvReactor;
import com.denfop.api.sound.EnumTypeAudio;
import com.denfop.blockentity.base.BlockEntityElectricMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.ComponentBaseEnergy;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuSafetyDoom;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.network.DecoderHandler;
import net.minecraft.nbt.CompoundTag;
import java.io.IOException;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenSafetyDoom;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

public class BlockEntityReactorSafetyDoom extends BlockEntityElectricMachine {
    public final ComponentBaseEnergy rad;
    public EnumTypeAudio typeAudio = EnumTypeAudio.OFF;
    public EnumTypeAudio[] valuesAudio = EnumTypeAudio.values();
    public List<List<IAdvReactor>> iAdvReactorList = new ArrayList<>();
    public boolean full = false;
    private long domeVisualTick = Long.MIN_VALUE;
    private long[] domeVisualSources = new long[0];
    private int[] domeVisualStrengths = new int[0];
    private boolean domeVisualFull;
    private boolean domeVisualWorking;
    private boolean domeLastVisualWorking;
    private boolean domeLastVisualFull;
    private boolean domeVisualSent;

    public long getDomeVisualTick() {
        return domeVisualTick;
    }

    public long[] getDomeVisualSources() {
        return domeVisualSources;
    }

    public int[] getDomeVisualStrengths() {
        return domeVisualStrengths;
    }

    public boolean isDomeVisualFull() {
        return domeVisualFull;
    }

    public boolean isDomeVisualWorking() {
        return domeVisualWorking;
    }

    @Override
    public void updateField(String name, CustomPacketBuffer is) {
        if ("iu_reactor_dome_visual_v1".equals(name)) {
            try {
                CompoundTag visual = (CompoundTag) DecoderHandler.decode(is);
                domeVisualTick = visual.getLong("tick");
                domeVisualSources = visual.getLongArray("sources");
                domeVisualStrengths = visual.getIntArray("strengths");
                domeVisualFull = visual.getBoolean("full");
                domeVisualWorking = visual.getBoolean("working");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        super.updateField(name, is);
    }

    public BlockEntityReactorSafetyDoom(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("reactor_protective_dome_energy_storage", 1000000.0D), 14, 1, BlockBaseMachine3Entity
                .reactor_safety_doom, pos, state);
        this.rad = this.addComponent(ComponentBaseEnergy.asBasicSource(EnergyType.RADIATION, this, 5000000000D));
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.reactor_safety_doom.info1"));
    }

    @Override
    public void loadBeforeFirstUpdate() {
        super.loadBeforeFirstUpdate();
        ChunkPos chunkPos = this.getWorld().getChunkAt(this.pos).getPos();
        for (int x = -1; x < 2; x++) {
            for (int z = -1; z < 2; z++) {
                ChunkPos chunkPos1 = new ChunkPos(chunkPos.x + x, chunkPos.z + z);
                List<IAdvReactor> list = RadiationSystem.rad_system.getAdvReactorMap().computeIfAbsent(
                        chunkPos1,
                        k -> new ArrayList<>()
                );
                iAdvReactorList.add(list);
                full = full || !list.isEmpty();
            }
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer customPacketBuffer = super.writeContainerPacket();
        customPacketBuffer.writeBoolean(this.full);
        return customPacketBuffer;
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        full = customPacketBuffer.readBoolean();
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.reactor_safety_doom;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    public void onUnloaded() {
        super.onUnloaded();
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();

        if (getWorld().getGameTime() % 100 != 0) {
            return;
        }

        boolean work = false;
        this.full = false;
        boolean baseEnergyUsed = false;
        long[] visualSources = new long[8];
        int[] visualStrengths = new int[8];
        int visualCount = 0;

        for (List<IAdvReactor> reactors : this.iAdvReactorList) {
            for (IAdvReactor reactor : reactors) {
                this.full = true;
                if (this.energy == null) {
                    continue;
                }

                final double free = this.rad.getFreeEnergy();
                final ComponentBaseEnergy radiationStorage = reactor.getRadiation();
                final double radiation = radiationStorage.getEnergy();
                if (!(free > 0D) || !(radiation > 0D) || !Double.isFinite(radiation)) {
                    continue;
                }

                double amount = Math.max(1D, reactor.getLevelReactor() + 1D);
                if (reactor.isWork()) {
                    amount *= Math.max(1D, Math.floor(reactor.getOutput() / (amount * 10D)));
                }
                if (!Double.isFinite(amount)) {
                    continue;
                }

                final double overhead = baseEnergyUsed ? 0D : 10D;
                final double storedEnergy = this.energy.getEnergy();
                final double availableEnergy = storedEnergy - overhead;
                if (!(availableEnergy > 0D)) {
                    continue;
                }

                final double energyRatio = Math.min(1D, availableEnergy / amount);
                final double transferred = Math.min(free, radiation * energyRatio);
                if (!(transferred > 0D)) {
                    continue;
                }

                final double transferCost = Math.min(availableEnergy, amount * (transferred / radiation));
                final double totalCost = Math.min(storedEnergy, overhead + transferCost);
                if (!this.energy.useEnergy(totalCost)) {
                    continue;
                }
                if (!radiationStorage.useEnergy(transferred)) {
                    this.energy.addEnergy(totalCost);
                    continue;
                }

                this.rad.addEnergy(transferred);
                if (visualCount < visualSources.length && radiationStorage.getParent() != null
                        && radiationStorage.getParent().getLevel() == level) {
                    visualSources[visualCount] = radiationStorage.getParent().getBlockPos().asLong();
                    visualStrengths[visualCount] = (int) Math.round(Math.min(100, 15 + 12 * Math.log10(1 + transferred)));
                    visualCount++;
                }
                baseEnergyUsed = true;
                work = true;
            }
        }

        this.setActive(work);
        boolean storageFull = this.rad.getFreeEnergy() <= 0;
        if (work || storageFull || !domeVisualSent || domeLastVisualWorking || domeLastVisualFull) {
            CompoundTag visual = new CompoundTag();
            visual.putLong("tick", level.getGameTime());
            visual.putLongArray("sources", java.util.Arrays.copyOf(visualSources, visualCount));
            visual.putIntArray("strengths", java.util.Arrays.copyOf(visualStrengths, visualCount));
            visual.putBoolean("working", work);
            visual.putBoolean("full", storageFull);
            new PacketUpdateFieldTile(this, "iu_reactor_dome_visual_v1", visual);
            domeVisualSent = true;
            domeLastVisualWorking = work;
            domeLastVisualFull = storageFull;
        }
    }

    @Override
    public ContainerMenuSafetyDoom getGuiContainer(final Player entityPlayer) {
        return new ContainerMenuSafetyDoom(this, entityPlayer);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenSafetyDoom((ContainerMenuSafetyDoom) menu);
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.radiation.getSoundEvent();
    }
}
