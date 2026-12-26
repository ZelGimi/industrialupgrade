package com.denfop.blockentity.base;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinBase;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.blockentity.mechanism.BlockEntityAnalyzerChest;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine2Entity;
import com.denfop.componets.AirPollutionComponent;
import com.denfop.componets.SoilPollutionComponent;
import com.denfop.containermenu.ContainerMenuAnalyzer;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.inventory.InventoryAnalyzer;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.screen.ScreenAnalyzer;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BlockEntityAnalyzer extends BlockEntityElectricMachine implements IUpdatableTileEvent {
    public final InventoryAnalyzer inputslot;
    public final InventoryAnalyzer inputslotA;
    private final SoilPollutionComponent pollutionSoil;
    private final AirPollutionComponent pollutionAir;
    public boolean furnace;
    public int lucky;
    public int size;
    public int breakblock;
    public int numberores;
    public double sum;
    public int sum1;
    public boolean analysis;
    public int xTempChunk;
    public int zTempChunk;
    public int xChunk;
    public int zChunk;
    public int xendChunk;
    public int zendChunk;
    public DataOreList<DataOre> dataOreList;
    public int[][] chunksx;
    public int[][] chunksz;
    public int xcoord;
    public int zcoord;
    public int xendcoord;
    public int zendcoord;
    public boolean start = true;
    public boolean quarry;
    public List<String> blacklist;
    public List<String> whitelist;
    public double consume;
    public boolean macerator;
    public boolean comb_macerator;
    public boolean polisher;
    private int chunkx;
    private int chunkz;
    private int y;
    private FakePlayerSpawner fake;
    private int indexOre;
    private int indexPos;
    private int indexVein;
    private boolean filtersReady;
    private boolean filterRescanPending;
    private int filterDataVersion;
    private static final int FILTER_DATA_VERSION = 1;

    public void refreshFilters(List<String> black, List<String> white) {
        boolean changed = !this.blacklist.equals(black) || !this.whitelist.equals(white);
        if (!changed)
            return;
        this.blacklist = new ArrayList<>(black);
        this.whitelist = new ArrayList<>(white);
        if (filtersReady && (analysis || quarry || xendcoord > 0 || !dataOreList.isEmpty())) {
            filterRescanPending = true;
            if (this.getWorld() != null && !this.getWorld().isClientSide)
                setChanged();
        }
    }

    private void restartFilteredScan() {
        filterRescanPending = false;
        this.quarry = false;
        this.analysis = true;
        this.start = true;
        this.indexOre = this.indexPos = this.indexVein = 0;
        this.numberores = this.breakblock = 0;
        this.dataOreList = new DataOreList<>();
        this.filterDataVersion = FILTER_DATA_VERSION;
        setChanged();
    }

    private boolean allows(ItemStack stack) {
        return InventoryAnalyzer.allows(stack, blacklist, whitelist);
    }

    public BlockEntityAnalyzer(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("analyze_energy_storage", 10000000.0D), 14, 1, BlockBaseMachine2Entity.analyzer,
                pos, state);

        this.analysis = false;
        this.numberores = 0;
        this.breakblock = 0;
        dataOreList = new DataOreList<>();
        this.quarry = false;
        this.inputslot = new InventoryAnalyzer(this, "input", 3, 0);
        this.inputslotA = new InventoryAnalyzer(this, "input1", 1, 1);
        this.y = 0;
        this.blacklist = new ArrayList<>();
        this.whitelist = new ArrayList<>();
        this.furnace = false;
        this.lucky = 0;
        this.size = 0;
        this.chunkx = 0;
        this.chunkz = 0;
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("analyze_soil_pollution_amount",
                0.5D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("analyze_air_pollution_amount",
                1.0D)));
    }

    public DataOreList<DataOre> getDataOreList() {
        return dataOreList;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    public void update_chunk() {
        this.chunkx = this.getWorld().getChunk(this.pos).getPos().x * 16;
        this.chunkz = this.getWorld().getChunk(this.pos).getPos().z * 16;
        int size = this.size;
        this.xChunk = chunkx - 16 * size;
        this.zChunk = chunkz - 16 * size;
        this.xendChunk = chunkx + 16 + 16 * size;
        this.zendChunk = chunkz + 16 + 16 * size;
    }

    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + 512 + Localization.translate("iu"
                    +
                    ".machines_work_energy_type_eu"));
        }
        super.addInformation(stack, tooltip);
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine2Entity.analyzer;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine1.getBlock(this.getTeBlock().getId());
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        try {
            y = (int) DecoderHandler.decode(customPacketBuffer);
            xChunk = (int) DecoderHandler.decode(customPacketBuffer);
            zChunk = (int) DecoderHandler.decode(customPacketBuffer);
            xendChunk = (int) DecoderHandler.decode(customPacketBuffer);
            zendChunk = (int) DecoderHandler.decode(customPacketBuffer);
            breakblock = (int) DecoderHandler.decode(customPacketBuffer);
            quarry = (boolean) DecoderHandler.decode(customPacketBuffer);
            analysis = (boolean) DecoderHandler.decode(customPacketBuffer);
            consume = (double) DecoderHandler.decode(customPacketBuffer);
            xcoord = (int) DecoderHandler.decode(customPacketBuffer);
            xendcoord = (int) DecoderHandler.decode(customPacketBuffer);
            zcoord = (int) DecoderHandler.decode(customPacketBuffer);
            zendcoord = (int) DecoderHandler.decode(customPacketBuffer);
            numberores = (int) DecoderHandler.decode(customPacketBuffer);
            final List<DataOre> list = (List<DataOre>) DecoderHandler.decode(customPacketBuffer);
            this.dataOreList = new DataOreList<>();
            this.dataOreList.addAll(list);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, y);
            EncoderHandler.encode(packet, xChunk);
            EncoderHandler.encode(packet, zChunk);
            EncoderHandler.encode(packet, xendChunk);
            EncoderHandler.encode(packet, zendChunk);
            EncoderHandler.encode(packet, breakblock);
            EncoderHandler.encode(packet, quarry);
            EncoderHandler.encode(packet, analysis);
            EncoderHandler.encode(packet, consume);
            EncoderHandler.encode(packet, xcoord);
            EncoderHandler.encode(packet, xendcoord);
            EncoderHandler.encode(packet, zcoord);
            EncoderHandler.encode(packet, zendcoord);
            EncoderHandler.encode(packet, numberores);
            EncoderHandler.encode(packet, this.dataOreList);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public double getProgress() {
        if (this.getWorld() == null)
            return 0;
        int min = this.getWorld().getMinBuildHeight();
        int height = this.getWorld().getMaxBuildHeight() - min;
        return Math.max(0, Math.min(1,(this.y - min) / (double) Math.max(1, height)));
    }

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);

        this.start = nbttagcompound.getBoolean("start");
        this.filterDataVersion = nbttagcompound.getInt("filterDataVersion");
        this.xChunk = nbttagcompound.getInt("xChunk");
        this.zChunk = nbttagcompound.getInt("zChunk");
        this.xendChunk = nbttagcompound.getInt("xendChunk");
        this.zendChunk = nbttagcompound.getInt("zendChunk");
        this.sum = nbttagcompound.getDouble("sum");
        this.sum1 = nbttagcompound.getInt("sum1");
        this.breakblock = nbttagcompound.getInt("breakblock");
        this.numberores = nbttagcompound.getInt("numberores");

        int size = nbttagcompound.getInt("size_DataOre");
        final CompoundTag dataOreTag = nbttagcompound.getCompound("DataOre");
        this.dataOreList.clear();
        this.filterRescanPending = nbttagcompound.getBoolean("filterRescanPending") || (filterDataVersion != FILTER_DATA_VERSION
                && size > 0);
        for (int i = 0; filterDataVersion == FILTER_DATA_VERSION && i < size; i++) {
            this.dataOreList.add(new DataOre(this.provider, dataOreTag.getCompound(String.valueOf(i))));
        }

        this.analysis = nbttagcompound.getBoolean("analysis");
        this.quarry = nbttagcompound.getBoolean("quarry");

        this.xcoord = nbttagcompound.getInt("xcoord");
        this.xendcoord = nbttagcompound.getInt("xendcoord");
        this.zcoord = nbttagcompound.getInt("zcoord");
        this.zendcoord = nbttagcompound.getInt("zendcoord");

        this.xTempChunk = nbttagcompound.getInt("xTempChunk");
        this.zTempChunk = nbttagcompound.getInt("zTempChunk");
        this.chunksx = new int[this.xendcoord][this.zendcoord];
        this.chunksz = new int[this.xendcoord][this.zendcoord];
        for (int i = 0; i < this.xendcoord; i++) {
            for (int j = 0; j < this.zendcoord; j++) {
                this.chunksx[i][j] = nbttagcompound.getInt("chunksx" + i + j);
                this.chunksz[i][j] = nbttagcompound.getInt("chunksz" + i + j);
            }
        }
    }

    public void updateTileServer(Player player, double event) {
        if (event == 1 && this.inputslot.quarry() && !this.analysis && this.start && !filterRescanPending) {
            this.quarry = !this.quarry;
        }
        if (event == 0 && this.start && !this.quarry) {
            this.analysis = !this.analysis;
        }
        if (event == 10) {
            super.updateTileServer(player, event);
        }
    }

    public void updateEntityServer() {
        super.updateEntityServer();

        refreshFilters(this.inputslot.getblacklist(), this.inputslot.getwhitelist());
        if (filterRescanPending)
            restartFilteredScan();
        if (this.analysis) {
            analyze();
        }
        if (this.quarry) {
            if (!this.getActive()) {
                setActive(true);
                initiate(0);
                this.indexOre = 0;
                this.indexPos = 0;
                this.breakblock = 0;
                this.indexVein = 0;
            }

            if (this.dataOreList.isEmpty()) {
                this.quarry = false;
                this.setActive(false);
                this.analysis = true;
                this.analyze();
                return;
            }
            if (this.getWorld().getGameTime() % 2 == 0) {
                if (this.inputslot.getwirelessmodule()) {
                    List<Integer> list6 = this.inputslot.wirelessmodule();
                    if (!list6.isEmpty()) {
                        int xx = list6.get(0);
                        int yy = list6.get(1);
                        int zz = list6.get(2);
                        BlockPos pos1 = new BlockPos(xx, yy, zz);
                        final BlockEntity tile = this.getWorld().getBlockEntity(pos1);
                        if (tile instanceof BlockEntityAnalyzerChest) {
                            BlockEntityAnalyzerChest target1 = (BlockEntityAnalyzerChest) tile;
                            quarry(Collections.singletonList(target1));
                        }
                    }
                } else {
                    List<BlockEntityAnalyzerChest> list = new ArrayList<>();
                    for (Direction direction : Direction.values()) {
                        BlockPos pos1 = new BlockPos(
                                this.pos.getX() + direction.getStepX(),
                                this.pos.getY() + direction.getStepY(),
                                this.pos.getZ() + direction.getStepZ()
                        );
                        BlockEntity target = this.getWorld().getBlockEntity(pos1);
                        if (target instanceof BlockEntityAnalyzerChest) {
                            BlockEntityAnalyzerChest target1 = (BlockEntityAnalyzerChest) target;
                            list.add(target1);
                        }
                    }
                    quarry(list);
                }
            }
        }
    }

    public void analyze() {
        if (this.start) {
            this.y = this.getWorld().getMinBuildHeight();
            this.filterDataVersion = FILTER_DATA_VERSION;
            this.breakblock = 0;
            this.numberores = 0;
            if (!this.getActive()) {
                initiate(0);
                setActive(true);
            }
            this.dataOreList = new DataOreList<>();
            int size = this.size;
            int size1 = size * 2 + 1;
            this.xTempChunk = chunkx - 16 * size;
            this.zTempChunk = chunkz - 16 * size;
            this.chunksx = new int[size1][size1];
            this.chunksz = new int[size1][size1];
            this.xcoord = 0;
            this.zcoord = 0;
            this.xendcoord = size1;
            this.zendcoord = size1;
            for (int i = 0; i < size1; i++) {
                for (int j = 0; j < size1; j++) {
                    this.chunksx[i][j] = chunkx + 16 * (i - size);
                    this.chunksz[i][j] = chunkz + 16 * (j - size);
                }
            }
            this.xChunk = chunkx - 16 * size;
            this.zChunk = chunkz - 16 * size;

            this.xendChunk = chunkx + 16 + 16 * size;
            this.zendChunk = chunkz + 16 + 16 * size;
            this.start = false;
        }
        if (this.chunksx == null || this.chunksz == null || this.xcoord < 0 || this.zcoord < 0
                || this.xcoord >= this.xendcoord || this.zcoord >= this.zendcoord) {
            this.start = true;
            return;
        }
        int tempx = this.chunksx[this.xcoord][this.zcoord];
        int tempz = this.chunksz[this.xcoord][this.zcoord];
        int endY = Math.min(this.y + 4, this.getWorld().getMaxBuildHeight());
        int scanCost = 16 * 16 * (endY - this.y);
        if (this.energy.getEnergy() < scanCost)
            return;
        for (int x = tempx; x < tempx + 16; x++) {
            for (int z = tempz; z < tempz + 16; z++) {
                for (int yy = this.y; yy < endY; yy++) {
                    this.energy.useEnergy(1);
                    BlockPos pos1 = new BlockPos(x, yy, z);
                    BlockState blockstate = this.getWorld().getBlockState(pos1);
                    if (blockstate.isAir())
                        continue;
                    this.breakblock++;
                    ItemStack stack = new ItemStack(blockstate.getBlock(), 1);
                    if (stack.isEmpty())
                        continue;
                    String name = InventoryAnalyzer.oreGroup(stack, whitelist);
                    if (name == null || !allows(stack))
                        continue;
                    DataOre dataOre = this.dataOreList.get(name);
                    if (dataOre == null) {
                        this.dataOreList.add(new DataOre(name, 1, yy, pos1, stack, blockstate));
                    } else {
                        dataOre.addNumber(1);
                        dataOre.addY(yy);
                        dataOre.addPos(pos1);
                    }
                    numberores++;
                }
            }
        }

        this.y = endY;

        if (this.y >= this.getWorld().getMaxBuildHeight()) {
            final VeinBase vein = VeinSystem.system.getVein(this
                    .getWorld()
                    .getChunk(new BlockPos(tempx, 0, tempz))
                    .getPos());
            if (vein != VeinSystem.system.getEMPTY()) {
                if (vein.getType() == Type.VEIN && vein.isFind() && vein.getCol() > 0) {
                    final ItemStack stack;
                    if (vein.isOldMineral()) {
                        stack = new ItemStack(IUItem.heavyore.getItem(vein.getMeta()), 1);
                    } else {
                        stack = new ItemStack(IUItem.mineral.getItem(vein.getMeta()), 1);
                    }
                    String name = InventoryAnalyzer.oreGroup(stack, whitelist);
                    if (name != null && stack.getItem() instanceof BlockItem blockItem && allows(stack)) {
                        DataOre dataOre = this.dataOreList.get(name);
                        if (dataOre == null) {
                            dataOre = new DataOre(name, vein.getCol(), 0, null, stack, blockItem.getBlock().defaultBlockState());
                            this.dataOreList.add(dataOre);
                        } else {
                            dataOre.addNumber(vein.getCol());
                        }
                        dataOre.addVein(vein);
                        numberores += vein.getCol();
                    }
                }
            }
            zcoord++;
            this.y = this.getWorld().getMinBuildHeight();
            if (zcoord == zendcoord) {
                xcoord++;
                zcoord = 0;
                if (xcoord == xendcoord) {
                    zcoord = zendcoord;
                }
            }
        }

        if (xcoord == xendcoord && zcoord == zendcoord) {
            this.analysis = false;
            this.setActive(false);
            this.xTempChunk = this.chunksx[this.xcoord - 1][this.zcoord - 1];
            this.zTempChunk = this.chunksz[this.xcoord - 1][this.zcoord - 1];
            this.y = this.getWorld().getMaxBuildHeight();
            this.start = true;
            setChanged();
            initiate(2);
        }
    }

    public void quarry(List<BlockEntityAnalyzerChest> target1) {
        if (!this.quarry) {
            return;
        }

        if (this.indexOre >= this.dataOreList.size()) {
            this.quarry = false;
            this.analysis = true;
            this.start = true;
            return;
        }
        DataOre dataOre = this.dataOreList.get(this.indexOre);
        if (dataOre.getListPos().isEmpty() && (dataOre.getVeinsList().isEmpty() || indexVein >= dataOre.getVeinsList().size())) {
            this.indexOre++;
            this.indexPos = 0;
            this.indexVein = 0;
            if (this.dataOreList.size() == indexOre) {
                quarry = false;
                this.analysis = true;
                this.analyze();
            }
            return;
        }
        int old = this.indexPos;
        for (; this.indexPos < Math.min(old + 64, dataOre.getListPos().size()); indexPos++) {
            if (this.energy.getEnergy() < 1) {
                break;
            }

            this.energy.useEnergy(1);
            final BlockPos pos1 = dataOre.getListPos().get(indexPos);
            final BlockState blockstate = this.getWorld().getBlockState(pos1);
            final ItemStack stack4 = new ItemStack(blockstate.getBlock(), 1);
            if (stack4.isEmpty())
                continue;
            if (!allows(stack4) || !InventoryAnalyzer.getOreTagIds(stack4).contains(dataOre.getName())) {
                continue;
            }
            this.breakblock++;
            boolean need = false;
            for (BlockEntityAnalyzerChest analyzerChest : target1) {
                List<ItemStack> drop = dataOre.getRecipe_stack(this, pos1);
                for (ItemStack stack : drop) {
                    if (this.energy.getEnergy() >= consume && analyzerChest.outputSlot.add(stack)) {
                        need = true;
                        this.energy.useEnergy(consume);
                    }
                }
                if (need)
                    break;
            }
            if (need)
                level.setBlock(pos1, Blocks.AIR.defaultBlockState(), 3);
        }
        if (dataOre.getListPos().size() == this.indexPos) {
            if (this.indexVein >= dataOre.getVeinsList().size()) {
                this.indexOre++;
                this.indexPos = 0;
                this.indexVein = 0;
                if (this.dataOreList.size() == indexOre) {
                    quarry = false;
                    this.setActive(false);
                    this.analysis = true;
                    this.analyze();
                }
            } else {
                if (dataOre.getVeinsList() != null && !dataOre.getVeinsList().isEmpty()) {
                    VeinBase vein = dataOre.getVeinsList().get(indexVein);
                    indexVein++;
                    if (vein.getCol() >= 0) {
                        for (BlockEntityAnalyzerChest analyzerChest : target1) {
                            final int col1 = Math.min(vein.getCol(), 64);
                            if (vein.getCol() <= 0) {
                                break;
                            }

                            ItemStack stack;
                            if (vein.isOldMineral()) {
                                stack = new ItemStack(IUItem.heavyore.getItem(vein.getMeta()), col1);
                            } else {
                                stack = new ItemStack(IUItem.mineral.getItem(vein.getMeta()), col1);
                            }
                            if (!allows(stack))
                                break;
                            while (analyzerChest.outputSlot.add(stack)) {
                                vein.removeCol(col1);
                                stack.setCount(Math.min(vein.getCol(), 64));
                                if (vein.getCol() <= 0) {
                                    break;
                                }
                            }
                            if (vein.getCol() <= 0) {
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);

        if (chunksx != null && chunksz != null)
            for (int i = 0; i < this.xendcoord; i++) {
                for (int j = 0; j < this.zendcoord; j++) {
                    nbttagcompound.putInt(("chunksx" + i + j), this.chunksx[i][j]);
                    nbttagcompound.putInt(("chunksz" + i + j), this.chunksz[i][j]);
                }
            }

        nbttagcompound.putBoolean("start", this.start);
        nbttagcompound.putInt("filterDataVersion", this.filterDataVersion);
        nbttagcompound.putBoolean("filterRescanPending", this.filterRescanPending);
        nbttagcompound.putInt("xcoord", this.xcoord);
        nbttagcompound.putInt("xendcoord", this.xendcoord);
        nbttagcompound.putInt("zcoord", this.zcoord);
        nbttagcompound.putInt("zendcoord", this.zendcoord);

        nbttagcompound.putInt("xTempChunk", this.xTempChunk);
        nbttagcompound.putInt("zTempChunk", this.zTempChunk);

        nbttagcompound.putInt("xChunk", this.xChunk);
        nbttagcompound.putInt("zChunk", this.zChunk);
        nbttagcompound.putInt("xendChunk", this.xendChunk);
        nbttagcompound.putInt("zendChunk", this.zendChunk);
        nbttagcompound.putDouble("sum", this.sum);
        nbttagcompound.putInt("sum1", this.sum1);
        nbttagcompound.putInt("breakblock", this.breakblock);
        nbttagcompound.putInt("numberores", this.numberores);

        nbttagcompound.putBoolean("analysis", this.analysis);
        nbttagcompound.putBoolean("quarry", this.quarry);
        nbttagcompound.putInt("size_DataOre", dataOreList.size());
        final CompoundTag dataOreTag = new CompoundTag();

        for (int i = 0; i < dataOreList.size(); i++) {
            dataOreTag.put(String.valueOf(i), this.dataOreList.get(i).getTagCompound(this.provider));
        }
        nbttagcompound.put("DataOre", dataOreTag);
        return nbttagcompound;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        this.inputslot.update();
        if (this.getWorld() != null && !this.getWorld().isClientSide) {
            if (filterRescanPending || analysis || quarry || (filterDataVersion != FILTER_DATA_VERSION && (xendcoord > 0
                    || !dataOreList.isEmpty()))) {
                restartFilteredScan();
            } else {
                this.start = true;
                this.y = this.getWorld().getMaxBuildHeight();
            }
            filtersReady = true;
        }
    }

    public void onUnloaded() {
        super.onUnloaded();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player entityPlayer,
            ContainerMenuBase<? extends CustomWorldContainer> isAdmin) {
        return new ScreenAnalyzer((ContainerMenuAnalyzer) isAdmin);
    }

    public ContainerMenuAnalyzer getGuiContainer(Player entityPlayer) {
        return new ContainerMenuAnalyzer(entityPlayer, this);
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.analyzer.getSoundEvent();
    }
}
