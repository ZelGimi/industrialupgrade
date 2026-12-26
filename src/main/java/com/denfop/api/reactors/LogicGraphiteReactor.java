package com.denfop.api.reactors;

import com.denfop.blocks.FluidName;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.HashMap;
import java.util.Map;

public class LogicGraphiteReactor extends LogicReactor {

    private final IGraphiteReactor graphiteReactor;
    public double temp_heat = 0;
    Map<Integer, Double> mapGraphiteConsume;

    public LogicGraphiteReactor(final IGraphiteReactor advReactor) {
        super(advReactor);
        this.graphiteReactor = advReactor;
    }

    @Override
    public void calculateComponent() {
        super.calculateComponent();
        mapGraphiteConsume = new HashMap<>();
        for (int i = 0; i < this.x; i++) {
            double col = 0;
            for (LogicComponent component : this.rodsList) {
                if (component.getX() == i) {
                    col += (component.heat * 0.83) / 160;
                }
            }
            mapGraphiteConsume.put(i, col);
        }
    }

    @Override
    public void onTick() {
        if (this.rodsList.isEmpty()) {

            if (this.temp_heat >= 1) {
                temp_heat -= rand.nextInt((int) this.temp_heat);
            }
            this.reactor.setOutput(0);
        } else {
            if (this.graphiteReactor.canWorkWithGraphite()) {
                super.onTick();
                if (!this.graphiteReactor.isFull()) {
                    return;
                }
                if (temp_heat < getMaxHeat() && getMaxHeat() != 0) {
                    double temp = getMaxHeat() - temp_heat;
                    temp_heat += rand.nextInt(Math.max((int) temp, 1));
                }
                temp_heat = this.graphiteReactor.workCoolant(temp_heat);
                for (int i = 0; i < reactor.getWidth(); i++) {
                    if (this.mapGraphiteConsume.get(i) == 0) {
                        continue;
                    }
                    double col = this.mapGraphiteConsume.get(i);
                    if (graphiteReactor.getFuelGraphite(i) > col) {
                        graphiteReactor.consumeFuelGraphite(i, col);
                        final int level = this.graphiteReactor.getLevelGraphite(i);
                        int coolant = (int) (col * level);
                        boolean hasWater = this.graphiteReactor.getWaterTank().getFluidAmount() >= col * level;
                        if (hasWater && !makeSteam(coolant)) {
                            temp_heat += rand.nextInt(50);
                            continue;
                        }
                        if (hasWater && temp_heat > getMaxHeat()) {
                            temp_heat = Math.max(0, temp_heat - rand.nextInt(Math.max(1, (int) (temp_heat - getMaxHeat()))));
                        }

                        var oxide = this.graphiteReactor.getOxideTank();
                        if (oxide.getCapacity() - oxide.getFluidAmount() < col * level) {
                            if (!hasWater) temp_heat += rand.nextInt(100);
                        } else if (this.graphiteReactor.getSteamTank().getFluidAmount() < col) {
                            if (!hasWater) temp_heat += rand.nextInt(50);
                        } else if (makeOxygen((int) col, coolant)) {
                            temp_heat = Math.max(0, temp_heat - rand.nextInt(Math.max(1, (int) (10 * col))));
                        }
                    } else {
                        if (!graphiteReactor.getGraphite(i).isEmpty()) {
                            graphiteReactor.consumeGraphite(i);
                            if (graphiteReactor.getFuelGraphite(i) < col) {
                                temp_heat += rand.nextInt(100);
                            } else {
                                graphiteReactor.consumeFuelGraphite(i, col);

                            }
                        } else {
                            temp_heat += rand.nextInt((int) (30 * col));
                        }
                    }
                }
            } else {

                temp_heat += rand.nextInt(200);
                this.reactor.setOutput(0);
            }
            if (temp_heat < 0) {
                temp_heat = 0;
            }
            graphiteReactor.setHeat(temp_heat);
        }
    }

    public double getTemp_heat() {
        return temp_heat;
    }

    public void setTemp_heat(final double temp_heat) {
        this.temp_heat = temp_heat;
    }

    private boolean makeSteam(int amount) {
        var water = graphiteReactor.getWaterTank().getMenuTransferHandler();
        var steam = graphiteReactor.getSteamTank().getMenuTransferHandler();
        try (Transaction transaction = Transaction.openRoot()) {
            if (water.extract(0, FluidResource.of(Fluids.WATER), amount, transaction) != amount
                    || steam.insert(0, FluidResource.of(FluidName.fluidsteam.getInstance().get()), amount, transaction) != amount) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    private boolean makeOxygen(int steamAmount, int gasAmount) {
        var steam = graphiteReactor.getSteamTank().getMenuTransferHandler();
        var carbonDioxide = graphiteReactor.getCoalDioxideTank().getMenuTransferHandler();
        var oxygen = graphiteReactor.getOxideTank().getMenuTransferHandler();
        var carbon = carbonDioxide.getResource(0);
        if (carbon.isEmpty()) return false;
        try (Transaction transaction = Transaction.openRoot()) {
            if (steam.extract(0, FluidResource.of(FluidName.fluidsteam.getInstance().get()), steamAmount, transaction) != steamAmount
                    || carbonDioxide.extract(0, carbon, gasAmount, transaction) != gasAmount
                    || oxygen.insert(0, FluidResource.of(FluidName.fluidoxygen.getInstance().get()), gasAmount, transaction) != gasAmount) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }
}
