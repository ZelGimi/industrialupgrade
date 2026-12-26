package com.denfop.items.energy;

import com.denfop.items.RepairMaterial;
import com.denfop.IUCore;
import com.denfop.config.ModConfig;
import com.denfop.items.energy.instruments.EnumTypeInstruments;
import com.denfop.utils.ExperienceUtils;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.denfop.utils.RetraceDiggingUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Set;

public class ItemIronHammer extends ItemToolIU {
    private final Set<BlockState> mineableBlocks;
    private final List<TagKey<Block>> item_tools;
    private final Set<Material> materials;

    public ItemIronHammer() {
        super(ModConfig.itemDouble("hammer_durability", 2.0D), -3.0F, BlockTags.MINEABLE_WITH_PICKAXE, new Properties()
                .tab(IUCore.EnergyTab).stacksTo(1), Tiers.IRON);
        this.materials = EnumTypeInstruments.DRILL.getMaterials();
        this.mineableBlocks = EnumTypeInstruments.DRILL.getMineableBlocks();
        this.item_tools = EnumTypeInstruments.DRILL.getListItems();
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return ToolActions.DEFAULT_SHOVEL_ACTIONS.contains(toolAction)
                || ToolActions.DEFAULT_PICKAXE_ACTIONS.contains(toolAction);
    }

    @Override
    public void appendHoverText(ItemStack pStack, @Nullable Level pLevel, List<Component> pTooltipComponents,
            TooltipFlag pIsAdvanced) {
        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
        RepairMaterial.IRON_PLATE.appendTooltip(pTooltipComponents);
        pTooltipComponents.add(Component.literal(Localization.translate("iu.hammer.info")));
    }

    @Override
    public boolean onBlockStartBreak(@Nonnull ItemStack stack, @Nonnull BlockPos pos, @Nonnull Player player) {
        Level world = player.level;
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        BlockHitResult mop = RetraceDiggingUtils.retrace(player);

        if (state.isAir()) {
            return super.onBlockStartBreak(stack, pos, player);
        }

        byte aoe = 0;
        if (player.isShiftKeyDown()) {
            if (mop.getType() != HitResult.Type.MISS) {
                return breakBlock(world, block, mop, aoe, player, pos, stack);
            }
        }

        return breakBlock(world, block, mop,(byte)(1 + aoe), player, pos, stack);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (mineableBlocks.contains(state)) {
            return true;
        }
        if (materials.contains(state.getMaterial())) {
            return true;
        }
        for (TagKey<Block> blockTagKey : this.item_tools) {
            if (state.is(blockTagKey)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCorrectToolForDrops(BlockState state) {
        for (TagKey<Block> blockTagKey : this.item_tools) {
            if (state.is(blockTagKey)) {
                return true;
            }
        }
        return super.isCorrectToolForDrops(state);
    }

    private int getExperience(
            BlockState state,
            Level world,
            BlockPos posBlock,
            int fortune,
            ItemStack stack,
            Block localBlock
    ) {
        return localBlock.getExpDrop(state, world, world.random, posBlock, fortune, 0);
    }

    public boolean breakBlock(
            Level level,
            Block block,
            BlockHitResult mop,
            byte modeItem,
            Player player,
            BlockPos pos,
            ItemStack stack
    ) {
        byte xRange = modeItem;
        byte yRange = modeItem;
        byte zRange = modeItem;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        byte digDepth = 0;

        switch (mop.getDirection()) {
            case DOWN:
            case UP:
                yRange = digDepth;
                break;
            case NORTH:
            case SOUTH:
                zRange = digDepth;
                break;
            case WEST:
            case EAST:
                xRange = digDepth;
                break;
        }

        boolean silkTouch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
        fortune = Math.min(3, fortune);

        int yOffset = yRange > 0 ? yRange - 1 : 0;
        boolean breakBlocks = false;

        if (!player.getAbilities().instabuild) {
            for (int xPos = x - xRange; xPos <= x + xRange; xPos++) {
                for (int yPos = y - yRange + yOffset; yPos <= y + yRange + yOffset; yPos++) {
                    for (int zPos = z - zRange; zPos <= z + zRange; zPos++) {
                        if (stack.getDamageValue() < stack.getMaxDamage()) {
                            BlockPos blockPos = new BlockPos(xPos, yPos, zPos);
                            BlockState state = level.getBlockState(blockPos);
                            Block localBlock = state.getBlock();

                            if (localBlock != Blocks.AIR
                                    && isCorrectToolForDrops(stack, state)
                                    && state.getDestroySpeed(level, blockPos) >= 0.0F) {
                                if (state.getDestroySpeed(level, blockPos) > 0.0F) {
                                    boolean mined = mineBlock(stack, level, state, blockPos, player);
                                    breakBlocks |= mined;
                                }

                                if (!silkTouch) {
                                    ExperienceUtils.addPlayerXP(
                                            player,
                                            getExperience(state, level, blockPos, fortune, stack, localBlock)
                                    );
                                }
                            }
                        } else {
                            break;
                        }
                    }
                }
            }
        } else {
            BlockState state = level.getBlockState(pos);
            Block localBlock = state.getBlock();

            if ((localBlock != Blocks.AIR && isCorrectToolForDrops(stack, state)
                    && state.getDestroySpeed(level, pos) >= 0.0F)
                    || (block == Blocks.INFESTED_STONE)) {
                if (state.getDestroySpeed(level, pos) >= 0.0F) {
                    breakBlocks = breakBlocks || mineBlock(stack, level, state, pos, player);
                }

                if (!silkTouch) {
                    ExperienceUtils.addPlayerXP(player, getExperience(state, level, pos, fortune, stack, localBlock));
                }
            } else {
                if (state.getDestroySpeed(level, pos) >= 0.0F) {
                    return mineBlock(stack, level, state, pos, player);
                }
            }
        }

        if (breakBlocks) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }

        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                ? this.speed
                : 1.0F;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }

        Block block = state.getBlock();
        if (state.isAir()) {
            return false;
        }

        if (block instanceof LiquidBlock || (state.getDestroySpeed(world, pos) == -1 && !player.isCreative())) {
            return false;
        }

        if (!world.isClientSide) {
            ServerLevel serverWorld = (ServerLevel) world;
            ServerPlayer serverPlayer = (ServerPlayer) player;

            if (ForgeHooks.onBlockBreakEvent(serverWorld, serverPlayer.gameMode.getGameModeForPlayer(), serverPlayer,
                    pos) == -1) {
                return false;
            }

            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (block.onDestroyedByPlayer(state, world, pos, serverPlayer, true, world.getFluidState(pos))) {
                block.destroy(world, pos, state);
                block.playerDestroy(world, serverPlayer, pos, state, blockEntity, stack);

                List<ItemEntity> items = world.getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))
                );

                serverPlayer.causeFoodExhaustion(-0.025F);

                if (ModUtils.getOre(block)) {
                    for (ItemEntity item : items) {
                        item.setPos(player.getX(), player.getY(), player.getZ());
                        item.setPickUpDelay(0);
                    }
                } else if (ModUtils.nbt(stack).getBoolean("black")) {
                    for (ItemEntity item : items) {
                        item.discard();
                    }
                }
            }
        } else {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (block.onDestroyedByPlayer(state, world, pos, player, true, world.getFluidState(pos))) {
                block.destroy(world, pos, state);
                block.playerDestroy(world, player, pos, state, blockEntity, stack);
            }
        }

        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return Tiers.IRON.getEnchantmentValue();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return RepairMaterial.IRON_PLATE.matches(ingredient);
    }
}
