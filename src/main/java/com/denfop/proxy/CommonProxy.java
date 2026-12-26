package com.denfop.proxy;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.space.SpaceInit;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntitySolidCooling;
import com.denfop.blockentity.panels.entity.EnumSolarPanels;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.items.IProperties;
import com.denfop.network.WorldData;
import com.denfop.world.WorldBaseGen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.denfop.IUItem.panel_list;


public class CommonProxy {
    public static void sendPlayerMessage(Player player, String text) {
        if (!player.level().isClientSide()) {
            IUCore.proxy.messagePlayer(player, text);
        }
    }

    public void messagePlayer(Player player, String message) {
        if (player != null) {
            player.sendSystemMessage(Component.translatable(message));
        }
    }

    public void refreshCropModels() {

    }

    public void removePotion(LivingEntity entity, Holder<MobEffect> potion) {
        entity.removeEffect(potion);
    }

    public void setLevelIfNull(BlockEntityBase blockEntityBase) {
        if (blockEntityBase == null || blockEntityBase.getLevel() != null) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.isRunning() && server.overworld() != null && !WorldData.isStoppingOrUnloading(server.overworld())) {
            blockEntityBase.setLevel(server.overworld());
        }
    }

    public Level getWorld(ResourceKey<Level> dim) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && dim != null ? server.getLevel(dim) : null;
    }

    public void addProperties(IProperties properties) {

    }

    public List<IProperties> getPropertiesList() {
        return Collections.emptyList();
    }

    public Player getPlayerInstance() {
        return null;
    }


    public void init() {
        WorldBaseGen.initVein();
        List<Object> objectList = new ArrayList<>();
        objectList.add(EnumSolarPanels.QUARK_SOLAR_PANEL.genday * 4);
        objectList.add(EnumSolarPanels.QUARK_SOLAR_PANEL.gennight * 4);
        objectList.add(EnumSolarPanels.QUARK_SOLAR_PANEL.maxstorage * 16);
        objectList.add(EnumSolarPanels.QUARK_SOLAR_PANEL.producing * 4);
        objectList.add(14);
        panel_list.put(IUItem.blockadmin.getItem().getDescriptionId(), objectList);

    }

    public void postInit() {
        BlockEntitySolidCooling.init();

    }

    public void preInit() {
    }

    public void initializeStackContent() {
        TileBlockCreator.instance.buildBlocks();
        UpgradeSystem.system.addModification();
    }
    public void resetArmorWalkDistance(Player player) {

    }

    public void acceptMachineHud(net.minecraft.nbt.CompoundTag snapshot) {
    }

    public void updateMachineHeat(BlockEntityBase tile, float heat) {
    }
    public void startRocketFlight(Level level, net.minecraft.core.BlockPos pos, int tier, long start, long id) {
    }
}
