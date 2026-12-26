package com.denfop.blockentity.storage;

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
import com.denfop.containermenu.ContainerCraftMonitor;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerPatternMonitor;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryPatternOutput;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputItemStack;
import com.denfop.screen.ScreenCraftMonitor;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class BlockEntityCraftMonitor extends BlockEntityInventory implements IMonitor, ICraftMonitor, IUpdatableTileEvent {
    public final InventoryPatternOutput inputItems;
    public final InventoryPatternOutput outputItems;
    private final ComponentBaseEnergy energy;
    public StorageNetwork network;
    public int sizeMode = 0;
    public int prevSizeMode = 0;
    public int decreasing = 0;
    public int viewMode = 0;
    public final int modeCraft = 0;
    public int value1;
    public int value;
    public int fieldMode = 0;
    public String fieldString = "";
    public boolean checkField = true;
    private BaseMachineRecipe recipe;
    private ResourceLocation location;

    public BlockEntityCraftMonitor(BlockPos pos, BlockState state) {
        super(BlockStorageSystemEntity.craft_monitor, pos, state);
        this.energy = this.addComponent(ComponentStorageEnergy.asBasicSink(EnergyType.STORAGE, this, 0));
        this.inputItems = new InventoryPatternOutput(this, 9) {
            @Override
            public ItemStack set(int index, ItemStack content) {
                ItemStack stack = super.set(index, content);
                updateCraft();
                return stack;
            }
        };
        this.outputItems = new InventoryPatternOutput(this, 1) {
            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return false;
            }
        };
    }

    @Override
    public @NotNull
    <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction facing) {
        if (cap == ForgeCapabilities.ITEM_HANDLER)
            return LazyOptional.empty();
        return super.getCapability(cap, facing);
    }

    public MultiBlockEntity getTeBlock() {
        return BlockStorageSystemEntity.craft_monitor;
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
        tooltip.add("§8" + Localization.translate("iu.storage_system.tooltip.title"));
        tooltip.add("§7" + Localization.translate("iu.storage_system.tooltip.consumption") + ": §b" +
                formatStorageSystemPower(this.getRequiredPower()) + " §7" +
                Localization.translate("iu.storage_system.tooltip.unit"));
        tooltip.add("§8" + Localization.translate("iu.storage_system.tooltip.description"));
    }

    private static String formatStorageSystemPower(final double value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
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

    public void updateCraft() {
        if (!(level instanceof ServerLevel))
            return;
        ;

        RecipeManager recipeManager = level.getRecipeManager();
        Collection<CraftingRecipe> recipes = recipeManager.getAllRecipesFor(RecipeType.CRAFTING);

        if (this.inputItems.isEmpty()) {
            recipe = null;
            this.outputItems.clear();
            return;
        }
        recipe = null;
        List<ItemStack> subList = inputItems.subList(0, 9);
        TransientCraftingContainer crafingTable = new TransientCraftingContainer(null, 3, 3) {
            @Override
            public int getContainerSize() {
                return 9;
            }

            @Override
            public ItemStack getItem(int pSlot) {
                return inputItems.getItem(pSlot);
            }

            @Override
            public List<ItemStack> getItems() {
                return subList;
            }
        };
        for (CraftingRecipe recipe1 : recipes) {
            if (recipe1.matches(crafingTable, level)) {
                final ItemStack output = recipe1.assemble(crafingTable, this.getLevel().registryAccess());
                List<IInputItemStack> list = new ArrayList<>();
                for (int i = 0; i < 9; i++) {
                    ItemStack stack = inputItems.get(i);
                    if (!stack.isEmpty()) {
                        if (stack.getCount() > 1)
                            stack.setCount(1);
                        boolean find = false;
                        for (IInputItemStack iInputItemStack : list) {
                            if (iInputItemStack.matches(stack)) {
                                find = true;
                                iInputItemStack.growAmount(stack.getCount());
                            }
                        }
                        if (!find) {
                            final IInputItemStack input = Recipes.inputFactory.getInput(stack.copy());
                            list.add(input);
                        }
                    }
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
    }

    @Override
    public ContainerCraftMonitor getGuiContainer(Player var1) {
        return new ContainerCraftMonitor(this, var1);
    }

    @Override
    public void updateTileServer(Player var1, double var2) {
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer packetBuffer = super.writeContainerPacket();
        packetBuffer.writeInt(sizeMode);
        packetBuffer.writeInt(prevSizeMode);
        packetBuffer.writeInt(viewMode);
        packetBuffer.writeInt(decreasing);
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
        value = nbtTagCompound.getInt("value");
        value1 = nbtTagCompound.getInt("value1");
        fieldMode = nbtTagCompound.getInt("fieldMode");
        fieldString = nbtTagCompound.getString("fieldString");
    }

    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player entityPlayer,
            ContainerMenuBase<? extends CustomWorldContainer> isAdmin) {
        return new ScreenCraftMonitor((ContainerCraftMonitor) isAdmin);
    }

    @Override
    public void setStorageNetwork(StorageNetwork network) {
        this.network = network;
    }

    @Override
    public int getMode() {
        return 0;
    }

    @Override
    public InventoryPatternOutput getInventoryOutput() {
        return this.outputItems;
    }
}
