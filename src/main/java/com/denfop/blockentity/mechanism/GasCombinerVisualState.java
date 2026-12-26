package com.denfop.blockentity.mechanism;

import com.denfop.api.recipe.BaseFluidMachineRecipe;
import com.denfop.network.packet.PacketUpdateFieldTile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.fluids.FluidStack;
import com.denfop.api.transfer.MachineFluidTank;

public final class GasCombinerVisualState {
    public static final String FIELD = "gasCombinerVisual";
    private CompoundTag snapshot = new CompoundTag();
    private CompoundTag lastSent = new CompoundTag();
    private long lastSend = Long.MIN_VALUE;
    private final float[] gauge = new float[4],
            previousGauge = new float[4],
            desired = new float[3];
    private boolean initialized, working, fast;
    private float phase, targetPhase, inlet, previousInlet, outlet, previousOutlet;
    private float motion, previousMotion;
    private int inputA, inputB, product;

    private static float clamp(float x) {
        return Math.max(0F, Math.min(1F, x));
    }

    private static float smooth(float x) {
        x = clamp(x);
        return x * x * (3F - 2F * x);
    }

    private static float near(float a, float b, float factor) {
        return a + (b - a) * factor;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * clamp(t);
    }

    private static int fluidId(FluidStack stack) {
        return stack.isEmpty() ? 0 : BuiltInRegistries.FLUID.getId(stack.getFluid()) + 1;
    }

    private static int fill(MachineFluidTank tank) {
        return Math.round(
                clamp(tank.getFluidAmount() / (float) Math.max(1, tank.getCapacity())) * 1000F);
    }

    public CompoundTag snapshot() {
        return snapshot;
    }

    public int inputA() {
        return inputA;
    }

    public int inputB() {
        return inputB;
    }

    public int product() {
        return product;
    }

    public float gauge(int index, float partial) {
        return lerp(previousGauge[index], gauge[index], partial);
    }

    public float inlet(float partial) {
        return lerp(previousInlet, inlet, partial);
    }

    public float outlet(float partial) {
        return lerp(previousOutlet, outlet, partial);
    }

    public float motion(float partial) {
        return lerp(previousMotion, motion, partial);
    }

    public float mix() {
        return fast ? .8F : smooth((phase - .18F) / .62F);
    }

    public void publish(BlockEntityGasCombiner tile, boolean active, int progress, int length) {
        if (!(tile.getLevel() instanceof ServerLevel level)) return;
        BaseFluidMachineRecipe recipe = tile.fluid_handler.output();
        FluidStack output =
                recipe != null && !recipe.output_fluid.isEmpty()
                        ? recipe.output_fluid.get(0)
                        : tile.fluidTank3.getFluid();
        CompoundTag data = new CompoundTag();
        data.putInt("a", fluidId(tile.fluidTank1.getFluid()));
        data.putInt("b", fluidId(tile.fluidTank2.getFluid()));
        data.putInt("c", fluidId(output));
        data.putInt("fa", fill(tile.fluidTank1));
        data.putInt("fb", fill(tile.fluidTank2));
        data.putInt("fc", fill(tile.fluidTank3));
        data.putInt("phase", Math.round(clamp(progress / (float) Math.max(1, length)) * 1000F));
        data.putBoolean("active", active);
        data.putBoolean("fast", length <= 8);
        snapshot = data;
        long time = level.getGameTime();
        boolean transition =
                lastSend == Long.MIN_VALUE
                        || data.getBooleanOr("active", false)
                                != lastSent.getBooleanOr("active", false)
                        || data.getBooleanOr("fast", false) != lastSent.getBooleanOr("fast", false)
                        || data.getIntOr("a", 0) != lastSent.getIntOr("a", 0)
                        || data.getIntOr("b", 0) != lastSent.getIntOr("b", 0)
                        || data.getIntOr("c", 0) != lastSent.getIntOr("c", 0);
        if (!data.equals(lastSent) && (transition || time - lastSend >= (active ? 3 : 10))) {
            new PacketUpdateFieldTile(tile, FIELD, data);
            lastSent = data;
            lastSend = time;
        }
    }

    public void accept(CompoundTag data, boolean initial) {
        if (data == null) return;
        working = data.getBooleanOr("active", false);
        fast = data.getBooleanOr("fast", false);
        inputA = data.getIntOr("a", 0);
        inputB = data.getIntOr("b", 0);
        product = data.getIntOr("c", 0);
        desired[0] = clamp(data.getIntOr("fa", 0) / 1000F);
        desired[1] = clamp(data.getIntOr("fb", 0) / 1000F);
        desired[2] = clamp(data.getIntOr("fc", 0) / 1000F);
        float next = clamp(data.getIntOr("phase", 0) / 1000F);
        if (initial || next < targetPhase || !working) phase = next;
        targetPhase = next;
        if (initial || !initialized) {
            phase = targetPhase;
            for (int i = 0; i < 3; i++) previousGauge[i] = gauge[i] = desired[i];
            previousGauge[3] = gauge[3] = working ? .35F + .55F * mix() : 0F;
            previousInlet = inlet = working ? 1F : 0F;
            previousOutlet = outlet = working ? (fast ? 1F : smooth((phase - .64F) / .28F)) : 0F;
            initialized = true;
        }
    }

    public void tickClient() {
        for (int i = 0; i < 4; i++) previousGauge[i] = gauge[i];
        previousInlet = inlet;
        previousOutlet = outlet;
        previousMotion = motion;
        phase = near(phase, targetPhase, .48F);
        float feedTarget =
                working ? (fast ? 1F : .45F + .55F * (1F - smooth((phase - .6F) / .4F))) : 0F;
        float outTarget = working ? (fast ? 1F : smooth((phase - .57F) / .34F)) : 0F;
        inlet = near(inlet, feedTarget, .28F);
        outlet = near(outlet, outTarget, .28F);
        for (int i = 0; i < 3; i++) gauge[i] = near(gauge[i], desired[i], .25F);

        gauge[3] = near(gauge[3], working ? .28F + .60F * mix() : 0F, .22F);
        float velocity = Math.max(inlet, outlet);
        if (velocity > .008F) motion += .055F * velocity;
        if (motion > 1200F) {
            motion -= 1200F;
            previousMotion -= 1200F;
        }
    }
}
