package com.denfop.items.energy;

import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.client.Minecraft;

import com.denfop.IUCore;
import com.denfop.api.item.energy.EnergyItem;
import com.denfop.api.item.upgrade.EnumUpgrades;
import com.denfop.api.item.upgrade.UpgradeItem;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.item.upgrade.event.EventItemLoad;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.EnumInfoUpgradeModules;
import com.denfop.items.IProperties;
import com.denfop.items.armour.special.ItemSpecialArmor;
import com.denfop.network.packet.PacketSoundPlayer;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.*;
import net.minecraft.util.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import static com.denfop.IUCore.runnableListAfterRegisterItem;

public class ItemKatana extends Item implements EnergyItem, UpgradeItem, IProperties, IItemTab {
    public final int maxCharge;
    public final int transferLimit;
    public final int tier;
    public int damage1;
    private int soundTicker;
    private String nameItem;

    public ItemKatana() {
        super(IUTiers.properties("energy_tools/katana", "iu.katana").durability(ToolMaterial.DIAMOND.durability()).component(DataComponentsInit.ENERGY, 0D).component(DataComponentsInit.ACTIVE, false).component(DataComponentsInit.MODE, 0).component(DataComponentsInit.SKIN, "").component(DataComponents.TOOL, IUTiers.saberTool()));
        this.soundTicker = 0;
        this.maxCharge = 500000;
        this.transferLimit = 5000;
        this.tier = 4;
        this.damage1 = 13;
        IUCore.proxy.addProperties(this);
        runnableListAfterRegisterItem.add(() -> UpgradeSystem.system.addRecipe(this, EnumUpgrades.SABERS.list));
    }

    public boolean isBarVisible(final ItemStack stack) {
        return true;
    }

    public int getBarColor(ItemStack stack) {
        return ModUtils.convertRGBcolorToInt(33, 91, 199);
    }

    public int getBarWidth(ItemStack stack) {

        return 13 - (int) (13.0F * Math.min(
                Math.max(
                        1 - ElectricItem.manager.getCharge(stack) / ElectricItem.manager.getMaxCharge(stack),
                        0.0
                ),
                1.0
        ));
    }

    public String[] properties() {
        return new String[]{"type"};
    }

    @Override
    public float getItemProperty(ItemStack stack, Level world, LivingEntity entityIn, int p174679, String property) {

        switch (stack.getOrDefault(DataComponentsInit.SKIN, "")) {
            case "":
                return 0;
            case "yellow":
                return 0.25f;
            case "green":
                return 0.5f;
            case "pink":
                return 0.75f;
        }
        return 0;
    }

    public boolean drainSaber(ItemStack itemStack, double amount) {
        int saberenergy = (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.SABERENERGY, itemStack) ?
                UpgradeSystem.system.getModules(EnumInfoUpgradeModules.SABERENERGY, itemStack).number : 0);


        return ElectricItem.manager.use(itemStack, amount - amount * 0.15 * saberenergy, null);
    }

    @Override
    public double getMaxEnergy(ItemStack itemStack) {
        return this.maxCharge;
    }


    @Override
    public boolean canProvideEnergy(ItemStack itemStack) {
        return true;
    }


    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {

        int saberdamage = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.SABER_DAMAGE, stack) ?
                UpgradeSystem.system.getModules(EnumInfoUpgradeModules.SABER_DAMAGE, stack).number : 0;
        int dmg = (int) (damage1 + damage1 * 0.15 * saberdamage);


        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, 2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, dmg, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);

        return builder.build();

    }

    @Override
    public void hurtEnemy(@Nonnull ItemStack stack, @Nonnull LivingEntity target, @Nonnull LivingEntity source) {
        if (!target.level().isClientSide()) {
            if (!drainSaber(stack, 400.0D)) {
                return;
            }

            int vampires = (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.VAMPIRES, stack) ?
                    UpgradeSystem.system.getModules(EnumInfoUpgradeModules.VAMPIRES, stack).number : 0);
            boolean wither = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.WITHER, stack);
            boolean poison = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.POISON, stack);

            if (vampires > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, vampires));
            }
            if (wither) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60));
            }
            if (poison) {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 60));
            }
            if (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.HUNGRY, stack)) {
                target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60));
            }

            if (source instanceof ServerPlayer player) {
                new PacketSoundPlayer("katana", player);
                boolean iaidoActive = stack.getOrDefault(DataComponentsInit.ACTIVE, false);

                if (iaidoActive) {
                    player.getCooldowns().addCooldown(stack, 60);
                }
            }

            if (!(source instanceof ServerPlayer) || !(target instanceof Player) ||
                    ((ServerPlayer) source).canHarmPlayer((Player) target)) {

                Iterator<EquipmentSlot> armorSlots = Arrays
                        .stream(EquipmentSlot.values())
                        .filter(slot -> slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)
                        .iterator();

                while (armorSlots.hasNext()) {
                    EquipmentSlot slot = armorSlots.next();
                    if (!ElectricItem.manager.canUse(stack, 2000.0D)) {
                        break;
                    }

                    ItemStack armor = target.getItemBySlot(slot);
                    if (!armor.isEmpty()) {
                        double amount = 0.0D;
                        if (armor.getItem() instanceof ItemSpecialArmor specialArmor) {
                            amount = specialArmor.getArmor().getDamageEnergy();
                        }

                        if (amount > 0.0D) {
                            ElectricItem.manager.discharge(armor, amount, this.tier, true, false, false);
                            if (!ElectricItem.manager.canUse(armor, 1.0D)) {
                                target.setItemSlot(slot, ItemStack.EMPTY);
                            }

                            drainSaber(stack, 2000.0D);
                        }
                    }
                }
            }
        }

        if (source instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
    }

    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(itemStack, world, entity, slot);
        CompoundTag nbt = ModUtils.nbt(itemStack);

        if (!UpgradeSystem.system.hasInMap(itemStack)) {
            NeoForge.EVENT_BUS.post(new EventItemLoad(world, this, itemStack));
        }
        if (entity instanceof Player player && !world.isClientSide()) {
            ItemCooldowns cooldownTracker = player.getCooldowns();
            nbt.putBoolean("cooldown", cooldownTracker.isOnCooldown(itemStack));
        }

    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull Level world, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!IUCore.keyboard.isChangeKeyDown(player)) {
            switch (stack.getOrDefault(DataComponentsInit.SKIN, "")) {
                case "":
                    stack.set(DataComponentsInit.SKIN, "yellow");
                    break;
                case "yellow":
                    stack.set(DataComponentsInit.SKIN, "green");
                    break;
                case "green":
                    stack.set(DataComponentsInit.SKIN, "pink");
                    break;
                case "pink":
                    stack.set(DataComponentsInit.SKIN, "");
                    break;
            }
        } else {
            stack.set(DataComponentsInit.ACTIVE, !stack.getOrDefault(DataComponentsInit.ACTIVE, false));
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
    }

    @Override
    public short getTierItem(ItemStack itemStack) {

        return (short) this.tier;
    }

    protected void removeAudioSource() {


    }

    @Override
    public List<EnumInfoUpgradeModules> getUpgradeModules() {
        return EnumUpgrades.SABERS.list;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack p_336002_, BlockState pBlock) {
        return pBlock.is(Blocks.COBWEB);
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility itemAbility) {
        return itemAbility == ItemAbilities.SWORD_SWEEP;
    }


    @Override
    public double getTransferEnergy(ItemStack itemStack) {

        return this.transferLimit;
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        this.removeAudioSource();
        return super.onDroppedByPlayer(item, player);
    }


    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext worldIn,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flagIn
    ) {
        if (!Minecraft.getInstance().hasShiftDown()) {
            tooltip.accept(Component.translatable("press.lshift"));
        } else {
            tooltip.accept(Component.translatable("iu.changemode_key").append(Component.translatable(Localization.translate(
                    "iu.changemode_rcm1"))));
            tooltip.accept(Component.translatable("iu.changemode_key")
                    .append(KeyboardClient.changemode.getKey().getDisplayName())
                    .append(Component.translatable("iu.changemode_rcm")));
        }

        super.appendHoverText(stack, worldIn, display, tooltip, flagIn);
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            ElectricItemManager.addChargeVariants(this, p_41392_);
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }
}
