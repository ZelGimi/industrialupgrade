package com.denfop.sound;


import com.denfop.IUCore;
import com.denfop.mixin.access.SoundEngineAccess;
import com.denfop.mixin.access.SoundManagerAccess;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

public class SoundHandler {

    public static void stopSound(BlockPos pos) {
        MachineLoopSound.stopAt(pos);
        var manager = Minecraft.getInstance().getSoundManager();
        var engine = (SoundEngineAccess) ((SoundManagerAccess) manager).getSoundEngine();
        if (!engine.getLoaded()) {
            return;
        }
        engine.getInstanceToChannel().keySet().stream()
                .filter(sound -> sound.getSource() == SoundSource.BLOCKS
                        && sound.getIdentifier().getNamespace().equals(IUCore.MODID)
                        && BlockPos.containing(sound.getX(), sound.getY(), sound.getZ()).equals(pos))
                .toList()
                .forEach(manager::stop);
    }

    public static void stopSound() {
        SoundEngine soundEngine = ((SoundManagerAccess) Minecraft.getInstance().getSoundManager()).getSoundEngine();
        if (((SoundEngineAccess) soundEngine).getLoaded()) {
            for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> map : ((SoundEngineAccess) soundEngine).getInstanceToChannel().entrySet()) {

                if (map.getKey().getSource() == SoundSource.PLAYERS && map
                        .getKey()
                        .getIdentifier()
                        .getNamespace()
                        .equals(
                                IUCore.MODID)) {
                    map.getValue().execute(Channel::stop);
                    break;
                }
            }
        }
    }

    public static void stopSound(EnumSound sound1) {
        SoundEngine soundEngine = ((SoundManagerAccess) Minecraft.getInstance().getSoundManager()).getSoundEngine();
        List<SoundInstance> sounds = new ArrayList<>();
        if (((SoundEngineAccess) soundEngine).getLoaded()) {
            for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> map : ((SoundEngineAccess) soundEngine).getInstanceToChannel().entrySet()) {

                if (map.getKey().getSource() == SoundSource.PLAYERS && map
                        .getKey()
                        .getIdentifier()
                        .getNamespace()
                        .equals(
                                IUCore.MODID) && map.getKey().getIdentifier().getPath().contains(sound1
                        .getNameSounds()
                        .toLowerCase())) {
                    sounds.add(map.getKey());
                    break;
                }
            }
        }
        sounds.forEach(soundEngine::stop);
    }

    public static void playSound(Player player, EnumSound sound1) {
        SoundEngine soundEngine = ((SoundManagerAccess) Minecraft.getInstance().getSoundManager()).getSoundEngine();
        boolean can = true;

        for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> map : ((SoundEngineAccess) soundEngine).getInstanceToChannel().entrySet()) {

            if (map.getKey().getSource() == SoundSource.PLAYERS && map
                    .getKey()
                    .getIdentifier()
                    .getNamespace()
                    .equals(
                            IUCore.MODID) && map.getKey().getIdentifier().getPath().contains(sound1
                    .getNameSounds()
                    .toLowerCase())) {
                can = false;
                break;
            }
        }

        if (can) {
            Minecraft.getInstance().getSoundManager().play(new PlayerSound(player, sound1.getSoundEvent()));

        }
    }

    public static void playSound(Player player, String sound1) {
        playSound(player, sound1, () -> true);
    }

    public static void playSound(Player player, String sound1, BooleanSupplier shouldContinue) {
        SoundEngine soundEngine = ((SoundManagerAccess) Minecraft.getInstance().getSoundManager()).getSoundEngine();
        boolean can = true;

        for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> map : ((SoundEngineAccess) soundEngine).getInstanceToChannel().entrySet()) {

            if (map.getKey().getSource() == SoundSource.PLAYERS && map
                    .getKey()
                    .getIdentifier()
                    .getNamespace()
                    .equals(
                            IUCore.MODID) && map
                    .getKey()
                    .getIdentifier()
                    .getPath()
                    .contains(sound1.toLowerCase())) {
                can = false;
                break;
            }
        }

        if (can) {
            Minecraft.getInstance().getSoundManager().play(new PlayerSound(player, EnumSound.getSondFromString(sound1), shouldContinue));

        }
    }

}
