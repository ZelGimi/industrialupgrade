package com.denfop.api.space.colonies;

import com.denfop.IUItem;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.colonies.api.IBuildingItem;
import com.denfop.api.space.colonies.api.IColony;
import com.denfop.api.space.colonies.api.IColonyBuilding;
import com.denfop.api.space.colonies.api.IColonyNet;
import com.denfop.api.space.colonies.api.building.IStorage;
import com.denfop.api.space.colonies.building.*;
import com.denfop.api.space.colonies.enums.EnumHousesLevel;
import com.denfop.api.space.colonies.enums.EnumProtectionLevel;
import com.denfop.api.space.colonies.enums.EnumTypeFactory;
import com.denfop.api.space.colonies.enums.EnumTypeSolarPanel;
import com.denfop.api.space.fakebody.Data;
import com.denfop.network.packet.PacketSuccessUpdateColony;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ColonyNet implements IColonyNet {
    Map<UUID, List<IColony>> fakePlayerListMap;
    List<IColony> colonyList;
    List<UUID> fakePlayerList;
    Map<IBody, List<DataItem<ItemStack>>> bodyItemStackList = new ConcurrentHashMap<>();
    Map<IBody, List<DataItem<FluidStack>>> bodyFluidStackList = new ConcurrentHashMap<>();
    Map<UUID, List<Sends>> sends = new ConcurrentHashMap<>();
    List<IColony> deleteList = new LinkedList<>();

    public ColonyNet() {
        this.fakePlayerListMap = new ConcurrentHashMap<>();
        this.colonyList = new LinkedList<>();
        this.fakePlayerList = new LinkedList<>();
    }

    @Override
    public Map<UUID, List<IColony>> getMap() {
        return this.fakePlayerListMap;
    }

    private static final int[] STARTER_IDS = {4, 19, 0, 16, 13};
    private static final int[] STARTER_COUNTS = {3, 1, 1, 1, 2};

    public static boolean supportsColony(IBody body) {
        return (body instanceof IPlanet planet && planet.canHaveColonies())
                || (body instanceof ISatellite satellite && satellite.canHaveColonies());
    }

    private static int countStarter(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(item))
                total += stack.getCount();
        }
        return total;
    }

    public static Component starterFailure(IBody body, Player player, double research) {
        if (!supportsColony(body))
            return Component.translatable("iu.space.colony.create.unsupported");
        if (!Double.isFinite(research) || research < 100D)
            return Component.translatable("iu.space.colony.create.research");
        for (int i = 0; i < STARTER_IDS.length; i++) {
            Item item = IUItem.colonial_building.getStack(STARTER_IDS[i]);
            int available = countStarter(player, item);
            if (available < STARTER_COUNTS[i]) {
                return Component.translatable("iu.space.colony.create.missing", new ItemStack(item).getHoverName(),
                        available, STARTER_COUNTS[i]);
            }
        }
        return null;
    }

    public Component creationFailure(IBody body, Player player) {
        if (!supportsColony(body))
            return Component.translatable("iu.space.colony.create.unsupported");
        List<IColony> existing = fakePlayerListMap.get(player.getUUID());
        if (existing != null && existing.stream().anyMatch(colony -> colony.matched(body))) {
            return Component.translatable("iu.space.colony.create.exists");
        }
        double research = SpaceNet.instance.getFakeSpaceSystem().getDataFromUUID(player.getUUID())
                .getOrDefault(body.getName(), 0D);
        return starterFailure(body, player, research);
    }

    @Override
    public boolean canAddColony(final IBody body, final Player player) {
        return creationFailure(body, player) == null;
    }

    private void consumeStarter(Player player, Item item, int count, Colony colony) {
        int remaining = count;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining == 0)
                break;
            if (stack.isEmpty() || !stack.is(item))
                continue;
            int take = Math.min(stack.getCount(), remaining);
            IBuildingItem buildingItem = (IBuildingItem) stack.getItem();
            for (int i = 0; i < take; i++)
                buildingItem.getBuilding(colony, stack, false);
            stack.shrink(take);
            remaining -= take;
        }
        if (remaining != 0)
            throw new IllegalStateException("Starter inventory changed during colony creation");
    }

    public void addItemToColony(IBody body, Player player) {
        List<IColony> list = fakePlayerListMap.get(player.getUUID());
        if (list == null) {
            return;
        }
        for (IColony colony : list) {
            if (colony.matched(body)) {
                ItemStack stack = player.containerMenu.getCarried();
                if (stack.getItem() instanceof IBuildingItem) {
                    IBuildingItem buildingItem = (IBuildingItem) stack.getItem();
                    IColonyBuilding building = buildingItem.getBuilding(colony, stack, true);
                    if (colony.getLevel() >= building.getMinLevelColony() && colony.getAvailableBuilding() > 0) {
                        buildingItem.getBuilding(colony, stack, false);
                        stack.shrink(1);
                        player.containerMenu.broadcastChanges();
                        new PacketSuccessUpdateColony(player);
                        break;
                    }
                }

                break;
            }
        }
    }

    @Override
    public void addColony(final IBody body, final Player player) {
        Component failure = creationFailure(body, player);
        if (failure != null) {
            player.displayClientMessage(failure, false);
            return;
        }
        {
            List<IColony> colonyList;
            final Colony colony = new Colony(body, player.getUUID());
            for (int i = 0; i < STARTER_IDS.length; i++) {
                consumeStarter(player, IUItem.colonial_building.getStack(STARTER_IDS[i]), STARTER_COUNTS[i],
                        colony);
            }
            colonyList = this.fakePlayerListMap.computeIfAbsent(player.getUUID(), l -> new LinkedList<>());
            if (colonyList.isEmpty()) {
                this.fakePlayerList.add(player.getUUID());
            }
            colonyList.add(colony);
            this.colonyList.add(colony);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.displayClientMessage(Component.translatable("iu.space.colony.create.success"), false);
        }
    }

    @Override
    public void removeColony(final IColony colony, final UUID player) {
        List<IColony> colonyList = fakePlayerListMap.get(player);
        colonyList.remove(colony);
        this.colonyList.remove(colony);
    }

    @Override
    public void removeColony(final IBody body, final UUID player) {
        List<IColony> colonyList = fakePlayerListMap.get(player);
        IColony colony = null;
        for (IColony colony1 : colonyList) {
            if (colony1.getBody() == body) {
                colony = colony1;
            }
        }
        colonyList.remove(colony);
        this.colonyList.remove(colony);
    }

    public List<Sends> getSendsFromUUID(UUID uuid) {
        return sends.getOrDefault(uuid, Collections.emptyList());
    }

    @Override
    public void working() {
        for (Map.Entry<UUID, List<Sends>> uuidListEntry : this.sends.entrySet()) {
            final Iterator<Sends> iter = uuidListEntry.getValue().iterator();
            while (iter.hasNext()) {
                Sends sends = iter.next();
                sends.works();
                if (sends.needRemove()) {
                    iter.remove();
                }
            }
        }
        for (IColony colony : colonyList) {
            colony.update();
            if (colony.getTimeToDelete() <= 0) {
                deleteList.add(colony);
            }
        }
        for (IColony colony : deleteList) {
            removeColony(colony, colony.getFakePlayer());
        }
        deleteList.clear();
    }

    @Override
    public List<IColony> getColonies() {
        return this.colonyList;
    }

    public void addFluidStack(IBody body, int level, FluidStack fluidStack) {
        List<DataItem<FluidStack>> list = bodyFluidStackList.computeIfAbsent(body, k -> new ArrayList<>());
        list.add(new DataItem<>((short) level, fluidStack));
    }

    public void addItemStack(IBody body, int level, ItemStack fluidStack) {
        List<DataItem<ItemStack>> list = bodyItemStackList.computeIfAbsent(body, k -> new ArrayList<>());
        list.add(new DataItem<>((short) level, fluidStack));
    }

    @Override
    public Map<IBody, List<DataItem<FluidStack>>> getFluidsFromBody() {
        return bodyFluidStackList;
    }

    @Override
    public Map<IBody, List<DataItem<ItemStack>>> getItemsFromBody() {
        return bodyItemStackList;
    }

    @Override
    public List<DataItem<FluidStack>> getFluidsFromBody(final IBody body) {
        return bodyFluidStackList.getOrDefault(body, Collections.emptyList());
    }

    @Override
    public List<DataItem<ItemStack>> getItemsFromBody(final IBody body) {
        return bodyItemStackList.getOrDefault(body, Collections.emptyList());
    }

    @Override
    public CompoundTag writeNBT(final CompoundTag tag, UUID player, HolderLookup.Provider p_323640_) {
        final List<IColony> list = fakePlayerListMap.getOrDefault(player, Collections.emptyList());
        ListTag nbt = new ListTag();
        tag.putUUID("player", player);
        for (IColony colonies : list) {
            nbt.add(colonies.writeNBT(new CompoundTag(), p_323640_));
        }
        ListTag nbt1 = new ListTag();
        for (Sends sends1 : sends.getOrDefault(player, Collections.emptyList())) {
            nbt1.add(sends1.writeToNbt(p_323640_));
        }
        tag.put("sends", nbt1);
        tag.put("colonial", nbt);
        return tag;
    }

    @Override
    public void addColony(final CompoundTag tag, HolderLookup.Provider p_323640_) {
        ListTag nbt = tag.getList("colonial", 10);
        ListTag nbt1 = tag.getList("sends", 10);
        List<IColony> list;

        UUID player = tag.getUUID("player");
        if (this.fakePlayerList.contains(player)) {
            return;
        }
        this.fakePlayerList.add(player);
        list = new LinkedList<>();
        List<Sends> list1 = new LinkedList<>();
        for (int i = 0; i < nbt1.size(); i++) {
            CompoundTag nbt2 = nbt1.getCompound(i);
            Sends sends1 = new Sends(nbt2, p_323640_);
            list1.add(sends1);
        }

        for (int i = 0; i < nbt.size(); i++) {
            CompoundTag nbt2 = nbt.getCompound(i);
            IColony colonies = new Colony(nbt2, player, p_323640_);
            list.add(colonies);
            colonyList.add(colonies);
        }
        sends.put(player, list1);
        fakePlayerListMap.put(player, new ArrayList<>(list));
    }

    @Override
    public List<UUID> getList() {
        return this.fakePlayerList;
    }

    @Override
    public void unload() {
        this.fakePlayerListMap.clear();
        this.colonyList.clear();
        this.fakePlayerList.clear();
        this.sends.clear();
    }

    @Override
    public void sendResourceToPlanet(final UUID uniqueID, final IBody body1) {
        final List<IColony> colonies = this.fakePlayerListMap.get(uniqueID);
        if (colonies != null) {
            for (IColony colony : colonies) {
                if (colony.matched(body1)) {
                    Sends sends1 = new Sends(uniqueID, body1, colony);
                    List<IStorage> storages = colony.getStorageList();
                    for (IStorage storage : storages) {
                        for (ItemStack stack : storage.getStacks()) {
                            if (sends1.stacks.size() == 27)
                                break;
                            if (stack != null && !stack.isEmpty())
                                sends1.addStack(stack.copy());
                        }
                        for (FluidStack fluidStack : storage.getFluidStacks()) {
                            if (sends1.fluidStacks.size() == 9)
                                break;
                            if (fluidStack != null && !fluidStack.isEmpty())
                                sends1.addStack(fluidStack.copy());
                        }
                        storage.getStacks().clear();
                        storage.getFluidStacks().clear();
                    }
                    if (!sends1.stacks.isEmpty() || !sends1.fluidStacks.isEmpty()) {
                        final List<Sends> list = this.sends.computeIfAbsent(uniqueID, k -> new LinkedList<>());
                        list.add(sends1);
                    }
                    break;
                }
            }
        }
    }

    @Override
    public void setAutoSends(final UUID uniqueID, final IBody body1) {
        final List<IColony> colonies = this.fakePlayerListMap.get(uniqueID);
        if (colonies != null) {
            for (IColony colony : colonies) {
                if (colony.matched(body1)) {
                    colony.setAuto(!colony.isAuto());
                    break;
                }
            }
        }
    }
}
