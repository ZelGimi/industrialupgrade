package com.denfop.blockentity.base;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.sound.AudioFixer;
import com.denfop.api.sound.EnumTypeAudio;
import com.denfop.componets.Energy;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.PacketStopSound;
import com.denfop.sound.EnumSound;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BlockEntityStandartMachine extends BlockEntityInventory implements AudioFixer,
        IUpdatableTileEvent {


    public InventoryOutput outputSlot = null;

    public Energy energy;
    public EnumTypeAudio typeAudio = EnumTypeAudio.OFF;
    public EnumTypeAudio[] valuesAudio = EnumTypeAudio.values();

    public BlockEntityStandartMachine(int count, MultiBlockEntity block, BlockPos pos, BlockState state) {
        super(block, pos, state);
        if (count != 0) {
            this.outputSlot = new InventoryOutput(this, count);
        }


    }

    public EnumTypeAudio getTypeAudio() {
        return typeAudio;
    }

    public void setType(EnumTypeAudio type) {
        typeAudio = type;
    }

    public void initiate(int soundEvent) {
        this.updateMachineSound(this, soundEvent, getSound(), EnumSound.InterruptOne.getSoundEvent());
    }


    public SoundEvent getSound() {
        return null;
    }


    public float getChargeLevel() {
        return (float) Math.min(1, this.energy.getEnergy() / this.energy.getCapacity());
    }


}
