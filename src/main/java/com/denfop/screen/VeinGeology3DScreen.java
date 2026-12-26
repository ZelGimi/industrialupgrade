package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.vein.common.Type;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.vein.common.VeinSize;
import com.denfop.blocks.FluidName;
import com.denfop.blockentity.base.BlockEntityQuarryVein;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.client.vein.VeinSurveyClientCache;
import com.denfop.network.packet.PacketVeinSurveyRequest;
import com.denfop.network.packet.PacketVeinSurveySync;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import com.denfop.client.vein.VeinGuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import static com.denfop.render.base.RenderType.PIPE_XRAY;

@OnlyIn(Dist.CLIENT)
public final class VeinGeology3DScreen extends Screen {
    private static String tr(String key, Object... args) {
        return Localization.translate("screen.industrialupgrade.quarry_vein.3d." + key, args);
    }

    private static String trCommon(String key, Object... args) {
        return Localization.translate("screen.industrialupgrade.quarry_vein." + key, args);
    }
    private static final float DEPOSIT_XRAY_ALPHA = 0.72F;
    private static final long GEOLOGY_PREVIEW_SEED = 0x6A09E667F3BCC909L;

    private abstract static class VeinRenderTypes extends RenderStateShard {
        private VeinRenderTypes() {
            super("vein_geology",() -> {},() -> {});
        }
        static final RenderType DEPOSIT_XRAY = RenderType.create(Constants.MOD_ID + ":vein_deposit_xray", DefaultVertexFormat
                .BLOCK, VertexFormat.Mode.QUADS, 256, true, true, RenderType.CompositeState.builder().setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                .setTextureState(BLOCK_SHEET_MIPPED).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(NO_DEPTH_TEST)
                .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(NO_OVERLAY).setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false));

        static final RenderType RESOURCE_FLUID_XRAY = RenderType.create(Constants.MOD_ID + ":vein_resource_fluid_xray",
                DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256, true, true, RenderType.CompositeState.builder()
                .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER).setTextureState(BLOCK_SHEET_MIPPED).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(NO_OVERLAY)
                .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
    private static final RenderType DEPOSIT_XRAY = VeinRenderTypes.DEPOSIT_XRAY;
    private static final RenderType RESOURCE_FLUID_XRAY = VeinRenderTypes.RESOURCE_FLUID_XRAY;

    private final ScreenQuarryVein parent;
    private final BlockEntityQuarryVein quarry;
    private final BlockPos rigPos;
    private final int chunkX;
    private final int chunkZ;

    private final List<Voxel> terrain = new ArrayList<>();
    private final List<Voxel> depositVoxels = new ArrayList<>();
    private final List<PipeSegment> drillRod = new ArrayList<>();
    private final List<FluidVoxel> fluidVoxels = new ArrayList<>();
    private final List<FluidVoxel> resourceFluidVoxels = new ArrayList<>();
    private final List<DepositCell> depositCandidates = new ArrayList<>();
    private final Map<Fluid, FluidSprites> fluidSpriteCache = new HashMap<>();
    private final FaceCullingBufferSource faceCullingBufferSource = new FaceCullingBufferSource();
    private final ItemStack pipeStack;

    private BlockState[][][] blockSnapshot;
    private int snapshotBottomY;
    private int snapshotHeight;
    private GeologyCaveField.Result caveField;
    private boolean[][][] depositCavityMask;
    private boolean[][][] depositCellMask;
    private boolean[][][] syntheticFluidMask;
    private Fluid syntheticResourceFluid = Fluids.EMPTY;

    private boolean chunkLoaded;
    private boolean actualCaveFound;
    private boolean reconstructedCave;
    private int actualCaveY = Integer.MIN_VALUE;
    private int surfaceY;
    private int referenceY;
    private int bottomWorldY;
    private int profileDepth = 72;
    private int sliceZ = 3;
    private int pocketDepth;
    private int pocketWidth = 8;
    private int pocketHeight = 8;
    private int pocketLength = 8;
    private int pocketCapacity = 512;
    private int resourceUnit = 1;
    private int shownResourceBlocks;
    private int currentAmount;
    private int maxAmount;
    private int typeId = Type.EMPTY.ordinal();
    private int meta;
    private boolean oldMineral;
    private boolean cellScanned;
    private boolean hasResource;
    private long lastBuildTick = Long.MIN_VALUE;
    private long lastAmount = Long.MIN_VALUE;
    private int lastCellStructureSignature = Integer.MIN_VALUE;

    private float yaw = -36.0F;
    private float pitch = 24.0F;
    private float zoom = 1.08F;
    private boolean dragging;
    private boolean panning;
    private float panX;
    private float panY;
    private double lastMouseX;
    private double lastMouseY;
    private int tickCounter;

    private ConsoleButton themeButton;

    public VeinGeology3DScreen(ScreenQuarryVein parent, BlockEntityQuarryVein quarry, BlockPos rigPos, int chunkX,
            int chunkZ) {
        super(Component.literal(tr("title")));
        this.parent = parent;
        this.quarry = quarry;
        this.rigPos = rigPos.immutable();
        this.chunkX = chunkX;
        this.pipeStack = getBlockStack();
        this.chunkZ = chunkZ;
    }

    @Override
    protected void init() {
        super.init();
        int gap = 5;
        int buttonY = panelY() + 34;
        int buttonHeight = 20;
        int[] preferred = {34, 34, 58, 112, 60, 100};
        int availableWidth = Math.max(5, this.width - 24 - gap * (preferred.length - 1));
        int preferredTotal = 0;
        for (int value : preferred)
            preferredTotal += value;
        float widthScale = Math.min(1.0F, availableWidth / (float) preferredTotal);
        int[] actual = new int[preferred.length];
        int buttonsTotal = gap * (preferred.length - 1);
        for (int i = 0; i < preferred.length; i++) {
            actual[i] = Math.max(1, Math.round(preferred[i] * widthScale));
            buttonsTotal += actual[i];
        }

        while (buttonsTotal > this.width - 16) {
            int widest = 0;
            for (int i = 1; i < actual.length; i++) {
                if (actual[i] > actual[widest])
                    widest = i;
            }
            if (actual[widest] <= 1)
                break;
            actual[widest]--;
            buttonsTotal--;
        }
        int x = Math.max(8,(this.width - buttonsTotal) / 2);
        this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[0], buttonHeight, Component.literal("−"),
                ScreenQuarryVein.UiTheme.blue(),() -> zoomBy(1.0F / 1.18F)));
        x += actual[0] + gap;
        this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[1], buttonHeight, Component.literal("+"),
                ScreenQuarryVein.UiTheme.blue(),() -> zoomBy(1.18F)));
        x += actual[1] + gap;
        this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[2], buttonHeight, Component.literal(tr("button.bottom")),
                ScreenQuarryVein.UiTheme.blue(), this::showBottomView));
        x += actual[2] + gap;
        this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[3], buttonHeight, Component.literal(tr("button.reset_view")),
                ScreenQuarryVein.UiTheme.amber(), this::resetCamera));
        x += actual[3] + gap;
        this.themeButton = this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[4], buttonHeight,
                Component.literal(ScreenQuarryVein.UiTheme.switchLabel()), ScreenQuarryVein.UiTheme.blue(),
                this::toggleTheme));
        this.themeButton.setTooltip((Component.literal(ScreenQuarryVein.UiTheme.tooltip())));
        x += actual[4] + gap;
        this.addRenderableWidget(new ConsoleButton(x, buttonY, actual[5], buttonHeight, Component.literal(tr("button.back")),
                ScreenQuarryVein.UiTheme.green(), this::returnToParent));
    }

    @Override
    public void renderBackground(@NotNull PoseStack p_283688_) {
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null)
            return;
        if (tickCounter % 20 == 0) {
            PacketVeinSurveyRequest.requestLiveScan(this.minecraft.player, rigPos);
        }
        PacketVeinSurveySync.ScanCell cell = findCell();
        long amount = cell == null ? -1L : cell.current();
        int structureSignature = cellStructureSignature(cell);
        long gameTime = this.minecraft.level.getGameTime();

        boolean rebuildWorld = lastBuildTick == Long.MIN_VALUE
                || structureSignature != lastCellStructureSignature
                || gameTime - lastBuildTick >= 100L;
        if (rebuildWorld) {
            lastCellStructureSignature = structureSignature;
            rebuildScene();
            lastBuildTick = gameTime;
            lastAmount = amount;
        } else if (amount != lastAmount) {
            lastAmount = amount;
            updateResourceAmount(cell);
        }
    }

    private static ItemStack getBlockStack() {
        var tileBlock = TileBlockCreator.instance.get(((MultiBlockEntity) BlockBaseMachine3Entity.quarry_pipe).getIDBlock());
        return tileBlock == null ? ItemStack.EMPTY : tileBlock.getItemStack();
    }

    private void toggleTheme() {
        ScreenQuarryVein.UiTheme.toggle();
        if (themeButton != null) {
            themeButton.setMessage(Component.literal(ScreenQuarryVein.UiTheme.switchLabel()));
            themeButton.setTooltip((Component.literal(ScreenQuarryVein.UiTheme.tooltip())));
        }
        if (parent != null)
            parent.refreshThemeButton();
    }

    private void returnToParent() {
        if (this.minecraft != null)
            this.minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        returnToParent();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void resetCamera() {
        yaw = -36.0F;
        pitch = 30.0F;
        zoom = 1.08F;
        panX = 0.0F;
        panY = 0.0F;
    }

    private void showBottomView() {
        yaw = -36.0F;
        pitch = 148.0F;
        panX = 0.0F;
        panY = 0.0F;
    }

    private PacketVeinSurveySync.ScanCell findCell() {
        for (PacketVeinSurveySync.ScanCell cell : VeinSurveyClientCache.cells()) {
            if (cell.chunkX() == chunkX && cell.chunkZ() == chunkZ)
                return cell;
        }
        return null;
    }

    private int currentProgress() {
        int p = quarry == null ? 0 : quarry.progress;
        p = Math.max(p, VeinSurveyClientCache.progress());
        return Mth.clamp(p, 0, 1200);
    }

    private boolean scanComplete() {
        return (quarry != null && quarry.isAreaScanCompleted()) || VeinSurveyClientCache.scanCompleted();
    }

    private int revealDepth() {
        if (scanComplete())
            return profileDepth;
        if (quarry != null && !quarry.isSurveyWorking() && currentProgress() <= 0)
            return 0;
        return Math.min(profileDepth,(int) Math.ceil(profileDepth * currentProgress() / 1200.0F));
    }

    private void rebuildScene() {
        terrain.clear();
        depositVoxels.clear();
        drillRod.clear();
        fluidVoxels.clear();
        resourceFluidVoxels.clear();
        depositCandidates.clear();
        fluidSpriteCache.clear();
        blockSnapshot = null;
        caveField = null;
        depositCavityMask = null;
        depositCellMask = null;
        syntheticFluidMask = null;
        syntheticResourceFluid = Fluids.EMPTY;
        actualCaveFound = false;
        reconstructedCave = false;
        actualCaveY = Integer.MIN_VALUE;
        chunkLoaded = false;
        hasResource = false;
        cellScanned = false;
        currentAmount = 0;
        maxAmount = 0;
        typeId = Type.EMPTY.ordinal();
        meta = 0;
        oldMineral = false;
        int sizeId = VeinSize.MEDIUM.getId();
        shownResourceBlocks = 0;

        if (minecraft == null) {
            return;
        }
        ClientLevel level = minecraft.level;
        if (!level.hasChunk(chunkX, chunkZ))
            return;

        chunkLoaded = true;

        PacketVeinSurveySync.ScanCell cell = findCell();
        if (cell != null) {
            cellScanned = cell.scanned();
            currentAmount = Math.max(0, cell.current());
            maxAmount = Math.max(0, cell.capacity());
            typeId = Math.floorMod(cell.typeId(), Type.values().length);
            meta = Math.max(0, cell.meta());
            oldMineral = cell.oldMineral();
            sizeId = cell.sizeId();
            hasResource = cell.scanned() && Type.getID(typeId) != Type.EMPTY;
        }

        VeinSize veinSize = VeinSize.byId(sizeId);

        pocketWidth = switch (veinSize) {
            case SMALL -> 8;
            case MEDIUM -> 10;
            case BIG -> 12;
        };
        pocketLength = pocketWidth;
        profileDepth = 1;

        int[][] topY = new int[16][16];
        BlockState[][] topState = new BlockState[16][16];
        int maxSurface = level.getMinBuildHeight() + 1;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wx = (chunkX << 4) + x;
                int wz = (chunkZ << 4) + z;
                int y = Mth.clamp(level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1, level.getMinBuildHeight()
                        + 1, level.getMaxBuildHeight() - 2);
                BlockState state = level.getBlockState(new BlockPos(wx, y, wz));
                for (int tries = 0; tries < 5 && (state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE); tries++) {
                    y--;
                    if (y <= level.getMinBuildHeight())
                        break;
                    state = level.getBlockState(new BlockPos(wx, y, wz));
                }
                topY[x][z] = y;
                topState[x][z] = state;
                maxSurface = Math.max(maxSurface, y);
            }
        }
        referenceY = maxSurface;
        surfaceY = topY[8][8];

        profileDepth = Math.max(1, referenceY - level.getMinBuildHeight() - 1);
        bottomWorldY = Math.max(level.getMinBuildHeight() + 1, referenceY - profileDepth);

        snapshotBottomY = bottomWorldY;
        snapshotHeight = referenceY - bottomWorldY + 1;
        blockSnapshot = new BlockState[16][snapshotHeight][16];
        depositCellMask = new boolean[16][snapshotHeight][16];
        syntheticFluidMask = new boolean[16][snapshotHeight][16];
        boolean[][][] passableSnapshot = new boolean[16][snapshotHeight][16];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                for (int worldY = bottomWorldY; worldY <= topY[x][z]; worldY++) {
                    int yIndex = worldY - bottomWorldY;
                    BlockPos pos = new BlockPos((chunkX << 4) + x, worldY,(chunkZ << 4) + z);
                    BlockState state = worldY == topY[x][z]
                            ? topState[x][z]
                            : level.getBlockState(pos);
                    blockSnapshot[x][yIndex][z] = state;
                    FluidState fluidState = state.getFluidState();
                    passableSnapshot[x][yIndex][z] = state.isAir() || !fluidState.isEmpty();
                    if (!fluidState.isEmpty()) {
                        float fluidHeight = Mth.clamp(fluidState.getHeight(level, pos), 0.05F, 1.0F);
                        fluidVoxels.add(new FluidVoxel(x, worldY - referenceY, z, pos, fluidState.getType(),
                                fluidHeight, Math.max(0, topY[x][z] - worldY), false));
                    }
                }
            }
        }
        caveField = GeologyCaveField.analyze(passableSnapshot, topY, bottomWorldY, GEOLOGY_PREVIEW_SEED, chunkX,
                chunkZ);
        actualCaveFound = caveField.hasRealCave();
        reconstructedCave = caveField.hasProceduralCave();
        actualCaveY = actualCaveFound ? caveField.realCenterY() : Integer.MIN_VALUE;

        int availableVertical = Math.max(1, surfaceY - bottomWorldY - 3);

        Type resourceType = Type.getID(typeId);

        resourceUnit = switch (resourceType) {
            case VEIN -> 15;
            case OIL, GAS -> 1000;
            case EMPTY -> 1;
        };

        long amountToRender = hasResource
                ? Math.max(Math.max(0, maxAmount),(long) Math.max(0, currentAmount))
                : 0L;

        long requiredVoxels = amountToRender == 0L
                ? 0L
                : (amountToRender + resourceUnit - 1L) / resourceUnit;

        long voxelsPerLayer = (long) pocketWidth * pocketLength;

        long requiredHeight = requiredVoxels <= 0L
                ? Math.min((long) pocketWidth, availableVertical)
                : (requiredVoxels * 2L + voxelsPerLayer - 1L) / voxelsPerLayer;

        pocketHeight = (int) Math.max(1L, Math.min(requiredHeight, availableVertical));

        pocketCapacity = Math.max(1, pocketWidth * pocketHeight * pocketLength);

        shownResourceBlocks = hasResource
                ? (int) Math.min(requiredVoxels, pocketCapacity)
                : 0;

        long scaleAmount = Math.max(Math.max(0, maxAmount),(long) Math.max(0, currentAmount));
        resourceUnit = scaleAmount == 0L
                ? 1
                : (int) Math.max(1L,(scaleAmount + pocketCapacity - 1L) / pocketCapacity);

        resourceUnit = switch (resourceType) {
            case VEIN -> 15;
            case OIL, GAS -> 1000;
            case EMPTY -> 1;
        };

        long amountForRendering = Math.max(0L, currentAmount);

        shownResourceBlocks = hasResource
                ? (int) Math.min(pocketCapacity,(amountForRendering + resourceUnit - 1L) / resourceUnit)
                : 0;

        CaveResult cave = null;
        if (caveField != null && caveField.hasRealCave()) {
            cave = new CaveResult(caveField.realCenterX(), caveField.realCenterZ(), caveField.realCenterY());
        } else if (caveField != null && caveField.hasProceduralCave()) {
            cave = new CaveResult(caveField.centerX(), caveField.centerZ(), caveField.centerY());
        }
        int desiredPocketCenterY;
        int pocketCenterX;
        if (cave != null) {
            pocketCenterX = cave.localX;
            desiredPocketCenterY = cave.worldY;
        } else {
            pocketCenterX = 8;
            desiredPocketCenterY = surfaceY - Math.max(10,(int)(profileDepth * 0.64F));
        }
        int minPocketCenterY = bottomWorldY + (pocketHeight + 1) / 2 + 1;
        int maxPocketCenterY = surfaceY - pocketHeight / 2 - 2;
        if (maxPocketCenterY < minPocketCenterY) {
            desiredPocketCenterY = (bottomWorldY + surfaceY) / 2;
        } else {
            desiredPocketCenterY = Mth.clamp(desiredPocketCenterY, minPocketCenterY, maxPocketCenterY);
        }
        int pocketStartY = desiredPocketCenterY;
        pocketDepth = Math.max(0, surfaceY - pocketStartY);

        int desiredSliceZ = cave == null ? 3 : hasResource ? cave.localZ - pocketLength / 2 : cave.localZ;

        if (isRigChunkSelected()) {
            int rigLocalZ = quarry.getBlockPos().getZ() & 15;
            desiredSliceZ = Math.min(desiredSliceZ, Math.max(1, rigLocalZ - 1));
        }
        int maxSliceZ = hasResource ? Math.max(1, 14 - pocketLength) : 14;
        sliceZ = Mth.clamp(desiredSliceZ, 1, maxSliceZ);
        int pocketStartZ = sliceZ + 1;
        int pocketStartX = Mth.clamp(pocketCenterX - pocketWidth / 2, 1, 15 - pocketWidth);
        int pocketTopY = pocketStartY + pocketHeight / 2;
        int pocketBottomY = pocketTopY - pocketHeight + 1;
        if (hasResource) {
            long chamberSeed = GEOLOGY_PREVIEW_SEED ^ ((long) chunkX * 0x9E3779B97F4A7C15L)
            ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL) ^ 0xD1B54A32D192ED03L;
            depositCavityMask = GeologyCaveField.createOrganicChamberMask(16, snapshotHeight, 16, bottomWorldY,
                    topY, pocketStartX, pocketBottomY, pocketStartZ, pocketWidth, pocketHeight, pocketLength,
                    chamberSeed);
        }

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = topY[x][z];
                BlockState state = topState[x][z];

                if (isRigChunkSelected() && x == (quarry.getBlockPos().getX() & 15)
                        && z == (quarry.getBlockPos().getZ() & 15))
                    continue;
                if (canRenderState(state)) {
                    terrain.add(new Voxel(x, y - referenceY, z, state, new BlockPos((chunkX << 4) + x, y,(chunkZ << 4)
                            + z), 0, Part.TOP));
                }
            }
        }

        for (int z = 0; z < 16; z++) {
            if (z == sliceZ)
                continue;
            for (int x = 0; x < 16; x++) {
                int wx = (chunkX << 4) + x;
                int wz = (chunkZ << 4) + z;
                for (int depth = 1;; depth++) {
                    int wy = topY[x][z] - depth;
                    if (wy <= bottomWorldY)
                        break;
                    int rigX = quarry == null ? -1 : quarry.getBlockPos().getX() & 15;
                    int rigZ = quarry == null ? -1 : quarry.getBlockPos().getZ() & 15;
                    int rigDepth = visiblePipeDepth();
                    if (isRigChunkSelected() && x == rigX && z == rigZ && depth <= rigDepth)
                        continue;
                    if (isCaveCell(x, wy, z) || isDepositCavityCell(x, wy, z))
                        continue;

                    if (z > sliceZ && (x == 0 || x == 15 || z == 15))
                        continue;
                    BlockPos pos = new BlockPos(wx, wy, wz);
                    BlockState state = snapshotState(x, wy, z);

                    if (canRenderState(state) && isExposedInteriorCell(x, wy, z)) {
                        terrain.add(new Voxel(x, wy - referenceY, z, state, pos, depth, Part.INTERIOR));
                    }
                }
            }
        }

        for (int x = 0; x < 16; x++) {
            int wx = (chunkX << 4) + x;
            int wz = (chunkZ << 4) + sliceZ;
            int localSurface = topY[x][sliceZ];
            for (int depth = 1;; depth++) {
                int wy = localSurface - depth;
                if (wy <= bottomWorldY)
                    break;
                boolean chamberReached = scanComplete()
                        || revealDepth() >= Math.max(0, surfaceY - pocketTopY);
                boolean caveOpening = isCaveCell(x, wy, sliceZ)
                        || isCaveCell(x, wy, sliceZ + 1);
                boolean chamberOpening = hasResource && chamberReached
                        && (isDepositCavityCell(x, wy, sliceZ)
                        || isDepositCavityCell(x, wy, sliceZ + 1));

                int rigX = quarry == null ? -1 : quarry.getBlockPos().getX() & 15;
                if (quarry != null) {
                    quarry.getBlockPos().getZ();
                }
                int depthFromRig = Math.max(0, quarry == null ? Integer.MAX_VALUE : quarry.getBlockPos().getY()
                        - wy);
                boolean boreOpening = isRigChunkSelected() && x == rigX && depthFromRig <= visiblePipeDepth();
                if (caveOpening || chamberOpening || boreOpening)
                    continue;
                BlockPos pos = new BlockPos(wx, wy, wz);
                BlockState state = snapshotState(x, wy, sliceZ);
                if (canRenderState(state)) {
                    terrain.add(new Voxel(x, wy - referenceY, sliceZ, state, pos, depth, Part.FRONT));
                }
            }
        }

        int edgeX = 15;
        for (int z = sliceZ + 1; z < 16; z++) {
            int localSurface = topY[edgeX][z];
            int wx = (chunkX << 4) + edgeX;
            int wz = (chunkZ << 4) + z;
            for (int depth = 1;; depth++) {
                int wy = localSurface - depth;
                if (wy <= bottomWorldY)
                    break;
                if (isCaveCell(edgeX, wy, z) || isDepositCavityCell(edgeX, wy, z))
                    continue;
                BlockPos pos = new BlockPos(wx, wy, wz);
                BlockState state = snapshotState(edgeX, wy, z);
                if (canRenderState(state)) {
                    terrain.add(new Voxel(edgeX, wy - referenceY, z, state, pos, depth, Part.SIDE));
                }
            }
        }

        int leftEdgeX = 0;
        for (int z = sliceZ + 1; z < 16; z++) {
            int localSurface = topY[leftEdgeX][z];
            int wx = (chunkX << 4) + leftEdgeX;
            int wz = (chunkZ << 4) + z;
            for (int depth = 1;; depth++) {
                int wy = localSurface - depth;
                if (wy <= bottomWorldY)
                    break;
                if (isCaveCell(leftEdgeX, wy, z) || isDepositCavityCell(leftEdgeX, wy, z))
                    continue;
                BlockPos pos = new BlockPos(wx, wy, wz);
                BlockState state = snapshotState(leftEdgeX, wy, z);
                if (canRenderState(state)) {
                    terrain.add(new Voxel(leftEdgeX, wy - referenceY, z, state, pos, depth, Part.SIDE));
                }
            }
        }

        int rearZ = 15;
        for (int x = 1; x < 15; x++) {
            int localSurface = topY[x][rearZ];
            int wx = (chunkX << 4) + x;
            int wz = (chunkZ << 4) + rearZ;
            for (int depth = 1;; depth++) {
                int wy = localSurface - depth;
                if (wy <= bottomWorldY)
                    break;
                if (isCaveCell(x, wy, rearZ) || isDepositCavityCell(x, wy, rearZ))
                    continue;
                BlockPos pos = new BlockPos(wx, wy, wz);
                BlockState state = snapshotState(x, wy, rearZ);
                if (canRenderState(state)) {
                    terrain.add(new Voxel(x, wy - referenceY, rearZ, state, pos, depth, Part.SIDE));
                }
            }
        }

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int wy = bottomWorldY;
                if (isCaveCell(x, wy, z) || isDepositCavityCell(x, wy, z))
                    continue;
                BlockPos pos = new BlockPos((chunkX << 4) + x, wy,(chunkZ << 4) + z);
                BlockState state = snapshotState(x, wy, z);
                if (canRenderState(state)) {
                    terrain.add(new Voxel(x, wy - referenceY, z, state, pos, Math.max(0, referenceY - wy),
                            Part.BOTTOM));
                }
            }
        }

        if (hasResource) {
            buildDepositChamber(pocketStartX, pocketStartZ, pocketTopY, pocketBottomY);
        }

        if (isRigChunkSelected()) {
            BlockPos actualRigPos = quarry.getBlockPos();
            BlockState actualRigState = level.getBlockState(actualRigPos);
            if (canRenderState(actualRigState)) {
                terrain.add(new Voxel(actualRigPos.getX() & 15, actualRigPos.getY() - referenceY, actualRigPos.getZ() & 15,
                        actualRigState, actualRigPos, 0, Part.RIG));
            }
        }

        buildDrillRod(level);

        terrain.sort(Comparator.comparingInt(Voxel::depth).reversed());
    }

    private boolean scanning() {
        return !scanComplete() && (quarry != null && (quarry.isSurveyWorking() || quarry.progress > 0)
                || VeinSurveyClientCache.progress() > 0);
    }

    private void buildDepositChamber(int startX, int startZ, int topY, int bottomY) {
        depositCandidates.clear();
        if (!hasResource || depositCavityMask == null) {
            pocketCapacity = 1;
            shownResourceBlocks = 0;
            refreshResourceGeometry();
            return;
        }

        double centerX = startX + (pocketWidth - 1) * 0.5D;
        double centerYValue = bottomY + (pocketHeight - 1) * 0.5D;
        double centerZ = startZ + (pocketLength - 1) * 0.5D;
        int minY = Math.max(bottomWorldY + 1, bottomY);
        int maxY = Math.min(referenceY - 1, topY);
        for (int worldY = minY; worldY <= maxY; worldY++) {
            for (int z = Math.max(1, startZ); z < Math.min(15, startZ + pocketLength); z++) {
                for (int x = Math.max(1, startX); x < Math.min(15, startX + pocketWidth); x++) {
                    if (!isDepositCavityCell(x, worldY, z))
                        continue;
                    double dx = x - centerX;
                    double dy = worldY - centerYValue;
                    double dz = z - centerZ;
                    double distance = dx * dx * 1.0D + dy * dy * 1.15D + dz * dz * 1.0D;
                    depositCandidates.add(new DepositCell(x, worldY, z, distance));
                }
            }
        }

        Type type = Type.getID(typeId);
        Comparator<DepositCell> order = switch (type) {
            case OIL -> Comparator.comparingInt(DepositCell::worldY)
                    .thenComparingInt(DepositCell::z).thenComparingInt(DepositCell::x);

            case GAS -> Comparator.comparingInt(DepositCell::worldY).reversed()
                    .thenComparingInt(DepositCell::z).thenComparingInt(DepositCell::x);

            case VEIN -> Comparator.comparingDouble(DepositCell::centerDistance)
                    .thenComparingInt(DepositCell::worldY);
            case EMPTY -> Comparator.comparingInt(DepositCell::worldY);
        };
        depositCandidates.sort(order);

        pocketCapacity = Math.max(1, depositCandidates.size());
        resourceUnit = switch (type) {
            case VEIN -> 15;
            case OIL, GAS -> 1000;
            case EMPTY -> 1;
        };
        shownResourceBlocks = hasResource
                ? (int) Math.min(pocketCapacity,(Math.max(0L, currentAmount) + resourceUnit - 1L) / resourceUnit)
                : 0;
        refreshResourceGeometry();
    }

    private void refreshResourceGeometry() {
        depositVoxels.clear();
        resourceFluidVoxels.clear();
        syntheticResourceFluid = Fluids.EMPTY;
        if (syntheticFluidMask != null) {
            for (boolean[][] plane : syntheticFluidMask) {
                for (boolean[] row : plane)
                    java.util.Arrays.fill(row, false);
            }
        }
        if (depositCellMask != null) {
            for (boolean[][] plane : depositCellMask) {
                for (boolean[] row : plane)
                    java.util.Arrays.fill(row, false);
            }
        }
        if (!hasResource || depositCandidates.isEmpty() || shownResourceBlocks <= 0)
            return;

        Type type = Type.getID(typeId);
        BlockState resourceState = resourceBlockState();
        Fluid resourceFluid = getResourceFluid(type);
        if ((type == Type.OIL || type == Type.GAS) && resourceFluid != Fluids.EMPTY) {
            syntheticResourceFluid = resourceFluid;
        }

        int count = Math.min(shownResourceBlocks, depositCandidates.size());
        for (int i = 0; i < count; i++) {
            DepositCell cell = depositCandidates.get(i);
            int localYIndex = cell.worldY - snapshotBottomY;
            int depth = Math.max(0, surfaceY - cell.worldY);
            BlockPos worldPos = new BlockPos((chunkX << 4) + cell.x, cell.worldY,(chunkZ << 4) + cell.z);
            if (depositCellMask != null && localYIndex >= 0 && localYIndex < snapshotHeight) {
                depositCellMask[cell.x][localYIndex][cell.z] = true;
            }
            if ((type == Type.OIL || type == Type.GAS) && syntheticResourceFluid != Fluids.EMPTY) {
                if (syntheticFluidMask != null && localYIndex >= 0 && localYIndex < snapshotHeight) {
                    syntheticFluidMask[cell.x][localYIndex][cell.z] = true;
                }
                resourceFluidVoxels.add(new FluidVoxel(cell.x, cell.worldY - referenceY, cell.z, worldPos,
                        syntheticResourceFluid, 1.0F, depth, true));
            } else if (resourceState != null) {
                depositVoxels.add(new Voxel(cell.x, cell.worldY - referenceY, cell.z, resourceState, worldPos,
                        depth, Part.DEPOSIT));
            }
        }
    }

    private void updateResourceAmount(PacketVeinSurveySync.ScanCell cell) {
        if (cell == null)
            return;
        currentAmount = Math.max(0, cell.current());
        maxAmount = Math.max(0, cell.capacity());
        hasResource = cell.scanned() && Type.getID(typeId) != Type.EMPTY;
        shownResourceBlocks = hasResource
                ? (int) Math.min(Math.max(1, pocketCapacity),(Math.max(0L, currentAmount) + Math.max(1, resourceUnit)
                - 1L) / Math.max(1, resourceUnit))
                : 0;
        refreshResourceGeometry();
    }

    private static int cellStructureSignature(PacketVeinSurveySync.ScanCell cell) {
        if (cell == null)
            return 0;
        return Objects.hash(cell.chunkX(), cell.chunkZ(), cell.typeId(), cell.meta(), cell.oldMineral(), cell.sizeId(),
                cell.capacity(), cell.fieldKey(), cell.fieldId(), cell.scanned());
    }

    private BlockState snapshotState(int localX, int worldY, int localZ) {
        if (blockSnapshot == null || localX < 0 || localX >= 16 || localZ < 0 || localZ >= 16)
            return null;
        int yIndex = worldY - snapshotBottomY;
        if (yIndex < 0 || yIndex >= snapshotHeight)
            return null;
        return blockSnapshot[localX][yIndex][localZ];
    }

    private boolean isExposedInteriorCell(int localX, int worldY, int localZ) {
        for (Direction direction : Direction.values()) {
            int nx = localX + direction.getStepX();
            int ny = worldY + direction.getStepY();
            int nz = localZ + direction.getStepZ();
            if (nx < 0 || nx >= 16 || nz < 0 || nz >= 16 || ny <= bottomWorldY
                    || ny > referenceY)
                return true;
            if (isCaveCell(nx, ny, nz) || isDepositCavityCell(nx, ny, nz))
                return true;
            BlockState neighbor = snapshotState(nx, ny, nz);
            if (!canRenderState(neighbor))
                return true;
        }
        return false;
    }

    private boolean isCaveCell(int localX, int worldY, int localZ) {
        return caveField != null && caveField.isVoid(localX, worldY, localZ);
    }

    private boolean isDepositCavityCell(int localX, int worldY, int localZ) {
        if (depositCavityMask == null || localX < 0 || localX >= 16 || localZ < 0 || localZ >= 16)
            return false;
        int yIndex = worldY - snapshotBottomY;
        return yIndex >= 0 && yIndex < snapshotHeight && depositCavityMask[localX][yIndex][localZ];
    }

    private Fluid getResourceFluid(Type type) {
        if (type == Type.GAS) {
            return FluidName.fluidgas.getInstance().get();
        }
        if (type != Type.OIL)
            return Fluids.EMPTY;

        String[] exactPaths = {"oil", "fluidoil", "fluid_oil", "oil_fluid", "crude_oil"};
        for (int pass = 0; pass < 2; pass++) {
            for (String path : exactPaths) {
                for (ResourceLocation key : ForgeRegistries.FLUIDS.getKeys()) {
                    if ((pass == 1 || Constants.MOD_ID.equals(key.getNamespace()))
                            && path.equals(key.getPath())) {
                        Fluid candidate = ForgeRegistries.FLUIDS.getValue(key);
                        if (candidate != Fluids.EMPTY)
                            return candidate;
                    }
                }
            }
        }
        for (ResourceLocation key : ForgeRegistries.FLUIDS.getKeys()) {
            String path = key.getPath().toLowerCase(Locale.ROOT);
            if (!Constants.MOD_ID.equals(key.getNamespace()) || !path.contains("oil")
                    || path.contains("waste") || path.contains("dirty") || path.contains("used")
                    || path.contains("contaminated") || path.contains("heavy"))
                continue;
            Fluid candidate = ForgeRegistries.FLUIDS.getValue(key);
            if (candidate != Fluids.EMPTY)
                return candidate;
        }
        return Fluids.EMPTY;
    }

    private void renderFluidVoxels(PoseStack pose, MultiBufferSource.BufferSource buffers, List<FluidVoxel> fluidCells,
            boolean xray) {
        if (fluidCells.isEmpty() || minecraft == null || minecraft.level == null)
            return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (!xray)
            RenderSystem.enableDepthTest();
        PoseStack.Pose poseEntry = pose.last();
        RenderType renderType = xray ? RESOURCE_FLUID_XRAY : RenderType.translucent();
        VertexConsumer consumer = buffers.getBuffer(renderType);
        for (FluidVoxel cell : fluidCells) {
            if (cell.depth > revealDepth() && cell.depth > 0 && !scanComplete())
                continue;
            renderFluidVoxel(consumer, poseEntry, cell);
        }
        buffers.endBatch(renderType);

        RenderSystem.enableDepthTest();
    }

    private void renderFluidVoxel(VertexConsumer consumer, PoseStack.Pose pose, FluidVoxel cell) {
        FluidSprites sprites = fluidSpriteCache.computeIfAbsent(cell.fluid, this::loadFluidSprites);
        int tint = sprites.tint;
        int alpha = cell.synthetic ? 184 : 202;
        float red = ((tint >>> 16) & 0xFF) / 255.0F;
        float green = ((tint >>> 8) & 0xFF) / 255.0F;
        float blue = (tint & 0xFF) / 255.0F;
        float opacity = alpha / 255.0F;

        float eps = 0.002F;
        float x0 = cell.x + eps, x1 = cell.x + 1.0F - eps;
        float y0 = cell.y + eps;
        float y1 = cell.y + Math.max(eps * 2.0F, cell.height) - eps;
        float z0 = cell.z + eps, z1 = cell.z + 1.0F - eps;
        float u0 = sprites.still.getU0(), u1 = sprites.still.getU1();
        float v0 = sprites.still.getV0(), v1 = sprites.still.getV1();
        if (fluidFaceOpen(cell, Direction.UP)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, 0, 1, 0, new float[][]{{x0, y1, z0, u0,
                            v0}, {x0, y1, z1, u0, v1}, {x1, y1, z1, u1, v1}, {x1, y1, z0, u1, v0}});
        }
        if (fluidFaceOpen(cell, Direction.DOWN)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, 0, -1, 0, new float[][]{{x0, y0, z1, u0,
                            v1}, {x0, y0, z0, u0, v0}, {x1, y0, z0, u1, v0}, {x1, y0, z1, u1, v1}});
        }
        float su0 = sprites.flowing.getU0(), su1 = sprites.flowing.getU1();
        float sv0 = sprites.flowing.getV0(), sv1 = sprites.flowing.getV1();
        if (fluidFaceOpen(cell, Direction.NORTH)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, 0, 0, -1, new float[][]{{x1, y0, z0, su1,
                            sv1}, {x0, y0, z0, su0, sv1}, {x0, y1, z0, su0, sv0}, {x1, y1, z0, su1, sv0}});
        }
        if (fluidFaceOpen(cell, Direction.SOUTH)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, 0, 0, 1, new float[][]{{x0, y0, z1, su0,
                            sv1}, {x1, y0, z1, su1, sv1}, {x1, y1, z1, su1, sv0}, {x0, y1, z1, su0, sv0}});
        }
        if (fluidFaceOpen(cell, Direction.WEST)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, -1, 0, 0, new float[][]{{x0, y0, z0, su0,
                            sv1}, {x0, y0, z1, su1, sv1}, {x0, y1, z1, su1, sv0}, {x0, y1, z0, su0, sv0}});
        }
        if (fluidFaceOpen(cell, Direction.EAST)) {
            emitFluidQuad(consumer, pose, red, green, blue, opacity, 1, 0, 0, new float[][]{{x1, y0, z1, su0,
                            sv1}, {x1, y0, z0, su1, sv1}, {x1, y1, z0, su1, sv0}, {x1, y1, z1, su0, sv0}});
        }
    }

    private boolean fluidFaceOpen(FluidVoxel cell, Direction direction) {
        int nx = cell.x + direction.getStepX();
        int ny = cell.pos.getY() + direction.getStepY();
        int nz = cell.z + direction.getStepZ();
        if (sameFluidAt(nx, ny, nz, cell.fluid))
            return false;
        if (direction == Direction.NORTH && nz == sliceZ)
            return true;
        if (isCaveCell(nx, ny, nz) || isDepositCavityCell(nx, ny, nz))
            return true;
        BlockState neighbor = snapshotState(nx, ny, nz);
        if (neighbor == null || neighbor.isAir())
            return true;
        FluidState neighborFluid = neighbor.getFluidState();
        return !neighborFluid.isEmpty() && !cell.fluid.isSame(neighborFluid.getType());
    }

    private boolean sameFluidAt(int localX, int worldY, int localZ, Fluid fluid) {
        if (localX < 0 || localX >= 16 || localZ < 0 || localZ >= 16)
            return false;
        int yIndex = worldY - snapshotBottomY;
        if (yIndex < 0 || yIndex >= snapshotHeight)
            return false;
        if (syntheticFluidMask != null && syntheticFluidMask[localX][yIndex][localZ]
                && syntheticResourceFluid != Fluids.EMPTY && syntheticResourceFluid.isSame(fluid))
            return true;
        BlockState neighbor = snapshotState(localX, worldY, localZ);
        if (neighbor == null)
            return false;
        FluidState state = neighbor.getFluidState();
        return !state.isEmpty() && fluid.isSame(state.getType());
    }

    private void emitFluidQuad(VertexConsumer consumer, PoseStack.Pose pose, float red, float green, float blue,
            float alpha, float nx, float ny, float nz, float[][] vertices) {
        for (float[] vertex : vertices) {
            consumer.vertex(pose.pose(), vertex[0], vertex[1], vertex[2])
                    .color(red, green, blue, alpha)
                    .uv(vertex[3], vertex[4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT)
                    .normal(pose.normal(), nx, ny, nz).endVertex();
        }
    }

    private FluidSprites loadFluidSprites(Fluid fluid) {
        Function<ResourceLocation, TextureAtlasSprite> atlas = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
        FluidStack stack = new FluidStack(fluid, 1000);
        ResourceLocation stillId = extensions.getStillTexture(stack);
        ResourceLocation flowingId = extensions.getFlowingTexture(stack);
        return new FluidSprites(atlas.apply(stillId), atlas.apply(flowingId), extensions.getTintColor());
    }

    private boolean isRigChunkSelected() {
        return quarry != null
                && (quarry.getBlockPos().getX() >> 4) == chunkX
                && (quarry.getBlockPos().getZ() >> 4) == chunkZ;
    }

    private int pipeDepthForColumn() {
        if (!isRigChunkSelected() || quarry == null)
            return 0;

        int desired = hasResource
                ? pocketDepth + Math.max(4, pocketHeight / 2)
                : Math.max(12,(int)(profileDepth * 0.58F));
        int availableAboveBottom = Math.max(0, quarry.getBlockPos().getY() - bottomWorldY - 1);
        int maximum = Math.min(Math.max(0, profileDepth - 2), availableAboveBottom);
        if (maximum == 0)
            return 0;
        return Mth.clamp(desired, 0, maximum);
    }

    private int visiblePipeDepth() {
        int plannedDepth = pipeDepthForColumn();
        if (plannedDepth <= 0)
            return 0;
        if (scanComplete())
            return plannedDepth;

        int progress = currentProgress();
        if (progress <= 0)
            return 0;
        if (progress >= 1200)
            return plannedDepth;

        return Mth.clamp((int) Math.ceil(plannedDepth * (progress / 1200.0D)), 1, plannedDepth);
    }

    private void buildDrillRod(ClientLevel level) {
        if (!isRigChunkSelected())
            return;
        int localX = quarry.getBlockPos().getX() & 15;
        int localZ = quarry.getBlockPos().getZ() & 15;
        int rigY = quarry.getBlockPos().getY();
        int pipeDepth = pipeDepthForColumn();
        for (int depth = 1; depth <= pipeDepth; depth++) {
            int y = rigY - depth;
            if (y < bottomWorldY || y < level.getMinBuildHeight() + 1)
                break;
            BlockPos pos = new BlockPos((chunkX << 4) + localX, y,(chunkZ << 4) + localZ);
            drillRod.add(new PipeSegment(localX, y - referenceY, localZ, pos, depth));
        }
    }

    private boolean canRenderState(BlockState state) {
        return state != null && !state.isAir() && state.getRenderShape() != RenderShape.INVISIBLE
                && state.getFluidState().isEmpty();
    }

    private BlockState resourceBlockState() {
        Type type = Type.getID(typeId);
        return switch (type) {
            case OIL -> IUItem.oilblock.getBlock(0).defaultBlockState();
            case GAS -> IUItem.gasBlock.getBlock(0).defaultBlockState();
            case VEIN -> oldMineral ? IUItem.heavyore.getStateFromMeta(meta)
                    : IUItem.mineral.getStateFromMeta(meta);
            case EMPTY -> null;
        };
    }

    private String resourceName() {
        Type type = Type.getID(typeId);
        return switch (type) {
            case OIL -> Localization.oilName(meta);
            case GAS -> Localization.translate(FluidName.fluidgas.getInstance().get().getFluidType().getDescriptionId());
            case VEIN -> Localization.translate(new ItemStack(oldMineral
                    ? IUItem.heavyore.getItem(meta) : IUItem.mineral.getItem(meta)).getDescriptionId());
            case EMPTY -> tr("resource.none");
        };
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        VeinGuiGraphics graphics = new VeinGuiGraphics(pose);
        graphics.fill(0, 0, this.width, this.height, ScreenQuarryVein.UiTheme.screenBackground());
        int x = panelX();
        int y = panelY();
        int w = panelW();
        int h = panelH();
        int right = x + w;
        int bottom = y + h;
        graphics.fill(x - 3, y - 3, right + 3, bottom + 3, 0xA8000000);
        graphics.fill(x, y, right, bottom, ScreenQuarryVein.UiTheme.outer());
        graphics.fill(x + 2, y + 2, right - 2, bottom - 2, ScreenQuarryVein.UiTheme.backgroundInner());
        frame(graphics, x, y, w, h, ScreenQuarryVein.UiTheme.borderBright());
        frame(graphics, x + 3, y + 3, w - 6, h - 6, ScreenQuarryVein.UiTheme.border());

        graphics.fill(x + 10, y + 8, right - 10, y + 28, ScreenQuarryVein.UiTheme.header());
        graphics.fill(x + 10, y + 8, right - 10, y + 9, ScreenQuarryVein.UiTheme.borderBright());
        drawFittedText(graphics, tr("header", chunkX, chunkZ), x + 18, y + 15, Math.max(40, w - 165), ScreenQuarryVein.UiTheme
                .text());
        drawFittedText(graphics, tr("zoom", String.format(Locale.ROOT, "%.1f", zoom)), x + w - 132, y + 15,
                112, ScreenQuarryVein.UiTheme.amber());

        int viewX = x + 14;

        int viewY = y + 58;
        int footerH = 44;
        int contentRight = right - 14;
        int totalContentWidth = Math.max(140, contentRight - viewX);
        int gap = 10;

        int sideW = Math.min(184, Math.max(128, totalContentWidth / 4));
        sideW = Math.min(sideW, Math.max(94, totalContentWidth - gap - 76));
        int viewW = Math.max(76, totalContentWidth - sideW - gap);
        int viewH = Math.max(80, h - 58 - footerH - 8);
        int infoX = viewX + viewW + gap;
        int infoW = Math.max(60, contentRight - infoX);

        graphics.fill(viewX, viewY, viewX + viewW, viewY + viewH, ScreenQuarryVein.UiTheme.panelDark());
        frame(graphics, viewX, viewY, viewW, viewH, ScreenQuarryVein.UiTheme.border());
        graphics.fill(viewX + 2, viewY + 2, viewX + viewW - 2, viewY + 3, ScreenQuarryVein.UiTheme.borderBright());

        graphics.fill(infoX, viewY, infoX + infoW, viewY + viewH, ScreenQuarryVein.UiTheme.panel());
        frame(graphics, infoX, viewY, infoW, viewH, ScreenQuarryVein.UiTheme.border());
        graphics.fill(infoX + 2, viewY + 2, infoX + infoW - 2, viewY + 3, ScreenQuarryVein.UiTheme.borderBright());

        if (!chunkLoaded) {
            drawWrapped(graphics, tr("chunk_not_loaded"), viewX + 12, viewY + 28, viewW - 24, 2, ScreenQuarryVein.UiTheme
                    .amber());
            drawWrapped(graphics, tr("chunk_not_loaded_description"), viewX + 12, viewY + 54, viewW - 24, 4,
                    ScreenQuarryVein.UiTheme.muted());
        } else {
            graphics.enableScissor(viewX + 2, viewY + 4, viewX + viewW - 2, viewY + viewH - 2);
            renderVoxelScene(graphics, viewX + 2, viewY + 4, viewW - 4, viewH - 6);
            graphics.disableScissor();
        }

        drawInfoPanel(graphics, infoX + 9, viewY + 9, infoW - 18, viewH - 18);
        drawFooter(graphics, x + 14, bottom - footerH - 2, w - 28);
        super.render(pose, mouseX, mouseY, partialTick);
    }

    private void renderVoxelScene(VeinGuiGraphics graphics, int x, int y, int width, int height) {
        if (minecraft == null || minecraft.level == null || width < 60 || height < 60)
            return;
        int drillDepth = revealDepth();

        int revealed = profileDepth;
        int progress = currentProgress();
        boolean stillDigging = scanning();
        float fitW = Math.max(0.05F,(width - 24.0F) / 20.0F);
        float fitH = Math.max(0.05F,(height - 24.0F) / (profileDepth + 8.0F));
        float baseScale = Math.max(0.05F, Math.min(fitW, fitH));
        float scale = Mth.clamp(baseScale * zoom, 0.05F, 64.0F);
        int centerX = x + width / 2 + Math.round(panX);
        int centerY = y + height / 2 + 1 + Math.round(panY);
        float pivotY = -profileDepth / 2.0F;

        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        Lighting.setupFor3DItems();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 320.0F);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Vector3f.YP.rotationDegrees(yaw));
        pose.mulPose(Vector3f.XP.rotationDegrees(pitch));
        pose.translate(-7.5F, -pivotY, -7.5F);

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Voxel voxel : terrain) {
            if (voxel.depth > revealed && voxel.depth > 0)
                continue;
            renderVoxelModel(voxel, pose, buffers);
            if (stillDigging && voxel.part == Part.FRONT && voxel.pos.getX() == (chunkX << 4) + 9
                    && voxel.pos.getZ() == (chunkZ << 4) + sliceZ
                    && Math.abs((surfaceY - voxel.pos.getY()) - drillDepth) <= 1 && drillDepth > 0) {
                int stage = Math.min(ModelBakery.DESTROY_TYPES.size() - 1,(progress % 400) * ModelBakery.DESTROY_TYPES.size() / 400);
                VertexConsumer damage = buffers.getBuffer(ModelBakery.DESTROY_TYPES.get(stage));
                pose.pushPose();
                pose.translate(voxel.x, voxel.y, voxel.z);
                minecraft.getBlockRenderer().renderBreakingTexture(voxel.state, voxel.pos, minecraft.level,
                        pose, damage);
                pose.popPose();
            }
        }

        buffers.endBatch();

        renderFluidVoxels(pose, buffers, fluidVoxels, false);

        renderFluidVoxels(pose, buffers, resourceFluidVoxels, true);

        MultiBufferSource depositBuffers = renderType -> buffers.getBuffer(DEPOSIT_XRAY);
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, DEPOSIT_XRAY_ALPHA);
        try {
            for (Voxel voxel : depositVoxels) {
                if (voxel.depth <= revealed || scanComplete()) {
                    renderVoxelModel(voxel, pose, depositBuffers);
                }
            }
            buffers.endBatch(DEPOSIT_XRAY);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        RenderSystem.disableDepthTest();
        int visiblePipeDepth = visiblePipeDepth();
        for (PipeSegment segment : drillRod) {
            if (segment.depth() <= visiblePipeDepth) {
                renderPipeSegment(segment, pose, buffers);
            }
        }

        boolean rigChunkSelected = quarry != null
                && (quarry.getBlockPos().getX() >> 4) == chunkX
                && (quarry.getBlockPos().getZ() >> 4) == chunkZ;
        if (stillDigging && rigChunkSelected && visiblePipeDepth > 0) {
            int localX = quarry.getBlockPos().getX() & 15;
            int localZ = quarry.getBlockPos().getZ() & 15;
            int rigY = quarry.getBlockPos().getY();

            int drillY = Math.max(bottomWorldY, rigY - visiblePipeDepth);
            pose.pushPose();
            pose.translate(localX, drillY - referenceY, localZ);
            pose.mulPose(Vector3f.YP.rotationDegrees(((float) System.currentTimeMillis() / 11L) % 360L));
            pose.scale(0.76F, 0.52F, 0.76F);
            if (!pipeStack.isEmpty()) {
                minecraft.getItemRenderer().renderStatic(pipeStack, ItemTransforms.TransformType.NONE, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, pose, buffers, 0);
            } else {
                minecraft.getBlockRenderer().renderSingleBlock(Blocks.IRON_BLOCK.defaultBlockState(), pose,
                        buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();

            long tick = minecraft.level.getGameTime();
            for (int chip = 0; chip < 7; chip++) {
                float angle = (float)(tick * 0.12D + chip * Math.PI * 2.0D / 7.0D);
                float radius = 0.38F + (chip % 3) * 0.12F;
                float fall = (float)((tick * 0.07D + chip * 0.19D) % 1.0D);
                pose.pushPose();
                pose.translate(localX + (float) Math.cos(angle) * radius, drillY - referenceY + 0.25F - fall,
                        localZ + (float) Math.sin(angle) * radius);
                pose.scale(0.12F + (chip % 2) * 0.04F, 0.12F + (chip % 2) * 0.04F, 0.12F + (chip % 2) * 0.04F);
                BlockState chipState = chip % 2 == 0
                        ? Blocks.GRAVEL.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                minecraft.getBlockRenderer().renderSingleBlock(chipState, pose, buffers, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }

        buffers.endBatch();
        RenderSystem.enableDepthTest();
        for (Voxel voxel : terrain) {
            if (voxel.part == Part.TOP || voxel.part == Part.BOTTOM) {
                renderVoxelModel(voxel, pose, buffers);
            }
        }
        buffers.endBatch();

        pose.popPose();
        Lighting.setupForFlatItems();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private void renderPipeSegment(PipeSegment segment, PoseStack pose, MultiBufferSource.BufferSource buffers) {
        if (minecraft == null || pipeStack.isEmpty()) {
            renderVoxelModel(new Voxel(segment.x, segment.y, segment.z, Blocks.CHAIN.defaultBlockState(), segment.pos,
                    segment.depth, Part.DRILL), pose, buffers);
            return;
        }
        pose.pushPose();
        try {
            pose.translate(segment.x, segment.y, segment.z);
            MultiBufferSource xrayBuffers = renderType -> buffers.getBuffer(PIPE_XRAY);

            minecraft.getItemRenderer().renderStatic(pipeStack, ItemTransforms.TransformType.NONE, LightTexture.FULL_BLOCK,
                    OverlayTexture.NO_OVERLAY, pose, xrayBuffers, 1200000);
        } finally {
            pose.popPose();
        }
    }

    private void renderVoxelModel(Voxel voxel, PoseStack pose, MultiBufferSource buffers) {
        if (!canRenderState(voxel.state))
            return;
        pose.pushPose();
        pose.translate(voxel.x, voxel.y, voxel.z);
        if (minecraft != null && minecraft.level != null
                && voxel.part != Part.RIG && voxel.part != Part.DRILL
                && voxel.state.isSolidRender(minecraft.level, voxel.pos)) {
            faceCullingBufferSource.configure(buffers, voxel);
            minecraft.getBlockRenderer().renderSingleBlock(voxel.state, pose, faceCullingBufferSource, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
        } else {
            minecraft.getBlockRenderer().renderSingleBlock(voxel.state, pose, buffers, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    private boolean isVoxelFaceVisible(Voxel voxel, Direction face) {
        if (face == null)
            return true;
        if (voxel.part == Part.RIG || voxel.part == Part.DRILL)
            return true;
        if (voxel.part == Part.DEPOSIT) {
            return !isDepositRenderedCell(voxel.x + face.getStepX(), voxel.pos.getY() + face.getStepY(), voxel.z
                    + face.getStepZ());
        }

        if (voxel.part == Part.FRONT && face == Direction.NORTH)
            return true;
        if (voxel.part == Part.TOP && face == Direction.UP)
            return true;
        if (voxel.part == Part.BOTTOM && face == Direction.DOWN)
            return true;
        if (voxel.part == Part.SIDE
                && ((voxel.x == 0 && face == Direction.WEST)
                || (voxel.x == 15 && face == Direction.EAST)
                || (voxel.z == 15 && face == Direction.SOUTH)))
            return true;

        int nx = voxel.x + face.getStepX();
        int ny = voxel.pos.getY() + face.getStepY();
        int nz = voxel.z + face.getStepZ();
        if (nx < 0 || nx >= 16 || nz < 0 || nz >= 16
                || ny <= bottomWorldY || ny > referenceY)
            return true;
        if (isCaveCell(nx, ny, nz) || isDepositCavityCell(nx, ny, nz))
            return true;
        return !canRenderState(snapshotState(nx, ny, nz));
    }

    private boolean isDepositRenderedCell(int localX, int worldY, int localZ) {
        if (depositCellMask == null || localX < 0 || localX >= 16 || localZ < 0 || localZ >= 16) {
            return false;
        }
        int yIndex = worldY - snapshotBottomY;
        return yIndex >= 0 && yIndex < snapshotHeight && depositCellMask[localX][yIndex][localZ];
    }

    private final class FaceCullingBufferSource implements MultiBufferSource {
        private MultiBufferSource delegate;
        private Voxel voxel;
        private final FaceCullingVertexConsumer consumer = new FaceCullingVertexConsumer();

        private void configure(MultiBufferSource delegate, Voxel voxel) {
            this.delegate = delegate;
            this.voxel = voxel;
        }

        @Override
        public @NotNull
        VertexConsumer getBuffer(RenderType renderType) {
            consumer.configure(delegate.getBuffer(renderType), voxel);
            return consumer;
        }
    }

    private final class FaceCullingVertexConsumer implements VertexConsumer {
        private VertexConsumer delegate;
        private Voxel voxel;

        private void configure(VertexConsumer delegate, Voxel voxel) {
            this.delegate = delegate;
            this.voxel = voxel;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            delegate.color(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            delegate.defaultColor(r, g, b, a);
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, int light,
                int overlay) {
            if (isVoxelFaceVisible(voxel, quad.getDirection()))
                delegate.putBulkData(pose, quad, r, g, b, light, overlay);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, float a, int light,
                int overlay, boolean useQuadColor) {
            if (isVoxelFaceVisible(voxel, quad.getDirection()))
                delegate.putBulkData(pose, quad, r, g, b, a, light, overlay, useQuadColor);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g,
                float b, float a, int[] lights, int overlay, boolean useQuadColor) {
            if (isVoxelFaceVisible(voxel, quad.getDirection()))
                delegate.putBulkData(pose, quad, brightness, r, g, b, a, lights, overlay, useQuadColor);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g,
                float b, int[] lights, int overlay, boolean useQuadColor) {
            if (isVoxelFaceVisible(voxel, quad.getDirection()))
                delegate.putBulkData(pose, quad, brightness, r, g, b, lights, overlay, useQuadColor);
        }
    }

    private void drawInfoPanel(VeinGuiGraphics g, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0)
            return;

        int panelBottom = y + height;
        int progressLabelY = panelBottom - 23;
        int barY = panelBottom - 8;
        int contentBottom = progressLabelY - 5;
        int rowY = y;
        int lineStep = 12;

        drawFittedText(g, tr("passport.title"), x, rowY, width, ScreenQuarryVein.UiTheme.text());
        rowY += 14;
        if (rowY + 2 <= contentBottom) {
            g.fill(x, rowY, x + width, rowY + 1, ScreenQuarryVein.UiTheme.border());
        }
        rowY += 5;

        rowY = drawInfoLine(g, tr("passport.chunk", chunkX, chunkZ), x, rowY, width, contentBottom, ScreenQuarryVein.UiTheme
                .blue(), lineStep);
        rowY = drawInfoLine(g, tr("passport.x_range", chunkX * 16, chunkX * 16 + 15), x, rowY, width, contentBottom,
                ScreenQuarryVein.UiTheme.muted(), lineStep);
        int surface = chunkLoaded ? surfaceY : 0;
        int minY = minecraft != null && minecraft.level != null ? minecraft.level.getMinBuildHeight() : -64;
        rowY = drawInfoLine(g, tr("passport.y_range", Math.max(minY, surface - profileDepth), surface), x,
                rowY, width, contentBottom, ScreenQuarryVein.UiTheme.muted(), lineStep);
        rowY = drawInfoLine(g, tr("passport.z_range", chunkZ * 16, chunkZ * 16 + 15), x, rowY, width, contentBottom,
                ScreenQuarryVein.UiTheme.muted(), lineStep);

        String status = !cellScanned ? tr("status.not_scanned")
                : Type.getID(typeId) == Type.EMPTY ? tr("status.empty")
                : currentAmount <= 0 ? tr("status.depleted") : tr("status.deposit_found");
        int statusColor = !cellScanned ? ScreenQuarryVein.UiTheme.muted()
                : Type.getID(typeId) == Type.EMPTY || currentAmount <= 0 ? ScreenQuarryVein.UiTheme.red() : ScreenQuarryVein
                .UiTheme.green();
        rowY = drawInfoLine(g, status, x, rowY, width, contentBottom, statusColor, lineStep);

        if (cellScanned && hasResource) {
            rowY = drawInfoLine(g, resourceName(), x, rowY, width, contentBottom, typeColor(Type.getID(typeId)),
                    lineStep);
            String unitLabel = tr(Type.getID(typeId) == Type.VEIN ? "resource.scale.ore" : "resource.scale.fluid",
                    formatAmount(resourceUnit));
            rowY = drawInfoLine(g, unitLabel, x, rowY, width, contentBottom, ScreenQuarryVein.UiTheme.amber(),
                    lineStep);
            rowY = drawInfoLine(g, tr(Type.getID(typeId) == Type.VEIN ? "resource.remaining.ore" : "resource.remaining.fluid",
                    formatAmount(currentAmount), formatAmount(maxAmount)), x, rowY, width, contentBottom, ScreenQuarryVein
                    .UiTheme.text(), lineStep);
            rowY = drawInfoLine(g, tr("resource.cells", shownResourceBlocks, pocketCapacity), x, rowY, width,
                    contentBottom, ScreenQuarryVein.UiTheme.blue(), lineStep);
        } else if (cellScanned) {
            rowY = drawInfoLine(g, tr("resource.none_in_chunk"), x, rowY, width, contentBottom, ScreenQuarryVein.UiTheme
                    .muted(), lineStep);
        } else {
            rowY = drawInfoLine(g, tr("resource.waiting_for_scan"), x, rowY, width, contentBottom, ScreenQuarryVein.UiTheme
                    .muted(), lineStep);
        }

        if (rowY <= contentBottom) {
            String cave;
            int caveColor;
            if (actualCaveFound && reconstructedCave) {
                cave = tr("cave.real_and_reconstructed", actualCaveY);
                caveColor = ScreenQuarryVein.UiTheme.blue();
            } else if (actualCaveFound) {
                cave = tr("cave.detected", actualCaveY);
                caveColor = ScreenQuarryVein.UiTheme.blue();
            } else if (reconstructedCave) {
                cave = tr("cave.reconstructed", caveField == null ? "—" : Integer.toString(caveField.centerY()));
                caveColor = ScreenQuarryVein.UiTheme.amber();
            } else {
                cave = tr("cave.not_found");
                caveColor = ScreenQuarryVein.UiTheme.muted();
            }
            rowY = drawInfoLine(g, cave, x, rowY, width, contentBottom, caveColor, lineStep);
            if (caveField != null && caveField.hasCave() && rowY <= contentBottom) {
                String sourceCounts = tr("cave.cell_counts", caveField.realCells(), caveField.proceduralCells());
                drawInfoLine(g, sourceCounts, x, rowY, width, contentBottom, ScreenQuarryVein.UiTheme.muted(),
                        lineStep);
            }
        }

        int reveal = revealDepth();
        String progressText = scanComplete() ? tr("progress.complete")
                : scanning() ? tr("progress.drilling", currentProgress() * 100 / 1200)
                : tr("progress.waiting");
        drawFittedText(g, progressText, x, progressLabelY, width, scanComplete() ? ScreenQuarryVein.UiTheme.green()
                : ScreenQuarryVein.UiTheme.amber());
        g.fill(x, barY, x + width, barY + 4, ScreenQuarryVein.UiTheme.meterTrack());
        g.fill(x, barY, x + (int)(width * (reveal / (float) Math.max(1, profileDepth))), barY + 4, scanComplete()
                ? ScreenQuarryVein.UiTheme.green() : ScreenQuarryVein.UiTheme.amber());
    }

    private int drawInfoLine(VeinGuiGraphics g, String text, int x, int y, int width, int contentBottom, int color,
            int step) {
        if (y + this.font.lineHeight > contentBottom) {
            return contentBottom + step + 1;
        }
        drawFittedText(g, text, x, y, width, color);
        return y + step;
    }

    private void drawFittedText(VeinGuiGraphics graphics, String text, int x, int y, int maxWidth, int color) {
        if (text == null || text.isEmpty() || maxWidth <= 0)
            return;
        int naturalWidth = this.font.width(text);
        if (naturalWidth <= 0)
            return;
        float scale = Math.min(1.0F, maxWidth / (float) naturalWidth);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private void drawFooter(VeinGuiGraphics g, int x, int y, int width) {
        g.fill(x, y, x + width, y + 1, ScreenQuarryVein.UiTheme.border());
        drawFittedText(g, tr("footer.controls"), x + 2, y + 4, width - 4, ScreenQuarryVein.UiTheme.muted());
        drawFittedText(g, tr("footer.model_description"), x + 2, y + 17, width - 4, ScreenQuarryVein.UiTheme.blue());
        drawFittedText(g, tr("footer.disclaimer"), x + 2, y + 30, width - 4, ScreenQuarryVein.UiTheme.muted());
    }

    private int panelX() {
        return 10;
    }

    private int panelY() {
        return 8;
    }

    private int panelW() {
        return this.width - 20;
    }

    private int panelH() {
        return this.height - 16;
    }

    private void drawWrapped(VeinGuiGraphics graphics, String text, int x, int y, int maxWidth, int maxLines,
            int color) {
        if (text == null || text.isBlank() || maxWidth <= 0 || maxLines <= 0)
            return;
        List<FormattedCharSequence> lines = this.font.split(Component.literal(text), maxWidth);
        int count = Math.min(lines.size(), maxLines);
        for (int i = 0; i < count; i++) {
            graphics.drawString(this.font, lines.get(i), x, y + i * 10, color, false);
        }
    }

    private static String formatAmount(long amount) {
        long value = Math.max(0L, amount);
        if (value >= 1_000_000L)
            return trCommon("number.millions", String.format(Locale.ROOT, "%.2f", value / 1_000_000.0D));
        if (value >= 1_000L)
            return trCommon("number.thousands", String.format(Locale.ROOT, "%.1f", value / 1_000.0D));
        return Long.toString(value);
    }

    private static int typeColor(Type type) {
        return switch (type) {
            case OIL -> 0xFFFFA65D;
            case GAS -> 0xFF7BDEFA;
            case VEIN -> 0xFF78DDA3;
            case EMPTY -> ScreenQuarryVein.UiTheme.muted();
        };
    }

    private static void frame(VeinGuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0)
            return;
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void zoomBy(float multiplier) {
        zoom = Mth.clamp(zoom * multiplier, 0.20F, 8.0F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (handled)
            return true;
        if (insideScene(mouseX, mouseY) && (button == 0 || button == 1)) {
            dragging = button == 0;
            panning = button == 1;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }
        if (button == 1 && panning) {
            panning = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            yaw = Mth.wrapDegrees(yaw + (float)(mouseX - lastMouseX) * 0.8F);
            pitch = Mth.wrapDegrees(pitch + (float)(mouseY - lastMouseY) * 0.6F);
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }
        if (panning && button == 1) {
            float panLimitX = this.width * (0.75F + zoom);
            float panLimitY = this.height * (0.75F + zoom);
            panX = Mth.clamp(panX + (float) dragX, -panLimitX, panLimitX);
            panY = Mth.clamp(panY + (float) dragY, -panLimitY, panLimitY);
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (scrollY != 0.0D && insideScene(mouseX, mouseY)) {
            zoomBy(scrollY > 0 ? 1.18F : 1.0F / 1.18F);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    private boolean insideScene(double x, double y) {
        int px = panelX() + 14;
        int py = panelY() + 58;
        int contentRight = panelX() + panelW() - 14;
        int totalContentWidth = Math.max(140, contentRight - px);
        int gap = 10;
        int sideW = Math.min(184, Math.max(128, totalContentWidth / 4));
        sideW = Math.min(sideW, Math.max(94, totalContentWidth - gap - 76));
        int pw = Math.max(76, totalContentWidth - sideW - gap);
        int ph = Math.max(80, panelH() - 58 - 44 - 8);
        return x >= px && x < px + pw && y >= py && y < py + ph;
    }

    private final class ConsoleButton extends AbstractWidget {
        private Component tooltip;

        public void setTooltip(Component tooltip) {
            this.tooltip = tooltip;
        }

        private int getX() {
            return this.x;
        }

        private int getY() {
            return this.y;
        }
        private final int accent;
        private final Runnable action;

        private ConsoleButton(int x, int y, int width, int height, Component title, int accent, Runnable action) {
            super(x, y, width, height, title);
            this.accent = accent;
            this.action = action;
        }

        @Override
        public void renderButton(PoseStack pose, int mouseX, int mouseY, float partialTick) {
            VeinGuiGraphics graphics = new VeinGuiGraphics(pose);
            boolean hovered = (this.isHovered || this.isFocused());
            int fill = hovered ? ScreenQuarryVein.UiTheme.buttonHover() : ScreenQuarryVein.UiTheme.buttonFill();
            int edge = hovered ? accent : ScreenQuarryVein.UiTheme.border();
            graphics.fill(getX(), getY() + 1, getX() + getWidth(), getY() + getHeight() + 1, 0x99000000);
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), ScreenQuarryVein.UiTheme.panelDark());
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, fill);
            frame(graphics, getX(), getY(), getWidth(), getHeight(), edge);
            graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + 3, hovered ? 0x66FFFFFF
                    : 0x22FFFFFF);
            if (hovered)
                graphics.fill(getX() + 3, getY() + getHeight() - 2, getX() + getWidth() - 3, getY() + getHeight()
                        - 1, accent);
            Component label = getMessage();
            int labelWidth = Math.max(1, VeinGeology3DScreen.this.font.width(label));
            float textScale = Math.min(1.0F, Math.max(1, getWidth() - 8) / (float) labelWidth);
            PoseStack textPose = graphics.pose();
            textPose.pushPose();
            textPose.translate(getX() + getWidth() / 2.0F, getY() + (getHeight() - VeinGeology3DScreen.this.font.lineHeight * textScale) / 2.0F,
                    0.0F);
            textPose.scale(textScale, textScale, 1.0F);
            FormattedCharSequence formattedcharsequence = label.getVisualOrderText();
            graphics.drawString(VeinGeology3DScreen.this.font, formattedcharsequence, -VeinGeology3DScreen.this.font.width(formattedcharsequence) / 2,
                    0, !this.active ? ScreenQuarryVein.UiTheme.muted() : hovered ? ScreenQuarryVein.UiTheme.text()
                    : ScreenQuarryVein.UiTheme.buttonText(), false);

            textPose.popPose();
        }

        @Override
        public void renderToolTip(PoseStack pose, int mouseX, int mouseY) {
            if (tooltip != null)
                VeinGeology3DScreen.this.renderTooltip(pose, tooltip, mouseX, mouseY);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (this.active)
                action.run();
        }

        @Override
        public void updateNarration(@NotNull NarrationElementOutput narration) {
            this.defaultButtonNarrationText(narration);
        }
    }

    private record CaveResult(int localX, int localZ, int worldY) {}

    private record PipeSegment(int x, int y, int z, BlockPos pos, int depth) {}

    private record DepositCell(int x, int worldY, int z, double centerDistance) {}

    private record FluidVoxel(int x, int y, int z, BlockPos pos, Fluid fluid, float height, int depth, boolean synthetic) {}

    private record FluidSprites(TextureAtlasSprite still, TextureAtlasSprite flowing, int tint) {}

    private enum Part {
        TOP, FRONT, SIDE, BOTTOM, INTERIOR, DEPOSIT, DRILL, RIG
    }

    private record Voxel(int x, int y, int z, BlockState state, BlockPos pos, int depth, Part part) {}
}
