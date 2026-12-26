package com.denfop.blockentity.mechanism;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.blockentity.base.BlockEntityElectricMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.ComponentBaseEnergy;
import com.denfop.componets.Energy;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuPalletGenerator;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import java.io.IOException;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenPalletGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;

public class BlockEntityPalletGenerator extends BlockEntityElectricMachine {
    public static Map<ItemStack, Double> integerMap = new HashMap<>();
    public final Inventory slot;
    public final ComponentBaseEnergy rad;
    public boolean update = true;
    public double generate = 0;
    private int rtgVisualState;
    private int rtgLastState = -1;
    private long rtgLastSent = Long.MIN_VALUE;
    private long rtgLastCheck = Long.MIN_VALUE;
    private long rtgVisualTick = Long.MIN_VALUE;

    public int getRtgVisualState() {
        return rtgVisualState;
    }

    public long getRtgVisualTick() {
        return rtgVisualTick;
    }

    private void syncRtgVisual(double generated) {
        long now = level.getGameTime();
        if (rtgLastCheck != Long.MIN_VALUE && now - rtgLastCheck < 5) {
            return;
        }
        rtgLastCheck = now;
        int state = (int) Math.round(Math.max(0, Math.min(1, generated / 500.0)) * 100);
        for (int i = 0; i < 6; i++) {
            if (!slot.get(i).isEmpty()) {
                state |= 1 << (8 + i);
            }
        }
        if (state != rtgLastState || rtgLastSent == Long.MIN_VALUE || now - rtgLastSent >= 40) {
            new PacketUpdateFieldTile(this, "iu_rtg_visual_v1", state);
            rtgLastState = state;
            rtgLastSent = now;
        }
    }

    @Override
    public void updateField(String name, CustomPacketBuffer is) {
        if ("iu_rtg_visual_v1".equals(name)) {
            try {
                rtgVisualState = (Integer) DecoderHandler.decode(is);
                rtgVisualTick = level == null ? Long.MIN_VALUE : level.getGameTime();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        super.updateField(name, is);
    }

    public BlockEntityPalletGenerator(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("radioisotope_thermoelectric_generator_energy_storage", 0.0D), 14,
                0, BlockBaseMachine3Entity.pallet_generator, pos, state);
        this.energy = this.addComponent(Energy.asBasicSource(this, 5000000, tier));
        this.rad = this.addComponent(ComponentBaseEnergy.asBasicSink(EnergyType.RADIATION, this, 1000000D));
        this.slot = new Inventory(this, Inventory.TypeItemSlot.INPUT, 6)

        {
            @Override
            public boolean canPlaceItem(final int index, final ItemStack stack) {
                return getPelletCoefficient(stack) > 0;
            }

            @Override
            public ItemStack set(final int index, final ItemStack content) {
                super.set(index, content);
                BlockEntityPalletGenerator tile = (BlockEntityPalletGenerator) this.base;
                tile.update = true;
                return content;
            }
        };
        this.slot.setStackSizeLimit(1);
    }

    public static synchronized void init() {
        if (!integerMap.isEmpty())
            return;
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.nuclear_res.getStack(8)), 1.1);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(8)), 1.2);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.nuclear_res.getStack(9)), 1.3);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(4)), 1.6);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(0)), 1.75);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(1)), 1.9);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(9)), 2.05);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(2)), 2.2);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(3)), 2.45);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(6)), 2.7);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(7)), 2.85);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(10)), 3.162);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(5)), 3.32);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(11)), 3.7);
        BlockEntityPalletGenerator.integerMap.put(new ItemStack(IUItem.pellets.getStack(12)), 4d);
    }

    public static double getPelletCoefficient(ItemStack stack) {
        if (stack == null || stack.isEmpty())
            return 0;
        init();
        for (Map.Entry<ItemStack, Double> entry : integerMap.entrySet()) {
            if (entry.getKey().is(stack.getItem()))
                return entry.getValue();
        }
        return 0;
    }

    public static double radiationPerCycle(double coefficient) {
        return coefficient > 0 ? 20000 / Math.ceil(coefficient) : 0;
    }

    public static double combinedCoefficient(double coefficient, int count) {
        if (coefficient <= 0 || count <= 0)
            return 0;
        double result = coefficient;
        for (int i = 1; i < count; i++)
            result *= coefficient;
        return result;
    }

    public static String formatRadiation(double amount) {
        return String.format(java.util.Locale.ROOT, "%.2f", amount);
    }

    @Override
    public ContainerMenuPalletGenerator getGuiContainer(final Player var1) {
        return new ContainerMenuPalletGenerator(this, var1);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenPalletGenerator((ContainerMenuPalletGenerator) menu);
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        double generatedForVisual = 0;
        if (this.update) {
            this.update = false;
            double num = 0;
            this.generate = 0;
            for (ItemStack stack : this.slot) {
                double coefficient = getPelletCoefficient(stack);
                if (coefficient > 0)
                    num = num == 0 ? coefficient : num * coefficient;
            }
            if (num != 0) {
                this.generate = radiationPerCycle(num);
            }
        }
        if (this.generate != 0) {
            double num = this.energy.getFreeEnergy() / 50;
            if (num >= 1) {
                double num1 = this.rad.getEnergy() / this.generate;
                if (num1 >= 1) {
                    double num2 = Math.min(Math.min(num, num1), 10);
                    this.rad.useEnergy(num2 * this.generate);
                    this.energy.addEnergy(num2 * 50);
                    generatedForVisual = num2 * 50;
                    this.setActive(true);
                } else {
                    this.setActive(false);
                }
            } else {
                this.setActive(false);
            }
        } else {
            this.setActive(false);
        }
        syncRtgVisual(generatedForVisual);
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.pallet_generator;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }
}
