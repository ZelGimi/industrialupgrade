package com.denfop.api.storage.statistics;

import com.denfop.api.storage.*;
import com.denfop.api.storage.cell.*;
import com.denfop.api.storage.autocrafting.*;
import com.denfop.blockentity.storage.BlockEntityDisplayMonitor;
import java.util.*;

public final class StorageMonitorStatistics {
    public record Snapshot(long quantity, long reserved, double incoming, double outgoing,
            long planned, long remaining, long inFlight, int jobs, double crafted,
            boolean initialKnown, boolean ready, boolean powered) {
        public static final Snapshot OFFLINE = new Snapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, false);
    }

    private static final class Entry {
        final SameStack resource;
        final RateWindow window = new RateWindow();
        long quantity, reserved, planned, remaining, inFlight;
        int jobs;
        boolean known;

        Entry(SameStack resource, long now) {
            this.resource = resource.copy();
            window.reset(now);
        }
    }

    private static final class Key {
        final SameStack resource;

        Key(SameStack resource) {
            this.resource = resource;
        }

        @Override
        public int hashCode() {
            return resource.getKey().hashCode() * 31 + (resource.isFluid() ? 1 : 0);
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof Key other) || resource.isFluid() != other.resource.isFluid())
                return false;
            return resource.isFluid() ? net.neoforged.neoforge.fluids.FluidStack.isSameFluidSameComponents(resource.getFluidStack(),
                    other.resource.getFluidStack()) : net.minecraft.world.item.ItemStack.isSameItemSameComponents(resource
                    .getStack(), other.resource.getStack());
        }
    }
    private final Map<Key, Entry> tracked = new HashMap<>();
    private final Map<Object, List<Entry>> byType = new IdentityHashMap<>();

    private static Object resourceType(SameStack s) {
        return s.isFluid() ? s.getFluidStack().getFluid() : s.getStack().getItem();
    }

    public void clear() {
        tracked.clear();
        byType.clear();
    }

    public void subscriptions(StorageNetwork network, List<IMonitor> monitors, long now) {
        SameStack first = null;
        boolean wantsAutomatic = false;
        for (IMonitor m : monitors)
            if (m instanceof BlockEntityDisplayMonitor d && d.automaticSelection() && !d.isRemoved()) {
                wantsAutomatic = true;
                break;
            }
        if (wantsAutomatic) {
            search: for (Processor processor : network.getProcessors())
                for (AutoCraftSystem job : processor.getAutoCrafts()) {
                    AutoCraftOutput output = job.getAutoCraftOutput();
                    if (output != null && output.getAll() > 0 && !output.getSameStack().isEmpty()) {
                        first = output.getSameStack();
                        break search;
                    }
                }
        }
        Set<Key> wanted = new HashSet<>();
        for (IMonitor monitor : monitors)
            if (monitor instanceof BlockEntityDisplayMonitor display && !display.isRemoved()) {
                display.selectAutomatically(first);
                SameStack stack = display.selectedResource();
                if (stack != null && !stack.isEmpty()) {
                    Key key = new Key(stack.copy());
                    wanted.add(key);
                    tracked.computeIfAbsent(key, k -> new Entry(k.resource, now));
                }
            }
        tracked.keySet().retainAll(wanted);
        byType.clear();
        for (Entry e : tracked.values())
            byType.computeIfAbsent(resourceType(e.resource), k -> new ArrayList<>()).add(e);
    }

    private static List<StorageStack> stacks(ICell cell, SameStack resource) {
        if ((cell.getCellInfo().typeCell() == TypeCell.FLUID) != resource.isFluid())
            return Collections.emptyList();
        return resource.isFluid() ? cell.getStorageStackFromFluid(resource.getFluidStack()) : cell.getStorageStackFromItem(resource
                .getStack());
    }

    private static long count(ICell cell, SameStack resource) {
        long total = 0;
        for (StorageStack stack : stacks(cell, resource))
            total += Math.max(0, stack.getCount());
        return total;
    }

    public Mutation before(ICell cell, Object resourceType) {
        if (tracked.isEmpty())
            return null;
        List<Entry> matches = byType.get(resourceType);
        if (matches == null)
            return null;
        Map<Entry, Long> values = new IdentityHashMap<>();
        boolean fluid = cell.getCellInfo().typeCell() == TypeCell.FLUID;
        for (Entry entry : matches)
            if (entry.resource.isFluid() == fluid)
                values.put(entry, count(cell, entry.resource));
        return values.isEmpty() ? null : new Mutation(cell, values);
    }

    public static final class Mutation implements AutoCloseable {
        private final ICell cell;
        private final Map<Entry, Long> before;

        private Mutation(ICell cell, Map<Entry, Long> before) {
            this.cell = cell;
            this.before = before;
        }

        @Override
        public void close() {
            for (var e : before.entrySet())
                e.getKey().window.recordDelta(count(cell, e.getKey().resource) - e.getValue());
        }
    }

    public void crafted(SameStack resource, int amount) {
        if (tracked.isEmpty() || amount <= 0)
            return;
        Entry entry = tracked.get(new Key(resource));
        if (entry != null)
            entry.window.recordCraft(amount);
    }

    public void publish(StorageNetwork network, List<IMonitor> monitors, long now, boolean powered) {
        for (Entry e : tracked.values()) {
            e.quantity = e.reserved = e.planned = e.remaining = e.inFlight = 0;
            e.jobs = 0;
            e.known = true;
            if (!powered) {
                e.window.reset(now);
                continue;
            }
            for (ICell cell : e.resource.isFluid() ? network.getAllFluidCells() : network.getAllItemCells()) {
                for (StorageStack stack : stacks(cell, e.resource)) {
                    int count = Math.max(0, stack.getCount());
                    e.quantity += count;
                    e.reserved += Math.min(count, Math.max(0, cell.getStacksForCraft().getOrDefault(stack.getSlot(),
                            0)));
                }
            }
            e.window.sample(now);
        }
        if (powered && !tracked.isEmpty())
            for (Processor processor : network.getProcessors()) {
                for (AutoCraftSystem job : processor.getAutoCrafts()) {
                    AutoCraftOutput output = job.getAutoCraftOutput();
                    if (output == null || output.getSameStack().isEmpty())
                        continue;
                    Entry e = tracked.get(new Key(output.getSameStack()));
                    if (e == null)
                        continue;
                    e.jobs++;
                    e.remaining += Math.max(0, output.getAll());
                    e.inFlight += Math.max(0, Math.min(output.getAll(), output.getCreate()));
                    long initial = output.getGraphInitial();
                    if (initial <= 0 || initial < output.getAll())
                        e.known = false;
                    else
                        e.planned += initial;
                }
            }
        for (IMonitor monitor : monitors)
            if (monitor instanceof BlockEntityDisplayMonitor display && !display.isRemoved()) {
                SameStack resource = display.selectedResource();
                Entry e = resource == null || resource.isEmpty() ? null : tracked.get(new Key(resource));
                Snapshot snap = e == null ? new Snapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, powered)
                        :
                        new Snapshot(e.quantity, e.reserved, e.window.incoming(), e.window.outgoing(), e.planned,
                        e.remaining, e.inFlight, e.jobs, e.window.crafted(), e.known && e.jobs > 0, e.window.ready(),
                        powered);
                display.acceptSnapshot(snap);
            }
    }
}
