package com.denfop.sound;

import com.denfop.blockentity.base.BlockEntityBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import java.util.HashMap;
import java.util.Map;


public final class MachineLoopSound extends AbstractTickableSoundInstance {
    private static final Map<BlockPos, MachineLoopSound> ACTIVE = new HashMap<>();
    private final ClientLevel level;
    private final BlockPos pos;
    private final BlockEntityBase tile;
    private int age;
    private int sinceHeartbeat;

    private MachineLoopSound(ClientLevel level, BlockPos pos, BlockEntityBase tile, Identifier id) {
        super(SoundEvent.createVariableRangeEvent(id), SoundSource.BLOCKS, level.getRandom());
        this.level = level;
        this.pos = pos.immutable();
        this.tile = tile;
        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;
        this.looping = true;
        this.delay = 0;
        this.volume = 1F;
        this.pitch = 1F;
    }

    public static void refresh(BlockPos pos, Identifier id) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !(level.getBlockEntity(pos) instanceof BlockEntityBase tile)) return;
        var manager = mc.getSoundManager();
        MachineLoopSound old = ACTIVE.get(pos);
        if (old != null && old.level == level && old.tile == tile && old.getIdentifier().equals(id)
                && !old.isStopped() && (old.age < 5 || manager.isActive(old))) {
            old.sinceHeartbeat = 0;
            return;
        }
        stopAt(pos);
        MachineLoopSound next = new MachineLoopSound(level, pos, tile, id);
        ACTIVE.put(next.pos, next);
        manager.play(next);
    }

    public static void stopAt(BlockPos pos) {
        MachineLoopSound sound = ACTIVE.remove(pos);
        if (sound != null) {
            sound.stop();
            Minecraft.getInstance().getSoundManager().stop(sound);
        }
    }

    @Override public boolean canStartSilent() { return true; }

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() && mc.level != null) return;
        var iterator = ACTIVE.values().iterator();
        while (iterator.hasNext()) {
            MachineLoopSound sound = iterator.next();
            sound.age++;
            if (++sound.sinceHeartbeat > 100 || mc.level != sound.level || mc.player == null
                    || sound.tile.isRemoved() || sound.level.getBlockEntity(sound.pos) != sound.tile
                    || mc.player.distanceToSqr(sound.x, sound.y, sound.z) > 24D * 24D) {
                iterator.remove();
                sound.stop();
                mc.getSoundManager().stop(sound);
            }
        }
    }

    @Override public void tick() {
        if (Minecraft.getInstance().level != level || tile.isRemoved()) stop();
    }
}
