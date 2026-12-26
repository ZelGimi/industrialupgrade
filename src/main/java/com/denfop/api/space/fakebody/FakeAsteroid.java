package com.denfop.api.space.fakebody;

import net.minecraft.core.UUIDUtil;
import com.denfop.serialization.StackNbt;

import com.denfop.serialization.LegacyNbt;
import com.denfop.api.space.*;
import com.denfop.api.space.rovers.Rovers;
import com.denfop.api.space.rovers.api.IRovers;
import com.denfop.api.space.rovers.api.IRoversItem;
import com.denfop.api.space.rovers.enums.EnumTypeUpgrade;
import com.denfop.api.space.upgrades.SpaceUpgradeSystem;
import com.denfop.utils.Timer;
import net.minecraft.core.HolderLookup;
import com.denfop.api.transfer.FluidContainerAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.denfop.api.space.BaseSpaceSystem.fluidToLevel;

public class FakeAsteroid implements IFakeAsteroid {

    SpaceOperation spaceOperation;
    private UUID player;
    private String planet;
    private IRovers rovers;
    private List<IBaseResource> iBaseResourceList = new ArrayList<>();
    private Timer timerToPlanet;
    private Timer timerFromPlanet;


    public FakeAsteroid(UUID player, IAsteroid planet, IRovers rovers, SpaceOperation spaceOperation) {
        this.player = player;
        this.planet = planet.getName();
        this.rovers = rovers;
        this.spaceOperation = spaceOperation;
        int seconds = (int) ((Math.abs(((planet.getMaxDistance() - planet.getMinDistance()) / 2 + planet.getMinDistance()) - SpaceInit.earth.getDistance()) / (SpaceInit.mars.getDistance() - SpaceInit.earth.getDistance())) * (12 * 60 * 0.8));
        seconds += planet.getSystem().getDistanceFromSolar() * 60 * 60;
        if (SpaceUpgradeSystem.system.hasModules(
                EnumTypeUpgrade.ENGINE,
                rovers.getItemStack()
        )) {
            final int engine = SpaceUpgradeSystem.system.getModules(
                    EnumTypeUpgrade.ENGINE,
                    rovers.getItemStack()
            ).number;
            seconds = (int) (seconds * (1 - (engine * 0.125D)));
        }
        FluidStack fluidStack = FluidContainerAccess.previewDrain(rovers.getItemStack(), 1000);
        double coef = BaseSpaceSystem.rocketFuelCoef.get(fluidToLevel.get(fluidStack.getFluid()));
        seconds = (int) (seconds / coef);
        this.timerToPlanet = new Timer(seconds);
        this.timerFromPlanet = new Timer(seconds);
        timerFromPlanet.setCanWork(false);
    }

    public FakeAsteroid(final CompoundTag nbtTagCompound, HolderLookup.Provider p_323640_) {
        player = LegacyNbt.getUUID(nbtTagCompound, "uuid");
        this.planet = nbtTagCompound.getStringOr("body", "");
        ItemStack stack = StackNbt.readItem(p_323640_, nbtTagCompound.getCompoundOrEmpty("rover"));
        this.rovers = new Rovers((IRoversItem) stack.getItem(), stack);
        this.timerToPlanet = new Timer(nbtTagCompound.getCompoundOrEmpty("timerTo"));
        this.timerFromPlanet = new Timer(nbtTagCompound.getCompoundOrEmpty("timerFrom"));
        this.spaceOperation = new SpaceOperation(nbtTagCompound.getCompoundOrEmpty("operation"));
        final ListTag tagList = LegacyNbt.getList(nbtTagCompound, "baseResource", 10);
        for (int i = 0; i < tagList.size(); i++) {
            CompoundTag tagCompound = tagList.getCompoundOrEmpty(i);
            IBaseResource baseResource = new BaseResource(tagCompound, p_323640_);
            iBaseResourceList.add(baseResource);
        }
        SpaceUpgradeSystem.system.updateListFromNBT(rovers.getItem(), rovers.getItemStack());
    }

    @Override
    public SpaceOperation getSpaceOperation() {
        return spaceOperation;
    }

    public void addBaseResource(IBaseResource baseResource) {
        iBaseResourceList.add(baseResource);
    }

    @Override
    public String getBody() {
        return planet;
    }

    @Override
    public void resetAuto() {
        this.spaceOperation.setAuto(!this.getSpaceOperation().getAuto());
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        FakeAsteroid that = (FakeAsteroid) o;
        return Objects.equals(player, that.player) && Objects.equals(planet, that.planet);
    }

    @Override
    public CompoundTag writeNBTTagCompound(final CompoundTag nbtTagCompound, HolderLookup.Provider p_323640_) {
        nbtTagCompound.store("uuid", UUIDUtil.CODEC, player);
        nbtTagCompound.putString("body", planet);
        nbtTagCompound.put("rover", StackNbt.writeItem(this.rovers.getItemStack(), p_323640_));
        nbtTagCompound.put("timerTo", timerToPlanet.writeNBT(new CompoundTag()));
        nbtTagCompound.put("timerFrom", timerFromPlanet.writeNBT(new CompoundTag()));
        nbtTagCompound.put("operation", spaceOperation.writeTag(new CompoundTag()));
        ListTag tagList = new ListTag();
        for (IBaseResource baseResource : iBaseResourceList) {
            CompoundTag nbt = new CompoundTag();
            baseResource.writeNBTTag(nbt, p_323640_);
            tagList.add(nbt);
        }
        nbtTagCompound.put("baseResource", tagList);
        return nbtTagCompound;
    }

    @Override
    public Timer getTimerTo() {
        return timerToPlanet;
    }

    @Override
    public Timer getTimerFrom() {
        return timerFromPlanet;
    }


    @Override
    public String getAsteroid() {
        return this.planet;
    }

    @Override
    public UUID getPlayer() {
        return this.player;
    }

    @Override
    public IRovers getRover() {
        return this.rovers;
    }

    @Override
    public List<IBaseResource> getResource() {
        return iBaseResourceList;
    }


    @Override
    public Double getData() {
        return SpaceNet.instance.getFakeSpaceSystem().getDataFromUUID(player).get(planet);
    }

    @Override
    public boolean matched(final String body) {
        return this.planet.equals(body);
    }


}
