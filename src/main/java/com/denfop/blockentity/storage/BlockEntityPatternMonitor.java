package com.denfop.blockentity.storage;

import net.minecraft.world.inventory.AbstractContainerMenu;
import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.api.storage.ICraftMonitor;
import com.denfop.api.storage.IMonitor;
import com.denfop.api.storage.PatternItem;
import com.denfop.api.storage.StorageNetwork;
import com.denfop.api.storage.autocrafting.PatternStack;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.api.storage.autocrafting.TypeRecipe;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.componets.ComponentBaseEnergy;
import com.denfop.componets.ComponentStorageEnergy;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerPatternMonitor;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryPatternOutput;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenPatternMonitor;
import com.denfop.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

public class BlockEntityPatternMonitor extends BlockEntityInventory implements IMonitor, ICraftMonitor, IUpdatableTileEvent {
    private static final String PREFERRED_MODID = Constants.MOD_ID;
    public final InventoryPatternOutput inputItems;
    public final InventoryPatternOutput outputItems;
    public final Inventory patternItem;
    public final InventoryOutput patternItemOutput;
    private final ComponentBaseEnergy energy;
    public StorageNetwork network;
    public int sizeMode = 0;
    public int prevSizeMode = 0;
    public int decreasing = 0;
    public int viewMode = 0;
    public int modeCraft = 0;
    public int value1;
    public int value;
    public int fieldMode = 0;
    public String fieldString = "";
    public boolean checkField = true;
    private BaseMachineRecipe recipe;
    private ResourceLocation location;
    private boolean applyingJeiGrid;

    public BlockEntityPatternMonitor(BlockPos pos, BlockState state) {
        super(BlockStorageSystemEntity.pattern_monitor, pos, state);
        this.energy = this.addComponent(ComponentStorageEnergy.asBasicSink(EnergyType.STORAGE, this, 0));
        this.inputItems = new InventoryPatternOutput(this, 36)

        {
            @Override
            public ItemStack set(int index, ItemStack content) {
                ItemStack stack = super.set(index, content);
                if (!applyingJeiGrid)
                    updateCraft();
                return stack;
            }
        };
        this.outputItems = new InventoryPatternOutput(this, 36)

        {
            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return super.canPlaceItem(index, stack) && modeCraft != 0;
            }
        };
        this.patternItem = new Inventory(this, Inventory.TypeItemSlot.INPUT, 1)

        {
            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return stack.getItem() instanceof PatternItem && !((PatternItem) stack.getItem()).hasPattern(stack);
            }
        };
        this.patternItemOutput = new InventoryOutput(this, 1);
    }

    @Override
    public @NotNull
    <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction facing) {
        if (ForgeCapabilities.ITEM_HANDLER == cap)
            return LazyOptional.empty();
        return super.getCapability(cap, facing);
    }

    public MultiBlockEntity getTeBlock() {
        return BlockStorageSystemEntity.pattern_monitor;
    }

    public BlockTileEntity getBlock() {
        return IUItem.storageSystem.getBlock(getTeBlock());
    }

    @Override
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        super.addInformation(stack, tooltip);
        addStorageSystemConsumptionInformation(tooltip);
    }

    private void addStorageSystemConsumptionInformation(final List<String> tooltip) {
        tooltip.add(ChatFormatting.GOLD + Localization.translate("iu.storage_system.tooltip.header"));
        tooltip.add(ChatFormatting.GRAY + Localization.translate("iu.storage_system.tooltip.consumption")
                + ": " + ChatFormatting.YELLOW + formatStorageSystemPower(getRequiredPower()) + " "
                + Localization.translate("iu.storage_system.tooltip.unit"));
        tooltip.add(ChatFormatting.DARK_GRAY + Localization.translate("iu.storage_system.tooltip.consumption.description"));
    }

    private static String formatStorageSystemPower(final double value) {
        if (Math.abs(value - Math.rint(value)) < 0.000001D) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public double getRequiredPower() {
        return 1;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        updateCraft();
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (checkField) {
            if (this.fieldMode < 2)
                this.fieldString = "";
        }
        this.checkField = true;
    }

    private static TransientCraftingContainer createJeiCraftingInput(List<ItemStack> grid) {
        AbstractContainerMenu dummy = new AbstractContainerMenu(null, -1)

        {
            @Override
            public boolean stillValid(Player player) {
                return false;
            }

            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }
        };
        TransientCraftingContainer input = new TransientCraftingContainer(dummy, 3, 3);
        for (int i = 0; i < 9; i++)
            input.setItem(i, grid.get(i).copy());
        return input;
    }

    public boolean applyJeiCraftingGrid(ResourceLocation recipeId, List<ItemStack> grid) {
        if (!(level instanceof ServerLevel) || recipeId == null || grid.size() != 9)
            return false;
        for (ItemStack stack : grid)
            if (!stack.isEmpty() && stack.getCount() != 1)
                return false;
        CraftingRecipe selected = null;
        for (CraftingRecipe candidate : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (candidate.getId().equals(recipeId)) {
                selected = candidate;
                break;
            }
        }
        TransientCraftingContainer testGrid = createJeiCraftingInput(grid);
        if (selected == null || !selected.canCraftInDimensions(3, 3) || !selected.matches(testGrid, level))
            return false;
        if (selected.assemble(testGrid, level.registryAccess()).isEmpty())
            return false;
        applyingJeiGrid = true;
        try {
            modeCraft = 0;
            value = value1 = 0;
            inputItems.clear();
            outputItems.clear();
            for (int i = 0; i < 9; i++)
                inputItems.set(i, grid.get(i).copy());
        } finally {
            applyingJeiGrid = false;
        }
        updateCraft(recipeId);
        setChanged();
        return recipe != null;
    }

    public void updateCraft() {
        updateCraft(null);
    }

    private void updateCraft(ResourceLocation preferredRecipe) {
        if (!(level instanceof ServerLevel))
            return;
        ;
        if (this.modeCraft == 0) {
            RecipeManager recipeManager = level.getRecipeManager();
            Collection<CraftingRecipe> recipes = recipeManager.getAllRecipesFor(RecipeType.CRAFTING);

            if (this.inputItems.isEmpty()) {
                recipe = null;
                this.outputItems.clear();
                return;
            }
            recipe = null;
            List<ItemStack> subList = inputItems.subList(0, 9);
            TransientCraftingContainer crafingTable = createJeiCraftingInput(subList);
            for (CraftingRecipe recipe1 : recipes) {
                if ((preferredRecipe == null || recipe1.getId().equals(preferredRecipe)) && recipe1.matches(crafingTable,
                        level)) {
                    final ItemStack output = recipe1.assemble(crafingTable, this.getLevel().registryAccess());
                    List<IInputItemStack> list = new ArrayList<>();
                    for (ItemStack stack : collectWorkbenchInputs(inputItems.subList(0, 9))) {
                        list.add(Recipes.inputFactory.getInput(stack.copy()));
                    }
                    this.recipe = new BaseMachineRecipe(new Input(list), new RecipeOutput(null, output.copy()));
                    this.outputItems.clear();
                    this.outputItems.set(0, output.copy());
                    this.location = recipe1.getId();
                    break;
                }
            }
            if (recipe == null) {
                this.outputItems.clear();
            }
        } else {
            this.recipe = null;
        }
    }

    private static List<ItemStack> collectWorkbenchInputs(List<ItemStack> grid) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : grid) {
            if (stack.isEmpty())
                continue;
            boolean found = false;
            for (ItemStack counted : result) {
                if (ItemStack.isSameItemSameTags(counted, stack)) {
                    counted.grow(1);
                    found = true;
                    break;
                }
            }
            if (!found) {
                ItemStack copy = stack.copy();
                copy.setCount(1);
                result.add(copy);
            }
        }
        return result;
    }

    private ItemStack pickPreferred(List<ItemStack> list) {
        if (list == null || list.isEmpty())
            return ItemStack.EMPTY;

        for (ItemStack s : list) {
            if (s == null || s.isEmpty())
                continue;
            var key = BuiltInRegistries.ITEM.getKey(s.getItem());
            if (key != null && PREFERRED_MODID.equals(key.getNamespace())) {
                return s;
            }
        }

        for (ItemStack s : list) {
            if (s != null && !s.isEmpty())
                return s;
        }

        return list.get(0);
    }

    @Override
    public ContainerPatternMonitor getGuiContainer(Player var1) {
        return new ContainerPatternMonitor(this, var1);
    }

    @Override
    public void updateTileServer(Player var1, double var2) {
        if (modeCraft == 0 && !this.patternItem.isEmpty() && this.recipe != null) {
            List<SameStack> stacks = new ArrayList<>();
            for (ItemStack ingredient : collectWorkbenchInputs(inputItems.subList(0, 9))) {
                stacks.add(new SameStack(ingredient));
            }
            PatternStack patternStack = new PatternStack(stacks, Collections.singletonList(new SameStack(recipe.output.items
                    .get(0))), TypeRecipe.WORKBENCH, location);
            ItemStack stack = this.patternItem.get(0).copy();
            stack.setCount(1);
            stack = patternStack.writePattern(stack);
            if (this.patternItemOutput.add(stack)) {
                this.patternItem.get(0).shrink(1);
            }
        } else if (modeCraft != 0) {
            if (!this.patternItem.isEmpty()) {
                List<SameStack> sameStackList = new ArrayList<>();
                List<SameStack> sameStackListOutput = new ArrayList<>();
                for (SameStack stack : this.inputItems.sameStackList) {
                    if (stack.isItem() || stack.isFluid()) {
                        if (stack.isFluid())
                            sameStackList.add(new SameStack(stack.getFluidStack().copy()));
                        else if (stack.isItem())
                            sameStackList.add(new SameStack(stack.getStack().copy()));
                    }
                }
                for (SameStack stack : this.outputItems.sameStackList) {
                    if (stack.isItem() || stack.isFluid()) {
                        if (stack.isFluid())
                            sameStackListOutput.add(new SameStack(stack.getFluidStack().copy()));
                        else if (stack.isItem())
                            sameStackListOutput.add(new SameStack(stack.getStack().copy()));
                    }
                }
                if (!sameStackList.isEmpty() && !sameStackListOutput.isEmpty()) {
                    PatternStack patternStack = new PatternStack(sameStackList, sameStackListOutput, TypeRecipe.BLOCK,
                            ResourceLocation.tryParse("minecraft:minecraft"));
                    ItemStack stack = this.patternItem.get(0).copy();
                    stack.setCount(1);
                    stack = patternStack.writePattern(stack);
                    if (this.patternItemOutput.add(stack)) {
                        this.patternItem.get(0).shrink(1);
                    }
                }
            }
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer packetBuffer = super.writeContainerPacket();
        packetBuffer.writeInt(sizeMode);
        packetBuffer.writeInt(prevSizeMode);
        packetBuffer.writeInt(viewMode);
        packetBuffer.writeInt(decreasing);
        packetBuffer.writeInt(modeCraft);
        packetBuffer.writeInt(value1);
        packetBuffer.writeInt(value);
        packetBuffer.writeInt(fieldMode);
        packetBuffer.writeString(fieldString);
        try {
            EncoderHandler.encode(packetBuffer, inputItems);
            EncoderHandler.encode(packetBuffer, outputItems);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packetBuffer;
    }

    @Override
    public void readContainerPacket(CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        sizeMode = customPacketBuffer.readInt();
        prevSizeMode = customPacketBuffer.readInt();
        viewMode = customPacketBuffer.readInt();
        decreasing = customPacketBuffer.readInt();
        modeCraft = customPacketBuffer.readInt();
        value = customPacketBuffer.readInt();
        value1 = customPacketBuffer.readInt();
        fieldMode = customPacketBuffer.readInt();
        fieldString = customPacketBuffer.readString();
        try {
            Inventory testInputItems = (Inventory) DecoderHandler.decode(customPacketBuffer);
            for (int i = 0; i < testInputItems.size(); i++) {
                inputItems.set(i, testInputItems.get(i));
            }
            Inventory testOutputItems = (Inventory) DecoderHandler.decode(customPacketBuffer);
            for (int i = 0; i < testOutputItems.size(); i++) {
                outputItems.set(i, testOutputItems.get(i));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {
        CompoundTag tag = super.writeToNBT(nbt);
        tag.putInt("sizeMode", sizeMode);
        tag.putInt("prevSizeMode", prevSizeMode);
        tag.putInt("viewMode", viewMode);
        tag.putInt("decreasing", decreasing);
        tag.putInt("value1", value1);
        tag.putInt("value", value);
        tag.putInt("modeCraft", modeCraft);
        tag.putInt("fieldMode", fieldMode);
        tag.putString("fieldString", fieldString);
        return tag;
    }

    @Override
    public void readFromNBT(CompoundTag nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        sizeMode = nbtTagCompound.getInt("sizeMode");
        prevSizeMode = nbtTagCompound.getInt("prevSizeMode");
        viewMode = nbtTagCompound.getInt("viewMode");
        decreasing = nbtTagCompound.getInt("decreasing");
        modeCraft = nbtTagCompound.getInt("modeCraft");
        value = nbtTagCompound.getInt("value");
        value1 = nbtTagCompound.getInt("value1");
        fieldMode = nbtTagCompound.getInt("fieldMode");
        fieldString = nbtTagCompound.getString("fieldString");
    }

    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player entityPlayer,
            ContainerMenuBase<? extends CustomWorldContainer> isAdmin) {
        return new ScreenPatternMonitor((ContainerPatternMonitor) isAdmin);
    }

    @Override
    public void setStorageNetwork(StorageNetwork network) {
        this.network = network;
    }

    @Override
    public int getMode() {
        return modeCraft;
    }

    @Override
    public InventoryPatternOutput getInventoryOutput() {
        return inputItems;
    }
}
