package com.denfop.items.energy;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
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
import com.denfop.network.packet.PacketSoundPlayer;
import com.denfop.sound.EnumSound;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.*;
import net.minecraft.util.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.ArrowNockEvent;

import javax.annotation.Nonnull;
import java.util.List;

import static com.denfop.IUCore.runnableListAfterRegisterItem;

public class ItemEnergyBow extends BowItem implements EnergyItem, UpgradeItem, IProperties, IItemTab {
    static final int[] CHARGE = new int[]{1500, 750, 2000, 5000, 1000};

    static final String[] MODE = new String[]{"normal", "rapidfire", "spread", "sniper", "flame"};
    private final float type;
    private final String name;
    private final double nanoBowBoost;
    private final int tier;
    private final int transferenergy;
    private final int maxenergy;
    private String nameItem;

    public ItemEnergyBow(ResourceKey<Item> key, String name, double nanoBowBoost, int tier, int transferenergy, int maxenergy, float type) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemEnergyBow")).stacksTo(1).component(DataComponentsInit.ENERGY, 0D).component(DataComponentsInit.MODE, 0));
        this.name = name;
        this.nanoBowBoost = nanoBowBoost;
        this.tier = tier;
        this.transferenergy = transferenergy;
        this.maxenergy = maxenergy;
        this.type = type;
        if (properties().length > 0)
            IUCore.proxy.addProperties(this);
        runnableListAfterRegisterItem.add(() -> UpgradeSystem.system.addRecipe(this, EnumUpgrades.BOW.list));
    }

    public static float getArrowVelocity(int charge) {
        float f = charge / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        return Math.min(f, 1.5F);
    }


    public void inventoryTick(
            ItemStack stack,
            ServerLevel world,
            Entity entity,
            @Nullable EquipmentSlot equipmentSlot
    ) {

        if (!UpgradeSystem.system.hasInMap(stack)) {
            NeoForge.EVENT_BUS.post(new EventItemLoad(world, this, stack));
        }
    }

    public void onUseTick(Level pLevel, LivingEntity livingEntity, ItemStack stack, int i) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }

        int mode = stack.getOrDefault(DataComponentsInit.MODE, 0);

        if (mode == 1) {
            int bowEnergy = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BOWENERGY, stack) ?
                    UpgradeSystem.system.getModules(EnumInfoUpgradeModules.BOWENERGY, stack).number : 0;

            int j = getUseDuration(stack, livingEntity) - i;
            if (j >= 10 && ElectricItem.manager.canUse(stack, CHARGE[1] - CHARGE[1] * 0.1 * bowEnergy)) {
                releaseUsing(stack, livingEntity.level(), livingEntity, i);
                player.stopUsingItem();
            }
        }
    }

    public String[] properties() {
        return new String[]{"pulling", "pull", "mode"};
    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull Level world, Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int mode = stack.getOrDefault(DataComponentsInit.MODE, 0);
        if (mode < 0 || mode >= CHARGE.length) mode = 0;
        int bowenergy = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BOWENERGY, stack) ?
                UpgradeSystem.system.getModules(EnumInfoUpgradeModules.BOWENERGY, stack).number : 0;

        if (IUCore.keyboard.isChangeKeyDown(player)) {

            mode++;
            if (mode >= CHARGE.length) {
                mode = 0;
            }
            stack.set(DataComponentsInit.MODE, mode);

            if (!world.isClientSide()) {
                IUCore.proxy.messagePlayer(player, Localization.translate("info.nanobow." + MODE[mode]));
            }
        } else if (player.getAbilities().instabuild || ElectricItem.manager.canUse(
                stack,
                CHARGE[mode] - CHARGE[mode] * 0.1 * bowenergy
        )) {
            player.startUsingItem(hand);
        }

        ArrowNockEvent event = new ArrowNockEvent(player, stack, hand, world, false);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return event.getAction();
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
    }

    public ItemUseAnimation getUseAnimation(ItemStack p_40678_) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public boolean releaseUsing(
            @Nonnull ItemStack stack,
            @Nonnull Level world,
            @Nonnull LivingEntity entityLiving,
            int timeLeft
    ) {
        if (!(entityLiving instanceof Player)) {
            return super.releaseUsing(stack, world, entityLiving, timeLeft);
        }

        Player player = (Player) entityLiving;
        int mode = stack.getOrDefault(DataComponentsInit.MODE, 0);
        if (mode < 0 || mode >= CHARGE.length) return false;
        int charge = getMaxItemUseDuration(stack) - timeLeft;
        ArrowLooseEvent event = new ArrowLooseEvent(player, stack, world, charge, false);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return false;
        }

        charge = event.getCharge();
        if (mode == 3) {
            charge /= 2;
        }
        if (mode == 1) {
            charge *= 4;
        }
        float f = getArrowVelocity(charge);
        if (f < 0.1D) {
            return false;
        }

        if (!world.isClientSide()) {
            EntityAdvArrow arrow = createArrow(world, stack, player);
            arrow = this.customArrow(arrow);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f * 3.0F, 1.0F);

            if (f == 1.5F) {
                arrow.setCritArrow(true);
            }

            int bowdamage = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BOWDAMAGE, stack) ?
                    UpgradeSystem.system.getModules(EnumInfoUpgradeModules.BOWDAMAGE, stack).number : 0;
            double damage = 2.0D + type * 2.5D + 0.5D + type * 2.5D * 0.25 * bowdamage;
            int j = EnchantmentHelper.getItemEnchantmentLevel(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER), stack);
            if (j > 0) {
                damage += j * 0.5D + 0.5D;
            }
            if (mode == 0 && arrow.isCritArrow()) {
                j += 3;
            } else if (mode == 1 && arrow.isCritArrow()) {
                j++;
            } else if (mode == 3 && arrow.isCritArrow()) {
                j += 8;
            }
            if (j > 0) {
                damage += j * 0.5D + 0.5D;
            }
            if (nanoBowBoost > 0) {
                damage += nanoBowBoost * 0.5D + 0.5D;
            }

            arrow.setBaseDamage(damage);

            int k = EnchantmentHelper.getItemEnchantmentLevel(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PUNCH), stack);
            if (mode == 0 && arrow.isCritArrow()) {
                k++;
            } else if (mode == 3 && arrow.isCritArrow()) {
                k += 5;
            }
            if (k > 0) {
                arrow.setKsnockback(k);
            }
            if (EnchantmentHelper.getItemEnchantmentLevel(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FLAME), stack) > 0) {
                arrow.igniteForSeconds(100);
            }
            if (mode == 4 && arrow.isCritArrow()) {
                arrow.igniteForSeconds(2000);
            }
            arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;

            int bowenergy = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BOWENERGY, stack) ?
                    UpgradeSystem.system.getModules(EnumInfoUpgradeModules.BOWENERGY, stack).number : 0;

            double shotCost = CHARGE[mode] - CHARGE[mode] * 0.1 * bowenergy;
            if (!ElectricItem.manager.canUse(stack, shotCost)) return false;
            ElectricItem.manager.use(stack, shotCost, player);
            new PacketSoundPlayer(EnumSound.bow, player);
            if (!world.addFreshEntity(arrow)) return false;
            if (mode == 2 && arrow.isCritArrow()) {
                spawnAdditionalArrows(world, player, f, arrow);
            }
        }
        return true;
    }

    private void spawnAdditionalArrows(Level world, Player player, float f, Arrow originalArrow) {
        for (int i = 0; i < 4; i++) {
            Arrow arrow = createArrow(world, player.getItemInHand(InteractionHand.MAIN_HAND), player);
            arrow = this.customArrow(arrow);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f * 3.0F, 1.0F);
            arrow.setBaseDamage(f * 2.0F);
            arrow.setPosRaw(originalArrow.getX() + (i - 2) * 0.25D, originalArrow.getY(), originalArrow.getZ());
            arrow.setCritArrow(true);
            arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
            world.addFreshEntity(arrow);
        }
    }

    public int getMaxItemUseDuration(@Nonnull ItemStack stack) {
        switch (stack.getOrDefault(DataComponentsInit.MODE, 0)) {
            case 3:
            case 5:
                return 144000;
            case 1:
                return 18000;
        }
        return 72000;
    }

    public EntityAdvArrow customArrow(AbstractArrow arrow) {
        return (EntityAdvArrow) arrow;
    }

    @Override
    public float getItemProperty(ItemStack stack, Level world, LivingEntity entityIn, int p174679, String property) {
        if (property.equals("pulling"))
            return entityIn != null && entityIn.isUsingItem() && entityIn.getUseItem() == stack ? 1.0F : 0.0F;
        if (property.equals("mode")) {


            if (stack.getOrDefault(DataComponentsInit.SKIN, "").isEmpty())
                return -1;
            String[] mode = {"Zelen", "Demon", "Dark", "Cold", "Ender", "Ukraine", "Fire", "Snow", "Taiga", "Desert", "Emerald"};
            for (int i = 0; i < mode.length; i++)
                if (stack.getOrDefault(DataComponentsInit.SKIN, "").equals(mode[i]))
                    return i;
        }
        if (entityIn == null) {
            return 0.0F;
        } else {
            return !(entityIn.getUseItem().getItem() instanceof BowItem) ? 0.0F : (float) (stack.getUseDuration(entityIn) - entityIn.getUseItemRemainingTicks()) / 20.0F;
        }
    }

    public EntityAdvArrow createArrow(Level worldIn, ItemStack stack, LivingEntity shooter) {
        EntityAdvArrow entitytippedarrow = new EntityAdvArrow(worldIn, shooter, new ItemStack(Items.ARROW), stack);
        entitytippedarrow.setStack(stack);
        return entitytippedarrow;
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", BuiltInRegistries.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "item." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }


    @Override
    public void appendHoverText(
            @Nonnull final ItemStack stack,
            final TooltipContext world,
            TooltipDisplay display,
            @Nonnull final Consumer<Component> tooltip,
            @Nonnull final TooltipFlag flag
    ) {
        int mode = Math.clamp(stack.getOrDefault(DataComponentsInit.MODE, 0), 0, MODE.length - 1);
        tooltip.accept(Component.translatable("message.text.mode").append(": ")
                .append(Component.translatable("info.nanobow." + MODE[mode])));
        tooltip.accept(describeMode(mode));
        if (!Minecraft.getInstance().hasShiftDown()) {
            tooltip.accept(Component.translatable("press.lshift"));
        } else {
            tooltip.accept(Component.translatable("iu.changemode_key")
                    .append(KeyboardClient.changemode.getKey().getDisplayName())
                    .append(Component.translatable("iu.changemode_rcm")));
            for (int other = 0; other < MODE.length; other++) {
                if (other != mode) tooltip.accept(describeMode(other));
            }
        }

        switch (this.tier) {
            case 2:
                tooltip.accept(Component.translatable("iu.bow.maxdamage").append(String.valueOf(47)));
                break;
            case 3:
                tooltip.accept(Component.translatable("iu.bow.maxdamage").append(String.valueOf(56)));
                break;
            case 4:
                tooltip.accept(Component.translatable("iu.bow.maxdamage").append(String.valueOf(71)));
                break;
        }

        tooltip.accept(Component.literal(ModUtils.mode(stack)));
        super.appendHoverText(stack, world, display, tooltip, flag);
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

    public boolean canProvideEnergy(ItemStack stack) {
        return false;
    }

    public double getMaxEnergy(ItemStack stack) {
        return maxenergy;
    }

    public short getTierItem(ItemStack stack) {
        return (short) this.tier;
    }

    public double getTransferEnergy(ItemStack stack) {
        return transferenergy;
    }

    @Override
    public List<EnumInfoUpgradeModules> getUpgradeModules() {
        return EnumUpgrades.BOW.list;
    }


    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            ElectricItemManager.addChargeVariants(this, p_41392_);
        }
    }
    private static Component describeMode(int mode) {
        return Component.translatable("iu.bow.mode." + MODE[mode])
                .append(Component.translatable("iu.bow.mode.cost", CHARGE[mode]));
    }
}
