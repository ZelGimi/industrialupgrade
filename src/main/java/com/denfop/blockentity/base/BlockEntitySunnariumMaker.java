package com.denfop.blockentity.base;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.recipe.*;
import com.denfop.api.upgrades.EnumBlockEntityUpgrade;
import com.denfop.api.widget.EnumTypeSlot;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockSunnariumPanelMakerEntity;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuSunnariumMaker;
import com.denfop.inventory.Inventory;
import com.denfop.recipe.IInputHandler;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenSunnariumMaker;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.EnumSet;
import java.util.Set;

public class BlockEntitySunnariumMaker extends BlockEntityBaseSunnariumMaker implements IUpdateTick, IHasRecipe {
    public final com.denfop.render.animation.EnergyMatterVisual energyMatterVisual = new com.denfop.render.animation.EnergyMatterVisual();

    @Override
    public void updateField(String name, com.denfop.network.packet.CustomPacketBuffer buffer) {
        if (com.denfop.render.animation.EnergyMatterVisual.FIELD.equals(name)) {
            energyMatterVisual.receive(this, buffer);
            return;
        }
        super.updateField(name, buffer);
    }

    public final Inventory input_slot;

    public BlockEntitySunnariumMaker(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismInt("solarite_transformer_energy_per_tick", 1), ModConfig.mechanismInt("solarite_transformer_operation_length",
                300), 1, BlockSunnariumPanelMakerEntity.gen_sunnarium, pos, state);
        this.inputSlotA = new InventoryRecipes(this, "sunnurium", this);
        Recipes.recipes.addInitRecipes(this);
        this.componentProcess.setInvSlotRecipes(inputSlotA);
        this.input_slot = new Inventory(this, Inventory.TypeItemSlot.INPUT, 1) {
            @Override
            public ItemStack set(final int index, final ItemStack content) {
                super.set(index, content);
                if (this.get(0).isEmpty()) {
                    ((BlockEntitySunnariumMaker) this.base).inputSlotA.changeAccepts(ItemStack.EMPTY);
                } else {
                    ((BlockEntitySunnariumMaker) this.base).inputSlotA.changeAccepts(this.get(0));
                }
                return content;
            }

            @Override
            public EnumTypeSlot getTypeSlot() {
                return EnumTypeSlot.RECIPE_SCHEDULE;
            }

            @Override
            public boolean canPlaceItem(final int index, final ItemStack stack) {
                return stack.getItem() == IUItem.recipe_schedule.getItem();
            }
        };
    }

    public static void addSunnariumMaker(
            ItemStack container,
            ItemStack container1,
            ItemStack container2,
            ItemStack container3,
            ItemStack output
    ) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        TagKey<Item> name1 = null;
        TagKey<Item> name2 = null;
        TagKey<Item> name3 = null;
        TagKey<Item> name4 = null;
        if (!container.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList().isEmpty()) {
            name1 = container.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList()
                    .get(0);
        }
        if (!container1.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList().isEmpty()) {
            name2 = container1.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList()
                    .get(0);
        }
        if (!container2.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList().isEmpty()) {
            name3 = container2.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList()
                    .get(0);
        }
        if (!container3.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList().isEmpty()) {
            name4 = container3.getTags().filter(itemTagKey -> itemTagKey.location().getPath().split("/").length > 1).toList()
                    .get(0);
        }
        Recipes.recipes.addRecipe(
                "sunnurium",
                new BaseMachineRecipe(
                        new Input(
                                name1 == null ? input.getInput(container) : input.getInput(name1, container.getCount()),
                                name2 == null ? input.getInput(container1) : input.getInput(name2, container1.getCount()),
                                name3 == null ? input.getInput(container2) : input.getInput(name3, container2.getCount()),
                                name4 == null ? input.getInput(container3) : input.getInput(name4, container3.getCount())

                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (!this.getWorld().isClientSide) {
            if (this.input_slot.isEmpty()) {
                (this).inputSlotA.changeAccepts(ItemStack.EMPTY);
            } else {
                (this).inputSlotA.changeAccepts(this.input_slot.get(0));
            }
        }
    }

    public MultiBlockEntity getTeBlock() {
        return BlockSunnariumPanelMakerEntity.gen_sunnarium;
    }

    public BlockTileEntity getBlock() {
        return IUItem.sunnariumpanelmaker.getBlock();
    }

    public void init() {
        addSunnariumMaker(
                new ItemStack(IUItem.sunnarium.getStack(4), 4),
                new ItemStack(Items.GLOWSTONE_DUST),
                new ItemStack(Items.QUARTZ),
                new ItemStack(IUItem.iuingot.getStack(3)),
                new ItemStack(IUItem.sunnarium.getStack(3))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(0)),
                new ItemStack(Items.IRON_INGOT),
                new ItemStack(IUItem.iuingot.getStack(1)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(0))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(1)),
                IUItem.bronzeIngot,
                new ItemStack(IUItem.alloysingot.getStack(7)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(1))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(2)),
                new ItemStack(IUItem.iuingot.getStack(13)),
                new ItemStack(IUItem.alloysingot.getStack(3)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(2))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(3)),
                IUItem.leadIngot,
                new ItemStack(IUItem.iuingot.getStack(4)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(3))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(4)),
                new ItemStack(Items.PRISMARINE_SHARD),
                new ItemStack(Items.EMERALD),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(4))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(5)),
                new ItemStack(Items.ENDER_PEARL),
                new ItemStack(Items.BLAZE_ROD),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(5))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(6)),
                new ItemStack(Items.QUARTZ),
                new ItemStack(Items.ENDER_EYE),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(6))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(7)),
                new ItemStack(IUItem.alloysingot.getStack(1)),
                new ItemStack(IUItem.alloysingot.getStack(8)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(7))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(8)),
                new ItemStack(IUItem.alloysingot.getStack(6)),
                new ItemStack(IUItem.alloysingot.getStack(2)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(8))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(9)),
                new ItemStack(IUItem.nuclear_res.getStack(9)),
                new ItemStack(IUItem.photoniy.getItem()),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(9))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(10)),
                new ItemStack(IUItem.neutroniumingot.getItem()),
                new ItemStack(Items.CHORUS_FRUIT),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(10))
        );
        addSunnariumMaker(

                new ItemStack(IUItem.core.getStack(11)),
                new ItemStack(IUItem.alloysingot.getStack(5)),
                new ItemStack(IUItem.alloysingot.getStack(4)),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(11))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(12)),
                new ItemStack(IUItem.alloysingot.getStack(0)),
                new ItemStack(Items.WITHER_SKELETON_SKULL),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(12))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.core.getStack(13)),
                new ItemStack(IUItem.alloysingot.getStack(9)),
                new ItemStack(Items.NETHER_STAR),
                new ItemStack(IUItem.sunnarium.getStack(0)),
                new ItemStack(IUItem.excitednucleus.getStack(13))
        );
        addSunnariumMaker(
                new ItemStack(IUItem.crafting_elements.getStack(282), 4),
                new ItemStack(IUItem.crafting_elements.getStack(319)),
                new ItemStack(IUItem.crafting_elements.getStack(386), 2),
                new ItemStack(IUItem.crafting_elements.getStack(434)),
                new ItemStack(IUItem.crafting_elements.getStack(320))
        );
    }

    public String getInventoryName() {
        return Localization.translate("blockSunnariumMaker.name");
    }

    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<?>> getGui(Player entityPlayer, ContainerMenuBase<?> isAdmin) {
        return new ScreenSunnariumMaker((ContainerMenuSunnariumMaker) isAdmin);
    }

    public ContainerMenuSunnariumMaker getGuiContainer(Player entityPlayer) {
        return new ContainerMenuSunnariumMaker(entityPlayer, this);
    }

    public String getStartSoundFile() {
        return null;
    }

    public String getInterruptSoundFile() {
        return "Machines/InterruptOne.ogg";
    }

    public float getWrenchDropRate() {
        return 0.85F;
    }

    public Set<EnumBlockEntityUpgrade> getUpgradableProperties() {
        return EnumSet.of(EnumBlockEntityUpgrade.Processing, EnumBlockEntityUpgrade.Transformer,
                EnumBlockEntityUpgrade.EnergyStorage, EnumBlockEntityUpgrade.ItemExtract, EnumBlockEntityUpgrade.ItemInput
        );
    }

    @Override
    public void onUpdate() {
    }

    @Override
    public MachineRecipe getRecipeOutput() {
        return this.output;
    }

    @Override
    public void setRecipeOutput(final MachineRecipe output) {
        this.output = output;
    }
}
