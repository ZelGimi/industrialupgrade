package com.denfop.items.armour;

import com.denfop.Constants;
import com.denfop.api.item.armor.HazmatLike;
import com.denfop.datagen.DamageTypes;
import com.denfop.register.Register;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Iterator;

public class ItemArmorHazmat extends ItemArmorUtility implements HazmatLike, ISpecialArmor {

    public ItemArmorHazmat(String name, ArmorType type) {
        super(Register.HAZMAT, name, "iu.", type);
        if (type.getSlot() == EquipmentSlot.FEET) {
            NeoForge.EVENT_BUS.register(this);
        }
        this.armorName = name;

    }

    public static boolean hasCompleteHazmat(LivingEntity living) {
        Iterator<EquipmentSlot> var1 =
                Arrays
                        .stream(EquipmentSlot.values())
                        .filter(slot -> slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
                        .iterator();

        EquipmentSlot slot;
        ItemStack stack;
        HazmatLike hazmat;
        do {
            if (!var1.hasNext()) {
                return true;
            }

            slot = var1.next();
            stack = living.getItemBySlot(slot);
            if (!(stack.getItem() instanceof HazmatLike)) {
                return false;
            }

            hazmat = (HazmatLike) stack.getItem();
            if (!hazmat.addsProtection(living, slot, stack)) {
                return false;
            }
        } while (!hazmat.fullyProtects(living, slot, stack));

        return true;
    }

    public static boolean hazmatAbsorbs(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.radiationObject);
    }


    @Override
    public Identifier getArmorTexture(ItemStack stack) {
        int suffix1 = this.getEquipmentSlot() == EquipmentSlot.LEGS ? 2 : 1;
        return Identifier.parse(Constants.MOD_ID + ":textures/armor/" + "hazmat" + '_' + suffix1 + ".png");
    }


    public ISpecialArmor.ArmorProperties getProperties(
            LivingEntity player,
            ItemStack armor,
            DamageSource source,
            double damage,
            int slot
    ) {
        if (this.getEquipmentSlot() == EquipmentSlot.HEAD && hazmatAbsorbs(source) && hasCompleteHazmat(player)) {
            if (source.is(DamageTypeTags.IS_FIRE)) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 1));
            }

            return new ISpecialArmor.ArmorProperties(10, 1.0, Integer.MAX_VALUE, this);
        } else {
            return this.getEquipmentSlot() == EquipmentSlot.FEET && source.is(DamageTypeTags.IS_FALL) ? new ISpecialArmor.ArmorProperties(
                    10,
                    damage < 8.0 ? 1.0 : 0.875,
                    (armor.getMaxDamage() - armor.getDamageValue() + 2) * 2 * 25, this
            ) : new ISpecialArmor.ArmorProperties(0, 0.05, (armor.getMaxDamage() - armor.getDamageValue() + 2) / 2 * 25, this);
        }
    }

    public void damageArmor(LivingEntity entity, ItemStack stack, DamageSource source, float damage, int slot) {
        if (!hazmatAbsorbs(source) || !hasCompleteHazmat(entity)) {
            int damageTotal = (int) (damage * 2);
            if (this.getEquipmentSlot() == EquipmentSlot.FEET && source.is(DamageTypeTags.IS_FALL)) {
                damageTotal = (int) ((damage + 1) / 2);
            }
            if (entity instanceof ServerPlayer)
                stack.hurtAndBreak(damageTotal, ((ServerPlayer) entity).level(), (ServerPlayer) entity, ignored -> {
                });
        }
    }

    @SubscribeEvent(
            priority = EventPriority.LOW
    )
    public void onEntityLivingFallEvent(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) event.getEntity();
            ItemStack armor = player.getItemBySlot(EquipmentSlot.FEET);
            if (armor.getItem() == this) {
                int fallDamage = (int) event.getDistance() - 3;
                if (fallDamage >= 8) {
                    return;
                }

                int armorDamage = (fallDamage + 1) / 2;
                if (armorDamage <= armor.getMaxDamage() - armor.getDamageValue() && armorDamage >= 0) {
                    armor.hurtAndBreak(armorDamage, ((ServerPlayer) player).level(), (ServerPlayer) player, ignored -> {
                    });
                    event.setCanceled(true);
                }
            }
        }

    }

    public boolean isRepairable() {
        return true;
    }

    public int getArmorDisplay(Player player, ItemStack armor, int slot) {
        return 1;
    }

    @Override
    public void inventoryTick(ItemStack p_41404_, ServerLevel p_41405_, Entity p_41406_, @Nullable EquipmentSlot slot) {
        super.inventoryTick(p_41404_, p_41405_, p_41406_, slot);
        if (slot == getEquipmentSlot() && p_41406_ instanceof Player player) {
            this.onArmorTick(p_41404_, p_41405_, player);
        }
    }

    public void onArmorTick(ItemStack stack, Level world, Player player) {
        if (!world.isClientSide() && this.getEquipmentSlot() == EquipmentSlot.HEAD) {
            if (player.isOnFire() && hasCompleteHazmat(player)) {
                if (this.isInLava(player)) {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20, 0, true, true));
                }

                player.clearFire();
            }


        }

    }

    public boolean isInLava(Player player) {
        int x = (int) Math.floor(player.getX());
        int y = (int) Math.floor(player.getY() + 0.02);
        int z = (int) Math.floor(player.getZ());
        FluidState state = player.level().getFluidState(new BlockPos(x, y, z));
        if (state.is(Fluids.LAVA)) {
            Integer level = state.getAmount();
            if (level > 8)
                level = 0;
            float height = (float) (y + 1) - level / 9F;
            return player.getY() < (double) height;
        } else {
            return false;
        }
    }

    public boolean addsProtection(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        return true;
    }


}
