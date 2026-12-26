package com.denfop.api.storage.statistics;

import com.denfop.api.storage.StorageNetwork;
import com.denfop.api.storage.StorageStack;
import com.denfop.api.storage.autocrafting.AutoCraftOutput;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.api.storage.cell.ICell;
import com.denfop.api.storage.cell.TypeCell;
import com.denfop.blockentity.storage.BlockEntityDisplayMonitor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StorageMonitorStatistics {
    public record Snapshot(long quantity, long reserved, double incoming, double outgoing, long planned,
                           long remaining, long inFlight, int jobs, double crafted,
                           boolean initialKnown, boolean ready, boolean powered) {
        public static final Snapshot OFFLINE = new Snapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, false);
        private static final Snapshot UNCONFIGURED = new Snapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, true);
    }

    private static final class Entry {
        private final SameStack resource;
        private final RateWindow rates = new RateWindow();
        private long quantity, reserved, planned, remaining, inFlight;
        private int jobs;
        private boolean known;

        Entry(SameStack resource, long now) {
            this.resource = resource.copy();
            this.rates.reset(now);
        }

        void clearTotals() {
            quantity = reserved = planned = remaining = inFlight = 0;
            jobs = 0;
            known = true;
        }

        void addJob(AutoCraftOutput output) {
            jobs++;
            remaining += Math.max(0, output.getAll());
            inFlight += Math.clamp(output.getCreate(), 0, Math.max(0, output.getAll()));
            long initial = output.getGraphInitial();
            if (initial <= 0 || initial < output.getAll()) known = false;
            else planned += initial;
        }

        Snapshot snapshot() {
            return new Snapshot(quantity, reserved, rates.incoming, rates.outgoing, planned, remaining,
                    inFlight, jobs, rates.crafted, known && jobs > 0, rates.ready, true);
        }
    }


    private static Object key(SameStack resource) {
        return resource.isFluid() ? FluidResource.of(resource.getFluidStack()) : ItemResource.of(resource.getStack());
    }

    private final Map<Object, Entry> tracked = new HashMap<>();
    private final Map<Object, List<Entry>> byType = new IdentityHashMap<>();

    public void clear() {
        tracked.clear();
        byType.clear();
    }

    public void update(StorageNetwork network, List<BlockEntityDisplayMonitor> monitors, long now, boolean powered) {
        if (!powered) {
            clear();
            for (BlockEntityDisplayMonitor monitor : monitors) monitor.acceptSnapshot(Snapshot.OFFLINE);
            return;
        }

        var displays = monitors.stream().filter(display -> !display.isRemoved()).toList();
        SameStack first = null;
        if (displays.stream().anyMatch(BlockEntityDisplayMonitor::automaticSelection)) {
            first = network.getProcessors().stream().flatMap(processor -> processor.getAutoCrafts().stream())
                    .map(job -> job.getAutoCraftOutput()).filter(output -> output.getAll() > 0)
                    .map(AutoCraftOutput::getSameStack).filter(resource -> !resource.isEmpty()).findFirst().orElse(null);
        }

        Set<Object> wanted = new HashSet<>();
        for (var display : displays) {
            display.selectAutomatically(first);
            SameStack resource = display.selectedResource();
            if (resource != null) {
                Object key = key(resource);
                wanted.add(key);
                tracked.computeIfAbsent(key, unused -> new Entry(resource, now));
            }
        }
        tracked.keySet().retainAll(wanted);
        byType.clear();
        for (Entry entry : tracked.values()) {
            SameStack resource = entry.resource;
            Object type = resource.isFluid() ? resource.getFluidStack().getFluid() : resource.getStack().getItem();
            byType.computeIfAbsent(type, unused -> new ArrayList<>()).add(entry);
            entry.clearTotals();
            for (ICell cell : resource.isFluid() ? network.getAllFluidCells() : network.getAllItemCells()) {
                for (StorageStack stack : stacks(cell, resource)) {
                    int count = Math.max(0, stack.getCount());
                    entry.quantity += count;
                    entry.reserved += Math.clamp(cell.getStacksForCraft().getOrDefault(stack.getSlot(), 0), 0, count);
                }
            }
            entry.rates.sample(now);
        }
        if (!tracked.isEmpty()) {
            for (var processor : network.getProcessors()) {
                for (var job : processor.getAutoCrafts()) {
                    AutoCraftOutput output = job.getAutoCraftOutput();
                    Entry entry = tracked.get(key(output.getSameStack()));
                    if (entry != null && output.getAll() > 0) entry.addJob(output);
                }
            }
        }

        for (var display : displays) {
            SameStack resource = display.selectedResource();
            Entry entry = resource == null ? null : tracked.get(key(resource));
            display.acceptSnapshot(entry == null ? Snapshot.UNCONFIGURED : entry.snapshot());
        }
    }


    public void transfer(Object key, long delta) {
        Entry entry = tracked.get(key);
        if (entry != null) entry.rates.transfer(delta);
    }

    public void transfer(SameStack resource, long delta) {
        if (!tracked.isEmpty()) transfer(key(resource), delta);
    }

    public void crafted(SameStack resource, long quantity) {
        if (tracked.isEmpty()) return;
        Entry entry = tracked.get(key(resource));
        if (entry != null) entry.rates.complete(quantity);
    }


    public Mutation before(ICell cell, Object type) {
        List<Entry> entries = byType.get(type);
        if (entries == null) return null;
        Map<Entry, Long> before = new IdentityHashMap<>();
        for (Entry entry : entries) before.put(entry, count(cell, entry.resource));
        return new Mutation(cell, before);
    }

    public static final class Mutation implements AutoCloseable {
        private final ICell cell;
        private final Map<Entry, Long> before;

        private Mutation(ICell cell, Map<Entry, Long> before) {
            this.cell = cell;
            this.before = before;
        }

        public Runnable completion() {
            Map<Entry, Long> delta = new IdentityHashMap<>();
            before.forEach((entry, amount) -> delta.put(entry, count(cell, entry.resource) - amount));
            return () -> delta.forEach((entry, change) -> entry.rates.transfer(change));
        }

        @Override
        public void close() {
            before.forEach((entry, amount) -> entry.rates.transfer(count(cell, entry.resource) - amount));
        }
    }

    private static long count(ICell cell, SameStack stack) {
        return stacks(cell, stack).stream().mapToLong(StorageStack::getCount).sum();
    }

    private static List<StorageStack> stacks(ICell cell, SameStack resource) {
        if ((cell.getCellInfo().typeCell() == TypeCell.FLUID) != resource.isFluid()) return List.of();
        return resource.isFluid() ? cell.getStorageStackFromFluid(resource.getFluidStack())
                : cell.getStorageStackFromItem(resource.getStack());
    }
}
