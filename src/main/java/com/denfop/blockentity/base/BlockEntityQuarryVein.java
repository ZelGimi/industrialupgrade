package com.denfop.blockentity.base;

import com.denfop.api.vein.common.VeinBase;
import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.Vein;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.events.WorldSavedDataIU;
import com.denfop.api.widget.IType;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockQuarryVeinEntity;
import com.denfop.componets.EnumTypeStyle;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuQuarryVein;
import com.denfop.items.ItemVeinSensor;
import com.denfop.items.upgradekit.ItemUpgradeMachinesKit;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.render.oilquarry.DataBlock;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenQuarryVein;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.IOException;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BlockEntityQuarryVein extends BlockEntityElectricMachine implements
        IUpdatableTileEvent, IType {
    @OnlyIn(Dist.CLIENT)
    public DataBlock dataBlock;
    public int levelMech;
    public int time;
    public int progress;
    public Vein vein;
    public boolean start = true;
    public int col;
    private int count;
    private boolean work;
    private UUID surveyOwner;
    private boolean areaScanCompleted;
    private int scannedChunks;

    public BlockEntityQuarryVein(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("drilling_rig_energy_storage", 400.0D), 14, 1, BlockQuarryVeinEntity.quarry_vein,
                pos, state);
        this.progress = 0;
        this.time = 0;
        this.levelMech = 1;
        this.count = 0;
    }

    public MultiBlockEntity getTeBlock() {
        return BlockQuarryVeinEntity.quarry_vein;
    }

    public BlockTileEntity getBlock() {
        return IUItem.oilquarry.getBlock();
    }

    @Override
    public ItemStack getPickBlock(final Player player, final HitResult target) {
        ItemStack stack = super.getPickBlock(player, target);
        final CompoundTag nbt = ModUtils.nbt(stack);
        nbt.putString("state", "active_" + this.levelMech);
        nbt.putInt("level", this.levelMech);
        return stack;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void updateEntityClient() {
        super.updateEntityClient();
        if (!this.areaScanCompleted && this.progress < 1200) {
            if (this.getWorld().getGameTime() % 6 == 0) {
                if (this.work) {
                    final BlockPos pos1 = pos.below();
                    BlockState state = level.getBlockState(pos1);
                    if (state.isAir()) {
                        state = Blocks.STONE.defaultBlockState();
                    }
                    level.levelEvent(2001, pos, Block.getId(state));
                }
            }
        }
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (this.level != null && !this.level.isClientSide && this.surveyOwner == null) {
            this.surveyOwner = player.getUUID();
            this.setChanged();
        }
        if (!player.getItemInHand(hand).isEmpty()) {
            if (player.getItemInHand(hand).getItem() instanceof ItemUpgradeMachinesKit) {
                ItemUpgradeMachinesKit<?> itemUpgradeMachinesKit = (ItemUpgradeMachinesKit) player.getItemInHand(hand).getItem();
                if (this.levelMech < 4 && itemUpgradeMachinesKit.getElement().getId() == 3) {
                    this.levelMech = 4;
                    this.setActive("active_" + levelMech);
                    player.getItemInHand(hand).setCount(player.getItemInHand(hand).getCount() - 1);
                    updateTileEntityField();
                    return true;
                } else if (this.levelMech < 4 && this.levelMech ==
                        (itemUpgradeMachinesKit.getElement().getId() + 1)) {
                    this.levelMech++;
                    player.getItemInHand(hand).setCount(player.getItemInHand(hand).getCount() - 1);
                    updateTileEntityField();
                    this.setActive("active_" + levelMech);
                    return true;
                }
            } else if (player.getItemInHand(hand).getItem() instanceof ItemVeinSensor) {
                if (this.vein != null && VeinSystem.system != null && this.vein != VeinSystem.system.getEMPTY()
                        && this.vein.get() && this.vein.getType() != Type.EMPTY) {
                    String type;
                    if (this.vein.getType() == Type.VEIN) {
                        type = getType(this.vein.getMeta(), this.vein.isOldMineral());
                    } else {
                        if (this.vein.getType() == Type.OIL) {
                            type = "oil";
                        } else {
                            type = "gas";
                        }
                    }
                    CompoundTag nbt = ModUtils.nbt(player.getItemInHand(hand));
                    nbt.putString("type", type);
                    nbt.putInt("x", this.pos.getX());
                    nbt.putInt("z", this.pos.getZ());
                    return true;
                }
            }
        }
        return super.onActivated(player, hand, side, vec3);
    }

    private String getType(int meta, boolean oldMineral) {
        if (oldMineral) {
            String[] s = {"magnetite", "calaverite", "galena", "nickelite", "pyrite", "quartzite", "uranite",
                        "azurite",
                    "rhodonite", "alfildit", "euxenite", "smithsonite", "ilmenite", "todorokite", "ferroaugite",
                        "sheelite"};
            return s[meta % s.length];
        } else {
            String[] s = {"arsenopyrite", "braggite", "wolframite", "germanite", "coltan", "crocoite", "xenotime",
                        "iridosmine",
                    "theoprastite", "tetrahedrite", "fergusonite", "celestine", "zircon", "crystal"};
            return s[meta % s.length];
        }
    }

    @Override
    public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (placer instanceof Player player) {
            this.surveyOwner = player.getUUID();
        }
        final CompoundTag nbt = ModUtils.nbt(stack);

        this.levelMech = nbt.getInt("level") != 0 ? nbt.getInt("level") : 1;
        if (levelMech != 1) {
            this.setActive("active_" + levelMech);
        }
        if (getWorld().dimension() != Level.OVERWORLD) {
            this.vein = VeinSystem.system.getEMPTY();
        } else {
            if (this.level.isClientSide) {
                return;
            }
            final ChunkAccess chunk = this.getWorld().getChunk(this.pos);
            final ChunkPos chunkpos = chunk.getPos();
            if (!VeinSystem.system.getChunkPos().contains(chunkpos)) {
                LevelChunk levelChunk = (LevelChunk) chunk;
                int sampleY = Math.max(this.level.getMinBuildHeight(),
                        Math.min(this.level.getMaxBuildHeight() - 1,
                                levelChunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1));
                BlockPos biomeSample = new BlockPos(this.pos.getX(), sampleY, this.pos.getZ());
                VeinSystem.system.addVein(levelChunk, biomeSample);
            }
            this.vein = VeinSystem.system.getVein(chunkpos);
            new PacketUpdateFieldTile(this, "vein", this.vein);
        }
    }

    public CustomPacketBuffer writePacket() {
        final CustomPacketBuffer packet = super.writePacket();
        try {
            EncoderHandler.encode(packet, levelMech);
            EncoderHandler.encode(packet, vein);
            EncoderHandler.encode(packet, progress);
            EncoderHandler.encode(packet, work);
            EncoderHandler.encode(packet, areaScanCompleted);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public void readPacket(CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            levelMech = (int) DecoderHandler.decode(customPacketBuffer);
            vein = (Vein) DecoderHandler.decode(customPacketBuffer);
            progress = (int) DecoderHandler.decode(customPacketBuffer);
            work = (boolean) DecoderHandler.decode(customPacketBuffer);
            areaScanCompleted = (boolean) DecoderHandler.decode(customPacketBuffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        try {
            progress = (int) DecoderHandler.decode(customPacketBuffer);
            levelMech = (int) DecoderHandler.decode(customPacketBuffer);
            vein = (Vein) DecoderHandler.decode(customPacketBuffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, progress);
            EncoderHandler.encode(packet, levelMech);
            EncoderHandler.encode(packet, vein);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (this.level.isClientSide) {
            return;
        }
        if (getWorld().dimension() != Level.OVERWORLD) {
            this.vein = VeinSystem.system.getEMPTY();
        } else {
            final LevelChunk chunk = (LevelChunk) this.getWorld().getChunk(this.pos);
            final ChunkPos chunkpos = chunk.getPos();
            if (!VeinSystem.system.getChunkPos().contains(chunkpos)) {
                int sampleY = Math.max(this.level.getMinBuildHeight(),
                        Math.min(this.level.getMaxBuildHeight() - 1,
                                chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1));
                BlockPos biomeSample = new BlockPos(this.pos.getX(), sampleY, this.pos.getZ());
                VeinSystem.system.addVein(chunk, biomeSample);
            }
            this.vein = VeinSystem.system.getVein(chunkpos);
        }
        updateTileEntityField();
    }

    private void updateTileEntityField() {
        new PacketUpdateFieldTile(this, "level", this.levelMech);
        new PacketUpdateFieldTile(this, "vein", this.vein);
        new PacketUpdateFieldTile(this, "scanAreaCompleted", this.areaScanCompleted);
        new PacketUpdateFieldTile(this, "scannedChunks", this.scannedChunks);
    }

    @Override
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + 5 + Localization.translate("iu"
                    +
                    ".machines_work_energy_type_eu"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.area"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.resources"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.journal"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.time"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.power"));
            tooltip.add(Localization.translate("iu.drilling_rig.info.upgrade"));
        }
        super.addInformation(stack, tooltip);
    }

    public void updateField(String name, CustomPacketBuffer is) {
        if (name.equals("count")) {
            try {
                this.count = (int) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("progress")) {
            try {
                this.progress = (int) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("work")) {
            try {
                this.work = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("vein")) {
            try {
                this.vein = (Vein) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("level")) {
            try {
                this.levelMech = (int) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("scanAreaCompleted")) {
            try {
                this.areaScanCompleted = (boolean) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("scannedChunks")) {
            try {
                this.scannedChunks = (int) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        super.updateField(name, is);
    }

    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.level == null || this.level.isClientSide || this.level.dimension() != Level.OVERWORLD) {
            return;
        }

        if (this.areaScanCompleted && this.vein != null && this.level.getGameTime() % 20L == 0L) {
            int currentAmount = this.vein.getCol();
            if (this.col != currentAmount) {
                this.col = currentAmount;
                new PacketUpdateFieldTile(this, "vein", this.vein);
                new PacketUpdateFieldTile(this, "count", currentAmount);
            }
        }

        if (this.areaScanCompleted) {
            if (this.work) {
                this.work = false;
                new PacketUpdateFieldTile(this, "work", false);
            }
            return;
        }

        if (this.progress >= 1200) {
            this.progress = 1200;
            performAreaScan();
            return;
        }

        if (this.energy.getEnergy() >= 5) {
            if (!this.work) {
                this.work = true;
                new PacketUpdateFieldTile(this, "work", this.work);
            }
            if (this.progress == 0) {
                initiate(2);
                this.time = 0;
                initiate(0);
            }
            if (this.time > 340) {
                initiate(2);
                this.time = 0;
            }
            if (this.time == 0) {
                initiate(0);
            }
            this.time++;
            this.progress += (int) Math.pow(2, this.levelMech - 1);
            this.energy.useEnergy(5);
            if (this.progress >= 1200) {
                this.progress = 1200;
                initiate(2);
                this.time = 0;
                this.work = false;
                new PacketUpdateFieldTile(this, "work", false);
                performAreaScan();
            }
        } else {
            if (this.work) {
                this.work = false;
                new PacketUpdateFieldTile(this, "work", this.work);
            }
            if (this.time > 0) {
                initiate(2);
                this.time = 0;
            }
        }

        if (this.getWorld().getGameTime() % 4 == 0) {
            new PacketUpdateFieldTile(this, "progress", this.progress);
        }
    }

    private void performAreaScan() {
        if (!(this.level instanceof ServerLevel serverLevel)
                || serverLevel.dimension() != Level.OVERWORLD || this.areaScanCompleted) {
            return;
        }

        ChunkPos center = new ChunkPos(this.pos);
        Set<ChunkPos> scanned = new HashSet<>();
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                ChunkPos chunkPos = new ChunkPos(center.x + dx, center.z + dz);
                LevelChunk chunk = serverLevel.getChunk(chunkPos.x, chunkPos.z);
                int sampleY = Math.max(serverLevel.getMinBuildHeight(),
                        Math.min(serverLevel.getMaxBuildHeight() - 1,
                                chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1));
                BlockPos sample = new BlockPos(chunkPos.getMinBlockX() + 8, sampleY,
                        chunkPos.getMinBlockZ() + 8);
                if (!VeinSystem.system.getChunkPos().contains(chunkPos)) {
                    VeinSystem.system.addVein(chunk, sample);
                }
                VeinBase found = (VeinBase) VeinSystem.system.getVein(chunkPos);
                if (found != VeinSystem.system.getEMPTY() && found.getType() != Type.EMPTY
                        && found.getMaxCol() > 0) {
                    VeinSystem.system.markFieldFound(serverLevel, found);
                }
                scanned.add(chunkPos);
            }
        }

        this.scannedChunks = scanned.size();
        this.areaScanCompleted = true;
        this.setChanged();
        new PacketUpdateFieldTile(this, "progress", this.progress);
        updateTileEntityField();
    }

    public boolean recordSelectedFieldForPlayer(UUID playerId, int cellIndex, String expectedFieldId) {
        if (playerId == null || this.level == null || this.level.isClientSide
                || !Level.OVERWORLD.equals(this.level.dimension())
                || !this.areaScanCompleted || VeinSystem.system == null
                || cellIndex < 0 || cellIndex >= 25 || expectedFieldId == null || expectedFieldId.isBlank())
            return false;
        ChunkPos center = new ChunkPos(this.getBlockPos());
        ChunkPos selected = new ChunkPos(center.x + cellIndex % 5 - 2, center.z + cellIndex / 5 - 2);
        VeinBase root = VeinSystem.system.getVein(selected);
        if (root == null || root == VeinSystem.system.getEMPTY() || root.getType() == Type.EMPTY
                || root.getMaxCol() <= 0)
            return false;
        WorldSavedDataIU data = WorldSavedDataIU.getActive();
        return data != null && data.recordSurveyField(playerId, this.level, root, expectedFieldId);
    }

    public boolean isAreaScanCompleted() {
        return this.areaScanCompleted;
    }

    public boolean isSurveyWorking() {
        return this.work;
    }

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
        this.progress = Math.max(0, Math.min(1200, nbttagcompound.getInt("progress")));
        this.levelMech = Math.max(1, Math.min(4, nbttagcompound.contains("level") ? nbttagcompound.getInt("level")
                : 1));
        this.areaScanCompleted = nbttagcompound.getBoolean("areaScanCompleted");
        this.scannedChunks = Math.max(0, Math.min(25, nbttagcompound.getInt("scannedChunks")));
        this.surveyOwner = nbttagcompound.hasUUID("surveyOwner") ? nbttagcompound.getUUID("surveyOwner") : null;
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        nbttagcompound.putInt("progress", this.progress);
        nbttagcompound.putInt("level", this.levelMech);
        nbttagcompound.putBoolean("areaScanCompleted", this.areaScanCompleted);
        nbttagcompound.putInt("scannedChunks", this.scannedChunks);
        if (this.surveyOwner != null) {
            nbttagcompound.putUUID("surveyOwner", this.surveyOwner);
        } else {
            nbttagcompound.remove("surveyOwner");
        }
        return nbttagcompound;
    }

    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<?>> getGui(Player entityPlayer, ContainerMenuBase<?> isAdmin) {
        return new ScreenQuarryVein((ContainerMenuQuarryVein) isAdmin);
    }

    public ContainerMenuQuarryVein getGuiContainer(Player entityPlayer) {
        if (!this.level.isClientSide) {
            if (this.surveyOwner == null) {
                this.surveyOwner = entityPlayer.getUUID();
                this.setChanged();
            }
        }
        return new ContainerMenuQuarryVein(entityPlayer, this);
    }

    @Override
    public EnumTypeStyle getStyle() {
        switch (this.levelMech) {
            case 2:
                return EnumTypeStyle.ADVANCED;
            case 3:
                return EnumTypeStyle.IMPROVED;
            case 4:
                return EnumTypeStyle.PERFECT;
        }
        return EnumTypeStyle.DEFAULT;
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.quarry.getSoundEvent();
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = getBlockPos();
        return new AABB(p.getX() - 2, p.getY() - 2, p.getZ() - 2, p.getX() + 3, p.getY() + 3, p.getZ() + 3);
    }
}
