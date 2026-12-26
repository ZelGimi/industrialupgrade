package com.denfop.items;


import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.blocks.FluidName;
import com.denfop.network.packet.PacketRadiationUpdateValue;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class ItemRadioprotector extends ItemFluidContainer implements IProperties, IItemTab {

    public ItemRadioprotector(ResourceKey<Item> key) {
        super(key, 1000, ModConfig.itemInt("radioprotector_capacity", 1));
        IUCore.proxy.addProperties(this);

    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }


    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this));
            p_41392_.add(this.getItemStack(FluidName.fluidazurebrilliant.getInstance().get()));
        }
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (world.isClientSide()) {
            return InteractionResult.PASS;
        }
        CompoundTag data = player.getPersistentData();
        if (data.getDoubleOr("radiation", 0.0D) <= 0.0D) {
            return InteractionResult.PASS;
        }
        int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
        var handler = ItemAccess.forPlayerSlot(player, slot).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (handler == null || handler.getAmountAsInt(0) != 1000) {
            return InteractionResult.PASS;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (handler.extract(0, handler.getResource(0), 1000, transaction) != 1000) {
                return InteractionResult.PASS;
            }
            transaction.commit();
        }

        data.putDouble("radiation", 0);
        new PacketRadiationUpdateValue(player, 0);
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600));
        player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 600));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300));
        return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(player.getItemInHand(hand));
    }


    public boolean canfill(Fluid fluid) {
        return fluid == FluidName.fluidazurebrilliant.getInstance().get();
    }


    @Override
    public String[] properties() {
        return new String[]{"full"};
    }


    @Override
    public float getItemProperty(ItemStack itemStack, Level level, LivingEntity entity, int p174679, String property) {
        if (itemStack.isEmpty()) {
            return 0;
        }
        var handler = ItemAccess.forStack(itemStack).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        return handler != null && handler.getAmountAsInt(0) > 0 ? 1 : 0;
    }
}
