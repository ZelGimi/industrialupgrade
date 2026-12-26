package com.denfop.utils;

import com.denfop.Constants;
import com.denfop.network.packet.PacketKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.lang.ref.WeakReference;
import java.util.EnumSet;
import net.minecraft.world.entity.player.Player;
import java.util.Set;


public class KeyboardClient extends KeyboardIU {

    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "controls"));

    public static final KeyMapping changemode = new KeyMapping("Change mode key", InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping flymode = new KeyMapping("Fly Key", InputConstants.KEY_F, CATEGORY);
    public static final KeyMapping blacklistviewmode = new KeyMapping("BlackList View Key", InputConstants.KEY_X, CATEGORY);
    public static final KeyMapping verticalmode = new KeyMapping("Vertical Key", InputConstants.KEY_K, CATEGORY);
    public static final KeyMapping savemode = new KeyMapping("Save move Key", InputConstants.KEY_L, CATEGORY);
    public static final KeyMapping blackmode = new KeyMapping("BlackList Key", InputConstants.KEY_J, CATEGORY);
    public static final KeyMapping streakmode = new KeyMapping("Streak Key", InputConstants.KEY_V, CATEGORY);

    public static final KeyMapping armormode = new KeyMapping("Armor Key", InputConstants.KEY_M, CATEGORY);
    public static final KeyMapping bootsmode = new KeyMapping("Boots Key", InputConstants.KEY_B, CATEGORY);
    public static final KeyMapping leggingsmode = new KeyMapping("Leggings Key", InputConstants.KEY_N, CATEGORY);
    public static final KeyMapping altmode = new KeyMapping("ALT Key", InputConstants.KEY_LALT, CATEGORY);
    public static final KeyMapping abilitymode = new KeyMapping("Ability Key", InputConstants.KEY_R, CATEGORY);

    private int lastKeyState;
    private WeakReference<Player> lastPlayer = new WeakReference<>(null);

    public KeyboardClient() {

    }

    private static boolean keyDown(KeyMapping keyMapping) {
        return !keyMapping.isUnbound() && keyMapping.isDown();
    }

    public void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(changemode);
        event.register(flymode);
        event.register(blacklistviewmode);
        event.register(verticalmode);
        event.register(savemode);
        event.register(blackmode);
        event.register(streakmode);
        event.register(armormode);
        event.register(bootsmode);
        event.register(leggingsmode);
        event.register(altmode);
        event.register(abilitymode);

    }


    public void sendKeyUpdate(Level level) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) {
            return;
        }

        Set<Key> keys = EnumSet.noneOf(Key.class);
        boolean gameplay = mc.screen == null && mc.isWindowActive();
        boolean changePressed = gameplay && keyDown(changemode);
        boolean armorPressed = gameplay && keyDown(armormode);
        boolean radiationChord = com.denfop.events.ClientTickHandler.handleRadiationSoundKeys(changePressed, armorPressed);
        if (gameplay) {
            if (changePressed && !radiationChord) {
                keys.add(Key.CHANGE);
            }
            if (keyDown(flymode)) {
                keys.add(Key.FLYMODE);
            }
            if (keyDown(altmode)) {
                keys.add(Key.ALT);
            }
            if (armorPressed && !radiationChord) {
                keys.add(Key.ARMOR);
            }
            if (keyDown(mc.options.keySprint)) {
                keys.add(Key.FORWARD);
            }
            if (keyDown(mc.options.keyJump)) {
                keys.add(Key.JUMP);
            }
            if (keyDown(verticalmode)) {
                keys.add(Key.VERTICALMODE);
            }
            if (keyDown(blacklistviewmode)) {
                keys.add(Key.BLACKLISTVIEWMODE);
            }
            if (keyDown(savemode)) {
                keys.add(Key.SAVEMODE);
            }
            if (keyDown(blackmode)) {
                keys.add(Key.BLACKMODE);
            }
            if (keyDown(streakmode)) {
                keys.add(Key.STREAK);
            }
            if (keyDown(bootsmode)) {
                keys.add(Key.BOOTS);
            }
            if (keyDown(leggingsmode)) {
                keys.add(Key.LEGGINGS);
            }
        }

        int currentKeyState = Key.toInt(keys);
        if (currentKeyState != this.lastKeyState || this.lastPlayer.get() != player) {
            new PacketKeys(currentKeyState, level.registryAccess());
            super.processKeyUpdate(player, currentKeyState);
            this.lastKeyState = currentKeyState;
            this.lastPlayer = new WeakReference<>(player);
        }

    }

}
