package com.denfop.items.upgradekit;

import com.denfop.IUCore;
import com.denfop.blocks.ISubEnum;
import com.denfop.blocks.blockitem.ItemBlockTileEntity;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.ItemMain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

public class ItemUpgradeMachinesKit<T extends Enum<T> & ISubEnum> extends ItemMain<T> {
    public static int tick = 0;
    public static int[] inform = new int[5];

    public ItemUpgradeMachinesKit(T element) {
        super(new Item.Properties(), element);
    }

    public CreativeModeTab getItemCategory() {
        return IUCore.UpgradeTab;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        if (world.isClientSide() || player == null) {
            return InteractionResult.PASS;
        }

        var kit = stack.get(DataComponentsInit.UPGRADE_KIT);
        if (kit == null
                || !(kit.input().getItem() instanceof BlockItem input)
                || !(kit.output().getItem() instanceof ItemBlockTileEntity output)) {
            return InteractionResult.PASS;
        }

        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);
        if (!state.is(input.getBlock()) || state.is(output.getBlock())) {
            return InteractionResult.PASS;
        }

        BlockState upgraded = output.getBlock().withPropertiesOf(state);
        if (!world.setBlock(pos, upgraded, Block.UPDATE_ALL)) {
            return InteractionResult.FAIL;
        }

        stack.shrink(1);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(
            @Nonnull ItemStack stack,
            @Nullable Level world,
            @Nonnull List<Component> tooltip,
            @Nonnull TooltipFlag flag
    ) {
        tooltip.add(Component.translatable("waring_kit"));


        if (stack.has(DataComponentsInit.UPGRADE_KIT)) {
            ItemStack inputStack = stack.get(DataComponentsInit.UPGRADE_KIT).input();
            tooltip.add(Component.translatable("using_kit").append(inputStack.getHoverName()));
        }

        super.appendHoverText(stack, world, tooltip, flag);
    }

    public enum Types implements ISubEnum {
        upgradepanelkitmachine(0),
        upgradepanelkitmachine1(1),
        upgradepanelkitmachine2(2),
        upgradepanelkitmachine3(3),
        upgradekitmachine4(3),
        ;

        private final String name;
        private final int ID;

        Types(final int ID) {
            this.name = this.name().toLowerCase(Locale.US);
            this.ID = ID;
        }

        public static Types getFromID(final int ID) {
            return values()[ID % values().length];
        }

        public String getName() {
            return this.name;
        }

        @Override
        public String getMainPath() {
            return "upgradekitmachine";
        }

        public int getId() {
            return this.ID;
        }
    }

}
