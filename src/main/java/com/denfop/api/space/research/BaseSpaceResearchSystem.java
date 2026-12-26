package com.denfop.api.space.research;

import com.denfop.api.space.*;
import com.denfop.api.space.fakebody.*;
import com.denfop.api.space.research.api.IResearchSystem;
import com.denfop.api.space.research.api.IResearchTable;
import com.denfop.api.space.research.api.IRocketLaunchPad;
import com.denfop.api.space.rovers.api.IRovers;
import com.denfop.api.space.rovers.enums.EnumTypeUpgrade;
import com.denfop.api.space.upgrades.SpaceUpgradeSystem;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.FluidHandlerFix;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public class BaseSpaceResearchSystem implements IResearchSystem {
    public BaseSpaceResearchSystem() {
    }

    @Override
    public boolean sendingAutoOperation(
            final IRovers rovers,
            final IBody body,
            final IResearchTable table
    ) {
        final IRocketLaunchPad rocketLaunchPad = SpaceNet.instance
                .getFakeSpaceSystem()
                .getRocketPadMap()
                .get(table.getPlayer());

        if (rocketLaunchPad == null) {
            return false;
        }

        if (!canSendingOperation(rovers, body, table)) {
            rocketLaunchPad.getSlotOutput().add(rovers.getItemStack());
            return false;
        }

        final UUID uuid = table.getPlayer();

        if (body instanceof IPlanet) {
            final FakePlanet fakePlanet = new FakePlanet(
                    uuid,
                    (IPlanet) body,
                    rovers,
                    new SpaceOperation(
                            EnumOperation.WAIT,
                            true
                    )
            );

            if (!canSafelyStartAutoOperation(fakePlanet)) {
                rocketLaunchPad.getSlotOutput().add(rovers.getItemStack());
                return false;
            }

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .addFakePlanet(fakePlanet);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getBodyMap()
                    .computeIfAbsent(uuid, l -> new LinkedList<>())
                    .add(fakePlanet);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getSpaceTable(uuid)
                    .put(
                            body.getName(),
                            fakePlanet.getSpaceOperation()
                    );

            rocketLaunchPad.addDataRocket(rovers.getItemStack());
            rocketLaunchPad.consumeRover();
            return true;
        }

        if (body instanceof ISatellite) {
            final FakeSatellite fakeSatellite = new FakeSatellite(
                    uuid,
                    (ISatellite) body,
                    rovers,
                    new SpaceOperation(
                            EnumOperation.WAIT,
                            true
                    )
            );

            if (!canSafelyStartAutoOperation(fakeSatellite)) {
                rocketLaunchPad.getSlotOutput().add(rovers.getItemStack());
                return false;
            }

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .addFakeSatellite(fakeSatellite);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getBodyMap()
                    .computeIfAbsent(uuid, l -> new LinkedList<>())
                    .add(fakeSatellite);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getSpaceTable(uuid)
                    .put(
                            body.getName(),
                            fakeSatellite.getSpaceOperation()
                    );

            rocketLaunchPad.addDataRocket(rovers.getItemStack());
            rocketLaunchPad.consumeRover();
            return true;
        }

        if (body instanceof IAsteroid) {
            final FakeAsteroid fakeAsteroid = new FakeAsteroid(
                    uuid,
                    (IAsteroid) body,
                    rovers,
                    new SpaceOperation(
                            EnumOperation.WAIT,
                            true
                    )
            );

            if (!canSafelyStartAutoOperation(fakeAsteroid)) {
                rocketLaunchPad.getSlotOutput().add(rovers.getItemStack());
                return false;
            }

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .addFakeAsteroid(fakeAsteroid);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getBodyMap()
                    .computeIfAbsent(uuid, l -> new LinkedList<>())
                    .add(fakeAsteroid);

            SpaceNet.instance
                    .getFakeSpaceSystem()
                    .getSpaceTable(uuid)
                    .put(
                            body.getName(),
                            fakeAsteroid.getSpaceOperation()
                    );

            rocketLaunchPad.addDataRocket(rovers.getItemStack());
            rocketLaunchPad.consumeRover();
            return true;
        }
        return false;
    }
    private boolean canSafelyStartAutoOperation(final IFakeBody fakeBody) {
        final ItemStack itemStack = fakeBody.getRover().getItemStack();

        final int totalTime =
                fakeBody.getTimerTo().getTime()
                        + fakeBody.getTimerFrom().getTime();

        if (totalTime <= 0) {
            return false;
        }

        final IFluidHandler fluidHandler = fakeBody
                .getRover()
                .getItem()
                .getFluidHandler(itemStack);

        if (fluidHandler == null) {
            return false;
        }

        final int requiredFluid = totalTime * 2;

        final FluidStack simulatedFluid = fluidHandler.drain(
                requiredFluid,
                IFluidHandler.FluidAction.SIMULATE
        );

        if (simulatedFluid.isEmpty()
                || simulatedFluid.getAmount() < requiredFluid) {
            return false;
        }

        final int solarModules =
                SpaceUpgradeSystem.system.hasModules(
                        EnumTypeUpgrade.SOLAR,
                        itemStack
                )
                        ? SpaceUpgradeSystem.system.getModules(
                        EnumTypeUpgrade.SOLAR,
                        itemStack
                ).number
                        : 0;

        final int energyPerTick = Math.max(
                0,
                100 - (30 * solarModules)
        );

        final long requiredEnergy =
                (long) totalTime * energyPerTick;

        final double currentEnergy =
                ElectricItem.manager.getCharge(itemStack);

        final long requiredWithReserve =
                Math.max(10L, requiredEnergy);

        return !(currentEnergy < requiredWithReserve);
    }
    @Override
    public void sendingOperation(final IRovers rovers, final IBody body, final IResearchTable table) {
        if (canSendingOperation(rovers, body, table)) {
            if (body instanceof IPlanet) {
                UUID uuid = table.getPlayer();
                final FakePlanet fakeplanet = new FakePlanet(uuid,
                        (IPlanet) body, rovers,
                        new SpaceOperation(
                                EnumOperation.WAIT
                        )
                );
                SpaceNet.instance.getFakeSpaceSystem().addFakePlanet(fakeplanet);
                IRocketLaunchPad rocketLaunchPad = SpaceNet.instance.getFakeSpaceSystem().getRocketPadMap().get(uuid);
                rocketLaunchPad.addDataRocket(fakeplanet.getRover().getItemStack());
                SpaceNet.instance
                        .getFakeSpaceSystem()
                        .getBodyMap()
                        .computeIfAbsent(uuid, l -> new LinkedList<>())
                        .add(fakeplanet);
                SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(uuid).put(body.getName(), fakeplanet.getSpaceOperation());
            }
            if (body instanceof ISatellite) {
                UUID uuid = table.getPlayer();
                final FakeSatellite fakeSatellite = new FakeSatellite(uuid,
                        (ISatellite) body, rovers,
                        new SpaceOperation(
                                EnumOperation.WAIT
                        )
                );
                SpaceNet.instance.getFakeSpaceSystem().addFakeSatellite(fakeSatellite);
                IRocketLaunchPad rocketLaunchPad = SpaceNet.instance.getFakeSpaceSystem().getRocketPadMap().get(uuid);
                rocketLaunchPad.addDataRocket(fakeSatellite.getRover().getItemStack());
                SpaceNet.instance.getFakeSpaceSystem().getBodyMap().computeIfAbsent(uuid, l -> new LinkedList<>()).add(
                        fakeSatellite);
                SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(uuid).put(body.getName(), fakeSatellite.getSpaceOperation());
            }
            if (body instanceof IAsteroid) {
                UUID uuid = table.getPlayer();
                final FakeAsteroid fakeSatellite = new FakeAsteroid(uuid,
                        (IAsteroid) body, rovers,
                        new SpaceOperation(
                                EnumOperation.WAIT
                        )
                );
                SpaceNet.instance.getFakeSpaceSystem().addFakeAsteroid(fakeSatellite);
                IRocketLaunchPad rocketLaunchPad = SpaceNet.instance.getFakeSpaceSystem().getRocketPadMap().get(uuid);
                rocketLaunchPad.addDataRocket(fakeSatellite.getRover().getItemStack());
                SpaceNet.instance.getFakeSpaceSystem().getBodyMap().computeIfAbsent(uuid, l -> new LinkedList<>()).add(
                        fakeSatellite);
                SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(uuid).put(body.getName(), fakeSatellite.getSpaceOperation());
            }
            IRocketLaunchPad rocketLaunchPad = SpaceNet.instance.getFakeSpaceSystem().getRocketPadMap().get(table.getPlayer());
            rocketLaunchPad.consumeRover();
        }
    }

    @Override
    public boolean canSendingOperation(final IRovers rovers, final IBody body, final IResearchTable table) {
        final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem().getBodyMap().computeIfAbsent(
                table.getPlayer(),
                k -> new LinkedList<>()
        );
        for (IFakeBody fakeBody : list) {
            if (fakeBody.matched(body.getName())) {
                return false;
            }
        }

        IRocketLaunchPad rocketLaunchPad = SpaceNet.instance.getFakeSpaceSystem().getRocketPadMap().get(table.getPlayer());
        if (rocketLaunchPad == null) {
            return false;
        }
        if (rovers == null) {
            return false;
        }
        if (FluidUtil.getFluidHandler(rovers.getItemStack()).orElse((IFluidHandlerItem) rovers.getItemStack().getItem()
                .initCapabilities(rovers.getItemStack(), rovers.getItemStack().getTag())).drain(10, IFluidHandler.FluidAction
                .SIMULATE).isEmpty()) {
            return false;
        }
        double data = SpaceNet.instance.getFakeSpaceSystem().getDataFromUUID(table.getPlayer()).computeIfAbsent(
                body.getName(),
                k -> 0.0);

        switch (rovers.getItem().getType()) {
            case ROVERS:
                if (data >= 0) {
                    break;
                }
            case PROBE:
                if (data >= 20) {
                    break;
                } else {
                    return false;
                }
            case SATELLITE:
                if (data >= 50) {
                    break;
                } else {
                    return false;
                }
            case ROCKET:
                if (data >= 80) {
                    break;
                } else {
                    return false;
                }
        }
        if (!ElectricItem.manager.canUse(rovers.getItemStack(), 10)) {
            return false;
        }
        if (body instanceof IPlanet) {
            return table.getLevelTable().ordinal() >= ((IPlanet) body).getLevels().ordinal() && rovers
                    .getItem()
                    .getLevel()
                    .getLevelsList()
                    .contains(((IPlanet) body).getLevels());
        }
        if (body instanceof ISatellite) {
            return table.getLevelTable().ordinal() >= ((ISatellite) body).getLevels().ordinal() && rovers
                    .getItem()
                    .getLevel()
                    .getLevelsList()
                    .contains(((ISatellite) body).getLevels());
        }
        if (body instanceof IAsteroid) {
            return table.getLevelTable().ordinal() >= ((IAsteroid) body).getLevels().ordinal() && rovers
                    .getItem()
                    .getLevel()
                    .getLevelsList()
                    .contains(((IAsteroid) body).getLevels());
        }
        return false;
    }

    @Override
    public void returnOperation(final IBody body, final IResearchTable table) {
        if (body instanceof IPlanet) {
            final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem()
                    .getBodyMap()
                    .get(table.getPlayer());
            IFakePlanet fakePlanet = null;
            for (IFakeBody fakeBody : list) {
                if (fakeBody.matched(body.getName())) {
                    fakePlanet = (IFakePlanet) fakeBody;
                    break;
                }
            }
            if (fakePlanet != null && fakePlanet.getTimerTo().canWork()) {
                fakePlanet.getTimerTo().setCanWork(false);
                fakePlanet.getTimerFrom().setCanWork(true);
                fakePlanet.getTimerFrom().getTimeFromTimerRemove(fakePlanet.getTimerTo());
            }
        } else if (body instanceof ISatellite) {
            final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem()
                    .getBodyMap()
                    .get(table.getPlayer());
            IFakeSatellite fakeSatellite = null;
            for (IFakeBody fakeBody : list) {
                if (fakeBody.matched(body.getName())) {
                    fakeSatellite = (IFakeSatellite) fakeBody;
                    break;
                }
            }
            if (fakeSatellite != null && fakeSatellite.getTimerTo().canWork()) {
                fakeSatellite.getTimerTo().setCanWork(false);
                fakeSatellite.getTimerFrom().setCanWork(true);
                fakeSatellite.getTimerFrom().getTimeFromTimerRemove(fakeSatellite.getTimerTo());
            }
        } else if (body instanceof IAsteroid) {
            final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem()
                    .getBodyMap()
                    .get(table.getPlayer());
            IFakeAsteroid fakeSatellite = null;
            for (IFakeBody fakeBody : list) {
                if (fakeBody.matched(body.getName())) {
                    fakeSatellite = (IFakeAsteroid) fakeBody;
                    break;
                }
            }
            if (fakeSatellite != null && fakeSatellite.getTimerTo().canWork()) {
                fakeSatellite.getTimerTo().setCanWork(false);
                fakeSatellite.getTimerFrom().setCanWork(true);
                fakeSatellite.getTimerFrom().getTimeFromTimerRemove(fakeSatellite.getTimerTo());
            }
        }
    }
}
