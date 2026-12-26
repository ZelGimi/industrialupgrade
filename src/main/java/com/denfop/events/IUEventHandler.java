package com.denfop.events;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import com.denfop.api.item.upgrade.UpgradeItem;
import com.denfop.api.item.upgrade.UpgradeItemInform;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.pollution.PollutionManager;
import com.denfop.api.pollution.component.ChunkLevel;
import com.denfop.api.pollution.radiation.RadiationSystem;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.api.space.rovers.api.IRoversItem;
import com.denfop.api.space.upgrades.SpaceUpgradeSystem;
import com.denfop.api.space.upgrades.info.SpaceUpgradeItemInform;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.lightning_rod.IController;
import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import com.denfop.blocks.BlockNitrateMud;
import com.denfop.containermenu.ContainerMenuBags;
import com.denfop.containermenu.ContainerMenuLeadBox;
import com.denfop.items.EnumInfoUpgradeModules;
import com.denfop.items.ItemBaseCircuit;
import com.denfop.items.ItemCraftingElements;
import com.denfop.items.armour.ItemAdvJetpack;
import com.denfop.items.armour.special.EnumCapability;
import com.denfop.items.armour.special.ItemSpecialArmor;
import com.denfop.items.bags.ItemEnergyBags;
import com.denfop.items.bags.ItemLeadBox;
import com.denfop.items.modules.*;
import com.denfop.items.reactors.IRadioactiveItemType;
import com.denfop.items.resource.ItemNuclearResource;
import com.denfop.network.WorldData;
import com.denfop.network.packet.PacketColorPickerAllLoggIn;
import com.denfop.network.packet.PacketRadiationUpdateValue;
import com.denfop.utils.*;
import com.denfop.world.WorldBaseGen;
import com.google.common.collect.Lists;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static com.denfop.blockentity.lightning_rod.BlockEntityLightningRodController.controllerMap;

public class IUEventHandler {
    public static TagKey<Item> electrumTag = TagKey.create(Registries.ITEM, ResourceLocation.tryParse("forge:ingots/electrum"));
    public static TagKey<Item> coalDustTag = TagKey.create(Registries.ITEM, ResourceLocation.tryParse("forge:dusts/coal"));
    public static List<ItemEntity> entityItemList = new LinkedList<>();
    final ChatFormatting[] name = {ChatFormatting.DARK_PURPLE, ChatFormatting.YELLOW, ChatFormatting.BLUE,
            ChatFormatting.RED, ChatFormatting.GRAY, ChatFormatting.GREEN, ChatFormatting.DARK_AQUA, ChatFormatting.AQUA};
    final String[] mattertype = {"matter.name", "sun_matter.name", "aqua_matter.name", "nether_matter.name",
                "night_matter.name", "earth_matter.name", "end_matter.name", "aer_matter.name"};
    Tuple<ItemStack, BaseMachineRecipe> tupleRecipe;
    Tuple<ItemStack, BaseMachineRecipe> tupleReplicatorRecipe;

    public static boolean getUpgradeItem(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof UpgradeItem;
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        if (!(event.level instanceof ServerLevel level)) {
            return;
        }

        if (level.getGameTime() % 20 != 0) {
            return;
        }
        LevelEntityGetter<Entity> iterable = (level).getEntities();
        List<Entity> list = StreamSupport.stream(iterable.getAll().spliterator(), false).filter(entity -> entity instanceof ItemEntity)
                .toList();
        for (Entity entity : list) {
            if (!(entity instanceof ItemEntity itemEntity)) {
                continue;
            }

            ItemStack stack = itemEntity.getItem();
            if (!stack.is(Items.ROTTEN_FLESH)) {
                continue;
            }

            BlockPos belowPos = BlockPos.containing(
                    itemEntity.getX(),
                    itemEntity.getBoundingBox().minY - 0.05D,
                    itemEntity.getZ()
            );

            if (!level.getBlockState(belowPos).is(Blocks.MUD)) {
                continue;
            }

            BlockPos aboveMud = belowPos.above();

            if (itemEntity.getY() < aboveMud.getY() - 0.2D) {
                continue;
            }

            level.setBlock(
                    belowPos,
                    IUItem.nitrate_mud.getDefaultState().setValue(BlockNitrateMud.STAGE, 0),
                    Block.UPDATE_ALL
            );

            level.scheduleTick(belowPos, IUItem.nitrate_mud.getBlock(0), BlockNitrateMud.STAGE_TIME);

            stack.shrink(1);

            if (stack.isEmpty()) {
                itemEntity.discard();
            } else {
                itemEntity.setItem(stack);
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick1(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Level level = event.level;

            if (!level.isThundering() || level.isClientSide || level.getGameTime() % 20 != 0) {
                return;
            }

            if (WorldBaseGen.random.nextInt(100) < 2) {
                for (Map.Entry<BlockPos, IController> entry : controllerMap.entrySet()) {
                    IController controller = entry.getValue();

                    if (controller.isFull() && !controller.getTimer().isCanWork()) {
                        BlockPos antennaPos = controller.getBlockAntennaPos();

                        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                        if (lightning != null) {
                            lightning.moveTo(antennaPos.getX(), antennaPos.getY(), antennaPos.getZ());
                            level.addFreshEntity(lightning);
                            controller.getTimer().setCanWork(true);
                            controller.getTimer().resetTime();
                            controller.getEnergy().addEnergy(500000);
                        }
                        break;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void workCutters(PlayerInteractEvent.RightClickBlock event) {
        Level world = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();

        if (world.isClientSide) {
            return;
        }

        if (stack.getItem() == IUItem.cutter.getItem()) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof BlockEntityMultiCable) {
                BlockEntityMultiCable cable = (BlockEntityMultiCable) tile;

                ItemStack drop = cable.getPickBlock(player, null);
                if (!drop.isEmpty()) {
                    ModUtils.dropAsEntity(world, pos, drop);
                }

                cable.removeConductor();
            }
        } else if (!stack.isEmpty()) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof BlockEntityBase && player.isShiftKeyDown()) {
                ((BlockEntityBase) tile).onSneakingActivated(player, event.getHand(), event.getFace(),
                        event.getHitVec().getLocation());
            }
        }
    }

    @SubscribeEvent
    public void bagPickup(EntityItemPickupEvent event) {
        Player player = event.getEntity();
        try {
            boolean isContainerBags = !(player.containerMenu instanceof ContainerMenuBags);
            boolean isContainerBox = !(player.containerMenu instanceof ContainerMenuLeadBox);

            if (isContainerBags) {
                for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.getItem() instanceof ItemEnergyBags) {
                        if (UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BAGS, stack)) {
                            ItemEnergyBags bags = (ItemEnergyBags) stack.getItem();
                            ItemStack stack2 = event.getItem().getItem();
                            if (!event.getItem().isRemoved() && !(stack2.getItem() instanceof ItemEnergyBags)) {
                                if (bags.canInsert(player, stack, stack2)) {
                                    ItemStack stack1 = stack2.copy();
                                    stack1.setCount(Math.min(stack1.getCount(), stack1.getMaxStackSize()));
                                    bags.insert(player, stack, stack1);
                                    event.getItem().setItem(stack1);
                                    event.getItem().remove(Entity.RemovalReason.KILLED);
                                    event.setResult(Event.Result.DENY);
                                    event.setCanceled(true);
                                    return;
                                }
                            }
                        }
                    }
                }
            }

            if (isContainerBox) {
                for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.getItem() instanceof ItemLeadBox) {
                        ItemLeadBox bags = (ItemLeadBox) stack.getItem();
                        ItemStack stack2 = event.getItem().getItem();
                        if (!event.getItem().isRemoved() && !(stack2.getItem() instanceof ItemLeadBox)) {
                            if (bags.canInsert(player, stack, stack2)) {
                                ItemStack stack1 = stack2.copy();
                                stack1.setCount(Math.min(stack1.getCount(), stack1.getMaxStackSize()));
                                bags.insert(player, stack, stack1);
                                event.getItem().setItem(stack1);
                                event.getItem().remove(Entity.RemovalReason.KILLED);
                                event.setCanceled(true);
                                return;
                            }
                        }
                    }
                }
            }
        } catch (NoClassDefFoundError ignored) {
        }
    }

    @SubscribeEvent
    public void onCropGrowPre(BlockEvent.CropGrowEvent.Pre event) {
        BlockPos pos = event.getPos();
        Level world = (Level) event.getLevel();
        ChunkPos chunkPos = new ChunkPos(pos);

        final ChunkLevel pollution = PollutionManager.pollutionManager.getChunkLevelSoil(chunkPos);

        if (pollution != null) {
            int pollutionLevel = pollution.getLevelPollution().ordinal();

            if (pollutionLevel >= 4) {
                event.setResult(Event.Result.DENY);
            } else if (pollutionLevel >= 1) {
                int chance = 0;
                if (pollutionLevel == 1) {
                    chance = 25;
                } else if (pollutionLevel == 2) {
                    chance = 50;
                } else {
                    chance = 75;
                }

                if (world.random.nextInt(100) < chance) {
                    event.setResult(Event.Result.DENY);
                }
            }
        }
    }

    @SubscribeEvent
    public void onCropGrowPre1(BlockEvent.CropGrowEvent.Pre event) {
        BlockPos pos = event.getPos().below();
        Level world = (Level) event.getLevel();
        BlockState state = world.getBlockState(pos);

        if (state.getBlock() == IUItem.humus.getBlock(0)) {
            if (world.random.nextFloat() < 0.5f) {
                event.setResult(Event.Result.ALLOW);
            }
        }
    }

    @SubscribeEvent
    public void loginPlayer(PlayerEvent.PlayerLoggedInEvent event) {
        RadiationSystem.rad_system.update(event.getEntity());
        if (event.getEntity().level().isClientSide) {
            return;
        }
        new PacketColorPickerAllLoggIn();
        new PacketRadiationUpdateValue(event.getEntity(), event.getEntity().getPersistentData().getDouble("radiation"));
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            CompoundTag nbt = player.getPersistentData();
            nbt.putDouble("radiation", 0.0);
        }
    }

    private boolean isArmorFlightEnabled(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (!canFly(stack)) {
            return false;
        }

        CompoundTag armorNbt = ModUtils.nbt(stack);

        if (!armorNbt.getBoolean("jetpack")) {
            return false;
        }

        return ElectricItem.manager.canUse(stack, 1.0D);
    }

    public void setFly(Player player, boolean fly, ItemStack stack) {
        CompoundTag playerData = player.getPersistentData();

        boolean changed = false;

        boolean oldMayfly = player.getAbilities().mayfly;
        boolean oldFlying = player.getAbilities().flying;
        float oldSpeed = player.getAbilities().getFlyingSpeed();

        if (fly) {
            playerData.putBoolean("isFlyActive", true);
            playerData.putBoolean("hasFly", true);

            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                changed = true;
            }

            float targetSpeed;

            boolean edit = playerData.getBoolean("edit_fly");
            if (!edit) {
                int flyspeed = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.FLYSPEED, stack)
                        ? UpgradeSystem.system.getModules(EnumInfoUpgradeModules.FLYSPEED, stack).number
                        : 0;

                targetSpeed = (float)(0.1F + 0.05F * flyspeed);
            } else {
                targetSpeed = playerData.getFloat("fly_speed");
            }

            if (targetSpeed < 0.01F) {
                targetSpeed = 0.01F;
            }

            if (targetSpeed > 1.0F) {
                targetSpeed = 1.0F;
            }

            if (Math.abs(oldSpeed - targetSpeed) > 0.0001F) {
                player.getAbilities().setFlyingSpeed(targetSpeed);
                changed = true;
            }
        } else {
            playerData.putBoolean("isFlyActive", false);
            playerData.putBoolean("hasFly", false);

            if (!player.isCreative() && !player.isSpectator()) {
                if (player.getAbilities().flying) {
                    player.getAbilities().flying = false;
                    changed = true;
                }

                if (player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = false;
                    changed = true;
                }

                if (Math.abs(oldSpeed - 0.05F) > 0.0001F) {
                    player.getAbilities().setFlyingSpeed(0.05F);
                    changed = true;
                }

                player.fallDistance = 0.0F;
            }
        }

        if (oldMayfly != player.getAbilities().mayfly || oldFlying != player.getAbilities().flying) {
            changed = true;
        }

        if (changed && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.onUpdateAbilities();
        }
    }

    public boolean canFly(ItemStack stack) {
        return stack
                .getItem() == IUItem.spectral_chestplate.getItem() ||
                (stack.getItem() instanceof ItemSpecialArmor && (((ItemSpecialArmor) stack.getItem())
                        .getListCapability()
                        .contains(EnumCapability.FLY) || ((ItemSpecialArmor) stack.getItem()).getListCapability().contains(
                        EnumCapability.JETPACK_FLY))) || (stack
                .getItem() instanceof ItemAdvJetpack && UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.FLY,
                stack));
    }

    @SubscribeEvent
    public void FlyUpdate(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (player.level().isClientSide) {
            return;
        }

        CompoundTag playerData = player.getPersistentData();

        if (player.isCreative() || player.isSpectator()) {
            if (playerData.getBoolean("isFlyActive")) {
                playerData.putBoolean("isFlyActive", false);
                playerData.putBoolean("hasFly", false);
            }
            return;
        }

        ItemStack chest = player.getInventory().armor.get(2);

        if (isArmorFlightEnabled(chest)) {
            setFly(player, true, chest);
        } else {
            if (playerData.getBoolean("isFlyActive")) {
                setFly(player, false, chest);
            }
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.level.isClientSide) {
            ServerLevel world = (ServerLevel) event.level;
            if (world.getGameTime() % 20 != 0)
                return;
            LevelEntityGetter<Entity> iterable = (world).getEntities();
            List<Entity> list = StreamSupport.stream(iterable.getAll().spliterator(), false).filter(entity
                    -> entity instanceof ItemEntity)
                    .toList();

            for (Entity entity : list) {
                if (entity instanceof ItemEntity) {
                    ItemEntity itemEntity = (ItemEntity) entity;
                    if (itemEntity.isRemoved()) {
                        continue;
                    }
                    BlockPos pos = new BlockPos((int) itemEntity.getX(),(int) itemEntity.getY(),(int) itemEntity.getZ());

                    if (itemEntity.isInWater()) {
                        ItemEntity entityItem = (checkAndTransform(world, itemEntity));
                        if (entityItem != null) {
                            world.addFreshEntity(entityItem);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onWorldUnload(LevelEvent.Unload event) {
        WorldData.onWorldUnload((Level) event.getLevel());
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public void addInformItem(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        final int firstAdded = event.getToolTip().size();
        if (event.getItemStack().isEmpty())
            return;
        Item item = stack.getItem();

        if (item == IUItem.double_molecular.getItem()) {
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.molecular.double"));
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.molecular.install"));
        } else if (item == IUItem.quad_molecular.getItem()) {
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.molecular.quad"));
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.molecular.required"));
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.molecular.install"));
        } else if (item == IUItem.antiairpollution.getItem() || item == IUItem.antiairpollution1.getItem()
                || item == IUItem.antisoilpollution.getItem() || item == IUItem.antisoilpollution1.getItem()) {
            boolean full = item == IUItem.antiairpollution1.getItem() || item == IUItem.antisoilpollution1.getItem();
            boolean air = item == IUItem.antiairpollution.getItem() || item == IUItem.antiairpollution1.getItem();
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.pollution."
                    + (air ? "air" : "soil") + (full ? "100" : "50")));
            if (full) {
                event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.pollution.required"));
            }
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.pollution.install"));
        } else if (item == IUItem.module_infinity_water.getItem()) {
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.water.install"));
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.water.effect"));
        } else if (item == IUItem.module_separate.getItem()) {
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.separate.install"));
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.separate.effect"));
        }

        int coolingTicks = item == Items.SNOWBALL ? 2
                : item == Blocks.SNOW.asItem() ? 10
                : item == Blocks.ICE.asItem() ? 30
                : item == Blocks.PACKED_ICE.asItem() ? 90
                : item == Blocks.BLUE_ICE.asItem() ? 810 : 0;
        if (coolingTicks > 0) {
            event.getToolTip().add(Component.translatable("iu.mechanics_tooltip.cooling.value", coolingTicks / 20.0));
        }

        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        if (item == IUItem.recipe_schedule.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.receptor.info")));
        }
        if (item == IUItem.ore2.getItem(6)) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.nitrate.info")));
        }
        if (item == IUItem.connect_item.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.configure_cable.info")));
        }
        if (item == IUItem.crafting_elements.getStack(40)) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.dosimeter.info")));
            event.getToolTip().add(Component.translatable("iu.radiation.sound.key",
                    com.denfop.utils.KeyboardClient.changemode.getKey().getDisplayName(),
                    com.denfop.utils.KeyboardClient.armormode.getKey().getDisplayName()));
            event.getToolTip().add(Component.translatable(ClientTickHandler.isRadiationSoundEnabled()
                    ? "iu.radiation.sound.on" : "iu.radiation.sound.off"));
        }
        if (item instanceof com.denfop.items.ItemRadioprotector) {
            event.getToolTip().add(Component.translatable("iu.radioprotector.use"));
            event.getToolTip().add(Component.translatable("iu.radioprotector.condition"));
            event.getToolTip().add(Component.translatable("iu.radioprotector.effects"));
        }
        if (item instanceof com.denfop.items.armour.ItemArmorHazmat
                || item instanceof com.denfop.items.armour.ItemAdvArmorHazmat) {
            event.getToolTip().add(Component.translatable(item instanceof com.denfop.items.armour.ItemAdvArmorHazmat
                    ? "iu.hazmat.advanced.protection" : "iu.hazmat.protection"));
            event.getToolTip().add(Component.translatable("iu.hazmat.hud"));
            event.getToolTip().add(Component.translatable("iu.radiation.sound.key",
                    com.denfop.utils.KeyboardClient.changemode.getKey().getDisplayName(),
                    com.denfop.utils.KeyboardClient.armormode.getKey().getDisplayName()));
            event.getToolTip().add(Component.translatable(ClientTickHandler.isRadiationSoundEnabled()
                    ? "iu.radiation.sound.on" : "iu.radiation.sound.off"));
        }
        if (item instanceof com.denfop.items.armour.ItemArmorVolcanoHazmat) {
            event.getToolTip().add(Component.translatable("iu.volcano.suit.protection"));
            event.getToolTip().add(Component.translatable("iu.volcano.suit.fire"));
        }
        if (item instanceof com.denfop.items.energy.ItemToolWrench) {
            event.getToolTip().add(Component.translatable("iu.wrench.info"));
            event.getToolTip().add(Component.translatable("iu.wrench.rotate",
                    com.denfop.utils.KeyboardClient.changemode.getKey().getDisplayName()));
        }
        if (item == IUItem.crafting_elements.getStack(143)) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.schedule_reactor.info")));
        }
        if (item == IUItem.veinsencor.getStack(0)) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.scanner_info")));
        }
        if (item == IUItem.efReader.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.ef_meter.info")));
        }
        if (item == IUItem.facadeItem.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.facade_item.info")));
        }
        if (item == IUItem.reactorData.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.reactor_data.info")));
        }
        Player player = (Player) event.getEntity();

        if (item == IUItem.charged_redstone.getItem()) {
            event.getToolTip().add(Component.literal(Localization.translate("charged_redstone.info")));
        }

        if (stack.getItem() instanceof BlockItem) {
            BlockItem blockItem = (BlockItem) stack.getItem();
            BlockState state = blockItem.getBlock().defaultBlockState();
            List<Component> list = ModUtils.getInformationFromOre(state);
            if (!list.isEmpty()) {
                event.getToolTip().add(Component.literal(Localization.translate("veins_ores.info1")));
                event.getToolTip().add(Component.literal(Localization.translate("veins_ores.info")));
                event.getToolTip().addAll(list);
            }
        }

        if (item instanceof IRadioactiveItemType || item instanceof ItemNuclearResource) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.radiation.warning")));
            event.getToolTip().add(Component.literal(Localization.translate("iu.radioprotector.info")));
        }

        double pelletCoefficient = BlockEntityPalletGenerator.getPelletCoefficient(stack);
        if (pelletCoefficient > 0) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.pellets.info") + pelletCoefficient));
            event.getToolTip().add(Component.translatable("iu.pellets.cost.one",
                    BlockEntityPalletGenerator.formatRadiation(BlockEntityPalletGenerator.radiationPerCycle(pelletCoefficient))));
            event.getToolTip().add(Component.translatable("iu.pellets.cost.six",
                    BlockEntityPalletGenerator.formatRadiation(BlockEntityPalletGenerator.radiationPerCycle(
                            BlockEntityPalletGenerator.combinedCoefficient(pelletCoefficient, 6)))));
            event.getToolTip().add(Component.translatable("iu.pellets.not_consumed"));
        }

        if (item.equals(IUItem.module_quickly.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.info.module.speed")));
        }
        if (item.equals(IUItem.module_stack.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.info.module.stack")));
        }
        if (item.equals(IUItem.module_storage.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.info.module.sorting")));
        }

        if (item instanceof ItemCraftingElements<?> && ((ItemCraftingElements<?>) item).getElement().getId() >= 206
                && ((ItemCraftingElements<?>) item).getElement().getId() <= 216) {
            int meta = ((ItemCraftingElements<?>) item).getElement().getId() - 205;
            event.getToolTip().add(Component.literal(Localization.translate("iu.limiter.info9") + EnergyNetGlobal.instance
                    .getPowerFromTier(meta) + " EF"));
        }

        if ((item instanceof ItemBaseCircuit<?> && (((ItemBaseCircuit<?>) item).getElement().getId() == 9 || ((ItemBaseCircuit<
                ?>) item).getElement().getId() == 10 || ((ItemBaseCircuit<?>) item).getElement().getId() == 11
                || ((ItemBaseCircuit<?>) item).getElement().getId() == 21)) ||
                (item instanceof ItemCraftingElements<?> && (((ItemCraftingElements<?>) item).getElement().getId() == 272
                || ((ItemCraftingElements<?>) item).getElement().getId() == 273))) {
            final CompoundTag nbt = ModUtils.nbt(stack);
            final int level = nbt.getInt("level");
            if (level != 0) {
                event.getToolTip().add(Component.literal(Localization.translate("circuit.level") + " " + level));
            }
        }

        if (item instanceof ItemAdditionModule<?> && ((ItemAdditionModule<?>) item).getElement().getId() == 9) {
            event.getToolTip().add(Component.literal(Localization.translate("module.wireless")));
        }

        if (item.equals(IUItem.upgrade_speed_creation.getItem()) || item.equals(IUItem.autoheater.getItem())
                ||
                (item instanceof ItemCoolingUpgrade<?>) || item.equals(IUItem.module_quickly.getItem()) ||
                item.equals(IUItem.module_stack.getItem()) || item.equals(IUItem.module_storage.getItem())
                ||
                (item instanceof ItemAdditionModule<?> && (((ItemAdditionModule<?>) item).getElement().getId() == 4
                || ((ItemAdditionModule<?>) item).getElement().getId() == 10))) {
            event.getToolTip().add(Component.literal(Localization.translate("module.wireless")));
        }

        if (item instanceof ItemEntityModule<?>) {
            CapturedMobUtils capturedMobUtils = CapturedMobUtils.create(stack);
            if (capturedMobUtils != null) {
                Entity entity = capturedMobUtils.getEntity(player.level(), true);
                event.getToolTip().add(entity.getName());
            }
        }

        if (ListInformationUtils.mechanism_info != null && !ListInformationUtils.mechanism_info.isEmpty())
            if (item.equals(IUItem.module_quickly.getItem()) || item.equals(IUItem.module_stack.getItem())
                    || item.equals(IUItem.module_storage.getItem())) {
                event.getToolTip().add(Component.literal(Localization.translate("using_kit")));
                if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                    event.getToolTip().add(Component.literal(ListInformationUtils.mechanism_info.get(ListInformationUtils
                            .index)));
                } else {
                    for (String name : ListInformationUtils.mechanism_info) {
                        event.getToolTip().add(Component.literal(name));
                    }
                }
            }

        if (item instanceof ItemCoolingUpgrade<?>) {
            event.getToolTip().add(Component.literal(Localization.translate("using_kit")));
            final List<String> list = ListInformationUtils.integerListMap.get(((ItemCoolingUpgrade<?>) item).getElement()
                    .getId());
            if (list != null)
                if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                    event.getToolTip().add(Component.literal(list.get(ListInformationUtils.index % list.size())));
                } else {
                    for (String name : list) {
                        event.getToolTip().add(Component.literal(name));
                    }
                }
        }

        if (item.equals(IUItem.autoheater.getItem()) && ListInformationUtils.mechanism_info2.size() > 0) {
            event.getToolTip().add(Component.literal(Localization.translate("using_kit")));
            if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                event.getToolTip().add(Component.literal(ListInformationUtils.mechanism_info2.get(ListInformationUtils.index2)));
            } else {
                for (String name : ListInformationUtils.mechanism_info2) {
                    event.getToolTip().add(Component.literal(name));
                }
            }
        }

        if (item.equals(IUItem.upgrade_speed_creation.getItem())) {
            ListInformationUtils.initProductivityMachines();
            if (!ListInformationUtils.mechanism_info1.isEmpty()) {
            event.getToolTip().add(Component.literal(Localization.translate("using_kit")));
            if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                event.getToolTip().add(new ArrayList<>(ListInformationUtils.mechanism_info1.values()).get(
                        Math.floorMod(ListInformationUtils.index1, ListInformationUtils.mechanism_info1.size())));
                event.getToolTip().add(Component.literal(Localization.translate("iu.productivity.compatible.shift")));
                } else {
                for (Component name : ListInformationUtils.mechanism_info1.values()) {
                    event.getToolTip().add(name);
                    }
                }
            }
        }

        if (stack.getItem().equals(IUItem.analyzermodule.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.analyzermodule")));
        }

        if (stack.getItem().equals(IUItem.quarrymodule.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.quarrymodule")));
        }

        if (stack.getItem().equals(IUItem.expmodule.getItem())) {
            event.getToolTip().add(Component.literal(Localization.translate("iu.expierence_module.info")));
        }

        if (stack.getItem() instanceof ItemEntityModule) {
            int meta = ((ItemEntityModule<?>) stack.getItem()).getElement().getId();
            if (meta == 0) {
                event.getToolTip().add(Component.literal(Localization.translate("iu.entitymodule")));
            }
            if (meta == 1) {
                event.getToolTip().add(Component.literal(Localization.translate("iu.entitymodule1")));
            }
        }

        if (stack.getItem() instanceof ItemBaseModules<?>) {
            EnumModule module = EnumModule.getFromID(((ItemBaseModules<?>) stack.getItem()).getElement().getId());
            if (module.type.equals(EnumBaseType.PHASE)) {
                event.getToolTip().add(Component.literal(Localization.translate("iu.phasemodule")));
            }
            if (module.type.equals(EnumBaseType.MOON_LINSE)) {
                event.getToolTip().add(Component.literal(Localization.translate("iu.moonlinse")));
            }
        }

        if (getUpgradeItem(stack) && UpgradeSystem.system.hasInMap(stack)) {
            final List<UpgradeItemInform> lst = UpgradeSystem.system.getInformation(stack);
            final int col = UpgradeSystem.system.getRemaining(stack);
            if (!lst.isEmpty()) {
                for (UpgradeItemInform upgrade : lst) {
                    event.getToolTip().add(Component.literal(upgrade.getName()));
                }
            }
            if (col != 0) {
                event.getToolTip().add(Component.literal(Localization.translate("free_slot") + col + Localization.translate("free_slot1")));
                if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                    event.getToolTip().add(Component.literal(Localization.translate("iu.can_upgrade_item")));
                    UpgradeItem upgradeItem = (UpgradeItem) stack.getItem();
                    final List<String> list = UpgradeSystem.system.getAvailableUpgrade(upgradeItem, stack);
                    list.forEach(s -> event.getToolTip().add(Component.literal(s)));
                }
            } else {
                event.getToolTip().add(Component.literal(Localization.translate("not_free_slot")));
            }
        }

        if (stack.getItem() instanceof IRoversItem && SpaceUpgradeSystem.system.hasInMap(stack)) {
            final List<SpaceUpgradeItemInform> lst = SpaceUpgradeSystem.system.getInformation(stack);
            final int col = SpaceUpgradeSystem.system.getRemaining(stack);
            if (!lst.isEmpty()) {
                for (SpaceUpgradeItemInform upgrade : lst) {
                    event.getToolTip().add(Component.literal(upgrade.getName()));
                }
            }
            if (col != 0) {
                event.getToolTip().add(Component.literal(Localization.translate("free_slot") + col + Localization.translate("free_slot1")));
                if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                    event.getToolTip().add(Component.literal(Localization.translate("iu.can_upgrade_item")));
                    IRoversItem iUpgradeItem = (IRoversItem) stack.getItem();
                    final List<String> list = SpaceUpgradeSystem.system.getAvailableUpgrade(iUpgradeItem, stack);
                    list.forEach(s -> event.getToolTip().add(Component.literal(s)));
                }
            } else {
                event.getToolTip().add(Component.literal(Localization.translate("not_free_slot")));
            }
        }
        ElectricItemTooltipHandler.moveArmorTooltipBeforeAttributes(stack, event.getToolTip(), firstAdded);
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public void addInfo(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        final int firstAdded = event.getToolTip().size();
        if (IUItem.machineRecipe == null)
            IUItem.machineRecipe = Recipes.recipes.getRecipeStack("converter");
        if (IUItem.fluidMatterRecipe == null)
            IUItem.fluidMatterRecipe = Recipes.recipes.getRecipeStack("replicator");
        try {
            if (tupleRecipe == null) {
                for (Map.Entry<ItemStack, BaseMachineRecipe> entry : IUItem.machineRecipe) {
                    if (entry.getKey().is(stack.getItem())) {
                        tupleRecipe = new Tuple<>(stack, entry.getValue());
                        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                        }
                        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            event.getToolTip().add(Component.nullToEmpty(Localization.translate("clonning")));

                            final RecipeOutput output1 = entry.getValue().output;
                            for (int i = 0; i < this.name.length; i++) {
                                if (output1.metadata.getDouble(("quantitysolid_" + i)) != 0) {
                                    event
                                            .getToolTip()
                                            .add(Component.nullToEmpty(name[i] + Localization.translate(mattertype[i])
                                            + ": " + output1.metadata.getDouble(
                                                    ("quantitysolid_" + i)) + Localization.translate("matternumber")));
                                }
                            }
                        }
                        break;
                    }
                }
                if (tupleRecipe == null) {
                    tupleRecipe = new Tuple<>(stack, null);
                }
            } else {
                if (tupleRecipe.getA().is(stack.getItem())) {
                    if (tupleRecipe.getB() != null) {
                        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                        }
                        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            event.getToolTip().add(Component.nullToEmpty(Localization.translate("clonning")));

                            final RecipeOutput output1 = tupleRecipe.getB().output;
                            for (int i = 0; i < this.name.length; i++) {
                                if (output1.metadata.getDouble(("quantitysolid_" + i)) != 0) {
                                    event
                                            .getToolTip()
                                            .add(Component.nullToEmpty(name[i] + Localization.translate(mattertype[i])
                                            + ": " + output1.metadata.getDouble(
                                                    ("quantitysolid_" + i)) + Localization.translate("matternumber")));
                                }
                            }
                        }
                    }
                } else {
                    boolean find = false;
                    for (Map.Entry<ItemStack, BaseMachineRecipe> entry : IUItem.machineRecipe) {
                        if (entry.getKey().is(stack.getItem())) {
                            tupleRecipe = new Tuple<>(stack, entry.getValue());
                            find = true;
                            if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                                event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                            }
                            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                                event.getToolTip().add(Component.nullToEmpty(Localization.translate("clonning")));

                                final RecipeOutput output1 = entry.getValue().output;
                                for (int i = 0; i < this.name.length; i++) {
                                    if (output1.metadata.getDouble(("quantitysolid_" + i)) != 0) {
                                        event
                                                .getToolTip()
                                                .add(Component.nullToEmpty(name[i] + Localization.translate(mattertype[i])
                                                + ": " + output1.metadata.getDouble(
                                                        ("quantitysolid_" + i)) + Localization.translate("matternumber")));
                                    }
                                }
                            }
                            break;
                        }
                    }
                    if (!find) {
                        tupleRecipe = new Tuple<>(stack, null);
                    }
                }
            }
            if (tupleReplicatorRecipe == null) {
                for (Map.Entry<ItemStack, BaseMachineRecipe> entry : IUItem.fluidMatterRecipe) {
                    if (entry.getKey().is(stack.getItem())) {
                        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            if (!event.getToolTip().contains(Component.nullToEmpty(Localization.translate("press.lshift")))) {
                                event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                            }
                        }
                        tupleReplicatorRecipe = new Tuple<>(stack, entry.getValue());
                        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            final RecipeOutput output1 = entry.getValue().output;
                            final double matter = output1.metadata.getDouble("matter");
                            String usingMatter = ModUtils.getStringBukket(matter) + Localization.translate(Constants.ABBREVIATION
                                    +
                                    ".generic.text.bucketUnit");
                            event
                                    .getToolTip()
                                    .add(Component.nullToEmpty(Localization.translate(Constants.ABBREVIATION
                                    + ".replicator_using_matter") + ChatFormatting.DARK_PURPLE + usingMatter));
                        }
                        break;
                    }
                }
                if (tupleReplicatorRecipe == null) {
                    tupleReplicatorRecipe = new Tuple<>(stack, null);
                }
            } else {
                if (tupleReplicatorRecipe.getA().is(stack.getItem())) {
                    if (tupleReplicatorRecipe.getB() != null) {
                        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            if (!event.getToolTip().contains(Component.nullToEmpty(Localization.translate("press.lshift")))) {
                                event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                            }
                        }
                        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                            final RecipeOutput output1 = tupleReplicatorRecipe.getB().output;
                            final double matter = output1.metadata.getDouble("matter");
                            String usingMatter = ModUtils.getStringBukket(matter) + Localization.translate(Constants.ABBREVIATION
                                    +
                                    ".generic.text.bucketUnit");
                            event
                                    .getToolTip()
                                    .add(Component.nullToEmpty(Localization.translate(Constants.ABBREVIATION
                                    + ".replicator_using_matter") + ChatFormatting.DARK_PURPLE + usingMatter));
                        }
                    }
                } else {
                    tupleReplicatorRecipe = null;
                    for (Map.Entry<ItemStack, BaseMachineRecipe> entry : IUItem.fluidMatterRecipe) {
                        if (entry.getKey().is(stack.getItem())) {
                            if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                                if (!event.getToolTip().contains(Component.nullToEmpty(Localization.translate("press.lshift")))) {
                                    event.getToolTip().add(Component.nullToEmpty(Localization.translate("press.lshift")));
                                }
                            }
                            tupleReplicatorRecipe = new Tuple<>(stack, entry.getValue());
                            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                                final RecipeOutput output1 = entry.getValue().output;
                                final double matter = output1.metadata.getDouble("matter");
                                String usingMatter = ModUtils.getStringBukket(matter) + Localization.translate(Constants
                                        .ABBREVIATION +
                                        ".generic.text.bucketUnit");
                                event
                                        .getToolTip()
                                        .add(Component.nullToEmpty(Localization.translate(Constants.ABBREVIATION
                                        + ".replicator_using_matter") + ChatFormatting.DARK_PURPLE + usingMatter));
                            }
                            break;
                        }
                    }
                    if (tupleReplicatorRecipe == null) {
                        tupleReplicatorRecipe = new Tuple<>(stack, null);
                    }
                }
            }
        } catch (Exception e) {
        }
        ;
        ElectricItemTooltipHandler.moveArmorTooltipBeforeAttributes(stack, event.getToolTip(), firstAdded);
    }

    private ItemEntity checkAndTransform(ServerLevel world, ItemEntity entityItem) {
        LevelEntityGetter<Entity> list1 = world.getEntities();
        List<ItemEntity> nearbyItems = Lists.newArrayList();
        list1.get(new AABB(entityItem.getX() - 1, entityItem.getY() - 1, entityItem.getZ() - 1,
                entityItem.getX() + 1, entityItem.getY() + 1, entityItem.getZ() + 1
        ),(p_151522_) -> {
            if (p_151522_ instanceof ItemEntity) {
                nearbyItems.add((ItemEntity) p_151522_);
            }
        });
        int redstoneNeeded = 4;
        int poloniumNeeded = 1;
        int electrumNeeded = 1;

        List<ItemEntity> redstoneItems = new LinkedList<>();
        List<ItemEntity> poloniumItems = new LinkedList<>();
        List<ItemEntity> electrumItems = new LinkedList<>();

        for (ItemEntity item : nearbyItems) {
            if (item.isRemoved()) {
                continue;
            }
            ItemStack stack = item.getItem();

            if (stack.getItem() == Items.REDSTONE && redstoneNeeded > 0) {
                redstoneItems.add(item);
                redstoneNeeded -= stack.getCount();
            } else if (stack.is(IUItem.iudust.getStack(55)) && poloniumNeeded > 0) {
                poloniumItems.add(item);
                poloniumNeeded -= stack.getCount();
            } else if (stack.is(electrumTag) && electrumNeeded > 0) {
                electrumItems.add(item);
                electrumNeeded -= stack.getCount();
            }
        }

        if (redstoneNeeded <= 0 && poloniumNeeded <= 0 && electrumNeeded <= 0) {
            int remainingRedstone = 4;
            for (ItemEntity item : redstoneItems) {
                ItemStack stack = item.getItem();
                if (stack.getCount() <= remainingRedstone) {
                    remainingRedstone -= stack.getCount();
                    item.setRemoved(Entity.RemovalReason.KILLED);
                } else {
                    stack.shrink(remainingRedstone);
                    break;
                }
            }

            int remainingPolonium = 1;
            for (ItemEntity item : poloniumItems) {
                ItemStack stack = item.getItem();
                if (stack.getCount() <= remainingPolonium) {
                    remainingPolonium -= stack.getCount();
                    item.setRemoved(Entity.RemovalReason.KILLED);
                } else {
                    stack.shrink(remainingPolonium);
                    break;
                }
            }

            int remainingElectrum = 1;
            for (ItemEntity item : electrumItems) {
                ItemStack stack = item.getItem();
                if (stack.getCount() <= remainingElectrum) {
                    remainingElectrum -= stack.getCount();
                    item.setRemoved(Entity.RemovalReason.KILLED);
                } else {
                    stack.shrink(remainingElectrum);
                    break;
                }
            }

            ItemStack chargedRedstone = new ItemStack(IUItem.charged_redstone.getItem());
            return new ItemEntity(world, entityItem.getX(), entityItem.getY(), entityItem.getZ(), chargedRedstone);
        }

        return null;
    }
}
