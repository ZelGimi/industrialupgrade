package com.denfop.api.machinehud;

import com.denfop.api.guidebook.*;
import com.denfop.api.primitive.PrimitiveOverlayProgress;
import com.denfop.api.recipe.*;
import com.denfop.blockentity.base.*;
import com.denfop.blockentity.mechanism.*;
import com.denfop.blockentity.collision.BlockEntityCollisionProxy;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockElement;
import com.denfop.componets.*;
import com.denfop.items.book.*;
import com.denfop.network.packet.*;
import com.denfop.recipe.IInputItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.*;

public final class MachineHudData {
    private static final Map<ServerPlayer, Integer> lastRead = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> lastOpen = new WeakHashMap<>();

    private MachineHudData() {}

    public static BlockEntityBase resolve(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        BlockEntity tile = level.getBlockEntity(pos);
        if (tile instanceof BlockEntityCollisionProxy proxy) {
            BlockPos master = proxy.getMasterPos();
            if (master == null || !level.hasChunkAt(master)) return null;
            tile = level.getBlockEntity(master);
        }
        if (tile instanceof BlockEntityMultiBlockElement part
                && part.getMain() instanceof BlockEntityBase main
                && !part.hasOwnInventory()
                && !main.isRemoved()
                && level.hasChunkAt(main.getBlockPos())) tile = main;
        return tile instanceof BlockEntityBase base && !base.isRemoved() ? base : null;
    }

    public static ItemStack icon(BlockEntityBase base) {
        ItemStack stack = base.getPickBlock(null, null);
        return stack == null || stack.isEmpty()
                ? new ItemStack(base.getBlockState().getBlock())
                : stack;
    }

    public static boolean isPrimitive(BlockEntityBase base) {
        return base instanceof BlockEntityAnvil
                || base instanceof BlockEntityStrongAnvil
                || base instanceof BlockEntityCompressor
                || base instanceof BlockEntityMacerator
                || base instanceof BlockEntityRollingMachine
                || base instanceof BlockEntitySqueezer
                || base instanceof BlockEntityDryer
                || base instanceof BlockEntityPrimalLaserPolisher
                || base instanceof BlockEntityPrimalWireInsulator
                || base instanceof BlockEntityPrimalElectronicsAssembler
                || base instanceof BlockEntityPrimalProgrammingTable
                || base instanceof BlockEntityPrimalSolderingMechanism
                || base instanceof BlockEntityPrimalPump
                || base instanceof BlockEntityMiniSmeltery
                || base instanceof BlockEntityRefractoryFurnace
                || base instanceof BlockEntityPrimalFluidHeater
                || base instanceof BlockEntityPrimalFluidIntegrator
                || base instanceof BlockEntityPrimalGasChamber
                || base instanceof BlockEntityPrimalSiliconCrystalHandler;
    }

    private static double primitivePercent(BlockEntityBase base) {
        if (base instanceof BlockEntityAnvil machine) return machine.progress;
        if (base instanceof BlockEntityStrongAnvil machine) return machine.progress;
        if (base instanceof BlockEntityCompressor machine) return machine.progress;
        if (base instanceof BlockEntityMacerator machine) return machine.progress;
        if (base instanceof BlockEntityRollingMachine machine) return machine.progress;
        if (base instanceof BlockEntitySqueezer machine)
            return 100.0 * machine.progress / BlockEntitySqueezer.MAX_PROGRESS;
        if (base instanceof BlockEntityDryer machine) return machine.progress;
        if (base instanceof BlockEntityPrimalLaserPolisher machine) return machine.progress;
        if (base instanceof BlockEntityPrimalWireInsulator machine) return machine.progress;
        if (base instanceof BlockEntityPrimalSiliconCrystalHandler machine)
            return 100 * machine.timer.getTimes();
        ComponentProgress component = base.getComp(ComponentProgress.class);
        if (component != null && component.getMaxValue() > 0) return 100 * component.getBar();
        PrimitiveOverlayProgress progress = PrimitiveOverlayProgress.get(base);
        if (progress != null) return 100.0 * progress.current() / progress.maximum();
        return 0;
    }

    public static void request(ServerPlayer player, BlockPos pos, int serial, boolean open) {
        if (player.isSpectator() || player.containerMenu != player.inventoryMenu) return;
        Map<ServerPlayer, Integer> limit = open ? lastOpen : lastRead;
        Integer previous = limit.get(player);
        if (previous != null && player.tickCount - previous < (open ? 10 : 5)) return;
        limit.put(player, player.tickCount);

        HitResult hit = player.pick(Math.min(6.0, player.blockInteractionRange()), 1.0f, false);
        if (!(hit instanceof BlockHitResult block)
                || hit.getType() != HitResult.Type.BLOCK
                || !block.getBlockPos().equals(pos)) return;
        BlockEntityBase base = resolve(player.level(), pos);
        if (base == null) return;
        if (open) {
            if (mayRead(base, player)) openGuide(player, base);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putLong("pos", pos.asLong());
        tag.putInt("serial", serial);
        tag.putString("dimension", player.level().dimension().identifier().toString());
        tag.put("icon", item(icon(base)));
        if (!mayRead(base, player)) {
            tag.putBoolean("private", true);
        } else {
            tag.putBoolean("active", base.getActive());
            ListTag bars = new ListTag(), items = new ListTag(), recipes = new ListTag();
            boolean biological = MachineHudSpecial.add(tag, base, player);
            boolean transport = !biological && addFlowBars(base, bars, tag);
            tag.putBoolean("transport", transport);
            if (base instanceof com.denfop.blockentity.transport.tiles.BlockEntityItemPipes pipe)
                addPipeInfo(tag, pipe);
            if (!transport && !biological) {
                boolean multiProcess = false;
                if (isPrimitive(base)) {
                    double percent = primitivePercent(base);
                    if (Double.isFinite(percent)) {
                        ListTag compact = new ListTag();
                        bar(
                                compact,
                                "iu.hud.process",
                                "%",
                                Math.max(0, Math.min(100, percent)),
                                100,
                                0x50F5EE);
                        tag.put("primitive_progress", compact.getCompoundOrEmpty(0));
                    }
                }
                ComponentProgress progress = base.getComp(ComponentProgress.class);
                if (progress != null && progress.getMaxValue() > 0)
                    bar(bars, "iu.hud.process", "%", 100 * progress.getBar(), 100, 0x50F5EE);
                else {
                    PrimitiveOverlayProgress primitive = PrimitiveOverlayProgress.get(base);
                    if (primitive != null)
                        bar(
                                bars,
                                "iu.hud.process",
                                primitive.unit(),
                                primitive.current(),
                                primitive.maximum(),
                                0x50F5EE);
                    else if (tag.contains("primitive_progress"))
                        bars.add(tag.getCompoundOrEmpty("primitive_progress").copy());
                }
                int thermalSlot = 0;
                for (AbstractComponent c : base.getComponentList()) {
                    int slot = thermalSlot++;
                    if (c instanceof Energy e)
                        energy(bars, "EF", "EF", e.getEnergy(), e.getCapacity());
                    else if (c instanceof ComponentBaseEnergy e && e.getType().isDraw())
                        energy(
                                bars,
                                e.getType().name(),
                                e.getType().getPrefix().trim(),
                                e.getEnergy(),
                                e.getCapacity());
                    else if (c instanceof CoolComponent e && !e.upgrade) {
                        boolean coldSource =
                                e.getSinkDirs().isEmpty() && !e.getSourceDirs().isEmpty();
                        thermal(
                                bars,
                                coldSource ? "cold_reserve" : "heat_load",
                                slot,
                                e.getEnergy(),
                                e.getCapacity());
                    } else if (c instanceof HeatComponent e)
                        thermal(bars, "heat_reserve", slot, e.getEnergy(), e.getCapacity());
                    else if (c instanceof PressureComponent e)
                        bar(bars, "iu.hud.pressure", "", e.getEnergy(), e.getCapacity(), 0xFFDB7F);
                    if (c instanceof Fluids fluids)
                        for (Fluids.InternalFluidTank tank : fluids.getAllTanks()) {
                            if (tank.getFluid().isEmpty())
                                bar(
                                        bars,
                                        "iu.hud.empty_tank",
                                        "mB",
                                        0,
                                        tank.getCapacity(),
                                        0x51BDB6);
                            else
                                bar(
                                        bars,
                                        tank.getFluid()
                                                .getFluid()
                                                .getFluidType()
                                                .getDescriptionId(),
                                        "mB",
                                        tank.getFluidAmount(),
                                        tank.getCapacity(),
                                        0x51BDB6);
                        }
                    if (c instanceof ProcessMultiComponent multi) {
                        multiProcess = true;
                        for (int i = 0; i < Math.min(multi.getSizeWorkingSlot(), 12); i++) {
                            bar(
                                    bars,
                                    "iu.hud.process",
                                    "%",
                                    100 * multi.getProgress(i),
                                    100,
                                    0x50F5EE);
                            recipe(multi.getRecipeOutput(i), recipes, i + 1);
                        }
                    } else if (c instanceof SteamProcessMultiComponent multi) {
                        multiProcess = true;
                        for (int i = 0; i < Math.min(multi.getSizeWorkingSlot(), 12); i++) {
                            bar(
                                    bars,
                                    "iu.hud.process",
                                    "%",
                                    100 * multi.getProgress(i),
                                    100,
                                    0x50F5EE);
                            recipe(multi.getRecipeOutput(i), recipes, i + 1);
                        }
                    } else if (c instanceof BioProcessMultiComponent multi) {
                        multiProcess = true;
                        for (int i = 0; i < Math.min(multi.getSizeWorkingSlot(), 12); i++) {
                            bar(
                                    bars,
                                    "iu.hud.process",
                                    "%",
                                    100 * multi.getProgress(i),
                                    100,
                                    0x50F5EE);
                            recipe(multi.getRecipeOutput(i), recipes, i + 1);
                        }
                    }
                }
                if (!multiProcess && base instanceof IUpdateTick tick)
                    recipe(tick.getRecipeOutput(), recipes, 0);
                if (base instanceof BlockEntityInventory inv) {
                    int size = inv.getContainerSize();
                    int nonempty = 0;
                    for (int i = 0; i < Math.min(size, 256); i++) {
                        ItemStack stack = inv.getItem(i);
                        if (stack != null && !stack.isEmpty()) {
                            nonempty++;
                            add(items, stack, 48);
                        }
                    }
                    tag.putInt("contents", nonempty);
                    tag.putBoolean("inventory", true);
                    tag.putBoolean("truncated", size > 256 || nonempty > 48);
                }
            }
            tag.put("bars", bars);
            tag.put("items", items);
            tag.put("recipes", recipes);
        }
        new PacketMachineHudSnapshot(tag, player);
    }

    private static boolean addFlowBars(BlockEntityBase base, ListTag bars, CompoundTag tag) {
        Level level = base.getLevel();
        BlockPos pos = base.getBlockPos();
        if (level == null) return false;
        if (base instanceof com.denfop.api.energy.interfaces.EnergyConductor cable) {
            var net = com.denfop.api.energy.networking.EnergyNetGlobal.instance;
            var stats =
                    net != null && net.getTile(level, pos) == cable
                            ? net.getNodeStats(cable, level)
                            : null;
            flow(bars, "iu.hud.flow", "EF/t", "EF", energyOut(stats), 0x47A8FF);
        }
        if (base instanceof com.denfop.api.otherenergies.common.IConductor cable) {
            java.util.List<com.denfop.api.otherenergies.common.EnergyType> types =
                    cable.getEnergies();
            if (types == null || types.isEmpty())
                types = java.util.Collections.singletonList(cable.getEnergyType());
            for (com.denfop.api.otherenergies.common.EnergyType type :
                    new java.util.LinkedHashSet<>(types)) {
                if (type == null || !type.isDraw()) continue;
                var net = com.denfop.api.otherenergies.common.EnergyBase.getGlobal(type);
                var stats =
                        net != null && net.getSubTile(level, pos) == cable
                                ? net.getNodeStats(cable, level)
                                : null;
                String unit = type.getPrefix().trim();
                if (unit.equalsIgnoreCase("mb")) unit = "mB";
                flow(bars, "iu.hud.flow", unit + "/t", type.name(), energyOut(stats), 0x57ADFF);
            }
        }
        boolean thermal = false;
        if (base instanceof com.denfop.api.otherenergies.heat.IHeatConductor heat) {

            apiLine(
                    tag,
                    "iu.hud.net_heat_limit",
                    apiNumber(heat.getConductorBreakdownHeat()),
                    false,
                    0xFFFF9260);
            thermal = true;
        }
        if (base instanceof com.denfop.api.otherenergies.cool.ICoolConductor cold) {
            apiLine(
                    tag,
                    "iu.hud.net_cold_limit",
                    apiNumber(cold.getConductorBreakdownCold()),
                    false,
                    0xFF58B8FF);
            thermal = true;
        }
        if (base instanceof com.denfop.api.otherenergies.pressure.IPressureConductor)
            thermal = true;
        if (thermal) apiLine(tag, "iu.hud.net_flow", "iu.hud.net_unavailable", true, 0xFF90AEBE);
        if (base instanceof com.denfop.api.otherenergies.transport.ITransportConductor pipe) {

            apiLine(
                    tag,
                    pipe.isItem() ? "iu.hud.net_items_limit" : "iu.hud.net_mb_limit",
                    apiNumber(pipe.getMax()),
                    false,
                    0xFF51D9C2);
            return true;
        }
        return thermal || !bars.isEmpty();
    }

    private static String apiNumber(double n) {
        return Double.isFinite(n)
                ? java.math.BigDecimal.valueOf(n).stripTrailingZeros().toPlainString()
                : "—";
    }

    private static void apiLine(
            CompoundTag tag, String label, String value, boolean translated, int color) {
        ListTag rows = tag.getListOrEmpty("special_rows");
        CompoundTag row = new CompoundTag();
        row.putString("label", label);
        row.putString("text", value);
        row.putBoolean("translated", translated);
        row.putInt("color", color);
        rows.add(row);
        tag.put("special_rows", rows);
    }

    private static double energyOut(com.denfop.api.energy.networking.NodeStats stats) {
        return stats == null ? 0 : stats.getEnergyOut();
    }

    private static void flow(
            ListTag bars, String key, String unit, String kind, double value, int color) {
        if (!Double.isFinite(value) || bars.size() >= 40) return;
        CompoundTag b = new CompoundTag();
        b.putString("key", key);
        b.putString("unit", unit);
        b.putString("energy", kind);
        b.putDouble("value", Math.max(0, value));
        b.putInt("color", color);
        b.putBoolean("flow", true);
        bars.add(b);
    }

    private static void addPipeInfo(
            CompoundTag tag, com.denfop.blockentity.transport.tiles.BlockEntityItemPipes pipe) {
        tag.putString(
                "pipe_mode", pipe.isOutput() ? "extract" : pipe.isInput() ? "insert" : "transit");
        tag.putBoolean("pipe_work", pipe.canWork());
        ListTag sides = new ListTag();
        boolean filtered = pipe.isOutput() || pipe.isInput();
        for (net.minecraft.core.Direction face : net.minecraft.core.Direction.values()) {
            CompoundTag side = new CompoundTag();
            side.putString("direction", face.name().toLowerCase(java.util.Locale.ROOT));
            side.putBoolean("blocked", pipe.getBlackList().contains(face));
            side.putBoolean("connected", pipe.getTiles().containsKey(face));
            ListTag black = new ListTag(), white = new ListTag();
            if (filtered) {

                var info = pipe.getInfoSlotFromFacing(face);
                if (info != null) {
                    if (pipe.isItem()) {
                        for (var entry : info.getListBlack())
                            if (entry != null && !entry.isEmpty())
                                addFilterName(black, entry.getItem().getDescriptionId());
                        for (var entry : info.getListWhite())
                            if (entry != null && !entry.isEmpty())
                                addFilterName(white, entry.getItem().getDescriptionId());
                    } else {
                        for (var entry : info.getListFluidBlack())
                            if (entry != null && !entry.isEmpty())
                                addFilterName(
                                        black, entry.getFluid().getFluidType().getDescriptionId());
                        for (var entry : info.getListFluidWhite())
                            if (entry != null && !entry.isEmpty())
                                addFilterName(
                                        white, entry.getFluid().getFluidType().getDescriptionId());
                    }
                }
            }
            side.put("black", black);
            side.put("white", white);
            sides.add(side);
        }
        tag.put("pipe_sides", sides);
    }

    private static void addFilterName(ListTag list, String key) {

        if (list.size() < 9 && key != null && !key.isEmpty() && key.length() <= 256)
            list.add(StringTag.valueOf(key));
    }

    private static boolean mayRead(BlockEntityBase base, Player player) {
        for (AbstractComponent c : base.getComponentList())
            if (c instanceof ComponentPrivate && !c.wrenchCanRemove(player)) return false;
        if (base instanceof BlockEntityMultiBlockElement part
                && part.getMain() instanceof BlockEntityBase main
                && main != base)
            for (AbstractComponent c : main.getComponentList())
                if (c instanceof ComponentPrivate && !c.wrenchCanRemove(player)) return false;
        return true;
    }

    private static void thermal(
            ListTag bars, String kind, int slot, double value, double capacity) {
        int before = bars.size();
        bar(
                bars,
                "iu.hud." + kind,
                "",
                value,
                capacity,
                kind.equals("cold_reserve") ? 0x58B8FF : 0xFF9260);
        if (bars.size() > before) {
            CompoundTag b = bars.getCompoundOrEmpty(before);
            b.putString("thermal", kind);
            b.putInt("thermal_slot", slot);
        }
    }

    private static void bar(
            ListTag list, String key, String unit, double value, double max, int color) {
        if (list.size() >= 40 || !Double.isFinite(value) || !Double.isFinite(max) || max <= 0)
            return;
        CompoundTag bar = new CompoundTag();
        bar.putString("key", key);
        bar.putString("unit", unit);
        bar.putDouble("value", value);
        bar.putDouble("max", max);
        bar.putInt("color", color);
        list.add(bar);
    }

    private static CompoundTag item(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        if (!stack.isEmpty()) {
            tag.putString(
                    "id",
                    net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .getKey(stack.getItem())
                            .toString());
            tag.putInt("count", stack.getCount());
        }
        return tag;
    }

    private static void add(ListTag list, ItemStack stack, int limit) {
        if (stack != null && !stack.isEmpty() && list.size() < limit) list.add(item(stack));
    }

    private static void energy(
            ListTag bars, String kind, String unit, double value, double capacity) {
        int before = bars.size();
        bar(bars, "", unit, value, capacity, 0x57ADFF);
        if (bars.size() > before) bars.getCompoundOrEmpty(before).putString("energy", kind);
    }

    private static void recipe(MachineRecipe recipe, ListTag recipes, int slot) {
        if (recipe == null || recipe.getRecipe() == null || recipes.size() >= 12) return;
        ListTag in = new ListTag(), out = new ListTag();
        for (IInputItemStack input : recipe.getRecipe().input.getInputs()) {
            List<ItemStack> alternatives = input.getInputs();
            if (!alternatives.isEmpty() && in.size() < 24 && !alternatives.get(0).isEmpty()) {
                CompoundTag entry = item(alternatives.get(0));
                entry.putInt("count", Math.max(1, input.getAmount()));
                in.add(entry);
            }
        }
        for (ItemStack stack : recipe.getRecipe().output.items) add(out, stack, 24);
        if (in.isEmpty() && out.isEmpty()) return;
        CompoundTag grouped = new CompoundTag();
        grouped.putInt("slot", slot);
        grouped.put("in", in);
        grouped.put("out", out);
        recipes.add(grouped);
    }

    private static void openGuide(ServerPlayer player, BlockEntityBase base) {
        int slot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (player.getInventory().getItem(i).getItem() instanceof ItemBook) {
                slot = i;
                break;
            }
        if (slot < 0) {
            player.sendOverlayMessage(Component.translatable("iu.hud.no_book"));
            return;
        }
        if (GuideBookCore.instance == null) return;
        int tab = -1, index = -1;
        ItemStack target = icon(base);

        search:
        for (int pass = 0; pass < 2; pass++)
            for (int t = 0; t < GuideBookCore.instance.getGuideTabs().size(); t++) {
                List<Quest> quests = GuideBookCore.instance.getQuests(t);
                for (int q = 0; q < quests.size(); q++) {
                    Quest quest = quests.get(q);
                    if (pass == 0
                            ? quest.icon != null && ItemStack.isSameItem(quest.icon, target)
                            : quest.itemStacks.stream()
                                    .anyMatch(s -> ItemStack.isSameItem(s, target))) {
                        tab = t;
                        index = q;
                        break search;
                    }
                }
            }
        if (tab < 0) {
            player.sendOverlayMessage(Component.translatable("iu.hud.no_quest"));
            return;
        }
        final int bookSlot = slot, questTab = tab, questIndex = index;
        ItemStack stack = player.getInventory().getItem(slot);
        ItemBook book = (ItemBook) stack.getItem();
        com.denfop.datacomponent.ContainerItem meta =
                com.denfop.datacomponent.ContainerItem.getContainer(stack);
        meta = meta.updateOpen(stack, true);
        meta.updateSlot(stack, slot);
        CustomPacketBuffer data = new CustomPacketBuffer(player.registryAccess());
        data.writeByte(6);
        data.writeInt(bookSlot);
        data.writeInt(questTab);
        data.writeInt(questIndex);
        data.flip();
        player.openMenu(book.getInventory(player, stack), b -> b.writeBytes(data));
    }
}
