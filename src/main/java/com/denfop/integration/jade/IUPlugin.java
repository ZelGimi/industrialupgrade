package com.denfop.integration.jade;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.collision.BlockEntityCollisionProxy;
import com.denfop.blocks.*;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class IUPlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(BlockComponentProvider.INSTANCE, BlockEntityBase.class);
        registration.registerBlockDataProvider(BlockComponentProvider.INSTANCE, BlockEntityCollisionProxy.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(BlockComponentProvider.INSTANCE, BlockTileEntity.class);
        registration.registerBlockComponent(BlockComponentProvider.INSTANCE, BlockCollisionProxy.class);

        registration.registerBlockComponent(DepositsComponentProvider.INSTANCE, BlockDeposits.class);
        registration.registerBlockComponent(DepositsComponentProvider.INSTANCE, BlockDeposits1.class);
        registration.registerBlockComponent(DepositsComponentProvider.INSTANCE, BlockDeposits2.class);
    }
}
