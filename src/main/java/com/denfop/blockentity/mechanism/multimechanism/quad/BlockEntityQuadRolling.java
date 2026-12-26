package com.denfop.blockentity.mechanism.multimechanism.quad;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.base.BlockEntityMultiMachine;
import com.denfop.blockentity.base.EnumMultiMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockMoreMachine2Entity;
import com.denfop.componets.AirPollutionComponent;
import com.denfop.componets.SoilPollutionComponent;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntityQuadRolling extends BlockEntityMultiMachine {
    private final SoilPollutionComponent pollutionSoil;
    private final AirPollutionComponent pollutionAir;

    public BlockEntityQuadRolling(BlockPos pos, BlockState state) {
        super(
                EnumMultiMachine.QUAD_Rolling.usagePerTick,
                EnumMultiMachine.QUAD_Rolling.lenghtOperation, BlockMoreMachine2Entity.quad_rolling, pos, state
        );
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("perfect_rolling_machine_soil_pollution_amount",
                0.025D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("perfect_rolling_machine_air_pollution_amount",
                0.05D)));
    }

    public MultiBlockEntity getTeBlock() {
        return BlockMoreMachine2Entity.quad_rolling;
    }

    public BlockTileEntity getBlock() {
        return IUItem.machines_base2.getBlock(getTeBlock().getId());
    }

    public EnumMultiMachine getMachine() {
        return EnumMultiMachine.QUAD_Rolling;
    }

    public String getInventoryName() {
        return Localization.translate("iu.blockRolling3.name");
    }

    public String getInterruptSoundFile() {
        return "Machines/InterruptOne.ogg";
    }

    public String getStartSoundFile() {
        return "Machines/plate.ogg";
    }
}
