package com.denfop.sound;

import com.denfop.api.sound.AudioFixer;
import com.denfop.api.sound.EnumTypeAudio;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.network.WorldData;
import com.denfop.network.packet.PacketMachineLoopSound;
import com.denfop.network.packet.PacketStopSound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;


public final class MachineAudio {
    private AudioFixer owner;
    private SoundEvent requested;
    private SoundEvent announced;
    private SoundEvent pendingInterruption;
    private long nextHeartbeat;

    public void transition(BlockEntityBase tile, AudioFixer audio, int event, SoundEvent running, SoundEvent interruption) {
        if (!(tile.getLevel() instanceof ServerLevel world) || event < 0 || event > 2
                || WorldData.isStoppingOrUnloading(world)) return;

        if (running != null && running.equals(EnumSound.pen.getSoundEvent())) {
            if (event != 2 && audio.getEnable()) {
                world.playSound(null, tile.getBlockPos(), running, SoundSource.BLOCKS, 1F, 1F);
            }
            return;
        }
        EnumTypeAudio target = EnumTypeAudio.VALUES[event];
        EnumTypeAudio previous = audio.getTypeAudio();
        owner = audio;
        if (previous != target) audio.setType(target);
        if (target == EnumTypeAudio.ON) {
            requested = running;
            pendingInterruption = null;
        } else {
            requested = null;
            if (target == EnumTypeAudio.INTERRUPTION && previous != target) {
                pendingInterruption = interruption;
            } else if (target == EnumTypeAudio.OFF) {
                pendingInterruption = null;
            }
        }
    }

    public void tick(BlockEntityBase tile) {
        if (!(tile.getLevel() instanceof ServerLevel world) || WorldData.isStoppingOrUnloading(world)) return;
        if (owner == null || owner.getTypeAudio() != EnumTypeAudio.ON || requested == null || !owner.getEnable()) {
            boolean wasAnnounced = announced != null;
            stop(tile, world);
            if (wasAnnounced && pendingInterruption != null && owner != null && owner.getEnable()
                    && owner.getTypeAudio() == EnumTypeAudio.INTERRUPTION) {
                world.playSound(null, tile.getBlockPos(), pendingInterruption, SoundSource.BLOCKS, 1F, 1F);
            }
            pendingInterruption = null;
            if (owner != null && owner.getTypeAudio() != EnumTypeAudio.ON) requested = null;
            return;
        }
        long now = world.getGameTime();
        if (!requested.equals(announced)) stop(tile, world);
        if (announced == null || now >= nextHeartbeat) {
            PacketMachineLoopSound.send(world, tile.getBlockPos(), requested);
            announced = requested;
            nextHeartbeat = now + 40;
        }
    }

    private void stop(BlockEntityBase tile, ServerLevel world) {
        if (announced != null) new PacketStopSound(world, tile.getBlockPos());
        announced = null;
        nextHeartbeat = 0;
    }
}
