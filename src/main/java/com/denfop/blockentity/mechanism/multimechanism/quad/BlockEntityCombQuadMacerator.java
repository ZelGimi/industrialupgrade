package com.denfop.blockentity.mechanism.multimechanism.quad;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.base.BlockEntityMultiMachine;
import com.denfop.blockentity.base.EnumMultiMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockMoreMachine1Entity;
import com.denfop.componets.AirPollutionComponent;
import com.denfop.componets.SoilPollutionComponent;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntityCombQuadMacerator extends BlockEntityMultiMachine {
    private final SoilPollutionComponent pollutionSoil;
    private final AirPollutionComponent pollutionAir;

    public BlockEntityCombQuadMacerator(BlockPos pos, BlockState state) {
        super(
                EnumMultiMachine.COMB_QUAD_MACERATOR.usagePerTick,
                EnumMultiMachine.COMB_QUAD_MACERATOR.lenghtOperation, BlockMoreMachine1Entity.quad_comb_macerator,
                pos, state
        );
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("comb_quad_macerator_soil_pollution_amount",
                0.025D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("comb_quad_macerator_air_pollution_amount",
                0.05D)));
    }

    public MultiBlockEntity getTeBlock() {
        return BlockMoreMachine1Entity.quad_comb_macerator;
    }

    public BlockTileEntity getBlock() {
        return IUItem.machines_base1.getBlock(getTeBlock().getId());
    }

    @Override
    public EnumMultiMachine getMachine() {
        return EnumMultiMachine.COMB_QUAD_MACERATOR;
    }

    public String getInventoryName() {
        return Localization.translate("iu.blockCombMacerator3.name");
    }

    public String getStartSoundFile() {
        return "Machines/MaceratorOp.ogg";
    }

    public String getInterruptSoundFile() {
        return "Machines/InterruptOne.ogg";
    }
}
