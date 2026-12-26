package com.denfop.items.storage;


import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.api.storage.IMonitor;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.items.BaseEnergyItem;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.ModUtils;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

import javax.annotation.Nonnull;

public class ItemWirelessTerminal extends BaseEnergyItem implements IItemTab {
    private String nameItem;

    public ItemWirelessTerminal(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemWirelessTerminal")), ModConfig.itemDouble("wireless_terminal_energy_capacity", 1000000.0D), ModConfig.itemDouble("wireless_terminal_transfer_limit", 4096.0D), 4);


    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.translatable("iu.wireless_terminal.info"));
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
            this.nameItem = "iu." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }

    @Override
    @Nonnull
    public InteractionResult use(@Nonnull Level world, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = ModUtils.get(player, hand);

        if (ElectricItem.manager.canUse(player.getItemInHand(hand), 500)) {

            CompoundTag nbt = ModUtils.nbt(stack);
            if (world instanceof ServerLevel server && !player.isShiftKeyDown() && nbt.contains("pos") && nbt.contains("level")) {
                BlockPos pos = BlockPos.of(nbt.getLongOr("pos", 0L));
                String idLevel = nbt.getStringOr("level", "");
                if (world.dimension().toString().trim().equals(idLevel)) {
                    BlockEntity blockEntity = world.getBlockEntity(pos);
                    if (blockEntity instanceof IMonitor && blockEntity instanceof BlockEntityInventory inventory && CommonHooks.canEntityDestroy(server, pos, player)) {
                        ElectricItem.manager.use(player.getItemInHand(hand), 500, player);
                        inventory.onActivated(player, hand, Direction.NORTH, new Vec3(0, 0, 0));
                    }
                }
                return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));

            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(
            UseOnContext context
    ) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (player == null || !(world.getBlockEntity(pos) instanceof IMonitor)) {
            return InteractionResult.PASS;
        }
        if (world instanceof ServerLevel server) {
            if (!CommonHooks.canEntityDestroy(server, pos, player)) {
                return InteractionResult.PASS;
            }
            CompoundTag binding = ModUtils.nbt(context.getItemInHand());
            binding.putLong("pos", pos.asLong());
            binding.putString("level", world.dimension().toString());
        }
        return InteractionResult.SUCCESS;
    }
}
