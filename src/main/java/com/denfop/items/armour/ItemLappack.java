package com.denfop.items.armour;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.server.level.ServerLevel;
import com.denfop.utils.ModUtils;


import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.item.energy.EnergyItem;
import com.denfop.api.item.upgrade.EnumUpgrades;
import com.denfop.api.item.upgrade.UpgradeItem;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.item.upgrade.event.EventItemLoad;
import com.denfop.items.EnumInfoUpgradeModules;
import com.denfop.items.IProperties;
import com.denfop.utils.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.List;

public class ItemLappack extends ItemArmorEnergy implements EnergyItem, ISpecialArmor,
        UpgradeItem, IProperties {

    private final double maxCharge;

    private final double transferLimit;

    private final int tier;


    private final String name;

    public ItemLappack(
            String name,
            double MaxCharge,
            int Tier,
            double TransferLimit
    ) {
        super(name, ArmorType.CHESTPLATE, MaxCharge, TransferLimit, Tier);

        this.maxCharge = MaxCharge;
        this.transferLimit = TransferLimit;
        this.name = name;
        this.tier = Tier;

        IUCore.runnableListAfterRegisterItem.add(() -> UpgradeSystem.system.addRecipe(this, EnumUpgrades.LAPPACK.list));

    }

    public static int readToolMode(ItemStack itemstack) {
        CompoundTag state = ModUtils.nbtOrNull(itemstack);
        int toolMode = state == null ? 0 : state.getIntOr("toolMode", 0);
        if (toolMode < 0 || toolMode > 1) {
            toolMode = 0;
        }
        return toolMode;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            final ItemStack var4 = new ItemStack(this, 1);
            ElectricItem.manager.charge(var4, 2.147483647E9, Integer.MAX_VALUE, true, false);
            p_41392_.add(var4);
            p_41392_.add(new ItemStack(this, 1));
        }
    }


    @Override
    public void inventoryTick(ItemStack stack, ServerLevel worldIn, Entity p_41406_, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, worldIn, p_41406_, slot);

        if (!UpgradeSystem.system.hasInMap(stack)) {
            NeoForge.EVENT_BUS.post(new EventItemLoad(worldIn, this, stack));
        }
        if (slot == getEquipmentSlot() && p_41406_ instanceof Player player) {
            this.onArmorTick(stack, worldIn, player);
        }
    }


    public void setDamage(ItemStack stack, int damage) {
        int prev = this.getDamage(stack);


    }


    @Override
    public double getDamageAbsorptionRatio() {
        return 0.4;
    }

    @Override
    public Identifier getArmorTexture(ItemStack stack) {
        CompoundTag nbtData = ModUtils.nbt(stack);
        if (!nbtData.getStringOr("mode", "").isEmpty()) {
            return Identifier.parse(Constants.TEXTURES + ":textures/armor/" + this.name + "_" + nbtData.getStringOr("mode", "") + ".png");
        }


        return Identifier.parse(Constants.TEXTURES + ":textures/armor/" + this.name + ".png");
    }


    public ISpecialArmor.ArmorProperties getProperties(
            LivingEntity player,
            @Nonnull ItemStack armor,
            DamageSource source,
            double damage,
            int slot
    ) {
        double absorptionRatio = getBaseAbsorptionRatio() * this.getDamageAbsorptionRatio();
        int energyPerDamage = this.getEnergyPerDamage();
        int protect = (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.PROTECTION, armor) ?
                UpgradeSystem.system.getModules(EnumInfoUpgradeModules.PROTECTION, armor).number : 0);

        int damageLimit = (int) ((energyPerDamage > 0)
                ? (25.0D * ElectricItem.manager.getCharge(armor) / (energyPerDamage - energyPerDamage * protect * 0.2))
                : 0.0D);
        return new ISpecialArmor.ArmorProperties(0, absorptionRatio, damageLimit, this);
    }

    public int getEnergyPerDamage() {
        return (int) (maxCharge * 0.05);
    }


    public int getArmorDisplay(Player player, @Nonnull ItemStack armor, int slot) {
        return (int) Math.round(20.0D * getBaseAbsorptionRatio() * this.getDamageAbsorptionRatio());
    }

    public boolean isRepairable() {
        return false;
    }

    public int getItemEnchantability() {
        return 0;
    }


    public boolean canProvideEnergy(ItemStack itemStack) {
        return true;
    }

    public double getMaxEnergy(ItemStack itemStack) {
        return this.maxCharge;
    }

    public short getTierItem(ItemStack itemStack) {
        return (short) this.tier;
    }

    public double getTransferEnergy(ItemStack itemStack) {
        return this.transferLimit;
    }


    public void saveToolMode(ItemStack itemstack, Integer toolMode) {
        CompoundTag nbttagcompound = ModUtils.nbt(itemstack);
        nbttagcompound.putInt("toolMode", toolMode);
    }


    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!IUCore.keyboard.isChangeKeyDown(player)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = player.getItemInHand(hand);
        int mode = 1 - readToolMode(stack);
        saveToolMode(stack, mode);
        Component supply = Component.translatable("iu.message.text.powerSupply").withStyle(ChatFormatting.GOLD);
        if (mode == 1) {
            supply = supply.copy().append(Component.translatable("iu.message.text.enabled").withStyle(ChatFormatting.GREEN));
        } else {
            supply = supply.copy().append(Component.translatable("iu.message.text.disabled").withStyle(ChatFormatting.RED));
        }
        player.sendSystemMessage(supply);
        return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
    }


    @Override
    public void appendHoverText(ItemStack par1ItemStack, @Nullable TooltipContext p_41422_, TooltipDisplay display, Consumer<Component> par3List, TooltipFlag p_41424_) {
        super.appendHoverText(par1ItemStack, p_41422_, display, par3List, p_41424_);
        int toolMode = readToolMode(par1ItemStack);
        par3List.accept(Component.literal(Localization.translate("iu.lappack.info")));
        if (toolMode == 0) {
            par3List.accept(Component.literal(ChatFormatting.GOLD + Localization.translate("iu.message.text.powerSupply") + ": " + ChatFormatting.RED + Localization.translate(
                    "iu.message.text.disabled")));
        }
        if (toolMode == 1) {
            par3List.accept(Component.literal(ChatFormatting.GOLD + Localization.translate("iu.message.text.powerSupply") + ": " + ChatFormatting.GREEN + Localization.translate(
                    "iu.message.text.enabled")));
        }
        if (!KeyboardIU.isKeyDown(InputConstants.KEY_LSHIFT)) {
            par3List.accept(Component.literal(Localization.translate("press.lshift")));
        }
        if (KeyboardIU.isKeyDown(InputConstants.KEY_LSHIFT)) {
            par3List.accept(Component.literal(Localization.translate("iu.changemode_key") + com.denfop.utils.ModUtils.cleanComponentString(KeyboardClient.changemode.getKey().getDisplayName().getString()) + " +" +
                    " " + Localization.translate(
                    "iu.changemode_rcm1")));
        }
    }


    public void onArmorTick(ItemStack itemStack, Level world, Player player) {
        if (world.isClientSide())
            return;

        int toolMode = readToolMode(itemStack);
        if (toolMode == 1) {
            boolean ret = false;
            for (ItemStack equipped : ModUtils.getArmorItems(player)) {
                ret |= chargeFromPack(itemStack, equipped);
            }
            for (ItemStack carried : player.getInventory().getNonEquipmentItems()) {
                ret |= chargeFromPack(itemStack, carried);
            }
            boolean fireResistance = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.FIRE_PROTECTION, itemStack);
            if (fireResistance) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300));
            }
            int resistance = (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.RESISTANCE, itemStack) ?
                    UpgradeSystem.system.getModules(EnumInfoUpgradeModules.RESISTANCE, itemStack).number : 0);

            if (resistance != 0) {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, resistance));
            }
            if (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.INVISIBILITY, itemStack)) {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 300));
            }
            if (ret) {
                player.containerMenu.broadcastChanges();
            }
        }
    }


    private boolean chargeFromPack(ItemStack pack, ItemStack target) {
        if (target == pack || !(target.getItem() instanceof EnergyItem) || target.getItem() instanceof ItemLappack) {
            return false;
        }

        var manager = ElectricItem.manager;
        double available = manager.discharge(pack, Double.POSITIVE_INFINITY, Integer.MAX_VALUE, true, false, true);
        if (available <= 0) {
            return false;
        }
        double accepted = manager.charge(target, available, Integer.MAX_VALUE, true, true);
        if (accepted <= 0) {
            return false;
        }
        double sent = manager.discharge(pack, accepted, Integer.MAX_VALUE, true, false, false);
        return manager.charge(target, sent, Integer.MAX_VALUE, true, false) > 0;
    }

    @Override
    public String[] properties() {
        return new String[]{"", "Demon", "Dark", "Cold", "Ender"};
    }

    @Override
    public float getItemProperty(ItemStack stack, Level level, LivingEntity entity, int p174679, String property) {
        final CompoundTag nbt = ModUtils.nbt(stack);
        return nbt.getStringOr("mode", "").equals(property) ? 1 : 0;
    }


    @Override
    public List<EnumInfoUpgradeModules> getUpgradeModules() {
        return EnumUpgrades.LAPPACK.list;
    }
}
