package com.denfop.items.space;



import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.items.BaseEnergyItem;
import com.denfop.items.space.teleport.SpaceTeleportController;
import com.denfop.network.packet.PacketOpenPlanetaryTranslocatorScreen;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;


public class ItemPlanetaryTranslocator extends BaseEnergyItem {

    public ItemPlanetaryTranslocator(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemPlanetaryTranslocator")), 20_000_000D, ModConfig.itemDouble("planetary_translocator_transfer_limit", 8192.0D), 5);
    }

    @Override
    public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            SpaceTeleportController.ensureItemUuid(stack);
            new PacketOpenPlanetaryTranslocatorScreen(serverPlayer, stack);
            return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(stack);
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.space.tp.item.info1")));
        p_41423_.accept(Component.literal(Localization.translate("iu.space.tp.item.info2")));
        p_41423_.accept(Component.literal(Localization.translate("iu.space.tp.item.info3")));
    }


    @Override
    protected String getOrCreateDescriptionId() {
        this.nameItem = "iu.space.planetary_translocator";
        return this.nameItem;
    }
}