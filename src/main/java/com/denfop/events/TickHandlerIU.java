package com.denfop.events;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.damagesource.IUDamageSource;
import com.denfop.items.armour.ISpecialArmor;
import com.denfop.network.WorldData;
import com.denfop.world.IWorldTickCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public class TickHandlerIU {


    public static void requestSingleWorldTick(Level world, IWorldTickCallback callback) {
        if (world == null || callback == null || WorldData.isStoppingOrUnloading(world)) {
            return;
        }
        WorldData worldData = WorldData.get(world);
        if (worldData != null) {
            worldData.singleUpdates.add(callback);
        }

    }

    private static void processUpdates(Level world, WorldData worldData) {
        if (world == null || worldData == null) {
            return;
        }
        if (WorldData.isStoppingOrUnloading(world)) {
            worldData.singleUpdates.clear();
            return;
        }

        int callbacksToProcess = worldData.singleUpdates.size();
        for (int i = 0; i < callbacksToProcess; i++) {
            IWorldTickCallback callback = worldData.singleUpdates.poll();
            if (callback == null) {
                return;
            }
            callback.onTick(world);
        }


    }

    @SubscribeEvent
    public void hurt(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity) {
            if (!(event.getEntity().isBlocking() && !event.getSource().is(DamageTypeTags.BYPASSES_SHIELD))) {
                NonNullList<ItemStack> armorList = NonNullList.withSize(4, ItemStack.EMPTY);
                armorList.set(0, (event.getEntity().getItemBySlot(EquipmentSlot.FEET)));
                armorList.set(1, (event.getEntity().getItemBySlot(EquipmentSlot.LEGS)));
                armorList.set(2, (event.getEntity().getItemBySlot(EquipmentSlot.CHEST)));
                armorList.set(3, (event.getEntity().getItemBySlot(EquipmentSlot.HEAD)));
                float damageAmount = ISpecialArmor.ArmorProperties.applyArmor(event.getEntity(), armorList, event.getSource(), event.getNewDamage());
                damageAmount = ISpecialArmor.ArmorProperties.applyArmor(event.getEntity(), armorList, event.getSource(), damageAmount);
                event.setNewDamage(damageAmount);
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick1(LevelTickEvent.Pre event) {
        Level world = event.getLevel();
        WorldData worldData = WorldData.get(world, false);
        if (worldData != null)
            processUpdates(world, worldData);


    }

    @SubscribeEvent
    public void onWorldTick(LevelTickEvent.Post event) {
        Level world = event.getLevel();
        WorldData worldData = WorldData.get(world, false);
        if (worldData != null) {

            if (world.isClientSide()) {
                IUCore.network.getClient().onTickEnd(worldData);
            } else {
                IUCore.network.getServer().onTickEnd(worldData);
            }


        }
    }

    @EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
    public static final class ClientEvents {

        private ClientEvents() {}

        @SubscribeEvent
        public static void onClientTick(LevelTickEvent.Pre event) {
            Level world = event.getLevel();
            if (!world.isClientSide()) {
                return;
            }

            IUCore.keyboard.sendKeyUpdate(world);
            if (Minecraft.getInstance().level != null) {
                if (IUDamageSource.current == null) {
                    IUDamageSource.initDamage(world.registryAccess());
                }
                processUpdates(world, WorldData.get(world));
            }
        }
    }
}
