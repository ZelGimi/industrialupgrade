package com.denfop.blocks.blockitem;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.componets.ComponentBaseEnergy;
import com.denfop.blockentity.transport.tiles.BlockEntityUniversalCable;
import com.denfop.blockentity.transport.tiles.BlockEntityRadPipes;
import com.denfop.blockentity.mechanism.BlockEntityWirelessMineralQuarry;
import com.denfop.blockentity.mechanism.BlockEntityWirelessGasPump;
import com.denfop.blockentity.mechanism.BlockEntityWirelessOilPump;
import com.denfop.blockentity.mechanism.BlockEntityWirelessControllerReactors;
import com.denfop.blockentity.base.BlockEntityWirelessHeatController;
import com.denfop.blockentity.base.BlockEntityWirelessGraphiteController;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.geothermalpump.BlockEntityGeothermalController;
import com.denfop.blockentity.gasturbine.BlockEntityGasTurbineController;
import com.denfop.blockentity.chemicalplant.BlockEntityChemicalPlantController;
import com.denfop.blockentity.cyclotron.BlockEntityCyclotronController;
import com.denfop.blockentity.gaswell.BlockEntityGasWellController;
import com.denfop.blockentity.quarry_earth.BlockEntityEarthQuarryController;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.api.multiblock.preview.MultiblockPreviewScreens;
import com.denfop.api.multiblock.preview.TestMultiblockStructures;
import com.denfop.blockentity.base.FakePlayerSpawner;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.utils.Keyboard;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.List;

import static com.denfop.utils.KeyboardClient.armormode;

public class ItemBlockTileEntity<T extends Enum<T> & MultiBlockEntity> extends ItemBlockCore<T> {
    public final ResourceLocation identifier;

    public ItemBlockTileEntity(BlockTileEntity<T> p_40565_, T element, ResourceLocation identifier) {
        super(p_40565_, element, new Properties().tab(element.getCreativeTab()));
        p_40565_.setItem(this);
        this.identifier = identifier;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_40569_, NonNullList<ItemStack> p_40570_) {
        if (this.allowedIn(p_40569_) && getElement().hasItem()) {
            p_40570_.add(new ItemStack(this));
            if (getElement().hasOtherVersion()) {
                p_40570_.addAll(getElement().getOtherVersion(new ItemStack(this)));
            }
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack p_40572_, @Nullable Level p_40573_, List<Component> p_40574_, TooltipFlag p_40575_) {
        MultiBlockEntity block = this.getTeBlock(p_40572_);
        if (block != null && block.getDummyTe() != null) {
            List<String> stringList = new LinkedList<>();
            if (block.getDummyTe() instanceof IMainMultiBlock block1) {
                p_40574_.add(
                        Component.translatable(
                                "iu.multiblock.open_preview_hint",
                                Component.translatable("key.keyboard.left.shift"),
                                armormode.getTranslatedKeyMessage()
                        )
                );

                if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) && Keyboard.isKeyDown(armormode.getKey().getValue())) {
                    MultiblockPreviewScreens.open(
                            Component.translatable("iu.multiblock.title"),
                            TestMultiblockStructures.createTestModel(
                                    block1.getMultiBlockStucture().getItemStackMap(),
                                    block1.getMultiBlockStucture().getRotationMap()
                            )
                    );
                }
            }
            block.getDummyTe().addInformation(p_40572_, stringList);
            for (String s : stringList)
                p_40574_.add(Component.literal(s));

            final BlockEntityBase tooltipTile = block.getDummyTe();
            if (tooltipTile.getComponentList().stream().anyMatch(component ->
                    component instanceof ComponentBaseEnergy energy && energy.getType() == EnergyType.RADIATION)) {
                p_40574_.add(Component.translatable("iu.mechanics_tooltip.radiation.break")
                        .withStyle(net.minecraft.ChatFormatting.RED));
            } else if (tooltipTile instanceof BlockEntityRadPipes || tooltipTile instanceof BlockEntityUniversalCable) {
                p_40574_.add(Component.translatable("iu.mechanics_tooltip.radiation.pipe"));
            }

            appendMultiblockOperationGuide(tooltipTile, p_40574_);

            if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                if (tooltipTile instanceof BlockEntityWirelessOilPump
                        || tooltipTile instanceof BlockEntityWirelessGasPump
                        || tooltipTile instanceof BlockEntityWirelessMineralQuarry) {
                    p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.survey"));
                    p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.bind"));
                    if (tooltipTile instanceof BlockEntityWirelessOilPump) {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.oil"));
                    } else if (tooltipTile instanceof BlockEntityWirelessGasPump) {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.gas"));
                    } else {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.mineral"));
                    }
                    p_40574_.add(Component.translatable("iu.mechanics_tooltip.wireless.start"));
                } else if (tooltipTile instanceof BlockEntityWirelessControllerReactors
                        || tooltipTile instanceof BlockEntityWirelessGraphiteController
                        || tooltipTile instanceof BlockEntityWirelessHeatController) {
                    p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.bind"));
                    if (tooltipTile instanceof BlockEntityWirelessControllerReactors) {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.general"));
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.open"));
                    } else if (tooltipTile instanceof BlockEntityWirelessGraphiteController) {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.graphite"));
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.open_rod"));
                    } else {
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.heat"));
                        p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.open_rod"));
                    }
                    p_40574_.add(Component.translatable("iu.mechanics_tooltip.reactor.loaded"));
                }
            }
        }
    }

    private static void appendMultiblockOperationGuide(BlockEntityBase tile, List<Component> tooltip) {
        final String key;
        final int lines;
        if (tile instanceof BlockEntityEarthQuarryController) {
            key = "quarry.guide.earth_quarry";
            lines = 9;
        } else if (tile instanceof BlockEntityGasWellController) {
            key = "quarry.guide.gas_well";
            lines = 6;
        } else if (tile instanceof BlockEntityCyclotronController) {
            key = "iu.cyclotron.info";
            lines = 7;
        } else if (tile instanceof BlockEntityChemicalPlantController) {
            key = "guide.chemicalplant";
            lines = 5;
        } else if (tile instanceof BlockEntityGasTurbineController) {
            key = "quarry.guide.gasturbine";
            lines = 6;
        } else if (tile instanceof BlockEntityGeothermalController) {
            key = "guide.geothermalpump";
            lines = 5;
        } else {
            return;
        }
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Component.translatable("press.lshift"));
            return;
        }
        tooltip.add(Component.translatable(key).withStyle(net.minecraft.ChatFormatting.GOLD));
        for (int i = 1; i <= lines; i++) {
            tooltip.add(Component.translatable(key + i).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    public MultiBlockEntity getTeBlock(ItemStack stack) {
        return stack == null ? null : (!((BlockTileEntity) this.getBlock()).teInfo.getIdMap().isEmpty()) ?
                (MultiBlockEntity)((BlockTileEntity) this.getBlock()).getValue() : null;
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext pContext) {
        BlockPos blockpos = pContext.getClickedPos();
        Level level = pContext.getLevel();
        BlockState blockstate = level.getBlockState(blockpos);
        Block block = this.getBlock();
        MultiBlockEntity multiBlockEntity = getTeBlock(pContext.getItemInHand());
        Direction direction = pContext.getClickedFace();
        if (!multiBlockEntity.getDummyTe().canPlace(multiBlockEntity.getDummyTe(), blockpos, level, direction,
                pContext.getPlayer()))
            return null;
        return super.updatePlacementContext(pContext);
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext p_40613_) {
        BlockState blockstate = this.getBlock().getStateForPlacement(p_40613_);
        return blockstate != null && this.canPlace(p_40613_, blockstate) ? blockstate : null;
    }

    protected boolean canPlace(BlockPlaceContext pContext, BlockState pState) {
        Player player = pContext.getPlayer();
        CollisionContext collisioncontext = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        return (!this.mustSurvive() || pContext.replacingClickedOnBlock() || pState.canSurvive(pContext.getLevel(),
                pContext.getClickedPos())) && pContext.getLevel().isUnobstructed(pState, pContext.getClickedPos(),
                collisioncontext);
    }

    public String getDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("industrialupgrade", Registry.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "industrialupgrade." + pathBuilder.toString();
            if (this.getElement().hasUniqueName()) {
                this.nameItem = this.getElement().getUniqueName();
            }
        }

        return this.nameItem;
    }

    public boolean placeTeBlock(ItemStack stack, FakePlayerSpawner fakePlayer, Level world, BlockPos pos) {
        world.setBlock(pos, this.getBlock().defaultBlockState(), 11);
        this.getBlock().setPlacedBy(world, pos, this.getBlock().defaultBlockState(), fakePlayer, stack);
        return true;
    }
}
