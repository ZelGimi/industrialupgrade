package com.denfop.items.modules;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.blocks.ISubEnum;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.ItemMain;
import com.denfop.utils.CapturedMobUtils;
import com.denfop.utils.ModUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class ItemEntityModule<T extends Enum<T> & ISubEnum> extends ItemMain<T> {
    public ItemEntityModule(T element) {
        super(new Item.Properties(), element);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (this.getElement().getId() == 1) {
            if (player.isShiftKeyDown()) {
                stack.set(DataComponentsInit.MOB, CapturedMobUtils.EMPTY);
                return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
            }
        }

        return super.use(level, player, hand);
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ModuleTab;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext level, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, display, tooltip, flag);

        if (this.getElement().getId() != 1) {
            @Nullable String nbt = stack.get(DataComponentsInit.NAME);
            if (nbt != null && !nbt.isEmpty()) {
                tooltip.accept(Component.literal(nbt));
            }
        }
    }


    @Override
    public InteractionResult interactLivingEntity(
            ItemStack stack,
            Player player,
            LivingEntity entity,
            InteractionHand hand
    ) {


        if (this.getElement().getId() == 1) {
            if (entity instanceof Player) return InteractionResult.FAIL;


            CapturedMobUtils captured = CapturedMobUtils.create(entity);
            if (captured == CapturedMobUtils.EMPTY) return InteractionResult.FAIL;
            ItemStack resultStack = ModUtils.setSize(stack, 1);
            entity.discard();
            stack.shrink(1);
            resultStack.set(DataComponentsInit.MOB, captured);
            if (!player.level().isClientSide()) {


                double dx = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;
                double dy = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;
                double dz = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;

                ItemEntity itemEntity = new ItemEntity(
                        player.level(),
                        player.getX() + dx,
                        player.getY() + dy,
                        player.getZ() + dz,
                        resultStack
                );
                itemEntity.setPickUpDelay(10);
                player.level().addFreshEntity(itemEntity);
            }
            return InteractionResult.SUCCESS;
        } else if (this.getElement().getId() == 0) {
            if (entity instanceof Player) {
                ItemStack stackCopy = stack.copy();
                CompoundTag tag = new CompoundTag();
                tag.putString("name", com.denfop.utils.ModUtils.cleanComponentString(entity.getDisplayName().getString()));
                if (!player.level().isClientSide()) {
                    stack.shrink(1);

                    double dx = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;
                    double dy = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;
                    double dz = (player.level().getRandom().nextDouble() * 0.7D) + 0.15D;

                    ItemEntity itemEntity = new ItemEntity(
                            player.level(),
                            player.getX() + dx,
                            player.getY() + dy,
                            player.getZ() + dz,
                            stackCopy
                    );
                    itemEntity.setPickUpDelay(10);
                    player.level().addFreshEntity(itemEntity);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }

        return InteractionResult.PASS;
    }


    public enum Types implements ISubEnum {
        module_player(0),
        module_mob(1),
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
            return "entitymodules";
        }

        public int getId() {
            return this.ID;
        }
    }
}
