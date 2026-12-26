package com.denfop.blockentity.mechanism.multimechanism.triple;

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

public class BlockEntityTripleCombRecycler extends BlockEntityMultiMachine {
    private final SoilPollutionComponent pollutionSoil;
    private final AirPollutionComponent pollutionAir;

    public BlockEntityTripleCombRecycler(BlockPos pos, BlockState state) {
        super(
                EnumMultiMachine.TRIPLE_COMB_RRECYCLER.usagePerTick,
                EnumMultiMachine.TRIPLE_COMB_RRECYCLER.lenghtOperation, BlockMoreMachine1Entity.triple_comb_recycler,
                pos, state
        );
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("advanced_combined_recycler_soil_pollution_amount",
                0.05D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("advanced_combined_recycler_air_pollution_amount",
                0.075D)));
    }

    public MultiBlockEntity getTeBlock() {
        return BlockMoreMachine1Entity.triple_comb_recycler;
    }

    public BlockTileEntity getBlock() {
        return IUItem.machines_base1.getBlock(getTeBlock().getId());
    }

    public void initiate(int soundEvent) {
        if (this.getWorld().getGameTime() % 40 == 0) {
            super.initiate(soundEvent);
        }
    }

    @Override
    public EnumMultiMachine getMachine() {
        return EnumMultiMachine.TRIPLE_COMB_RRECYCLER;
    }

    public String getInventoryName() {
        return Localization.translate("iu.blockCombRecycler1.name");
    }

    public String getStartSoundFile() {
        return "Machines/RecyclerOp.ogg";
    }

    public String getInterruptSoundFile() {
        return "Machines/InterruptOne.ogg";
    }
}
