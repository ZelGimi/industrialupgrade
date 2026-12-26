package com.denfop.screen;

import com.denfop.Constants;
import com.mojang.logging.LogUtils;
import com.denfop.containermenu.ContainerMenuVeinSensor;
import com.denfop.items.DataOres;
import com.denfop.items.ItemVeinSensor;
import com.denfop.api.veinsensor.OreSensorOverlayRenderer;
import com.denfop.network.packet.PacketItemStackEvent;
import com.denfop.utils.Vector2;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.denfop.world.WorldBaseGen;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Vector3f;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;

import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR;

@OnlyIn(Dist.CLIENT)
public class ScreenVeinSensor<T extends ContainerMenuVeinSensor> extends ScreenMain<ContainerMenuVeinSensor> {
    private enum ScannerViewMode {
        THREE_D,
                TWO_D
    }

    private enum SceneContentMode {
        TERRAIN_AND_ORES(true, true),
                ORES_ONLY(false, true),
                TERRAIN_ONLY(true, false);

        private final boolean terrain;
        private final boolean ores;

        SceneContentMode(boolean terrain, boolean ores) {
            this.terrain = terrain;
            this.ores = ores;
        }

        private SceneContentMode next() {
            return switch (this) {
                case TERRAIN_AND_ORES -> ORES_ONLY;
                case ORES_ONLY -> TERRAIN_ONLY;
                case TERRAIN_ONLY -> TERRAIN_AND_ORES;
            };
        }
    }

    private static volatile SceneContentMode lastSceneContentMode = SceneContentMode.TERRAIN_AND_ORES;
    private static volatile ScannerViewMode lastViewMode = ScannerViewMode.TWO_D;
    private static volatile boolean lastShowOreOverlay = true;
    private static volatile boolean lastShowHoveredChunkOutline = true;
    private static volatile float lastCameraYaw = -36.0F;
    private static volatile float lastCameraPitch = 62.0F;
    private static volatile float lastCameraZoom = 1.48F;
    private static volatile float lastCameraPanX;
    private static volatile float lastCameraPanY;

    private static final Logger LOGGER = LogUtils.getLogger();

    private static String tr(String key) {
        return Localization.translate("screen.industrialupgrade.vein_sensor." + key);
    }

    private static MutableComponent trComponent(String key, Object... args) {
        return Component.translatable("screen.industrialupgrade.vein_sensor." + key, args);
    }

    private static String trArgs(String key, Object... args) {
        return trComponent(key, args).getString();
    }
    private static final ResourceLocation BACKGROUND = new ResourceLocation(Constants.TEXTURES, "textures/gui/gui_scanner_ores.png");

    private static final int GRID_SIZE = 27;
    private static final int THREE_D_MAX_GRID_SIZE = 15;
    private static final int MIN_RENDER_GRID_SIZE = 3;
    private static final int DEFAULT_RENDER_GRID_SIZE = 9;

    private enum PerformanceProfile {
        PERFORMANCE(1, 1, 16_384, 2048, 1_500_000L, 150_000_000L),
                BALANCED(2, 2, 32_768, 4096, 3_000_000L, 100_000_000L),
                QUALITY(2, 2, 65_536, 8192, 4_000_000L, 75_000_000L),
                ULTRA(4, 3, 131_072, 16384, 5_000_000L, 50_000_000L);
        final int tileChunks, workers, terrainQuads, captureQuads;
        final long maxBudgetNanos, sortIntervalNanos;

        PerformanceProfile(int tileChunks, int workers, int terrainQuads, int captureQuads,
                long maxBudgetNanos, long sortIntervalNanos) {
            this.tileChunks = tileChunks;
            this.workers = workers;
            this.terrainQuads = terrainQuads;
            this.captureQuads = captureQuads;
            this.maxBudgetNanos = maxBudgetNanos;
            this.sortIntervalNanos = sortIntervalNanos;
        }

        static PerformanceProfile select() {
            String requested = System.getProperty("industrialupgrade.veinsensor.profile", "auto");
            try {
                return valueOf(requested.trim().toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException ignored) {
                int cpus = Runtime.getRuntime().availableProcessors();
                long heap = Runtime.getRuntime().maxMemory();
                return cpus <= 4 || heap < 3L * 1024 * 1024 * 1024 ? PERFORMANCE : BALANCED;
            }
        }
    }
    private static final PerformanceProfile PERFORMANCE_PROFILE = PerformanceProfile.select();
    private static final int TERRAIN_BATCH_QUAD_LIMIT = PERFORMANCE_PROFILE.terrainQuads;
    private static final long GPU_CACHE_BUDGET_BYTES = Math.max(16L, Math.min(1024L, Long.getLong("industrialupgrade.veinsensor.gpuCacheMiB",
            switch (PERFORMANCE_PROFILE) {
        case PERFORMANCE -> 64L;
        case BALANCED -> 128L;
        case QUALITY -> 256L;
        case ULTRA -> 512L;
    }))) * 1024L * 1024L;
    private boolean visibleTilesOnly;
    private long residentGpuBytes;
    private long lastGpuCacheCheckFrame;

    private void enforceGpuCacheBudget() {
        if (this.scannerFrameNumber == this.lastGpuCacheCheckFrame)
            return;
        this.lastGpuCacheCheckFrame = this.scannerFrameNumber;
        long bytes = 0L;
        for (Map<TerrainBatchKey, GpuRenderBatch> parts : this.gpuTerrainBatches.values())
            for (GpuRenderBatch batch : parts.values())
                bytes += batch.estimatedBytes;
        for (Map<Integer, GpuRenderBatch> parts : this.gpuOreBatches.values())
            for (GpuRenderBatch batch : parts.values())
                bytes += batch.estimatedBytes;
        this.residentGpuBytes = bytes;
        if (bytes <= GPU_CACHE_BUDGET_BYTES)
            return;
        this.visibleTilesOnly = true;
        Set<Integer> busyTerrain = new HashSet<>(), busyOres = new HashSet<>();
        for (PendingGpuMeshBuild pending : this.pendingGpuMeshBuilds.values())
            (pending.task.ore ? busyOres : busyTerrain).add(pending.task.tileIndex);
        if (this.activeGpuMeshCapture != null) {
            GpuRenderBuildTask task = this.activeGpuMeshCapture.task;
            (task.ore ? busyOres : busyTerrain).add(task.tileIndex);
        }
        for (int i = this.gpuTerrainBuildCursor; i < this.gpuTerrainBuildQueue.size(); i++) {
            GpuRenderBuildTask task = this.gpuTerrainBuildQueue.get(i);
            if (task != null)
                busyTerrain.add(task.tileIndex);
        }
        if (this.gpuOreBuildCursor < this.gpuOreBuildQueue.size())
            busyOres.add(this.gpuOreBuildQueue.get(this.gpuOreBuildCursor));
        List<Integer> terrain = new ArrayList<>(this.gpuTerrainBatches.keySet());
        terrain.sort(Comparator.comparingInt(this::gpuTileDistanceFromCenter).reversed());
        for (int tile : terrain) {
            if (bytes <= GPU_CACHE_BUDGET_BYTES)
                break;
            if (busyTerrain.contains(tile) || (shows3dTerrain() && isGpuTerrainTileVisible(tile)))
                continue;
            Map<TerrainBatchKey, GpuRenderBatch> parts = this.gpuTerrainBatches.remove(tile);
            if (parts == null)
                continue;
            for (GpuRenderBatch batch : parts.values()) {
                bytes -= batch.estimatedBytes;
                batch.close();
            }
            this.gpuTerrainDirtyTiles[tile] = true;
            this.gpuTerrainGeometryDirty = true;
        }
        List<Integer> ores = new ArrayList<>(this.gpuOreBatches.keySet());
        ores.sort(Comparator.comparingInt(this::gpuTileDistanceFromCenter).reversed());
        for (int tile : ores) {
            if (bytes <= GPU_CACHE_BUDGET_BYTES)
                break;
            if (busyOres.contains(tile) || (shows3dOres() && this.visibleOreGpuTiles[tile]))
                continue;
            Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.remove(tile);
            if (parts == null)
                continue;
            for (GpuRenderBatch batch : parts.values()) {
                bytes -= batch.estimatedBytes;
                batch.close();
            }
            this.gpuOreDirtyTiles[tile] = true;
            this.gpuOreGeometryDirty = true;
        }
        this.residentGpuBytes = bytes;
    }

    private long preparationDeadlineNanos;
    private long preparationBudgetNanos;
    private long snapshotSpentNanos;
    private long scannerFrameStartNanos;
    private double scannerFrameEmaNanos = 8_000_000.0;
    private long scannerFrameNumber;
    private long lastProfileReportNanos;
    private int preparationCaptureLimit = 512;

    private void beginPreparationFrame() {
        this.scannerFrameStartNanos = System.nanoTime();
        this.scannerFrameNumber++;

        int fps = Math.max(20, Math.min(240, Integer.getInteger("industrialupgrade.veinsensor.targetFps", 60)));
        double spare = 1_000_000_000.0 / fps - this.scannerFrameEmaNanos;
        long budget = (long) Math.max(500_000L,
                Math.min(PERFORMANCE_PROFILE.maxBudgetNanos, spare * 0.5));
        if (this.cameraDragging || this.cameraPanning)
            budget = Math.min(budget, 1_000_000L);
        this.preparationBudgetNanos = budget;
        this.snapshotSpentNanos = 0L;
        this.preparationDeadlineNanos = this.scannerFrameStartNanos + budget;
        this.preparationCaptureLimit = Math.max(128,(int)(PERFORMANCE_PROFILE.captureQuads
                * (budget / (double) PERFORMANCE_PROFILE.maxBudgetNanos)));
    }

    private void endPreparationFrame() {
        long elapsed = System.nanoTime() - this.scannerFrameStartNanos;
        this.scannerFrameEmaNanos = this.scannerFrameEmaNanos * 0.9 + elapsed * 0.1;
        if (RENDER_PROFILER_ENABLED && System.nanoTime() - this.lastProfileReportNanos >= 5_000_000_000L) {
            this.lastProfileReportNanos = System.nanoTime();
            LOGGER.info("[VeinSensor] profile={}, scannerCpuMs={}, pending={}, workerQueue={}, terrainTiles={}, oreTiles={}, quadTemplates={}, vboMiB={}, snapshotPhase={}",
                    PERFORMANCE_PROFILE, this.scannerFrameEmaNanos / 1_000_000.0,
                    this.pendingGpuMeshBuilds.size(), this.meshWorkerExecutor.getQueue().size(),
                    this.gpuTerrainBatches.size(), this.gpuOreBatches.size(), this.quadTemplates.size(),
                    this.residentGpuBytes / 1048576.0, this.snapshotWork == null ? -1 : this.snapshotWork.phase);
        }
    }

    private static final int GPU_TILE_CHUNKS = resolveGpuTileChunks();

    private static int resolveGpuTileChunks() {
        return PERFORMANCE_PROFILE.tileChunks;
    }
    private static final int GPU_TILE_AXIS_COUNT = (GRID_SIZE + GPU_TILE_CHUNKS - 1) / GPU_TILE_CHUNKS;
    private static final int GPU_TILE_COUNT = GPU_TILE_AXIS_COUNT * GPU_TILE_AXIS_COUNT;
    private static final int GPU_MAX_QUADS_PER_BATCH = 131_072;
    private static final float GPU_TRANSPARENT_SORT_EPSILON = 0.0087F;
    private static final int GPU_SORT_UPLOADS_PER_FRAME = 2;
    private static final long GPU_TRANSPARENT_SORT_MIN_INTERVAL_NANOS = PERFORMANCE_PROFILE.sortIntervalNanos;

    private static boolean[] createInitiallyDirtyTileFlags() {
        boolean[] flags = new boolean[GPU_TILE_COUNT];
        Arrays.fill(flags, true);
        return flags;
    }

    private static final long GPU_SOURCE_SCAN_BUDGET_NANOS = 1_000_000L;

    private static final int GPU_BATCH_UPLOADS_PER_FRAME = 1;
    private static final int MESH_WORKER_COUNT = PERFORMANCE_PROFILE.workers;
    private static final int MESH_WORKER_QUEUE_CAPACITY = 4;
    private static final int MESH_MAX_IN_FLIGHT_BUILDS = MESH_WORKER_COUNT + MESH_WORKER_QUEUE_CAPACITY;
    private static final int MESH_CAPTURE_QUADS_PER_FRAME = 512;
    private static final long MESH_CAPTURE_BUDGET_NANOS = 1_000_000L;
    private static final int BLOCK_VERTEX_STRIDE_INTS = DefaultVertexFormat.BLOCK.getVertexSize() / Integer.BYTES;
    private static final boolean RENDER_PROFILER_ENABLED = Boolean.getBoolean("industrialupgrade.veinsensor.profiler");

    private static final boolean gpuCacheDebugEnabled = false;

    private static final boolean GPU_TERRAIN_VBO_ENABLED = true;

    private static final boolean GPU_ORE_VBO_ENABLED = true;

    private static final boolean GPU_CPU_FALLBACK_ENABLED = false;

    private static final boolean GPU_ORE_BACKFACE_CULLING_ENABLED = false;
    private static final boolean GPU_GREEDY_MESHING_ENABLED = true;
    private static final boolean GPU_ORE_INTERNAL_FACE_CULLING_ENABLED = true;
    private static final float GPU_GREEDY_POSITION_EPSILON = 0.001F;
    private static final float GPU_LOD_FULL_SCALE = Math.max(0.1F,
            1.15f);
    private static final float GPU_LOD_REDUCED_SCALE = Math.min(GPU_LOD_FULL_SCALE * 0.85F,
            Math.max(0.05F, 0.62F));
    private static final int GPU_LOD_REDUCED_RADIUS = 3;
    private static final int GPU_LOD_MINIMAL_RADIUS = 1;

    private static final int GRID_CENTER = GRID_SIZE / 2;
    private static final int HEADER_HEIGHT = 31;
    private static final int FOOTER_HEIGHT = 18;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int ALL_FACE_MASK = (1 << DIRECTIONS.length) - 1;
    private static final int BOTTOM_FACE_MASK = 1 << Direction.DOWN.ordinal();
    private static final int UP_FACE_MASK = 1 << Direction.UP.ordinal();
    private static final int RENDER_SECTION_HEIGHT = 16;

    private static final int MODEL_WARMUP_BUDGET_PER_TICK = 32;
    private static final long MODEL_WARMUP_BUDGET_NANOS_PER_TICK = 1_500_000L;
    private static final int MODEL_WARMUP_MAX_STATES_PER_FRAME = 128;
    private static final long MODEL_WARMUP_BUDGET_NANOS_PER_FRAME = 2_000_000L;
    private static final long MODEL_WARMUP_DEBUG_INTERVAL_NANOS = 500_000_000L;
    private static final long MODEL_QUAD_RANDOM_SEED = 42L;
    private static final int ORE_XRAY_ALPHA = 220;
    private static final float VISIBILITY_CULL_GUARD_PIXELS = 12.0F;
    private static final float VISIBILITY_UPDATE_SCREEN_DELTA = 4.0F;

    private static final int[] TERRAIN_SIDE_DX = {-1, 1, 0, 0};
    private static final int[] TERRAIN_SIDE_DZ = {0, 0, -1, 1};
    private static final Direction[] TERRAIN_SIDE_DIRECTIONS = {
        Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH
    };

    private abstract static class ScannerRenderTypes extends RenderStateShard {
        private ScannerRenderTypes() {
            super("vein_sensor",() -> {},() -> {});
        }

        private static RenderType xray(boolean gpu) {
            return RenderType.create(Constants.MOD_ID + (gpu ? ":vein_sensor_ore_xray_gpu" : ":vein_sensor_ore_xray"),
                    DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256, true, !gpu,
                    RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                    .setTextureState(BLOCK_SHEET_MIPPED)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(gpu && GPU_ORE_BACKFACE_CULLING_ENABLED ? CULL : NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(NO_OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
        }
    }

    private static final RenderType ORE_XRAY = ScannerRenderTypes.xray(false);
    private static final RenderType ORE_XRAY_GPU = ScannerRenderTypes.xray(true);

    private static boolean needsQuadSorting(RenderType type) {
        if (type == ORE_XRAY || type == ORE_XRAY_GPU)
            return true;
        return type != RenderType.solid() && type != RenderType.cutout()
                && type != RenderType.cutoutMipped();
    }

    private static final int COLOR_BACKGROUND = 0xFF0A111A;
    private static final int COLOR_PANEL_INNER = 0xF00C1722;
    private static final int COLOR_BORDER = 0xFF287A78;
    private static final int COLOR_TEXT = 0xFFE0EDF5;
    private static final int COLOR_MUTED = 0xFF8BA5B5;
    private static final int COLOR_CYAN = 0xFF00FFCC;
    private static final int COLOR_BLUE = 0xFF64B5F6;
    private static final int COLOR_GREEN = 0xFF8BF0B3;
    private static final int COLOR_AMBER = 0xFFFFC66D;

    public final Map<BlockState, Integer> idToblockStateMap = new HashMap<>();
    public final Map<Integer, ItemStack> ItemStackMap = new LinkedHashMap<>();
    public EditBox searchField;
    public int playerX;
    public int playerY;
    public boolean update;
    public List<Integer> integerList;
    private final HashSet<Integer> resourceFilterLookup = new HashSet<>();

    private final ItemStack sensorStack;
    private final ChunkCell[][] cells = new ChunkCell[GRID_SIZE][GRID_SIZE];
    private final Map<Block, Integer> blockToResourceId = new HashMap<>();
    private final Map<Integer, ResourceCount> globalStatistics = new LinkedHashMap<>();
    private int oreRenderEntryCount;

    private static final int SHARED_MODEL_CACHE_MAX_ENTRIES =
            Math.max(128, Integer.getInteger("industrialupgrade.veinsensor.modelCacheEntries", 1024));
    private static final int SHARED_MODEL_CACHE_MAX_MEGABYTES = Math.max(8, Integer.getInteger("industrialupgrade.veinsensor.modelCacheMegabytes",
            Math.max(8, Math.min(48,(int)(Runtime.getRuntime().maxMemory() / (64L * 1024L * 1024L))))));
    private static final long SHARED_MODEL_CACHE_MAX_BYTES =
            SHARED_MODEL_CACHE_MAX_MEGABYTES * 1024L * 1024L;
    private static final SharedBlockModelCache SHARED_BLOCK_MODEL_RENDER_CACHE =
            new SharedBlockModelCache(SHARED_MODEL_CACHE_MAX_ENTRIES, SHARED_MODEL_CACHE_MAX_BYTES);
    private static final Map<Fluid, FluidRenderProfile> SHARED_FLUID_RENDER_CACHE =
            new LinkedHashMap<>(32, 0.75F, true)

    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Fluid, FluidRenderProfile> eldest) {
            return size() > 128;
        }
    };
    private static TextureAtlasSprite sharedBlockAtlasGenerationSprite;
    private static Object sharedModelManagerIdentity;
    private final List<BlockRenderEntry> modelWarmupQueue = new ArrayList<>();
    private final List<BlockRenderEntry> oreModelWarmupQueue = new ArrayList<>();
    private int modelWarmupCursor;
    private int oreModelWarmupCursor;
    private long lastModelWarmupDebugNanos;
    private long lastOreWarmupDebugNanos;
    private final RandomSource blockRenderRandom = RandomSource.create(0L);
    private final boolean[][] visibleChunkMask = new boolean[GRID_SIZE][GRID_SIZE];
    private boolean visibleChunkMaskValid;
    private final Map<RenderType, Boolean> visibleTerrainRenderTypes = new LinkedHashMap<>();
    private final Map<RenderType, RenderTypeBatch> visibleTerrainFallbackBatches = new LinkedHashMap<>();
    private final Map<Integer, Map<RenderType, RenderTypeBatch>> visibleTerrainTileBatches = new LinkedHashMap<>();

    private final Map<Integer, Map<TerrainBatchKey, GpuRenderBatch>> gpuTerrainBatches = new LinkedHashMap<>();
    private final RenderProfiler renderProfiler = new RenderProfiler(RENDER_PROFILER_ENABLED);
    private final AtomicLong nextMeshBuildTaskId = new AtomicLong(1L);
    private final ConcurrentLinkedQueue<WorkerMeshBuildResult> completedGpuMeshBuilds = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<GpuSortBuildResult> completedGpuSortBuilds = new ConcurrentLinkedQueue<>();
    private final Map<Long, PendingGpuMeshBuild> pendingGpuMeshBuilds = new HashMap<>();
    private GpuMeshCapture activeGpuMeshCapture;
    private final ThreadPoolExecutor meshWorkerExecutor = new ThreadPoolExecutor(
            MESH_WORKER_COUNT, MESH_WORKER_COUNT, 30L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(MESH_WORKER_QUEUE_CAPACITY), new ThreadFactory()

            {
        private final AtomicLong threadIndex = new AtomicLong();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "IndustrialUpgrade-VeinSensor-Mesh-" + this.threadIndex.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }, new ThreadPoolExecutor.AbortPolicy());
    private long meshGenerationId = 1L;
    private final AtomicLong meshGenerationToken = new AtomicLong(1L);
    private boolean meshWorkersClosed;
    private final List<GpuRenderBuildTask> gpuTerrainBuildQueue = new ArrayList<>(GPU_TILE_COUNT * 3);
    private final List<Integer> gpuTerrainTileScanOrder = new ArrayList<>(GPU_TILE_COUNT);
    private int gpuTerrainBuildCursor;
    private int gpuTerrainSourceScanCursor;
    private int gpuTerrainSourceChunkCursor;
    private int gpuTerrainSourceSectionCursor, gpuTerrainSourceLayerCursor,
            gpuTerrainSourceEntryCursor;
    private final Map<RenderType, RenderTypeBatch> gpuTerrainActiveSourceBatches = new LinkedHashMap<>();
    private boolean gpuTerrainSourceScanStarted;
    private boolean gpuTerrainGeometryDirty = true;
    private final boolean[] gpuTerrainDirtyTiles = createInitiallyDirtyTileFlags();

    private static final int GPU_TERRAIN_MAX_RETRIES = 2;
    private final int[] gpuTerrainRetryCount = new int[GPU_TILE_COUNT];
    private final Map<Integer, Map<Integer, GpuRenderBatch>> gpuOreBatches = new LinkedHashMap<>();
    private List<RenderTypeBatch> currentOreParts = List.of();
    private int currentOrePart;
    private OreSourceScan oreSourceScan;

    private void resetOreSourceScan() {
        this.currentOreParts = List.of();
        this.currentOrePart = 0;
        this.oreSourceScan = null;
    }

    private GpuRenderBatch getOrePart(int tile, int part) {
        Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.get(tile);
        return parts == null ? null : parts.get(part);
    }

    private void removeOrePart(int tile, int part) {
        Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.get(tile);
        if (parts == null)
            return;
        GpuRenderBatch old = parts.remove(part);
        if (old != null)
            old.close();
        if (parts.isEmpty())
            this.gpuOreBatches.remove(tile);
    }

    private void removeOreTile(int tile) {
        Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.remove(tile);
        if (parts != null)
            for (GpuRenderBatch batch : parts.values())
                batch.close();
    }

    private final List<Integer> gpuOreBuildQueue = new ArrayList<>(GPU_TILE_COUNT);
    private final boolean[] gpuOreFailedTiles = new boolean[GPU_TILE_COUNT];
    private final boolean[] gpuOreDirtyTiles = createInitiallyDirtyTileFlags();
    private final boolean[] visibleOreGpuTiles = new boolean[GPU_TILE_COUNT];
    private int gpuOreBuildCursor;
    private boolean gpuOreBuildQueueInitialized;
    private boolean gpuOreGeometryDirty = true;
    private boolean terrainBottomVisible;
    private final List<BlockRenderEntry> visibleOreBatch = new ArrayList<>();
    private final List<BakedQuad[]> visibleOreQuadArrays = new ArrayList<>();
    private final List<RenderSection> visibleRenderSections = new ArrayList<>();
    private final List<BlockRenderEntry> visibleTerrainBodyEntries = new ArrayList<>();
    private final List<BlockRenderEntry> visibleTerrainSurfaceEntries = new ArrayList<>();
    private final List<BlockRenderEntry> visibleTerrainBottomEntries = new ArrayList<>();
    private final List<BlockRenderEntry> visibleOreFallbackEntries = new ArrayList<>();
    private final Map<TextureAtlasSprite, Boolean> greedyUniformSpriteCache =
            new LinkedHashMap<>(64, 0.75F, true)

    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TextureAtlasSprite, Boolean> eldest) {
            return size() > 256;
        }
    };
    private int terrainLodTier = -1;
    private long lastOreInternalFacesCulled;
    private boolean visibleRenderListsDirty = true;
    private boolean modelWarmupComplete;
    private boolean oreModelWarmupComplete;
    private boolean visibleRenderBatchesDirty = true;
    private float visibleMaskYaw;
    private float visibleMaskPitch;
    private float visibleMaskPanX;
    private float visibleMaskPanY;
    private float visibleMaskScale;
    private int visibleMaskSceneX;
    private int visibleMaskSceneY;
    private int visibleMaskSceneWidth;
    private int visibleMaskSceneHeight;

    private ClientLevel surfaceSnapshotLevel;
    private boolean surfaceSnapshotBuilt;
    private final List<ResourceCount> visibleGlobalStatisticsCache = new ArrayList<>();
    private long visibleGlobalBlocksCache;
    private String cachedCatalogQuery;
    private List<Map.Entry<Integer, ItemStack>> filteredCatalogCache = List.of();
    private boolean oreVolumeScanComplete;

    private int scanMinChunkX;
    private int scanMinChunkZ;
    private int mapCenterChunkX;
    private int mapCenterChunkZ;
    private int sourceGridSize = GRID_SIZE;
    private static volatile int lastRenderGridSize = DEFAULT_RENDER_GRID_SIZE;
    private static volatile int lastTwoDimensionalRenderGridSize = DEFAULT_RENDER_GRID_SIZE;
    private int renderGridSize;
    private RenderGridSizeSlider renderGridSizeSlider;
    private int surfaceReferenceY;
    private int surfaceMinY;
    private int loadedSurfaceChunkCount;
    private ScannerViewMode viewMode = lastViewMode;

    private boolean showOreOverlay = lastShowOreOverlay;
    private SceneContentMode sceneContentMode = lastSceneContentMode;
    private boolean showHoveredChunkOutline = lastShowHoveredChunkOutline;
    private boolean threeDimensionalRendererInitialized;
    private int worldBottomY;
    private int knownChunkCount;
    private int selectedGridX = GRID_CENTER;
    private int selectedGridZ = GRID_CENTER;
    private int hoveredGridX = -1;
    private int hoveredGridZ = -1;
    private int resourceScroll;
    private int statisticsScroll;
    private int detailScroll;
    private boolean showStatistics;
    private boolean scrollbarDragging;
    private int draggedScrollbarMode;
    private int scrollbarGrabOffset;

    private float yaw = lastCameraYaw;
    private float pitch = lastCameraPitch;
    private float zoom = lastCameraZoom;
    private float panX = lastCameraPanX;
    private float panY = lastCameraPanY;
    private boolean cameraDragging;
    private boolean cameraPanning;
    private boolean previewMoved;
    private double mouseDownX;
    private double mouseDownY;
    private double lastMouseX;
    private double lastMouseY;
    private double currentMouseX;
    private double currentMouseY;
    private boolean pickCacheReady;
    private boolean lastPickInsideScene;
    private final Vector4f pickProjectionScratch = new Vector4f();
    private final Matrix4f renderBaseMatrixScratch = new Matrix4f();
    private final Matrix4f gpuViewMatrixScratch = new Matrix4f();
    private final Matrix4f gpuInverseViewMatrixScratch = new Matrix4f();
    private final Vector4f visibleMaskProjectionScratch = new Vector4f();
    private final List<Map.Entry<Integer, GpuRenderBatch>> gpuTerrainDrawEntries = new ArrayList<>(GPU_TILE_COUNT);
    private final List<Map.Entry<Integer, GpuRenderBatch>> gpuOreDrawEntries = new ArrayList<>(GPU_TILE_COUNT);
    private VertexBuffer chunkOutlineVertexBuffer;
    private boolean chunkOutlineVertexBufferReady;
    private long chunkOutlineGeometrySignature = Long.MIN_VALUE;
    private final float[] pickQuadScreenX = new float[4];
    private final float[] pickQuadScreenY = new float[4];
    private final int[] pickResult = new int[2];
    private double lastPickX;
    private double lastPickY;
    private float lastPickYaw;
    private float lastPickPitch;
    private float lastPickZoom;
    private float lastPickPanX;
    private float lastPickPanY;
    private int lastPickSelectedX;
    private int lastPickSelectedZ;

    private String scanStatus = tr("status.snapshot_loaded");
    private boolean refreshRequestPending;
    private int refreshWaitTicks;
    private static boolean expectRefreshedScreen;
    private static float refreshYaw = -36.0F;
    private static float refreshPitch = 62.0F;
    private static float refreshZoom = 1.48F;
    private static float refreshPanX;
    private static float refreshPanY;
    private static int refreshSelectedGridX = GRID_CENTER;
    private static int refreshSelectedGridZ = GRID_CENTER;

    private ItemStack hoveredItem = ItemStack.EMPTY;
    private List<Component> hoveredChunkTooltip = List.of();
    private List<Component> hoveredTextTooltip = List.of();
    private int chunkTooltipScroll;
    private List<Component> wrappedChunkTooltipSource = List.of();
    private List<FormattedCharSequence> wrappedChunkTooltip = List.of();
    private int wrappedChunkTooltipWidth = -1;

    private static final class ChunkCell {
        private final int gridX;
        private final int gridZ;
        private final int worldChunkX;
        private final int worldChunkZ;
        private final Map<Integer, ResourceCount> resources = new HashMap<>();
        private final List<ResourceCount> sortedResources = new ArrayList<>();
        private final List<ResourceCount> filteredResources = new ArrayList<>();
        private final List<ResourceVoxel> oreVoxels = new ArrayList<>();

        private final ResourceVoxel[] visibleOreByColumn = new ResourceVoxel[256];

        private final ArrayList<SurfaceBlock> surfaceBlocks = new ArrayList<>(256);
        private final ArrayList<SurfaceBlock> terrainBodyBlocks = new ArrayList<>(2048);
        private final ArrayList<SurfaceBlock> terrainBottomBlocks = new ArrayList<>(256);
        private final SurfaceBlock[] surfaceByColumn = new SurfaceBlock[256];

        private final Map<Integer, RenderSection> renderSectionByY = new HashMap<>();
        private final List<RenderSection> renderSections = new ArrayList<>();

        private boolean scanned;
        private boolean surfaceLoaded;
        private int maxTopY;
        private int minOreY = Integer.MAX_VALUE;
        private int maxOreY = Integer.MIN_VALUE;

        private ChunkCell(int gridX, int gridZ, int worldChunkX, int worldChunkZ) {
            this.gridX = gridX;
            this.gridZ = gridZ;
            this.worldChunkX = worldChunkX;
            this.worldChunkZ = worldChunkZ;
        }

        private long resourceBlocks() {
            long total = 0L;
            for (ResourceCount resource : filteredResources)
                total += resource.blocks;
            return total;
        }
    }

    private static final class SurfaceBlock {
        private final int localX;
        private final int localZ;
        private final int worldY;
        private final float topOffset;
        private final BlockPos worldPos;
        private final BlockState state;
        private final FluidState fluidState;
        private int visibleFaceMask;

        private SurfaceBlock(int localX, int localZ, int worldY, float topOffset, BlockPos worldPos, BlockState state,
                FluidState fluidState) {
            this(localX, localZ, worldY, topOffset, worldPos, state, fluidState, ALL_FACE_MASK);
        }

        private SurfaceBlock(int localX, int localZ, int worldY, float topOffset, BlockPos worldPos, BlockState state,
                FluidState fluidState, int visibleFaceMask) {
            this.localX = localX;
            this.localZ = localZ;
            this.worldY = worldY;
            this.topOffset = topOffset;
            this.worldPos = worldPos;
            this.state = state;
            this.fluidState = fluidState;
            this.visibleFaceMask = visibleFaceMask;
        }
    }

    private static final class BlockRenderEntry {
        private final float x;
        private final float y;
        private final float z;
        private final BlockState state;
        private final BlockPos worldPos;
        private final int visibleFaceMask;
        private final SurfaceBlock surface;
        private BlockModelRenderData modelRenderData;
        private ModelData modelData;

        private BlockRenderEntry(float x, float y, float z, BlockState state, BlockPos worldPos, int visibleFaceMask,
                SurfaceBlock surface) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.state = state;
            this.worldPos = worldPos;
            this.visibleFaceMask = visibleFaceMask;
            this.surface = surface;
        }
    }

    private static final class RenderSection {
        private final int sectionY;
        private final int gpuTileIndex;
        private final int gridX;
        private final int gridZ;
        private final int minWorldY;
        private final int maxWorldY;
        private final List<BlockRenderEntry> terrainBodyEntries = new ArrayList<>(256);
        private final List<BlockRenderEntry> terrainSurfaceEntries = new ArrayList<>(128);
        private final List<BlockRenderEntry> terrainBottomEntries = new ArrayList<>(16);
        private final List<BlockRenderEntry> oreEntries = new ArrayList<>(128);
        private boolean visible;

        private RenderSection(int sectionY, int gpuTileIndex, int gridX, int gridZ) {
            this.sectionY = sectionY;
            this.gpuTileIndex = gpuTileIndex;
            this.gridX = gridX;
            this.gridZ = gridZ;
            this.minWorldY = sectionY * RENDER_SECTION_HEIGHT;
            this.maxWorldY = this.minWorldY + RENDER_SECTION_HEIGHT;
        }

        private boolean isEmpty() {
            return this.terrainBodyEntries.isEmpty()
                    && this.terrainSurfaceEntries.isEmpty()
                    && this.terrainBottomEntries.isEmpty()
                    && this.oreEntries.isEmpty();
        }
    }

    private static final class CachedBlockQuadSet {
        private final List<List<BakedQuad>> directionalQuads;
        private final List<BakedQuad> unculledQuads;

        private static final int MAX_CACHED_FACE_MASKS = 4;
        private final Map<Integer, BakedQuad[]> visibleQuadsByMask =
                new LinkedHashMap<>(8, 0.75F, true)

        {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, BakedQuad[]> eldest) {
                return size() > MAX_CACHED_FACE_MASKS;
            }
        };
        private final long estimatedCacheBytes;

        private CachedBlockQuadSet(List<List<BakedQuad>> directionalQuads, List<BakedQuad> unculledQuads) {
            this.directionalQuads = directionalQuads;
            this.unculledQuads = unculledQuads;
            long quadReferences = unculledQuads.size();
            for (List<BakedQuad> quads : directionalQuads)
                quadReferences += quads.size();

            this.estimatedCacheBytes = 128L + quadReferences * 8L
                    + quadReferences * MAX_CACHED_FACE_MASKS * 8L
                    + directionalQuads.size() * 32L;
        }

        private BakedQuad[] getVisibleQuads(int faceMask) {
            int mask = faceMask & ALL_FACE_MASK;
            BakedQuad[] cached = this.visibleQuadsByMask.get(mask);
            if (cached != null)
                return cached;

            int count = this.unculledQuads.size();
            for (int faceIndex = 0; faceIndex < DIRECTIONS.length; faceIndex++) {
                if ((mask & (1 << faceIndex)) != 0) {
                    count += this.directionalQuads.get(faceIndex).size();
                }
            }

            BakedQuad[] flattened = new BakedQuad[count];
            int index = 0;
            for (BakedQuad quad : this.unculledQuads)
                flattened[index++] = quad;
            for (int faceIndex = 0; faceIndex < DIRECTIONS.length; faceIndex++) {
                if ((mask & (1 << faceIndex)) == 0)
                    continue;
                for (BakedQuad quad : this.directionalQuads.get(faceIndex)) {
                    flattened[index++] = quad;
                }
            }

            this.visibleQuadsByMask.put(mask, flattened);
            return flattened;
        }
    }

    private static final class BlockModelRenderData {
        private final BakedModel model;
        private final ModelData modelData;
        private final List<RenderType> renderTypes;
        private final Map<RenderType, CachedBlockQuadSet> quadsByRenderType;
        private final boolean quadCacheComplete;
        private final long estimatedCacheBytes;

        private BlockModelRenderData(BakedModel model, ModelData modelData, List<RenderType> renderTypes,
                Map<RenderType, CachedBlockQuadSet> quadsByRenderType,
                boolean quadCacheComplete) {
            this.model = model;
            this.modelData = modelData == null ? ModelData.EMPTY : modelData;
            this.renderTypes = renderTypes;
            this.quadsByRenderType = Map.copyOf(quadsByRenderType);
            this.quadCacheComplete = quadCacheComplete;
            long estimate = 192L + renderTypes.size() * 32L;
            for (CachedBlockQuadSet quadSet : quadsByRenderType.values()) {
                estimate += quadSet.estimatedCacheBytes;
            }
            this.estimatedCacheBytes = estimate;
        }
    }

    private record BlockModelCacheKey(BlockState state, long positionSeed) {
    }

    private static final class SharedBlockModelCache {
        private final int maxEntries;
        private final long maxBytes;
        private final LinkedHashMap<BlockModelCacheKey, BlockModelRenderData> entries =
                new LinkedHashMap<>(256, 0.75F, true);
        private long estimatedBytes;
        private long hitCount;
        private long missCount;
        private long evictionCount;

        private SharedBlockModelCache(int maxEntries, long maxBytes) {
            this.maxEntries = maxEntries;
            this.maxBytes = maxBytes;
        }

        private BlockModelRenderData get(BlockModelCacheKey key) {
            BlockModelRenderData value = this.entries.get(key);
            if (value == null)
                this.missCount++;
            else
                this.hitCount++;
            return value;
        }

        private long hitCount() {
            return this.hitCount;
        }

        private long missCount() {
            return this.missCount;
        }

        private long evictionCount() {
            return this.evictionCount;
        }

        private void put(BlockModelCacheKey key, BlockModelRenderData data) {
            if (key == null || key.state() == null || data == null)
                return;
            BlockModelRenderData previous = this.entries.remove(key);
            if (previous != null)
                this.estimatedBytes -= previous.estimatedCacheBytes;

            if (data.estimatedCacheBytes > this.maxBytes)
                return;

            this.entries.put(key, data);
            this.estimatedBytes += data.estimatedCacheBytes;
            while (this.entries.size() > this.maxEntries || this.estimatedBytes > this.maxBytes) {
                Iterator<Map.Entry<BlockModelCacheKey, BlockModelRenderData>> iterator =
                        this.entries.entrySet().iterator();
                if (!iterator.hasNext())
                    break;
                Map.Entry<BlockModelCacheKey, BlockModelRenderData> eldest = iterator.next();
                this.estimatedBytes -= eldest.getValue().estimatedCacheBytes;
                iterator.remove();
                this.evictionCount++;
            }
        }

        private void clear() {
            this.entries.clear();
            this.estimatedBytes = 0L;
        }
    }

    private enum ProfileSection {
        SNAPSHOT_BUILD,
                MODEL_WARMUP,
                ORE_WARMUP,
                VISIBILITY_CULL,
                VISIBLE_BATCH_REBUILD,
                MESH_CAPTURE,
                MESH_WORKER,
                MESH_BUILD_RENDER_THREAD,
                MESH_BUILD_FALLBACK,
                GPU_UPLOAD,
                GPU_DRAW,
                GPU_TRANSPARENT_SORT,
                CPU_FALLBACK
    }

    private static final class ProfileAccumulator {
        private long totalNanos;
        private long maxNanos;
        private long samples;

        private void add(long nanos) {
            long value = Math.max(0L, nanos);
            this.totalNanos += value;
            this.maxNanos = Math.max(this.maxNanos, value);
            this.samples++;
        }

        private double averageMillis() {
            return this.samples == 0L ? 0.0D : (this.totalNanos / (double) this.samples) / 1_000_000.0D;
        }

        private double maxMillis() {
            return this.maxNanos / 1_000_000.0D;
        }
    }

    private static final class RenderProfiler {
        private static final int FRAME_SAMPLE_COUNT = 240;
        private final boolean enabled;
        private final EnumMap<ProfileSection, ProfileAccumulator> sections = new EnumMap<>(ProfileSection.class);
        private final long[] frameTimes = new long[FRAME_SAMPLE_COUNT];
        private int frameCursor;
        private int frameCount;
        private long frameStartedAt;
        private long lastLogAt;
        private long lastGcCount;
        private long lastGcTimeMillis;
        private long modelEntries;
        private long visibleSections;
        private long visibleTiles;
        private long visibleQuads;
        private long gpuDrawCalls;
        private long gpuBufferCount;
        private long estimatedGpuBytes;
        private long cpuFallbackEntries;
        private long workerBuilds;
        private long workerBuildQuads;
        private long workerOutputBytes;
        private long greedySourceQuads;
        private long greedyOutputQuads;
        private long workerBuildFailures;
        private long staleWorkerResults;
        private long workerQueueRejections;
        private long cacheHitsAtLastReport;
        private long cacheMissesAtLastReport;
        private long cacheEvictionsAtLastReport;

        private RenderProfiler(boolean enabled) {
            this.enabled = enabled;
            for (ProfileSection section : ProfileSection.values()) {
                this.sections.put(section, new ProfileAccumulator());
            }
            long[] gc = readGcStats();
            this.lastGcCount = gc[0];
            this.lastGcTimeMillis = gc[1];
        }

        private void beginFrame() {
            if (this.enabled)
                this.frameStartedAt = System.nanoTime();
        }

        private void endFrame() {
            if (!this.enabled || this.frameStartedAt == 0L)
                return;
            long elapsed = Math.max(0L, System.nanoTime() - this.frameStartedAt);
            this.frameTimes[this.frameCursor] = elapsed;
            this.frameCursor = (this.frameCursor + 1) % this.frameTimes.length;
            this.frameCount = Math.min(this.frameCount + 1, this.frameTimes.length);
            this.frameStartedAt = 0L;
        }

        private void record(ProfileSection section, long nanos) {
            if (!this.enabled)
                return;
            this.sections.get(section).add(nanos);
        }

        private void setSceneCounts(long entries, long sections, long tiles, long quads) {
            if (!this.enabled)
                return;
            this.modelEntries = entries;
            this.visibleSections = sections;
            this.visibleTiles = tiles;
            this.visibleQuads = quads;
        }

        private void addGpuDraw(long bytes) {
            if (this.enabled)
                this.gpuDrawCalls++;
        }

        private void setGpuBufferStats(long count, long bytes) {
            if (!this.enabled)
                return;
            this.gpuBufferCount = count;
            this.estimatedGpuBytes = Math.max(0L, bytes);
        }

        private void addCpuFallback(long entries) {
            if (this.enabled)
                this.cpuFallbackEntries += Math.max(0L, entries);
        }

        private void addWorkerBuild(long quads, long outputBytes) {
            if (!this.enabled)
                return;
            this.workerBuilds++;
            this.workerBuildQuads += Math.max(0L, quads);
            this.workerOutputBytes += Math.max(0L, outputBytes);
        }

        private void addGreedyReduction(long sourceQuads, long outputQuads) {
            if (!this.enabled)
                return;
            this.greedySourceQuads += Math.max(0L, sourceQuads);
            this.greedyOutputQuads += Math.max(0L, outputQuads);
        }

        private void addWorkerFailure() {
            if (this.enabled)
                this.workerBuildFailures++;
        }

        private void addStaleResult() {
            if (this.enabled)
                this.staleWorkerResults++;
        }

        private void addQueueRejection() {
            if (this.enabled)
                this.workerQueueRejections++;
        }

        private double percentileMillis(double percentile) {
            if (this.frameCount == 0)
                return 0.0D;
            long[] values = new long[this.frameCount];
            for (int i = 0; i < this.frameCount; i++)
                values[i] = this.frameTimes[i];
            Arrays.sort(values);
            int index = Math.min(values.length - 1, Math.max(0,(int) Math.ceil(percentile * values.length)
                    - 1));
            return values[index] / 1_000_000.0D;
        }

        private static long[] readGcStats() {
            long count = 0L;
            long time = 0L;
            for (java.lang.management.GarbageCollectorMXBean bean : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
                if (bean.getCollectionCount() >= 0L)
                    count += bean.getCollectionCount();
                if (bean.getCollectionTime() >= 0L)
                    time += bean.getCollectionTime();
            }
            return new long[]{count, time};
        }

        private static double round(double value) {
            return Math.round(value * 100.0D) / 100.0D;
        }
    }

    private record WorkerQuadInput(BakedQuad quad, int tintColor, boolean greedyMergeSafe,
            float centerU, float centerV) {
    }

    private record WorkerBlockInput(int entryIndex, float x, float y, float z, List<WorkerQuadInput> quads) {
    }

    private record WorkerMeshReduction(List<WorkerBlockInput> blocks, int quadCount) {
    }

    private record GreedyFaceCandidate(GreedyFaceKey key, long cellKey, GreedyFaceCell cell) {
    }

    private record GreedyFaceCell(int u, int v, WorkerBlockInput block, WorkerQuadInput source,
            int[] cornerBits) {
    }

    private static final class GreedyFaceGroup {
        private final Map<Long, GreedyFaceCell> cells = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
        private final Set<Long> ambiguousCells = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
    }

    private static final class GreedyFaceKey {
        private final Direction direction;
        private final int plane;
        private final TextureAtlasSprite sprite;
        private final int tintColor;
        private final int tintIndex;
        private final boolean shade;
        private final boolean ambientOcclusion;
        private final int color;
        private final int overlay;
        private final int light;
        private final int normal;

        private GreedyFaceKey(Direction direction, int plane, TextureAtlasSprite sprite, int tintColor,
                int tintIndex, boolean shade, boolean ambientOcclusion,
                int color, int overlay, int light, int normal) {
            this.direction = direction;
            this.plane = plane;
            this.sprite = sprite;
            this.tintColor = tintColor;
            this.tintIndex = tintIndex;
            this.shade = shade;
            this.ambientOcclusion = ambientOcclusion;
            this.color = color;
            this.overlay = overlay;
            this.light = light;
            this.normal = normal;
        }

        @Override
        public boolean equals(Object object) {
            if (this == object)
                return true;
            if (!(object instanceof GreedyFaceKey other))
                return false;
            return this.direction == other.direction && this.plane == other.plane
                    && this.sprite == other.sprite && this.tintColor == other.tintColor
                    && this.tintIndex == other.tintIndex && this.shade == other.shade
                    && this.ambientOcclusion == other.ambientOcclusion
                    && this.color == other.color && this.overlay == other.overlay
                    && this.light == other.light && this.normal == other.normal;
        }

        @Override
        public int hashCode() {
            int result = this.direction.hashCode();
            result = 31 * result + this.plane;
            result = 31 * result + System.identityHashCode(this.sprite);
            result = 31 * result + this.tintColor;
            result = 31 * result + this.tintIndex;
            result = 31 * result + (this.shade ? 1 : 0);
            result = 31 * result + (this.ambientOcclusion ? 1 : 0);
            result = 31 * result + this.color;
            result = 31 * result + this.overlay;
            result = 31 * result + this.light;
            result = 31 * result + this.normal;
            return result;
        }
    }

    private record WorkerFluidInput(float x, float y, float z, float topOffset, int tint,
            float u0, float v0, float u1, float v1) {
    }

    private record SortDirection(float x, float y, float z) {}

    private SortDirection scannerSortDirection() {
        double yawRad = Math.toRadians(this.yaw);
        double pitchRad = Math.toRadians(this.pitch);
        double cp = Math.cos(pitchRad);
        return new SortDirection((float)(-Math.sin(yawRad) * cp),
                (float) Math.sin(pitchRad),(float)(Math.cos(yawRad) * cp));
    }

    private record WorkerMeshBuildInput(long taskId, long generationId, AtomicLong generationToken,
            List<WorkerBlockInput> blocks, List<WorkerFluidInput> fluids,
            int quadCount, VertexFormat.Mode mode, VertexFormat format,
            boolean greedyMeshing, boolean sortQuads, SortDirection sortDirection) {
    }

    private static final class CpuBuilderPool {
        private final int limit;
        private final ArrayBlockingQueue<BufferBuilder> idle;
        private int created;

        private CpuBuilderPool(int limit) {
            this.limit = limit;
            this.idle = new ArrayBlockingQueue<>(limit);
        }

        private BuilderLease acquire(AtomicLong token, long generation) {
            while (token.get() == generation && !Thread.currentThread().isInterrupted()) {
                BufferBuilder builder = this.idle.poll();
                if (builder != null)
                    return new BuilderLease(this, builder);
                synchronized (this) {
                    if (this.created < this.limit) {
                        builder = new BufferBuilder(1024);
                        this.created++;
                        return new BuilderLease(this, builder);
                    }
                }
                try {
                    builder = this.idle.poll(10, TimeUnit.MILLISECONDS);
                    if (builder != null)
                        return new BuilderLease(this, builder);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
            return null;
        }
    }

    private static final CpuBuilderPool MESH_BUILDERS = new CpuBuilderPool(MESH_MAX_IN_FLIGHT_BUILDS);
    private static final CpuBuilderPool SORT_BUILDERS = new CpuBuilderPool(MESH_WORKER_COUNT + GPU_SORT_UPLOADS_PER_FRAME);

    private static final class BuilderLease implements AutoCloseable {
        private final CpuBuilderPool pool;
        private final BufferBuilder builder;
        private boolean closed;

        private BuilderLease(CpuBuilderPool pool, BufferBuilder builder) {
            this.pool = pool;
            this.builder = builder;
        }

        @Override
        public void close() {
            if (this.closed)
                return;
            this.closed = true;

            if (this.builder.building()) {
                BufferBuilder.RenderedBuffer partial = this.builder.endOrDiscardIfEmpty();
                if (partial != null)
                    partial.release();
            }
            this.builder.discard();
            if (!this.pool.idle.offer(this.builder)) {
                throw new IllegalStateException("Vein sensor CPU builder returned twice");
            }
        }
    }

    private static final class WorkerMeshBuildResult implements AutoCloseable {
        private final long taskId;
        private final long generationId;
        private BufferBuilder.RenderedBuffer meshData;
        private final BufferBuilder.SortState sortState;
        private final BuilderLease lease;
        private final long buildNanos;
        private final long outputBytes;
        private final int quadCount;
        private final int sourceQuadCount;
        private boolean closed;

        private WorkerMeshBuildResult(long taskId, long generationId, BufferBuilder.RenderedBuffer meshData,
                BufferBuilder.SortState sortState, BuilderLease lease,
                long buildNanos, long outputBytes, int quadCount, int sourceQuadCount) {
            this.taskId = taskId;
            this.generationId = generationId;
            this.meshData = meshData;
            this.sortState = sortState;
            this.lease = lease;
            this.buildNanos = buildNanos;
            this.outputBytes = outputBytes;
            this.quadCount = quadCount;
            this.sourceQuadCount = sourceQuadCount;
        }

        private static WorkerMeshBuildResult failed(long taskId, long generationId) {
            return new WorkerMeshBuildResult(taskId, generationId, null, null, null, 0L, 0L, -1, -1);
        }

        private static WorkerMeshBuildResult cancelled(long taskId, long generationId, long buildNanos) {
            return new WorkerMeshBuildResult(taskId, generationId, null, null, null, buildNanos, 0L, -2, -2);
        }

        private BufferBuilder.RenderedBuffer takeBuffer() {
            BufferBuilder.RenderedBuffer result = this.meshData;
            this.meshData = null;
            return Objects.requireNonNull(result, "GPU mesh already transferred");
        }

        @Override
        public void close() {
            if (this.closed)
                return;
            this.closed = true;
            try {
                if (this.meshData != null)
                    this.meshData.release();
            } finally {
                this.meshData = null;
                if (this.lease != null)
                    this.lease.close();
            }
        }
    }

    private static final class GpuMeshCapture {
        private final GpuRenderBuildTask task;
        private final long taskId;
        private final long generationId;
        private final AtomicLong generationToken;
        private final List<WorkerBlockInput> blocks;
        private final List<WorkerFluidInput> fluids;
        private final long fluidQuadCount;
        private int entryCursor;
        private int quadCursor;
        private long copiedModelQuadCount;
        private int safeGreedyQuadCount;
        private List<WorkerQuadInput> currentQuads;
        private boolean unsupported;

        private GpuMeshCapture(GpuRenderBuildTask task, long taskId, long generationId, AtomicLong generationToken) {
            this.task = task;
            this.taskId = taskId;
            this.generationId = generationId;
            this.generationToken = generationToken;
            this.blocks = new ArrayList<>(task.batch.modelEntries.size());
            this.fluids = new ArrayList<>(task.batch.fluidEntries.size());
            for (int i = 0, size = task.batch.fluidEntries.size(); i < size; i++) {
                BlockRenderEntry entry = task.batch.fluidEntries.get(i);
                SurfaceBlock surface = entry.surface;
                FluidRenderProfile profile = i < task.batch.fluidProfiles.size()
                        ? task.batch.fluidProfiles.get(i) : null;
                if (surface == null || profile == null || !profile.isValid())
                    continue;
                TextureAtlasSprite sprite = profile.sprite;
                this.fluids.add(new WorkerFluidInput(entry.x, entry.y, entry.z, surface.topOffset,
                        profile.tint, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1()));
            }
            this.fluidQuadCount = this.fluids.size();
            this.unsupported = this.fluidQuadCount > GPU_MAX_QUADS_PER_BATCH
                    || task.renderType.format() != DefaultVertexFormat.BLOCK
                    || task.renderType.mode() != VertexFormat.Mode.QUADS
                    || task.batch.modelEntries.size() != task.batch.modelQuadArrays.size();
        }

        private boolean isComplete() {
            return this.unsupported || this.entryCursor >= this.task.batch.modelEntries.size();
        }

        private WorkerMeshBuildInput toInput(SortDirection sortDirection) {
            if (this.unsupported || !isComplete())
                return null;
            int quadCount = Math.toIntExact(this.copiedModelQuadCount + this.fluidQuadCount);
            boolean allowGreedyMeshing = GPU_GREEDY_MESHING_ENABLED
                    && !needsQuadSorting(this.task.renderType)
                    && this.safeGreedyQuadCount >= 4;
            return new WorkerMeshBuildInput(this.taskId, this.generationId, this.generationToken,
                    List.copyOf(this.blocks), List.copyOf(this.fluids), quadCount,
                    this.task.renderType.mode(), this.task.renderType.format(), allowGreedyMeshing,
                    this.task.ore || needsQuadSorting(this.task.renderType), sortDirection);
        }
    }

    private static final class PendingGpuMeshBuild {
        private final GpuRenderBuildTask task;
        private final long generationId;

        private PendingGpuMeshBuild(GpuRenderBuildTask task, long generationId) {
            this.task = task;
            this.generationId = generationId;
        }
    }

    private static boolean workerCancelled(WorkerMeshBuildInput input) {
        return input.generationToken.get() != input.generationId || Thread.currentThread().isInterrupted();
    }

    private static WorkerMeshBuildResult buildWorkerMesh(WorkerMeshBuildInput input) {
        long startedAt = System.nanoTime();
        if (input.quadCount <= 0) {
            return new WorkerMeshBuildResult(input.taskId, input.generationId, null, null,
                    null, System.nanoTime() - startedAt, 0L, 0, 0);
        }
        if (workerCancelled(input))
            return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                    System.nanoTime() - startedAt);
        WorkerMeshReduction reduction = input.greedyMeshing
                ? reduceWorkerMesh(input.blocks, input.generationToken, input.generationId) : new WorkerMeshReduction(input
                .blocks, input.quadCount - input.fluids.size());
        if (reduction == null)
            return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId, System.nanoTime() - startedAt);
        int reducedQuadCount = Math.max(0, reduction.quadCount) + input.fluids.size();
        BuilderLease lease = MESH_BUILDERS.acquire(input.generationToken, input.generationId);
        if (lease == null)
            return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                    System.nanoTime() - startedAt);
        BufferBuilder.RenderedBuffer meshData = null;
        boolean transferred = false;
        try {
            BufferBuilder builder = lease.builder;
            builder.begin(input.mode, input.format);
            PoseStack poseStack = new PoseStack();
            for (WorkerBlockInput block : reduction.blocks) {
                if (workerCancelled(input))
                    return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                            System.nanoTime() - startedAt);
                poseStack.pushPose();
                try {
                    poseStack.translate(block.x, block.y, block.z);
                    PoseStack.Pose pose = poseStack.last();
                    for (WorkerQuadInput source : block.quads) {
                        if (workerCancelled(input))
                            return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                                    System.nanoTime() - startedAt);
                        int tint = source.tintColor;
                        builder.putBulkData(pose, source.quad,((tint >> 16) & 0xFF) / 255.0F,
                                ((tint >> 8) & 0xFF) / 255.0F,(tint & 0xFF) / 255.0F,
                                1.0F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false);
                    }
                } finally {
                    poseStack.popPose();
                }
            }
            for (WorkerFluidInput fluid : input.fluids) {
                if (workerCancelled(input))
                    return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                            System.nanoTime() - startedAt);
                int tint = fluid.tint;
                int alpha = (tint >>> 24) & 0xFF;
                int red = (tint >> 16) & 0xFF;
                int green = (tint >> 8) & 0xFF;
                int blue = tint & 0xFF;
                float y = fluid.y + fluid.topOffset;
                builder.vertex(fluid.x, y, fluid.z).color(red, green, blue, alpha)
                        .uv(fluid.u0, fluid.v0).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
                builder.vertex(fluid.x, y, fluid.z + 1).color(red, green, blue, alpha)
                        .uv(fluid.u0, fluid.v1).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
                builder.vertex(fluid.x + 1, y, fluid.z + 1).color(red, green, blue, alpha)
                        .uv(fluid.u1, fluid.v1).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
                builder.vertex(fluid.x + 1, y, fluid.z).color(red, green, blue, alpha)
                        .uv(fluid.u1, fluid.v0).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
            }
            if (workerCancelled(input))
                return WorkerMeshBuildResult.cancelled(input.taskId, input.generationId,
                        System.nanoTime() - startedAt);
            BufferBuilder.SortState sortState = null;
            if (input.sortQuads) {
                builder.setQuadSortOrigin(input.sortDirection.x * 65536.0F, input.sortDirection.y * 65536.0F,
                        input.sortDirection.z * 65536.0F);
                sortState = builder.getSortState();
            }
            meshData = builder.end();
            long outputBytes = (long) reducedQuadCount * 4L * input.format.getVertexSize();

            if (input.sortQuads)
                outputBytes += (long) reducedQuadCount * 6L * Integer.BYTES;
            WorkerMeshBuildResult result = new WorkerMeshBuildResult(input.taskId, input.generationId,
                    meshData, sortState, lease, System.nanoTime() - startedAt, outputBytes,
                    reducedQuadCount, input.quadCount);
            transferred = true;
            return result;
        } finally {
            if (!transferred) {
                try {
                    if (meshData != null)
                        meshData.release();
                }
                finally {
                    lease.close();
                }
            }
        }
    }

    private boolean isGreedyMergeSafe(BakedQuad quad) {
        if (!GPU_GREEDY_MESHING_ENABLED || quad == null || quad.getSprite() == null)
            return false;
        TextureAtlasSprite sprite = quad.getSprite();
        Boolean cached = this.greedyUniformSpriteCache.get(sprite);
        if (cached != null)
            return cached;
        boolean uniform = false;
        try {
            int width = sprite.getWidth();
            int height = sprite.getHeight();
            if (width > 0 && height > 0 && (long) width * height <= 4_096L
                    && sprite.getFrameCount() == 1) {
                int firstPixel = sprite.getPixelRGBA(0, 0, 0);
                uniform = true;
                for (int y = 0; y < height && uniform; y++) {
                    for (int x = 0; x < width; x++) {
                        if (sprite.getPixelRGBA(0, x, y) != firstPixel) {
                            uniform = false;
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
            uniform = false;
        }
        this.greedyUniformSpriteCache.put(sprite, uniform);
        return uniform;
    }

    private static WorkerMeshReduction reduceWorkerMesh(List<WorkerBlockInput> sourceBlocks, AtomicLong token,
            long generation) {
        if (sourceBlocks.isEmpty())
            return new WorkerMeshReduction(List.of(), 0);
        Map<GreedyFaceKey, GreedyFaceGroup> groups = new HashMap<>();
        Map<WorkerBlockPositionKey, WorkerBlockAccumulator> retained = new LinkedHashMap<>();
        int retainedQuadCount = 0;

        for (WorkerBlockInput block : sourceBlocks) {
            if (token.get() != generation || Thread.currentThread().isInterrupted())
                return null;
            for (WorkerQuadInput source : block.quads) {
                GreedyFaceCandidate candidate = describeGreedyFace(block, source);
                if (candidate == null) {
                    WorkerBlockPositionKey positionKey = new WorkerBlockPositionKey(block.entryIndex,
                            Float.floatToIntBits(block.x), Float.floatToIntBits(block.y), Float.floatToIntBits(block.z));
                    WorkerBlockAccumulator accumulator = retained.computeIfAbsent(positionKey,
                            ignored -> new WorkerBlockAccumulator(block));
                    accumulator.quads.add(source);
                    retainedQuadCount++;
                    continue;
                }

                GreedyFaceGroup group = groups.computeIfAbsent(candidate.key, ignored -> new GreedyFaceGroup());
                if (group.ambiguousCells.contains(candidate.cellKey)) {
                    WorkerBlockPositionKey positionKey = new WorkerBlockPositionKey(block.entryIndex,
                            Float.floatToIntBits(block.x), Float.floatToIntBits(block.y), Float.floatToIntBits(block.z));
                    retained.computeIfAbsent(positionKey, ignored -> new WorkerBlockAccumulator(block))
                            .quads.add(source);
                    retainedQuadCount++;
                    continue;
                }
                GreedyFaceCell previous = group.cells.putIfAbsent(candidate.cellKey, candidate.cell);
                if (previous != null) {
                    group.cells.remove(candidate.cellKey);
                    group.ambiguousCells.add(candidate.cellKey);
                    WorkerBlockPositionKey previousKey = new WorkerBlockPositionKey(previous.block.entryIndex,
                            Float.floatToIntBits(previous.block.x), Float.floatToIntBits(previous.block.y),
                            Float.floatToIntBits(previous.block.z));
                    retained.computeIfAbsent(previousKey, ignored -> new WorkerBlockAccumulator(previous.block))
                            .quads.add(previous.source);
                    WorkerBlockPositionKey currentKey = new WorkerBlockPositionKey(block.entryIndex,
                            Float.floatToIntBits(block.x), Float.floatToIntBits(block.y), Float.floatToIntBits(block.z));
                    retained.computeIfAbsent(currentKey, ignored -> new WorkerBlockAccumulator(block))
                            .quads.add(source);
                    retainedQuadCount += 2;
                }
            }
        }

        List<WorkerBlockInput> output = new ArrayList<>(retained.size() + groups.size());
        for (WorkerBlockAccumulator accumulator : retained.values()) {
            if (!accumulator.quads.isEmpty()) {
                output.add(new WorkerBlockInput(accumulator.source.entryIndex, accumulator.source.x,
                        accumulator.source.y, accumulator.source.z, List.copyOf(accumulator.quads)));
            }
        }

        int outputQuadCount = retainedQuadCount;
        for (Map.Entry<GreedyFaceKey, GreedyFaceGroup> groupEntry : groups.entrySet()) {
            if (token.get() != generation || Thread.currentThread().isInterrupted())
                return null;
            GreedyFaceKey key = groupEntry.getKey();
            GreedyFaceGroup group = groupEntry.getValue();
            if (group.cells.isEmpty())
                continue;
            List<GreedyFaceCell> ordered = new ArrayList<>(group.cells.values());
            ordered.sort(Comparator.comparingInt(GreedyFaceCell::u).thenComparingInt(GreedyFaceCell::v));
            Set<Long> consumed = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
            for (GreedyFaceCell seed : ordered) {
                if (token.get() != generation || Thread.currentThread().isInterrupted())
                    return null;
                long seedKey = packGreedyCell(seed.u, seed.v);
                if (consumed.contains(seedKey))
                    continue;
                int width = 1;
                while (group.cells.containsKey(packGreedyCell(seed.u + width, seed.v))
                        && !consumed.contains(packGreedyCell(seed.u + width, seed.v))) {
                    width++;
                }
                int height = 1;
                boolean canExtend = true;
                while (canExtend) {
                    int nextV = seed.v + height;
                    for (int du = 0; du < width; du++) {
                        long cellKey = packGreedyCell(seed.u + du, nextV);
                        if (!group.cells.containsKey(cellKey) || consumed.contains(cellKey)) {
                            canExtend = false;
                            break;
                        }
                    }
                    if (canExtend)
                        height++;
                }
                for (int dv = 0; dv < height; dv++) {
                    for (int du = 0; du < width; du++)
                        consumed.add(packGreedyCell(seed.u + du, seed.v + dv));
                }

                if (width == 1 && height == 1) {
                    GreedyFaceCell cell = seed;
                    output.add(new WorkerBlockInput(cell.block.entryIndex, cell.block.x, cell.block.y,
                            cell.block.z, List.of(cell.source)));
                    outputQuadCount++;
                } else {
                    WorkerBlockInput merged = createMergedGreedyFace(key, seed, width, height);
                    output.add(merged);
                    outputQuadCount++;
                }
            }
        }
        return new WorkerMeshReduction(List.copyOf(output), outputQuadCount);
    }

    private static GreedyFaceCandidate describeGreedyFace(WorkerBlockInput block, WorkerQuadInput source) {
        if (source == null || !source.greedyMergeSafe || source.quad == null)
            return null;
        BakedQuad quad = source.quad;
        Direction direction = quad.getDirection();
        if (direction == null)
            return null;
        int[] vertices = quad.getVertices();
        if (BLOCK_VERTEX_STRIDE_INTS != 8 || IQuadTransformer.STRIDE != 8
                || IQuadTransformer.POSITION != 0 || IQuadTransformer.COLOR != 3
                || IQuadTransformer.UV0 != 4 || IQuadTransformer.UV1 != -1
                || IQuadTransformer.UV2 != 6 || IQuadTransformer.NORMAL != 7
                || vertices == null || vertices.length != BLOCK_VERTEX_STRIDE_INTS * 4)
            return null;

        int planeAxis;
        int uAxis;
        int vAxis;
        switch (direction.getAxis()) {
            case X -> {
                planeAxis = 0;
                uAxis = 2;
                vAxis = 1;
            }
            case Y -> {
                planeAxis = 1;
                uAxis = 0;
                vAxis = 2;
            }
            case Z -> {
                planeAxis = 2;
                uAxis = 0;
                vAxis = 1;
            }
            default -> {
                return null;
            }
        }

        float expectedPlane = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
        float baseUFloat = workerBlockCoordinate(block, uAxis);
        float baseVFloat = workerBlockCoordinate(block, vAxis);
        float basePlaneFloat = workerBlockCoordinate(block, planeAxis);
        int baseU = Math.round(baseUFloat);
        int baseV = Math.round(baseVFloat);
        int plane = Math.round(basePlaneFloat + expectedPlane);
        if (Math.abs(baseUFloat - baseU) > GPU_GREEDY_POSITION_EPSILON
                || Math.abs(baseVFloat - baseV) > GPU_GREEDY_POSITION_EPSILON
                || Math.abs(basePlaneFloat + expectedPlane - plane) > GPU_GREEDY_POSITION_EPSILON)
            return null;

        int[] cornerBits = new int[4];
        boolean[] cornerSeen = new boolean[4];
        int color = 0;
        int overlay = 0;
        int light = 0;
        int normal = 0;
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * BLOCK_VERTEX_STRIDE_INTS;
            float x = Float.intBitsToFloat(vertices[offset]);
            float y = Float.intBitsToFloat(vertices[offset + 1]);
            float z = Float.intBitsToFloat(vertices[offset + 2]);
            if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z))
                return null;
            float localPlane = coordinateForAxis(x, y, z, planeAxis);
            float localU = coordinateForAxis(x, y, z, uAxis);
            float localV = coordinateForAxis(x, y, z, vAxis);
            if (Math.abs(localPlane - expectedPlane) > GPU_GREEDY_POSITION_EPSILON)
                return null;
            int bitU = Math.abs(localU) <= GPU_GREEDY_POSITION_EPSILON ? 0
                    : Math.abs(localU - 1.0F) <= GPU_GREEDY_POSITION_EPSILON ? 1 : -1;
            int bitV = Math.abs(localV) <= GPU_GREEDY_POSITION_EPSILON ? 0
                    : Math.abs(localV - 1.0F) <= GPU_GREEDY_POSITION_EPSILON ? 1 : -1;
            if (bitU < 0 || bitV < 0)
                return null;
            int corner = bitU | (bitV << 1);
            if (cornerSeen[corner])
                return null;
            cornerSeen[corner] = true;
            cornerBits[vertex] = corner;

            if (vertex == 0) {
                color = vertices[offset + 3];
                overlay = OverlayTexture.NO_OVERLAY;
                light = vertices[offset + 6];
                normal = vertices[offset + 7];
            } else if (color != vertices[offset + 3]
                    || light != vertices[offset + 6] || normal != vertices[offset + 7]) {
                return null;
            }
        }
        for (boolean seen : cornerSeen)
            if (!seen)
                return null;
        if (!hasValidGreedyWinding(cornerBits, planeAxis,
                direction.getAxisDirection() == Direction.AxisDirection.POSITIVE))
            return null;

        GreedyFaceKey key = new GreedyFaceKey(direction, plane, quad.getSprite(), source.tintColor,
                quad.getTintIndex(), quad.isShade(), quad.hasAmbientOcclusion(), color, overlay, light, normal);
        GreedyFaceCell cell = new GreedyFaceCell(baseU, baseV, block, source, cornerBits);
        return new GreedyFaceCandidate(key, packGreedyCell(baseU, baseV), cell);
    }

    private static boolean hasValidGreedyWinding(int[] corners, int planeAxis, boolean positive) {
        for (int i = 0; i < 4; i++) {
            if (Integer.bitCount(corners[i] ^ corners[(i + 1) & 3]) != 1)
                return false;
        }
        int u1 = (corners[1] & 1) - (corners[0] & 1);
        int v1 = (corners[1] >> 1) - (corners[0] >> 1);
        int u2 = (corners[2] & 1) - (corners[0] & 1);
        int v2 = (corners[2] >> 1) - (corners[0] >> 1);
        int normal = (u1 * v2 - v1 * u2) * (planeAxis == 2 ? 1 : -1);
        return normal == (positive ? 1 : -1);
    }

    private static float workerBlockCoordinate(WorkerBlockInput block, int axis) {
        return switch (axis) {
            case 0 -> block.x;
            case 1 -> block.y;
            default -> block.z;
        };
    }

    private static float coordinateForAxis(float x, float y, float z, int axis) {
        return switch (axis) {
            case 0 -> x;
            case 1 -> y;
            default -> z;
        };
    }

    private static long packGreedyCell(int u, int v) {
        return ((long) u << 32) | (v & 0xFFFFFFFFL);
    }

    private static WorkerBlockInput createMergedGreedyFace(GreedyFaceKey key, GreedyFaceCell seed,
            int width, int height) {
        Direction direction = key.direction;
        int planeAxis;
        int uAxis;
        int vAxis;
        switch (direction.getAxis()) {
            case X -> {
                planeAxis = 0;
                uAxis = 2;
                vAxis = 1;
            }
            case Y -> {
                planeAxis = 1;
                uAxis = 0;
                vAxis = 2;
            }
            case Z -> {
                planeAxis = 2;
                uAxis = 0;
                vAxis = 1;
            }
            default -> throw new IllegalStateException("Unsupported greedy face direction: " + direction);
        }
        float anchorX = axisAnchor(0, planeAxis, uAxis, vAxis, key.plane, seed.u, seed.v);
        float anchorY = axisAnchor(1, planeAxis, uAxis, vAxis, key.plane, seed.u, seed.v);
        float anchorZ = axisAnchor(2, planeAxis, uAxis, vAxis, key.plane, seed.u, seed.v);
        int[] vertices = seed.source.quad.getVertices().clone();
        float centerU = seed.source.centerU;
        float centerV = seed.source.centerV;
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * BLOCK_VERTEX_STRIDE_INTS;
            int corner = seed.cornerBits[vertex];
            float absoluteU = seed.u + ((corner & 1) == 0 ? 0.0F : width);
            float absoluteV = seed.v + ((corner & 2) == 0 ? 0.0F : height);
            float absolutePlane = key.plane;
            float absoluteX = axisCoordinateFromFace(0, planeAxis, uAxis, vAxis,
                    absolutePlane, absoluteU, absoluteV);
            float absoluteY = axisCoordinateFromFace(1, planeAxis, uAxis, vAxis,
                    absolutePlane, absoluteU, absoluteV);
            float absoluteZ = axisCoordinateFromFace(2, planeAxis, uAxis, vAxis,
                    absolutePlane, absoluteU, absoluteV);
            vertices[offset] = Float.floatToRawIntBits(absoluteX - anchorX);
            vertices[offset + 1] = Float.floatToRawIntBits(absoluteY - anchorY);
            vertices[offset + 2] = Float.floatToRawIntBits(absoluteZ - anchorZ);
            vertices[offset + 4] = Float.floatToRawIntBits(centerU);
            vertices[offset + 5] = Float.floatToRawIntBits(centerV);
        }
        BakedQuad mergedQuad = new BakedQuad(vertices, seed.source.quad.getTintIndex(), direction,
                key.sprite, seed.source.quad.isShade(), seed.source.quad.hasAmbientOcclusion());
        WorkerQuadInput mergedInput = new WorkerQuadInput(mergedQuad, seed.source.tintColor, false, centerU,
                centerV);
        return new WorkerBlockInput(-1, anchorX, anchorY, anchorZ, List.of(mergedInput));
    }

    private static float axisAnchor(int axis, int planeAxis, int uAxis, int vAxis,
            int plane, int u, int v) {
        if (axis == planeAxis)
            return plane;
        if (axis == uAxis)
            return u;
        return v;
    }

    private static float axisCoordinateFromFace(int axis, int planeAxis, int uAxis, int vAxis,
            float plane, float u, float v) {
        if (axis == planeAxis)
            return plane;
        if (axis == uAxis)
            return u;
        return v;
    }

    private static final class WorkerBlockPositionKey {
        private final int entryIndex;
        private final int x;
        private final int y;
        private final int z;

        private WorkerBlockPositionKey(int entryIndex, int x, int y, int z) {
            this.entryIndex = entryIndex;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object object) {
            return object instanceof WorkerBlockPositionKey other && this.entryIndex == other.entryIndex
                    && this.x == other.x && this.y == other.y && this.z == other.z;
        }

        @Override
        public int hashCode() {
            int result = Integer.hashCode(this.entryIndex);
            result = 31 * result + this.x;
            result = 31 * result + this.y;
            result = 31 * result + this.z;
            return result;
        }
    }

    private static final class WorkerBlockAccumulator {
        private final WorkerBlockInput source;
        private final List<WorkerQuadInput> quads = new ArrayList<>();

        private WorkerBlockAccumulator(WorkerBlockInput source) {
            this.source = source;
        }
    }

    private static final class GpuRenderBatch implements AutoCloseable {
        private final RenderType renderType;
        private final VertexBuffer vertexBuffer;
        private int terrainPart;
        private float terrainCenterX, terrainCenterY, terrainCenterZ;
        private boolean ready = true;
        private boolean closed;
        private boolean drawBeginLogged;
        private boolean drawCompleteLogged;
        private int quadCount;
        private long estimatedBytes;
        private BufferBuilder.SortState sortState;
        private boolean sortInFlight;
        private long sortRevision;
        private long lastSortRequestNanos;
        private long lastSortedAtNanos;
        private float lastSortedCameraX = Float.NaN;
        private float lastSortedCameraY = Float.NaN;
        private float lastSortedCameraZ = Float.NaN;

        private GpuRenderBatch(RenderType renderType, VertexBuffer vertexBuffer) {
            this(renderType, vertexBuffer, 0, 0L, null);
        }

        private GpuRenderBatch(RenderType renderType, VertexBuffer vertexBuffer, int quadCount,
                long estimatedBytes, BufferBuilder.SortState sortState) {
            this.renderType = renderType;
            this.vertexBuffer = vertexBuffer;
            this.quadCount = quadCount;
            this.estimatedBytes = estimatedBytes;
            this.sortState = sortState;
        }

        @Override
        public void close() {
            if (this.closed)
                return;
            this.closed = true;
            this.ready = false;
            this.sortInFlight = false;
            this.sortRevision++;
            this.vertexBuffer.close();
        }
    }

    private static final class GpuSortBuildResult implements AutoCloseable {
        private final int tileIndex;
        private final boolean ore;
        private final RenderType renderType;
        private final GpuRenderBatch batch;
        private final long generationId;
        private final long sortRevision;
        private final float cameraX;
        private final float cameraY;
        private final float cameraZ;
        private final BuilderLease lease;
        private BufferBuilder.RenderedBuffer sortedIndices;
        private final long buildNanos;
        private final Throwable failure;
        private boolean closed;

        private GpuSortBuildResult(int tileIndex, boolean ore, RenderType renderType, GpuRenderBatch batch,
                long generationId, long sortRevision, float cameraX, float cameraY, float cameraZ,
                BuilderLease lease, BufferBuilder.RenderedBuffer sortedIndices,
                long buildNanos, Throwable failure) {
            this.tileIndex = tileIndex;
            this.ore = ore;
            this.renderType = renderType;
            this.batch = batch;
            this.generationId = generationId;
            this.sortRevision = sortRevision;
            this.cameraX = cameraX;
            this.cameraY = cameraY;
            this.cameraZ = cameraZ;
            this.lease = lease;
            this.sortedIndices = sortedIndices;
            this.buildNanos = buildNanos;
            this.failure = failure;
        }

        private BufferBuilder.RenderedBuffer takeBuffer() {
            BufferBuilder.RenderedBuffer result = this.sortedIndices;
            this.sortedIndices = null;
            return Objects.requireNonNull(result, "GPU index buffer already transferred");
        }

        @Override
        public void close() {
            if (this.closed)
                return;
            this.closed = true;
            try {
                if (this.sortedIndices != null)
                    this.sortedIndices.release();
            } finally {
                this.sortedIndices = null;
                if (this.lease != null)
                    this.lease.close();
            }
        }
    }

    private record TerrainBatchKey(RenderType renderType, int part) {}

    private record GpuRenderBuildTask(int tileIndex, RenderType renderType, RenderTypeBatch batch,
            boolean ore, int part) {
        private GpuRenderBuildTask(int tileIndex, RenderType renderType, RenderTypeBatch batch, boolean ore) {
            this(tileIndex, renderType, batch, ore, 0);
        }

        private TerrainBatchKey terrainKey() {
            return new TerrainBatchKey(renderType, part);
        }
    }

    private static final class RenderTypeBatch {
        private final List<BlockRenderEntry> modelEntries = new ArrayList<>();
        private final List<BakedQuad[]> modelQuadArrays = new ArrayList<>();
        private final List<BlockRenderEntry> fluidEntries = new ArrayList<>();
        private final List<FluidRenderProfile> fluidProfiles = new ArrayList<>();
    }

    private record FluidRenderProfile(TextureAtlasSprite sprite, RenderType renderType, int tint) {
        private static final FluidRenderProfile EMPTY = new FluidRenderProfile(null, null, 0);

        private boolean isValid() {
            return this.sprite != null && this.renderType != null;
        }
    }

    private static final class ResourceCount {
        private final int id;
        private final int color;
        private long blocks;

        private ResourceCount(int id, int color) {
            this.id = id;
            this.color = color;
        }
    }

    private record ProjectedPoint(float x, float y, float z) {
    }

    private static List<Integer> readResourceFilter(ItemStack stack) {
        if (stack == null || stack.isEmpty())
            return new ArrayList<>();
        final CompoundTag nbt = ModUtils.nbt(stack);
        return Arrays.stream(nbt.getIntArray("list"))
                .boxed()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public record ScanMetadata(int width, Set<Integer> scannedIndices) {
        public ScanMetadata {
            if (width < 1 || width > GRID_SIZE)
                throw new IllegalArgumentException("Invalid scan width: " + width);
            scannedIndices = Set.copyOf(scannedIndices);
            for (int index : scannedIndices) {
                if (index < 0 || index >= width * width)
                    throw new IllegalArgumentException("Invalid scan index: " + index);
            }
        }
    }

    private final ScanMetadata scanMetadata;

    public ScreenVeinSensor(ContainerMenuVeinSensor container, ItemStack itemStack1) {
        this(container, itemStack1, readResourceFilter(itemStack1), null);
    }

    public ScreenVeinSensor(ContainerMenuVeinSensor container, ItemStack itemStack1, Collection<Integer> filter) {
        this(container, itemStack1, filter, null);
    }

    public ScreenVeinSensor(ContainerMenuVeinSensor container, ItemStack itemStack1,
            Collection<Integer> filter, ScanMetadata scanMetadata) {
        super(container);
        this.scanMetadata = scanMetadata;
        this.sensorStack = itemStack1 == null ? ItemStack.EMPTY : itemStack1;
        this.viewMode = lastViewMode;
        this.renderGridSize = this.viewMode == ScannerViewMode.TWO_D
                ? Mth.clamp(lastTwoDimensionalRenderGridSize, MIN_RENDER_GRID_SIZE, GRID_SIZE)
                : Mth.clamp(lastRenderGridSize, MIN_RENDER_GRID_SIZE, THREE_D_MAX_GRID_SIZE);
        this.showOreOverlay = lastShowOreOverlay;
        this.showHoveredChunkOutline = lastShowHoveredChunkOutline;
        this.yaw = lastCameraYaw;
        this.pitch = Mth.clamp(lastCameraPitch, 8.0F, 90.0F);
        this.zoom = lastCameraZoom;
        this.panX = lastCameraPanX;
        this.panY = lastCameraPanY;
        this.imageWidth = 520;
        this.imageHeight = 330;
        this.componentList.clear();
        this.integerList = new ArrayList<>(new LinkedHashSet<>(Objects.requireNonNull(filter, "Scanner filter")));
        this.integerList.removeIf(Objects::isNull);
        this.resourceFilterLookup.addAll(this.integerList);

        if (expectRefreshedScreen) {
            this.yaw = refreshYaw;
            this.pitch = Mth.clamp(refreshPitch, 8.0F, 90.0F);
            this.zoom = refreshZoom;
            this.panX = refreshPanX;
            this.panY = refreshPanY;
            this.selectedGridX = Mth.clamp(refreshSelectedGridX, 0, GRID_SIZE - 1);
            this.selectedGridZ = Mth.clamp(refreshSelectedGridZ, 0, GRID_SIZE - 1);
            this.scanStatus = tr("status.rescan_received");
            expectRefreshedScreen = false;
        }
        rebuildResourceCatalog();
        rebuildDataSnapshot();
    }

    @Override
    protected void init() {
        this.pickCacheReady = false;
        this.chunkTooltipScroll = 0;
        this.wrappedChunkTooltipWidth = -1;
        this.imageWidth = Math.min(520, Math.max(220, this.width - 8));
        this.imageHeight = Math.min(330, Math.max(190, this.height - 8));
        super.init();

        if (this.viewMode == ScannerViewMode.THREE_D) {
            ensureThreeDimensionalRendererInitialized();
            if (hasVisibleOreVoxels()) {
                processModelWarmupBudget(this.minecraft, MODEL_WARMUP_BUDGET_PER_TICK,
                        MODEL_WARMUP_BUDGET_NANOS_PER_TICK);
            }
        } else {
            this.threeDimensionalRendererInitialized = false;
            clearAllRenderEntries();
        }

        int searchWidth = Math.max(42, sidePanelWidth() - 18);
        this.searchField = new EditBox(this.font, sidePanelX() + 12, searchFieldY() + 3, searchWidth, 12, Component.empty());
        this.searchField.setMaxLength(32);
        this.searchField.setValue("");
        this.searchField.setCanLoseFocus(true);
        this.searchField.setBordered(false);
        this.searchField.setTextColor(COLOR_TEXT);
        this.searchField.setTextColorUneditable(COLOR_MUTED);
        this.addRenderableWidget(this.searchField);

        clampThreeDimensionalPan();
        clampTwoDimensionalPan();
        this.renderGridSizeSlider = new RenderGridSizeSlider(sceneX() + 8, renderRangeSliderY(),
                Math.max(52, sceneWidth() - 16), 16, sliderValueForCurrentGridSize());
        this.addRenderableWidget(this.renderGridSizeSlider);
    }

    private boolean shows3dTerrain() {
        return this.sceneContentMode.terrain;
    }

    private boolean shows3dOres() {
        return this.sceneContentMode.ores;
    }

    private void cycleSceneContentMode() {
        if (this.viewMode == ScannerViewMode.TWO_D) {
            this.showOreOverlay = !this.showOreOverlay;
        } else {
            this.sceneContentMode = this.sceneContentMode.next();

            invalidateAsyncMeshGeneration();
            invalidateVisibleRenderBatches();
        }
        this.pickCacheReady = false;
        persistViewState();
    }

    private void persistViewState() {
        lastViewMode = this.viewMode;
        lastShowOreOverlay = this.showOreOverlay;
        lastSceneContentMode = this.sceneContentMode;
        lastShowHoveredChunkOutline = this.showHoveredChunkOutline;
        lastCameraYaw = this.yaw;
        lastCameraPitch = this.pitch;
        lastCameraZoom = this.zoom;
        lastCameraPanX = this.panX;
        lastCameraPanY = this.panY;
    }

    private void ensureThreeDimensionalRendererInitialized() {
        if (this.threeDimensionalRendererInitialized)
            return;
        this.threeDimensionalRendererInitialized = true;
    }

    private void suspendThreeDimensionalRenderer() {
        invalidateAsyncMeshGeneration();
        clearGpuTerrainBatches();
        clearAllRenderEntries();
        if (this.chunkOutlineVertexBuffer != null) {
            this.chunkOutlineVertexBuffer.close();
            this.chunkOutlineVertexBuffer = null;
        }
        this.chunkOutlineVertexBufferReady = false;
        this.chunkOutlineGeometrySignature = Long.MIN_VALUE;
        this.surfaceSnapshotBuilt = false;
        this.snapshotPivotReady = false;
        this.snapshotWork = null;
        Arrays.fill(this.snapshotTileReady, false);
        this.surfaceSnapshotLevel = null;
        this.threeDimensionalRendererInitialized = false;
    }

    private void setViewMode(ScannerViewMode nextMode) {
        if (nextMode == null || nextMode == this.viewMode)
            return;

        if (this.viewMode == ScannerViewMode.TWO_D) {
            lastTwoDimensionalRenderGridSize = this.renderGridSize;
        }

        this.viewMode = nextMode;
        if (nextMode == ScannerViewMode.THREE_D) {
            this.renderGridSize = Mth.clamp(this.renderGridSize,
                    MIN_RENDER_GRID_SIZE, THREE_D_MAX_GRID_SIZE);
            lastRenderGridSize = this.renderGridSize;
            if (!isGridCellInRenderRange(this.selectedGridX, this.selectedGridZ)) {
                this.selectedGridX = GRID_CENTER;
                this.selectedGridZ = GRID_CENTER;
            }
            this.surfaceSnapshotBuilt = false;
            this.snapshotPivotReady = false;
            this.snapshotWork = null;
            Arrays.fill(this.snapshotTileReady, false);
            this.visibleRenderListsDirty = true;
            ensureThreeDimensionalRendererInitialized();
        } else {
            this.renderGridSize = Mth.clamp(lastTwoDimensionalRenderGridSize,
                    MIN_RENDER_GRID_SIZE, GRID_SIZE);
            lastRenderGridSize = this.renderGridSize;
            if (!isGridCellInRenderRange(this.selectedGridX, this.selectedGridZ)) {
                this.selectedGridX = GRID_CENTER;
                this.selectedGridZ = GRID_CENTER;
            }
            suspendThreeDimensionalRenderer();
            clampTwoDimensionalPan();
        }

        this.pickCacheReady = false;
        this.visibleChunkMaskValid = false;
        this.hoveredGridX = -1;
        this.hoveredGridZ = -1;
        this.hoveredChunkTooltip = List.of();
        if (this.renderGridSizeSlider != null)
            this.renderGridSizeSlider.syncValue();
        persistViewState();
    }

    private void rebuildResourceCatalog() {
        this.idToblockStateMap.clear();
        this.ItemStackMap.clear();
        this.blockToResourceId.clear();

        Map<Integer, ItemStack> sortedStacks = new TreeMap<>();
        WorldBaseGen.blockStateMap.forEach((id, state) -> {
            if (id == null || state == null)
                return;
            this.idToblockStateMap.putIfAbsent(state, id);
            this.blockToResourceId.putIfAbsent(state.getBlock(), id);
            sortedStacks.put(id, new ItemStack(state.getBlock(), 1));
        });

        WorldBaseGen.idToblockStateMap.forEach((block, id) -> {
            if (block != null && id != null)
                this.blockToResourceId.put(block.getBlock(), id);
        });

        this.ItemStackMap.putAll(sortedStacks);
        this.cachedCatalogQuery = null;
        this.filteredCatalogCache = List.of();
        this.resourceScroll = 0;
    }

    private void rebuildDataSnapshot() {
        this.orePositionIndex = null;
        this.oreResourceIndex = null;
        this.surfaceSnapshotBuilt = false;
        this.snapshotPivotReady = false;
        this.snapshotWork = null;
        Arrays.fill(this.snapshotTileReady, false);
        this.pickCacheReady = false;
        this.chunkTooltipScroll = 0;
        this.globalStatistics.clear();
        this.knownChunkCount = 0;
        long totalResourceBlocks = 0L;
        this.oreVolumeScanComplete = false;
        this.visibleChunkMaskValid = false;
        clearAllRenderEntries();

        int baseX = 0;
        int baseZ = 0;
        try {
            baseX = this.container.base.getVector().getX();
            baseZ = this.container.base.getVector().getZ();
        } catch (RuntimeException ignored) {
            if (this.minecraft != null && this.minecraft.player != null) {
                baseX = Mth.floor(this.minecraft.player.getX()) - GRID_CENTER * 16;
                baseZ = Mth.floor(this.minecraft.player.getZ()) - GRID_CENTER * 16;
            }
        }

        this.scanMinChunkX = Math.floorDiv(baseX, 16);
        this.scanMinChunkZ = Math.floorDiv(baseZ, 16);
        this.sourceGridSize = GRID_SIZE;
        Map<Integer, Map<Vector2, DataOres>> source = this.container.base.getMap();
        int sourceGridSize;
        if ((source == null || source.isEmpty()) && this.scanMetadata == null) {
            this.mapCenterChunkX = this.scanMinChunkX + GRID_CENTER;
            this.mapCenterChunkZ = this.scanMinChunkZ + GRID_CENTER;
            initializeGridCells();
            beginLocalScan();
            rebuildVisibleResourceCache();
            return;
        }

        if (source == null)
            source = Map.of();
        int maxIndex = -1;
        for (Integer key : source.keySet()) {
            if (key != null && key >= 0)
                maxIndex = Math.max(maxIndex, key);
        }
        sourceGridSize = this.scanMetadata != null ? this.scanMetadata.width() : maxIndex >= 0
                ? Math.min(GRID_SIZE, Math.max(1,(int) Math.round(Math.sqrt(maxIndex + 1.0D))))
                : GRID_SIZE;
        this.sourceGridSize = sourceGridSize;
        this.mapCenterChunkX = this.scanMinChunkX + sourceGridSize / 2;
        this.mapCenterChunkZ = this.scanMinChunkZ + sourceGridSize / 2;
        initializeGridCells();

        if (this.scanMetadata != null) {
            for (int index : this.scanMetadata.scannedIndices()) {
                int gx = GRID_CENTER - sourceGridSize / 2 + index / sourceGridSize;
                int gz = GRID_CENTER - sourceGridSize / 2 + index % sourceGridSize;
                this.cells[gx][gz].scanned = true;
                this.knownChunkCount++;
            }
        }
        List<Map.Entry<Integer, Map<Vector2, DataOres>>> sortedMaps = new ArrayList<>(source.entrySet());
        sortedMaps.sort(Comparator.comparingInt(entry -> entry.getKey() == null ? Integer.MAX_VALUE : entry.getKey()));

        for (Map.Entry<Integer, Map<Vector2, DataOres>> chunkEntry : sortedMaps) {
            Integer sourceIndex = chunkEntry.getKey();
            Map<Vector2, DataOres> sourceChunk = chunkEntry.getValue();
            if (sourceIndex == null || sourceIndex < 0 || sourceIndex >= sourceGridSize * sourceGridSize
                    || sourceChunk == null)
                continue;

            int sourceX = sourceIndex / sourceGridSize;
            int sourceZ = sourceIndex % sourceGridSize;
            int targetX = GRID_CENTER - sourceGridSize / 2 + sourceX;
            int targetZ = GRID_CENTER - sourceGridSize / 2 + sourceZ;
            if (targetX < 0 || targetX >= GRID_SIZE || targetZ < 0 || targetZ >= GRID_SIZE)
                continue;

            ChunkCell cell = this.cells[targetX][targetZ];

            if (this.scanMetadata != null ? !this.scanMetadata.scannedIndices().contains(sourceIndex)
                    : sourceChunk.isEmpty())
                continue;

            if (!cell.scanned) {
                cell.scanned = true;
                this.knownChunkCount++;
            }
            for (Map.Entry<Vector2, DataOres> entry : sourceChunk.entrySet()) {
                Vector2 packedKey = entry.getKey();
                DataOres data = entry.getValue();
                if (!ItemVeinSensor.isPackedOreVoxelKey(packedKey) || data == null || data.getBlockState() == null)
                    continue;

                BlockState state = data.getBlockState();
                Integer id = resourceId(state);
                if (id == null || !this.ItemStackMap.containsKey(id))
                    continue;

                int localX = ItemVeinSensor.unpackOreVoxelLocalX(packedKey);
                int localZ = ItemVeinSensor.unpackOreVoxelLocalZ(packedKey);
                int worldY = ItemVeinSensor.unpackOreVoxelY(packedKey);
                int worldX = (cell.worldChunkX << 4) + localX;
                int worldZ = (cell.worldChunkZ << 4) + localZ;
                BlockPos worldPos = new BlockPos(worldX, worldY, worldZ);
                int color = (data.getColor() == 0xFFFFFFFF ? COLOR_CYAN : data.getColor()) | 0xFF000000;

                ResourceVoxel voxel = new ResourceVoxel(id, localX, localZ, state, worldPos, color);
                cell.oreVoxels.add(voxel);
                cell.minOreY = Math.min(cell.minOreY, worldY);
                cell.maxOreY = Math.max(cell.maxOreY, worldY);

                ResourceCount local = cell.resources.computeIfAbsent(id, ignored -> new ResourceCount(id, color));
                local.blocks++;
                ResourceCount global = this.globalStatistics.computeIfAbsent(id, ignored -> new ResourceCount(id,
                        color));
                global.blocks++;
                totalResourceBlocks++;
            }
        }

        if (this.viewMode == ScannerViewMode.THREE_D) {
            rebuildOreFaceMasks();
        } else {
            this.lastOreInternalFacesCulled = 0L;
        }
        sortGlobalStatistics();
        rebuildVisibleResourceCache();
        this.oreVolumeScanComplete = true;

        if (this.knownChunkCount == 0) {
            this.scanStatus = tr("status.no_chunks_available");
        } else {
            this.scanStatus = trArgs("status.scan_ready", compactNumber(totalResourceBlocks));
        }
    }

    private boolean localScan;
    private final List<ChunkCell> localScanOrder = new ArrayList<>();
    private int localScanCursor, localSectionCursor, localBlockCursor;
    private boolean localSectionAccepted;
    private long localOreCount;
    private final boolean[][] localScanDone = new boolean[GRID_SIZE][GRID_SIZE];
    private final boolean[][] localOrePrepared = new boolean[GRID_SIZE][GRID_SIZE];
    private final boolean[] localOreTileReady = new boolean[GPU_TILE_COUNT];
    private net.minecraft.world.level.chunk.LevelChunk localCurrentChunk;
    private LocalOreWork localOreWork;

    private int playerRing(ChunkCell cell) {
        return Math.max(Math.abs(cell.gridX - GRID_CENTER), Math.abs(cell.gridZ - GRID_CENTER));
    }

    private void beginLocalScan() {
        this.localScan = true;
        this.localOreWork = null;
        this.localScanOrder.clear();
        for (ChunkCell[] row : this.cells)
            for (ChunkCell cell : row) {
                if (cell != null)
                    this.localScanOrder.add(cell);
            }

        this.localScanOrder.sort(Comparator.comparingInt((ChunkCell c) -> gpuTileDistanceFromCenter(gpuTileIndexForChunk(c
                .gridX, c.gridZ)))
                .thenComparingInt(c -> gpuTileIndexForChunk(c.gridX, c.gridZ))
                .thenComparingInt(this::playerRing));
        this.localScanCursor = this.localSectionCursor = this.localBlockCursor = 0;
        this.localCurrentChunk = null;
        this.localOreCount = 0L;
        for (boolean[] row : this.localScanDone)
            Arrays.fill(row, false);
        for (boolean[] row : this.localOrePrepared)
            Arrays.fill(row, false);
        Arrays.fill(this.localOreTileReady, false);
        this.oreVolumeScanComplete = false;
        this.scanStatus = modeText("status.local_scanning", "Scanning loaded chunks") + " 0/" + this.localScanOrder.size();
    }

    private void advanceLocalScan() {
        if (!this.localScan || this.oreVolumeScanComplete || this.minecraft == null || this.minecraft.level == null)
            return;
        ClientLevel level = this.minecraft.level;
        long deadline = System.nanoTime() + Math.min(1_500_000L,
                this.viewMode == ScannerViewMode.THREE_D ? Math.max(100_000L, this.preparationBudgetNanos / 3)
                : this.preparationBudgetNanos);
        boolean changed = false;
        int units = 0;

        do {
            if (this.localScanCursor >= this.localScanOrder.size())
                break;
            ChunkCell cell = this.localScanOrder.get(this.localScanCursor);
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkSource().getChunkNow(cell.worldChunkX,
                    cell.worldChunkZ);
            if (chunk == null) {
                finishLocalChunk(cell, false);
                changed = true;
                continue;
            }
            if (this.localCurrentChunk == null)
                this.localCurrentChunk = chunk;
            if (this.localCurrentChunk != chunk) {
                discardPartialLocalChunk(cell);
                this.localCurrentChunk = chunk;
                this.localSectionCursor = this.localBlockCursor = 0;
                this.localSectionAccepted = false;
            }
            var sections = chunk.getSections();
            if (this.localSectionCursor >= sections.length) {
                finishLocalChunk(cell, true);
                changed = true;
                continue;
            }
            var section = sections[this.localSectionCursor];
            if (this.localBlockCursor == 0 && !this.localSectionAccepted) {
                if (section == null || section.hasOnlyAir() || !section.maybeHas(state -> resourceId(state) != null)) {
                    this.localSectionCursor++;
                    continue;
                }
                this.localSectionAccepted = true;
            }
            int end = Math.min(4096, this.localBlockCursor + 256);
            int baseY = chunk.getMinBuildHeight() + this.localSectionCursor * 16;
            for (; this.localBlockCursor < end; this.localBlockCursor++) {
                int lx = this.localBlockCursor & 15;
                int lz = (this.localBlockCursor >> 4) & 15;
                int ly = this.localBlockCursor >> 8;
                BlockState state = section.getBlockState(lx, ly, lz);
                Integer id = resourceId(state);
                if (id == null || !this.ItemStackMap.containsKey(id))
                    continue;
                int color = ItemVeinSensor.getOreColor(state);
                if (color == 0xFFFFFFFF)
                    continue;
                color |= 0xFF000000;
                int y = baseY + ly;
                BlockPos worldPos = new BlockPos((cell.worldChunkX << 4) + lx, y,(cell.worldChunkZ << 4) + lz);
                ResourceVoxel voxel = new ResourceVoxel(id, lx, lz, state, worldPos, color);
                cell.oreVoxels.add(voxel);
                cell.minOreY = Math.min(cell.minOreY, y);
                cell.maxOreY = Math.max(cell.maxOreY, y);
                ResourceCount count = cell.resources.get(id);
                if (count == null) {
                    count = new ResourceCount(id, color);
                    cell.resources.put(id, count);
                }
                count.blocks++;
            }
            if (this.localBlockCursor == 4096) {
                this.localBlockCursor = 0;
                this.localSectionAccepted = false;
                this.localSectionCursor++;
            }
        } while (++units < 128 && System.nanoTime() < deadline);
        if (changed) {
            sortGlobalStatistics();
            this.visibleGlobalStatisticsCache.clear();
            this.visibleGlobalBlocksCache = 0L;
            for (ResourceCount resource : this.globalStatistics.values())
                if (isResourceVisible(resource.id)) {
                    this.visibleGlobalStatisticsCache.add(resource);
                    this.visibleGlobalBlocksCache += resource.blocks;
                }
            this.mapTextureDirty = true;
            this.pickCacheReady = false;
            this.visibleChunkMaskValid = false;
            this.orePositionIndex = null;
            this.oreResourceIndex = null;
        }
        this.oreVolumeScanComplete = this.localScanCursor >= this.localScanOrder.size();
        this.scanStatus = this.oreVolumeScanComplete
                ? (this.knownChunkCount == 0 ? tr("status.no_chunks_available") : modeText("status.local_ready",
                "Scan ready") + ": " + compactNumber(this.localOreCount))
                : modeText("status.local_scanning", "Scanning loaded chunks") + " " + this.localScanCursor
                + "/" + this.localScanOrder.size();
    }

    private void discardPartialLocalChunk(ChunkCell cell) {
        cell.oreVoxels.clear();
        cell.resources.clear();
        cell.sortedResources.clear();
        cell.filteredResources.clear();
        Arrays.fill(cell.visibleOreByColumn, null);
        cell.minOreY = Integer.MAX_VALUE;
        cell.maxOreY = Integer.MIN_VALUE;
    }

    private void finishLocalChunk(ChunkCell cell, boolean loaded) {
        if (!loaded)
            discardPartialLocalChunk(cell);
        cell.scanned = loaded;
        if (loaded) {
            this.knownChunkCount++;
            for (ResourceCount count : cell.resources.values()) {
                ResourceCount global = this.globalStatistics.computeIfAbsent(count.id, id -> new ResourceCount(id,
                        count.color));
                global.blocks += count.blocks;
                this.localOreCount += count.blocks;
            }
            refreshLocalCellResources(cell);
        }
        this.localScanDone[cell.gridX][cell.gridZ] = true;
        this.localScanCursor++;
        this.localSectionCursor = this.localBlockCursor = 0;
        this.localSectionAccepted = false;
        this.localCurrentChunk = null;
    }

    private void refreshLocalCellResources(ChunkCell cell) {
        cell.sortedResources.clear();
        cell.sortedResources.addAll(cell.resources.values());
        cell.sortedResources.sort(Comparator.comparingLong((ResourceCount r) -> r.blocks).reversed().thenComparingInt(r
                -> r.id));
        cell.filteredResources.clear();
        Arrays.fill(cell.visibleOreByColumn, null);
        for (ResourceCount count : cell.sortedResources)
            if (isResourceVisible(count.id))
                cell.filteredResources.add(count);
        for (ResourceVoxel voxel : cell.oreVoxels) {
            if (!isResourceVisible(voxel.id))
                continue;
            int column = voxel.localZ * 16 + voxel.localX;
            ResourceVoxel old = cell.visibleOreByColumn[column];
            if (old == null || voxel.worldPos.getY() > old.worldPos.getY())
                cell.visibleOreByColumn[column] = voxel;
        }
    }

    private static final class LocalOreWork {
        final ChunkCell cell;
        final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<ResourceVoxel> byPosition = new it.unimi.dsi.fastutil.longs
                .Long2ObjectOpenHashMap<>();
        final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap occlusion = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        final Map<Integer, List<BlockRenderEntry>> entries = new HashMap<>();
        int cursor;
        boolean indexed;

        LocalOreWork(ChunkCell cell) {
            this.cell = cell;
            this.occlusion.defaultReturnValue(-1);
        }
    }

    private void prepareLocalOreGeometry() {
        if (!this.localScan || !this.snapshotPivotReady || !shows3dOres())
            return;
        if (this.localOreWork == null) {
            for (ChunkCell cell : this.localScanOrder) {
                int gx = cell.gridX, gz = cell.gridZ;
                if (isGridCellInRenderRange(gx, gz) && this.localScanDone[gx][gz] && !this.localOrePrepared[gx][gz]) {
                    this.localOreWork = new LocalOreWork(cell);
                    break;
                }
            }
        }
        LocalOreWork work = this.localOreWork;
        if (work == null)
            return;
        ChunkCell cell = work.cell;
        int gx = cell.gridX, gz = cell.gridZ;
        long deadline = System.nanoTime() + Math.max(100_000L, this.preparationBudgetNanos / 4);
        int steps = 0;
        do {
            if (work.cursor >= cell.oreVoxels.size()) {
                if (!work.indexed) {
                    work.indexed = true;
                    work.cursor = 0;
                    continue;
                }
                break;
            }
            ResourceVoxel voxel = cell.oreVoxels.get(work.cursor++);
            if (!work.indexed) {
                work.byPosition.put(voxel.worldPos.asLong(), voxel);
                continue;
            }
            if (!isResourceVisible(voxel.id))
                continue;
            int mask = ALL_FACE_MASK;
            int own = GPU_ORE_INTERNAL_FACE_CULLING_ENABLED ? getOreFullFaceOcclusionMask(this.minecraft.level,
                    voxel, work.occlusion) : 0;
            for (Direction direction : DIRECTIONS) {
                ResourceVoxel neighbor = work.byPosition.get(voxel.worldPos.relative(direction).asLong());
                if (neighbor == null || !isResourceVisible(neighbor.id))
                    continue;
                if (voxel.state.skipRendering(neighbor.state, direction) || ((own & (1 << direction.ordinal())) != 0
                        && (getOreFullFaceOcclusionMask(this.minecraft.level, neighbor, work.occlusion) & (1 << direction
                        .getOpposite().ordinal())) != 0))
                    mask &= ~(1 << direction.ordinal());
            }
            voxel.visibleFaceMask = mask;
            if (mask == 0)
                continue;
            BlockRenderEntry entry = new BlockRenderEntry((gx - GRID_CENTER) * 16.0F - 8.0F + voxel.localX,
                    sceneYForWorldY(voxel.worldPos.getY()),(gz - GRID_CENTER) * 16.0F - 8.0F + voxel.localZ,
                    voxel.state, voxel.worldPos, mask, null);
            work.entries.computeIfAbsent(Math.floorDiv(voxel.worldPos.getY(), 16), k -> new ArrayList<>()).add(entry);
        } while (++steps < 128 && System.nanoTime() < deadline);
        if (!work.indexed || work.cursor < cell.oreVoxels.size())
            return;

        int publishingTile = gpuTileIndexForChunk(gx, gz);
        if (this.gpuTerrainSourceScanStarted && this.gpuTerrainSourceScanCursor < this.gpuTerrainTileScanOrder.size()
                && this.gpuTerrainTileScanOrder.get(this.gpuTerrainSourceScanCursor) == publishingTile)
            return;
        for (RenderSection section : cell.renderSectionByY.values()) {
            this.oreRenderEntryCount -= section.oreEntries.size();
            section.oreEntries.clear();
        }
        for (var entry : work.entries.entrySet()) {
            getOrCreateRenderSection(cell, entry.getKey() * 16).oreEntries.addAll(entry.getValue());
            this.oreRenderEntryCount += entry.getValue().size();
        }
        sortRenderSections(cell);
        this.localOrePrepared[gx][gz] = true;
        int tile = gpuTileIndexForChunk(gx, gz);
        int sx = tile / GPU_TILE_AXIS_COUNT * GPU_TILE_CHUNKS;
        int sz = tile % GPU_TILE_AXIS_COUNT * GPU_TILE_CHUNKS;
        boolean ready = true;
        for (int x = sx; x < Math.min(GRID_SIZE, sx + GPU_TILE_CHUNKS); x++)
            for (int z = sz; z < Math.min(GRID_SIZE, sz + GPU_TILE_CHUNKS); z++)
                if (isGridCellInRenderRange(x, z) && !this.localOrePrepared[x][z])
                    ready = false;
        if (ready) {
            this.localOreTileReady[tile] = true;
            this.gpuOreDirtyTiles[tile] = true;
            this.gpuOreGeometryDirty = true;
            this.visibleChunkMaskValid = false;
            this.pickCacheReady = false;
            this.visibleRenderListsDirty = true;
        }
        this.localOreWork = null;
    }

    private boolean toggleOreTracking() {
        ChunkCell cell = activeCell();
        if (cell == null || this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null)
            return false;
        if (OreSensorOverlayRenderer.isFollowingChunk(cell.worldChunkX, cell.worldChunkZ)) {
            OreSensorOverlayRenderer.clear();
            return true;
        }
        ResourceVoxel nearest = null;
        double best = Double.MAX_VALUE;
        for (ResourceVoxel voxel : cell.oreVoxels) {
            if (!cell.scanned || !isResourceVisible(voxel.id))
                continue;
            double dx = voxel.worldPos.getX() + .5D - this.minecraft.player.getX();
            double dy = voxel.worldPos.getY() + .5D - this.minecraft.player.getY();
            double dz = voxel.worldPos.getZ() + .5D - this.minecraft.player.getZ();
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < best) {
                best = distance;
                nearest = voxel;
            }
        }
        if (nearest == null)
            return false;
        ItemStack stack = this.ItemStackMap.get(nearest.id);
        String name = stack == null ? modeText("button.follow", "Follow ore") : stack.getHoverName().getString();
        OreSensorOverlayRenderer.follow(nearest.worldPos, nearest.state.getBlock(), name);
        return true;
    }

    private SnapshotWork snapshotWork;
    private boolean snapshotPivotReady;
    private long terrainWaveStart, oreWaveStart;
    private TextureAtlasSprite snapshotAtlasGeneration;
    private final boolean[] snapshotTileReady = new boolean[GPU_TILE_COUNT];

    private final class SnapshotWork {
        final ClientLevel level;
        final int grid, activeStart, activeEnd;
        final int[] tileRemaining = new int[GPU_TILE_COUNT];
        final TextureAtlasSprite atlasGeneration;
        final List<ChunkCell> chunks = new ArrayList<>();
        final Map<BlockState, Boolean> opaqueSimpleModels = new HashMap<>();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final SurfaceBlock[] neighbors = new SurfaceBlock[4];
        int phase, chunkIndex, cursor, globalMaxY, globalMinY,
                haloCursor;
        final boolean[][] columnReady = new boolean[GRID_SIZE][GRID_SIZE];

        SnapshotWork(ClientLevel level) {
            this.level = level;
            this.atlasGeneration = currentScannerAtlasGeneration();
            this.grid = renderGridSize;
            this.activeStart = GRID_CENTER - grid / 2;
            this.activeEnd = activeStart + grid;
            this.globalMaxY = level.getMinBuildHeight();
            this.globalMinY = level.getMaxBuildHeight();
            for (int gx = Math.max(0, activeStart - 1); gx < Math.min(GRID_SIZE, activeEnd + 1); gx++) {
                for (int gz = Math.max(0, activeStart - 1); gz < Math.min(GRID_SIZE, activeEnd + 1); gz++) {
                    ChunkCell cell = cells[gx][gz];
                    if (cell != null) {
                        chunks.add(cell);
                        if (gx >= activeStart && gx < activeEnd && gz >= activeStart && gz < activeEnd)
                            tileRemaining[gpuTileIndexForChunk(gx, gz)]++;
                    }
                }
            }
            chunks.sort(Comparator.comparingInt((ChunkCell c) -> gpuTileDistanceFromCenter(gpuTileIndexForChunk(c.gridX,
                    c.gridZ)))
                    .thenComparingInt(c -> gpuTileIndexForChunk(c.gridX, c.gridZ))
                    .thenComparingInt(c -> playerRing(c)));
        }
    }

    private TextureAtlasSprite currentScannerAtlasGeneration() {
        return this.minecraft.getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS)
                .getSprite(MissingTextureAtlasSprite.getLocation());
    }

    private void rebuildSurfaceSnapshot() {
        ClientLevel level = this.minecraft == null ? null : this.minecraft.level;
        if (level == null || this.meshWorkersClosed) {
            this.snapshotWork = null;
            return;
        }
        if (this.surfaceSnapshotBuilt && this.surfaceSnapshotLevel == level
                && this.snapshotAtlasGeneration == currentScannerAtlasGeneration())
            return;
        long started = System.nanoTime();
        if (this.snapshotWork == null || this.snapshotWork.level != level || this.snapshotWork.grid != this.renderGridSize
                || this.snapshotWork.atlasGeneration != currentScannerAtlasGeneration()) {
            this.surfaceSnapshotBuilt = false;
            this.snapshotPivotReady = false;
            this.terrainWaveStart = this.oreWaveStart = 0L;
            this.visibleTilesOnly = false;
            Arrays.fill(this.snapshotTileReady, false);
            this.surfaceSnapshotLevel = level;
            this.pickCacheReady = false;
            this.visibleChunkMaskValid = false;
            this.loadedSurfaceChunkCount = 0;
            clearAllRenderEntries();
            for (boolean[] row : this.localOrePrepared)
                Arrays.fill(row, false);
            Arrays.fill(this.localOreTileReady, false);
            clearGpuTerrainBatches();
            Arrays.fill(this.gpuTerrainDirtyTiles, false);
            this.gpuTerrainGeometryDirty = false;
            if (this.localScan) {
                Arrays.fill(this.gpuOreDirtyTiles, false);
                this.gpuOreGeometryDirty = false;
            }
            for (ChunkCell[] row : this.cells)
                for (ChunkCell cell : row) {
                    if (cell == null)
                        continue;
                    cell.surfaceBlocks.clear();
                    cell.terrainBodyBlocks.clear();
                    cell.terrainBottomBlocks.clear();
                    Arrays.fill(cell.surfaceByColumn, null);
                    cell.surfaceLoaded = false;
                    cell.maxTopY = level.getMinBuildHeight();
                }
            this.snapshotWork = new SnapshotWork(level);
            this.snapshotAtlasGeneration = this.snapshotWork.atlasGeneration;
            this.worldBottomY = level.getMinBuildHeight();

            int top = this.worldBottomY + 1;
            for (ChunkCell cell : this.snapshotWork.chunks) {
                if (!level.hasChunk(cell.worldChunkX, cell.worldChunkZ))
                    continue;
                top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE,
                        (cell.worldChunkX << 4) + 8,(cell.worldChunkZ << 4) + 8));
            }
            this.surfaceReferenceY = Math.min(level.getMaxBuildHeight() - 1, top);
            this.surfaceMinY = this.worldBottomY;
            this.snapshotPivotReady = true;
            if (!this.localScan) {
                rebuildOreFaceMasks();
                rebuildOreRenderCache();
            }
            rebuildModelWarmupQueue();
            clampThreeDimensionalPan();
        }
        SnapshotWork work = this.snapshotWork;
        if (!shows3dTerrain())
            return;
        int steps = 0;
        do {
            if (work.chunkIndex >= work.chunks.size()) {
                for (ChunkCell cell : work.chunks) {
                    Arrays.fill(cell.surfaceByColumn, null);
                    cell.surfaceBlocks.clear();
                    cell.terrainBodyBlocks.clear();
                    cell.terrainBottomBlocks.clear();
                }
                this.surfaceSnapshotBuilt = true;
                this.snapshotWork = null;
                this.mapTextureDirty = true;
                this.visibleChunkMaskValid = false;
                this.pickCacheReady = false;
                break;
            }
            ChunkCell cell = work.chunks.get(work.chunkIndex);
            if (!isGridCellInRenderRange(cell.gridX, cell.gridZ)) {
                work.chunkIndex++;
                continue;
            }

            if (work.phase == 0) {
                int dx = work.haloCursor == 0 ? 0 : TERRAIN_SIDE_DX[work.haloCursor - 1];
                int dz = work.haloCursor == 0 ? 0 : TERRAIN_SIDE_DZ[work.haloCursor - 1];
                int gx = cell.gridX + dx, gz = cell.gridZ + dz;
                if (isGridCellInRenderRange(gx, gz) && !work.columnReady[gx][gz]) {
                    ChunkCell neighbor = cells[gx][gz];
                    if (work.cursor == 0) {
                        neighbor.surfaceLoaded = level.hasChunk(neighbor.worldChunkX, neighbor.worldChunkZ);
                        if (neighbor.surfaceLoaded)
                            this.loadedSurfaceChunkCount++;
                    }
                    if (neighbor.surfaceLoaded) {
                        scanSnapshotColumn(work, neighbor, work.cursor & 15, work.cursor >> 4);
                        if (++work.cursor < 256)
                            continue;
                    }
                    work.columnReady[gx][gz] = true;
                }
                work.cursor = 0;
                if (++work.haloCursor == 5) {
                    work.haloCursor = 0;
                    work.phase = 1;
                }
            } else if (cell.surfaceLoaded && work.cursor < cell.surfaceBlocks.size()) {
                buildSnapshotWall(work, cell, cell.surfaceBlocks.get(work.cursor++));
            } else {
                appendSnapshotChunk(cell);
                int tile = gpuTileIndexForChunk(cell.gridX, cell.gridZ);
                if (--work.tileRemaining[tile] == 0) {
                    this.snapshotTileReady[tile] = true;
                    this.gpuTerrainDirtyTiles[tile] = true;
                    this.gpuTerrainGeometryDirty = true;
                    this.visibleChunkMaskValid = false;
                    this.pickCacheReady = false;
                }
                work.chunkIndex++;
                work.cursor = 0;
                work.phase = 0;
            }
        } while (++steps < 8192 && System.nanoTime() < this.preparationDeadlineNanos);
        this.snapshotSpentNanos = System.nanoTime() - started;
        this.renderProfiler.record(ProfileSection.SNAPSHOT_BUILD, this.snapshotSpentNanos);
    }

    private void scanSnapshotColumn(SnapshotWork work, ChunkCell cell, int localX, int localZ) {
        ClientLevel level = work.level;
        BlockPos.MutableBlockPos pos = work.pos;
        int chunkWorldX = cell.worldChunkX << 4, chunkWorldZ = cell.worldChunkZ << 4;

        int worldX = chunkWorldX + localX;
        int worldZ = chunkWorldZ + localZ;
        int topY = Mth.clamp(level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1,
                level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
        SurfaceBlock terrainAnchor = null;
        Fluid previousFluid = null;
        for (int y = topY; y >= level.getMinBuildHeight(); y--) {
            pos.set(worldX, y, worldZ);
            BlockState state = level.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            Fluid currentFluid = fluid.isEmpty() ? null : fluid.getType();
            boolean hasModel = !state.isAir() && state.getRenderShape() != RenderShape.INVISIBLE;

            boolean fluidTop = currentFluid != null && (previousFluid == null
                    || !previousFluid.isSame(currentFluid));
            previousFluid = currentFluid;
            if (!hasModel && !fluidTop)
                continue;
            BlockPos worldPos = pos.immutable();
            if (fluidTop) {
                float height = Mth.clamp(fluid.getHeight(level, pos), 0.05F, 1.0F);
                cell.surfaceBlocks.add(new SurfaceBlock(localX, localZ, y, height,
                        worldPos, state, fluid));
            }
            if (hasModel) {
                float topOffset = 1.0F;
                SurfaceBlock surface = new SurfaceBlock(localX, localZ, y, topOffset,
                        worldPos, state, net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState());
                cell.surfaceBlocks.add(surface);
                terrainAnchor = surface;
            }
            cell.maxTopY = Math.max(cell.maxTopY, y);
            work.globalMaxY = Math.max(work.globalMaxY, y);
            work.globalMinY = Math.min(work.globalMinY, y);

            if (hasModel && isOpaqueTerrainAnchor(level, worldPos, state, work.opaqueSimpleModels))
                break;
        }

        cell.surfaceByColumn[localZ * 16 + localX] = terrainAnchor;
    }

    private void buildSnapshotWall(SnapshotWork work, ChunkCell cell, SurfaceBlock surface) {
        ClientLevel level = work.level;
        int gx = cell.gridX, gz = cell.gridZ;
        int chunkWorldX = cell.worldChunkX << 4, chunkWorldZ = cell.worldChunkZ << 4;
        int minY = level.getMinBuildHeight();
        int activeMin = work.activeStart * 16, activeMax = work.activeEnd * 16;
        BlockPos.MutableBlockPos bodyPos = work.pos;
        SurfaceBlock[] neighbors = work.neighbors;

        int mapX = gx * 16 + surface.localX;
        int mapZ = gz * 16 + surface.localZ;
        int lowestY = surface.worldY - 1;
        boolean fullDepthWall = false;
        Arrays.fill(neighbors, null);

        for (int side = 0; side < 4; side++) {
            int nx = mapX + TERRAIN_SIDE_DX[side];
            int nz = mapZ + TERRAIN_SIDE_DZ[side];
            if (nx < activeMin || nz < activeMin || nx >= activeMax || nz >= activeMax) {
                fullDepthWall = true;
                continue;
            }

            ChunkCell neighborCell = this.cells[nx / 16][nz / 16];
            SurfaceBlock neighbor = neighborCell == null || !neighborCell.surfaceLoaded
                    ? null
                    : neighborCell.surfaceByColumn[(nz % 16) * 16 + (nx % 16)];
            neighbors[side] = neighbor;

            if (neighbor == null) {
                fullDepthWall = true;
            } else if (neighbor.worldY < surface.worldY - 1) {
                lowestY = Math.min(lowestY, neighbor.worldY + 1);
            }
        }

        if (fullDepthWall)
            lowestY = minY;
        lowestY = Math.max(minY, lowestY);

        boolean terrainAnchor = surface == cell.surfaceByColumn[surface.localZ * 16 + surface.localX];
        surface.visibleFaceMask = calculateSurfaceFaceMask(level, surface, mapX, mapZ, neighbors, terrainAnchor);
        if (!terrainAnchor)
            return;

        for (int y = surface.worldY - 1; y >= lowestY; y--) {
            int potentialFaceMask = 0;
            for (int side = 0; side < 4; side++) {
                int nx = mapX + TERRAIN_SIDE_DX[side];
                int nz = mapZ + TERRAIN_SIDE_DZ[side];
                boolean outside = nx < activeMin || nz < activeMin || nx >= activeMax || nz >= activeMax;
                SurfaceBlock neighbor = neighbors[side];
                if (outside || neighbor == null || y > neighbor.worldY) {
                    potentialFaceMask |= 1 << TERRAIN_SIDE_DIRECTIONS[side].ordinal();
                }
            }
            if (potentialFaceMask == 0)
                continue;

            bodyPos.set(chunkWorldX + surface.localX, y, chunkWorldZ + surface.localZ);
            BlockState state = level.getBlockState(bodyPos);
            if (state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE)
                continue;

            int visibleFaceMask = potentialFaceMask;

            cell.terrainBodyBlocks.add(new SurfaceBlock(surface.localX, surface.localZ, y, 1.0F, bodyPos.immutable(),
                    state, net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState(), visibleFaceMask));
        }

        BlockPos bottomPos = new BlockPos(chunkWorldX + surface.localX, minY, chunkWorldZ + surface.localZ);
        BlockState bottomState = level.getBlockState(bottomPos);
        if (surface.worldY > minY && !bottomState.isAir() && bottomState.getRenderShape() != RenderShape.INVISIBLE) {
            cell.terrainBottomBlocks.add(new SurfaceBlock(surface.localX, surface.localZ, minY, 1.0F, bottomPos.immutable(),
                    bottomState, net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState(), BOTTOM_FACE_MASK));
        }
    }

    private void appendSnapshotChunk(ChunkCell cell) {
        int gx = cell.gridX, gz = cell.gridZ;

        if (cell == null || !cell.surfaceLoaded)
            return;

        float chunkOriginX = (gx - GRID_CENTER) * 16.0F - 8.0F;
        float chunkOriginZ = (gz - GRID_CENTER) * 16.0F - 8.0F;

        for (SurfaceBlock block : cell.terrainBodyBlocks) {
            if (block.visibleFaceMask == 0)
                continue;
            BlockRenderEntry entry = new BlockRenderEntry(chunkOriginX + block.localX, sceneYForWorldY(block.worldY),
                    chunkOriginZ + block.localZ, block.state, block.worldPos, block.visibleFaceMask, null);
            getOrCreateRenderSection(cell, block.worldY).terrainBodyEntries.add(entry);
        }

        for (SurfaceBlock block : cell.surfaceBlocks) {
            if (block.visibleFaceMask == 0)
                continue;
            BlockRenderEntry entry = new BlockRenderEntry(chunkOriginX + block.localX, sceneYForWorldY(block.worldY),
                    chunkOriginZ + block.localZ, block.state, block.worldPos, block.visibleFaceMask, block);
            getOrCreateRenderSection(cell, block.worldY).terrainSurfaceEntries.add(entry);
        }

        for (SurfaceBlock block : cell.terrainBottomBlocks) {
            if (block.visibleFaceMask == 0)
                continue;
            BlockRenderEntry entry = new BlockRenderEntry(chunkOriginX + block.localX, sceneYForWorldY(block.worldY),
                    chunkOriginZ + block.localZ, block.state, block.worldPos, block.visibleFaceMask, null);
            getOrCreateRenderSection(cell, block.worldY).terrainBottomEntries.add(entry);
        }

        cell.terrainBodyBlocks.clear();
        cell.terrainBottomBlocks.clear();
        cell.surfaceBlocks.clear();

        sortRenderSections(cell);
    }

    private boolean isOpaqueTerrainAnchor(ClientLevel level, BlockPos pos, BlockState state,
            Map<BlockState, Boolean> opaqueSimpleModels) {
        if (state.getRenderShape() != RenderShape.MODEL || !state.canOcclude()
                || !state.isSolidRender(level, pos)
                || !Block.isShapeFullBlock(state.getOcclusionShape(level, pos)))
            return false;
        Minecraft mc = this.minecraft == null ? Minecraft.getInstance() : this.minecraft;
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        boolean simple = !state.hasBlockEntity()
                && model.getClass() == net.minecraft.client.resources.model.SimpleBakedModel.class;
        if (simple) {
            Boolean cached = opaqueSimpleModels.get(state);
            if (cached != null)
                return cached;
        }
        BlockRenderEntry entry = new BlockRenderEntry(0, 0, 0, state, pos, ALL_FACE_MASK, null);
        try {
            ModelData data = getEntryModelData(mc, entry, model);
            RandomSource random = this.blockRenderRandom;
            random.setSeed(state.getSeed(pos));
            boolean foundSolid = false;
            for (RenderType type : model.getRenderTypes(state, random, data)) {
                if (type != RenderType.solid()) {
                    if (simple)
                        opaqueSimpleModels.put(state, false);
                    return false;
                }
                foundSolid = true;
            }
            if (simple)
                opaqueSimpleModels.put(state, foundSolid);
            return foundSolid;
        } catch (RuntimeException invalidModel) {
            return false;
        }
    }

    private int calculateSurfaceFaceMask(ClientLevel level, SurfaceBlock surface, int mapX, int mapZ,
            SurfaceBlock[] neighbors, boolean terrainAnchor) {
        if (!surface.fluidState.isEmpty())
            return UP_FACE_MASK;

        int visibleMask = UP_FACE_MASK;

        if (!terrainAnchor && Block.shouldRenderFace(surface.state, level, surface.worldPos,
                Direction.DOWN, surface.worldPos.below())) {
            visibleMask |= BOTTOM_FACE_MASK;
        }
        int activeStartBlock = (GRID_CENTER - this.renderGridSize / 2) * 16;
        int activeEndBlock = activeStartBlock + this.renderGridSize * 16;
        for (int side = 0; side < 4; side++) {
            int nx = mapX + TERRAIN_SIDE_DX[side];
            int nz = mapZ + TERRAIN_SIDE_DZ[side];
            boolean outside = nx < activeStartBlock || nz < activeStartBlock
                    || nx >= activeEndBlock || nz >= activeEndBlock;
            Direction direction = TERRAIN_SIDE_DIRECTIONS[side];

            if (outside || neighbors[side] == null || Block.shouldRenderFace(surface.state, level,
                    surface.worldPos, direction, surface.worldPos.relative(direction))) {
                visibleMask |= 1 << direction.ordinal();
            }
        }
        return visibleMask;
    }

    private static int gpuTileIndexForChunk(int gridX, int gridZ) {
        int tileX = gridX / GPU_TILE_CHUNKS;
        int tileZ = gridZ / GPU_TILE_CHUNKS;
        return tileX * GPU_TILE_AXIS_COUNT + tileZ;
    }

    private RenderSection getOrCreateRenderSection(ChunkCell cell, int worldY) {
        int sectionY = Math.floorDiv(worldY, RENDER_SECTION_HEIGHT);
        int gpuTileIndex = gpuTileIndexForChunk(cell.gridX, cell.gridZ);
        return cell.renderSectionByY.computeIfAbsent(sectionY,
                ignored -> new RenderSection(sectionY, gpuTileIndex, cell.gridX, cell.gridZ));
    }

    private void sortRenderSections(ChunkCell cell) {
        cell.renderSections.clear();
        cell.renderSections.addAll(cell.renderSectionByY.values());
        cell.renderSections.sort(Comparator.comparingInt(section -> section.sectionY));
    }

    private void clearTerrainRenderEntries() {
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;

                for (RenderSection section : cell.renderSections) {
                    section.terrainBodyEntries.clear();
                    section.terrainSurfaceEntries.clear();
                    section.terrainBottomEntries.clear();
                    section.visible = false;
                }
                cell.renderSections.removeIf(RenderSection::isEmpty);
                cell.renderSectionByY.entrySet().removeIf(entry -> entry.getValue().isEmpty());
            }
        }
        this.visibleChunkMaskValid = false;
        resetModelWarmupState();
        invalidateGpuTerrainGeometry();
        invalidateVisibleRenderBatches();
    }

    private void clearAllRenderEntries() {
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;
                cell.renderSectionByY.clear();
                cell.renderSections.clear();
            }
        }
        this.localOreWork = null;
        this.oreRenderEntryCount = 0;
        this.visibleChunkMaskValid = false;
        resetModelWarmupState();
        invalidateGpuTerrainGeometry();
        invalidateGpuOreGeometry();
        invalidateVisibleRenderBatches();
    }

    private void resetModelWarmupState() {
        this.modelWarmupQueue.clear();
        this.oreModelWarmupQueue.clear();
        this.modelWarmupCursor = 0;
        this.oreModelWarmupCursor = 0;
        this.lastModelWarmupDebugNanos = 0L;
        this.lastOreWarmupDebugNanos = 0L;
        this.modelWarmupComplete = false;
        this.oreModelWarmupComplete = false;
    }

    private void rebuildModelWarmupQueue() {
        if ((GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED)) {
            resetModelWarmupState();
            this.modelWarmupComplete = true;
            this.oreModelWarmupComplete = true;
            invalidateVisibleRenderBatches();
            return;
        }

        resetModelWarmupState();

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null || !isGridCellInRenderRange(gx, gz))
                    continue;
                for (RenderSection section : cell.renderSections) {
                    addEntriesToWarmupQueue(section.terrainBodyEntries, this.modelWarmupQueue);
                    addEntriesToWarmupQueue(section.terrainSurfaceEntries, this.modelWarmupQueue);
                    addEntriesToWarmupQueue(section.terrainBottomEntries, this.modelWarmupQueue);
                }
            }
        }

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null || !isGridCellInRenderRange(gx, gz))
                    continue;
                for (RenderSection section : cell.renderSections) {
                    addEntriesToWarmupQueue(section.oreEntries, this.oreModelWarmupQueue);
                }
            }
        }

        this.modelWarmupComplete = this.modelWarmupQueue.isEmpty();
        this.oreModelWarmupComplete = this.oreModelWarmupQueue.isEmpty();
        invalidateVisibleRenderBatches();
    }

    private void rebuildOreModelWarmupQueue() {
        if ((GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED)) {
            resetModelWarmupState();
            this.modelWarmupComplete = true;
            this.oreModelWarmupComplete = true;
            invalidateVisibleRenderBatches();
            return;
        }

        this.oreModelWarmupQueue.clear();
        this.oreModelWarmupCursor = 0;
        this.lastOreWarmupDebugNanos = 0L;

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null || !isGridCellInRenderRange(gx, gz))
                    continue;
                for (RenderSection section : cell.renderSections) {
                    addEntriesToWarmupQueue(section.oreEntries, this.oreModelWarmupQueue);
                }
            }
        }

        this.oreModelWarmupComplete = this.oreModelWarmupQueue.isEmpty();
        invalidateVisibleRenderBatches();
    }

    private static void addEntriesToWarmupQueue(List<BlockRenderEntry> entries,
            List<BlockRenderEntry> destination) {
        for (BlockRenderEntry entry : entries) {
            if (entry.modelRenderData == null && entry.state != null && !entry.state.isAir()
                    && entry.state.getRenderShape() != RenderShape.INVISIBLE
                    && (entry.surface == null || entry.surface.fluidState.isEmpty())) {
                destination.add(entry);
            }
        }
    }

    private void processModelWarmupBudget(Minecraft mc, int maxStates, long timeBudgetNanos) {
        if ((GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED) || mc == null || mc.level == null
                || maxStates <= 0 || timeBudgetNanos <= 0L) {
            return;
        }
        if ((!shows3dTerrain() || this.modelWarmupComplete)
                && (!shows3dOres() || this.oreModelWarmupComplete))
            return;

        long startedAt = System.nanoTime();
        int processed = 0;

        while (processed < maxStates && (processed == 0 || System.nanoTime() - startedAt < timeBudgetNanos)) {
            List<BlockRenderEntry> queue;
            boolean terrainQueue;
            int cursor;

            if (shows3dTerrain() && !this.modelWarmupComplete) {
                queue = this.modelWarmupQueue;
                terrainQueue = true;
                cursor = this.modelWarmupCursor;
            } else if (shows3dOres() && !this.oreModelWarmupComplete) {
                queue = this.oreModelWarmupQueue;
                terrainQueue = false;
                cursor = this.oreModelWarmupCursor;
            } else {
                break;
            }

            if (cursor >= queue.size()) {
                if (terrainQueue)
                    finishTerrainModelWarmup();
                else
                    finishOreModelWarmup();
                continue;
            }

            BlockRenderEntry representative = queue.get(cursor);
            if (representative.modelRenderData == null && representative.state != null) {
                representative.modelRenderData = resolveBlockModelRenderData(mc, this.blockRenderRandom, representative);
            }

            if (terrainQueue) {
                this.modelWarmupCursor++;
            } else {
                this.oreModelWarmupCursor++;
            }
            processed++;

            if (terrainQueue && this.modelWarmupCursor >= this.modelWarmupQueue.size()) {
                finishTerrainModelWarmup();
            } else if (!terrainQueue && this.oreModelWarmupCursor >= this.oreModelWarmupQueue.size()) {
                finishOreModelWarmup();
            }
        }

        reportModelWarmupProgress();
        long elapsed = System.nanoTime() - startedAt;
        this.renderProfiler.record(this.modelWarmupComplete ? ProfileSection.ORE_WARMUP : ProfileSection.MODEL_WARMUP,
                elapsed);
    }

    private void finishTerrainModelWarmup() {
        if (this.modelWarmupComplete)
            return;
        this.modelWarmupQueue.clear();
        this.modelWarmupCursor = 0;
        this.modelWarmupComplete = true;
        invalidateVisibleRenderBatches();
    }

    private void finishOreModelWarmup() {
        if (this.oreModelWarmupComplete)
            return;
        this.oreModelWarmupQueue.clear();
        this.oreModelWarmupCursor = 0;
        this.oreModelWarmupComplete = true;
        invalidateVisibleRenderBatches();
    }

    private void reportModelWarmupProgress() {
        if (!gpuCacheDebugEnabled)
            return;
        long now = System.nanoTime();
        if (!this.modelWarmupComplete && now - this.lastModelWarmupDebugNanos >= MODEL_WARMUP_DEBUG_INTERVAL_NANOS) {
            this.lastModelWarmupDebugNanos = now;
            LOGGER.info("[VeinSensor] terrain model warmup: {}/{} entries",
                    this.modelWarmupCursor, this.modelWarmupQueue.size());
        }
        if (this.modelWarmupComplete && !this.oreModelWarmupComplete
                && now - this.lastOreWarmupDebugNanos >= MODEL_WARMUP_DEBUG_INTERVAL_NANOS) {
            this.lastOreWarmupDebugNanos = now;
            LOGGER.info("[VeinSensor] ore model warmup: {}/{} entries",
                    this.oreModelWarmupCursor, this.oreModelWarmupQueue.size());
        }
    }

    private void initializeGridCells() {
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                this.cells[gx][gz] = new ChunkCell(gx, gz, this.mapCenterChunkX + gx - GRID_CENTER, this.mapCenterChunkZ
                        + gz - GRID_CENTER);
            }
        }
    }

    private boolean isGridCellInRenderRange(int gridX, int gridZ) {
        if (gridX < 0 || gridX >= GRID_SIZE || gridZ < 0 || gridZ >= GRID_SIZE)
            return false;
        int start = GRID_CENTER - this.renderGridSize / 2;
        int end = start + this.renderGridSize;
        return gridX >= start && gridX < end && gridZ >= start && gridZ < end;
    }

    private int maxRenderGridSize() {
        return this.viewMode == ScannerViewMode.TWO_D ? GRID_SIZE : THREE_D_MAX_GRID_SIZE;
    }

    private int expectedChunkCount() {
        return Math.max(1, this.sourceGridSize * this.sourceGridSize);
    }

    private double sliderValueForCurrentGridSize() {
        int steps = Math.max(1, maxRenderGridSize() - MIN_RENDER_GRID_SIZE);
        return Mth.clamp((this.renderGridSize - MIN_RENDER_GRID_SIZE) / (double) steps, 0.0D, 1.0D);
    }

    private int renderGridSizeFromSlider(double sliderValue) {
        int steps = Math.max(1, maxRenderGridSize() - MIN_RENDER_GRID_SIZE);
        int step = Mth.clamp((int) Math.round(sliderValue * steps), 0, steps);
        return MIN_RENDER_GRID_SIZE + step;
    }

    private void setRenderGridSize(int requestedSize) {
        int nextSize = Mth.clamp(requestedSize, MIN_RENDER_GRID_SIZE, maxRenderGridSize());
        if (this.renderGridSize == nextSize)
            return;

        this.renderGridSize = nextSize;
        lastRenderGridSize = nextSize;
        if (this.viewMode == ScannerViewMode.TWO_D) {
            lastTwoDimensionalRenderGridSize = nextSize;
        }
        if (!isGridCellInRenderRange(this.selectedGridX, this.selectedGridZ)) {
            this.selectedGridX = GRID_CENTER;
            this.selectedGridZ = GRID_CENTER;
        }
        this.hoveredGridX = -1;
        this.hoveredGridZ = -1;
        this.hoveredChunkTooltip = List.of();
        this.pickCacheReady = false;
        this.visibleChunkMaskValid = false;
        clampThreeDimensionalPan();
        clampTwoDimensionalPan();

        this.surfaceSnapshotBuilt = false;
        this.snapshotPivotReady = false;
        this.snapshotWork = null;
        Arrays.fill(this.snapshotTileReady, false);
        this.mapTextureDirty = true;
        this.visibleRenderListsDirty = true;
        if (this.viewMode == ScannerViewMode.THREE_D && this.threeDimensionalRendererInitialized) {
            rebuildModelWarmupQueue();
            invalidateGpuTerrainGeometry();
            invalidateGpuOreGeometry();
        } else {
            this.threeDimensionalRendererInitialized = false;
        }
    }

    private final class RenderGridSizeSlider extends AbstractSliderButton {
        private RenderGridSizeSlider(int x, int y, int width, int height, double initialValue) {
            super(x, y, width, height, Component.empty(), initialValue);
            updateMessage();
        }

        private void syncValue() {
            this.value = ScreenVeinSensor.this.sliderValueForCurrentGridSize();
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int size = renderGridSizeFromSlider(this.value);
            setMessage(Component.literal(size + "x" + size));
        }

        @Override
        protected void applyValue() {
            int steps = Math.max(1, maxRenderGridSize() - MIN_RENDER_GRID_SIZE);
            int step = Mth.clamp((int) Math.round(this.value * steps), 0, steps);
            this.value = step / (double) steps;
            ScreenVeinSensor.this.setRenderGridSize(MIN_RENDER_GRID_SIZE + step);
            updateMessage();
        }
    }

    private Integer resourceId(BlockState state) {
        if (state == null)
            return null;
        Integer id = this.idToblockStateMap.get(state);
        if (id != null)
            return id;
        return this.blockToResourceId.get(state.getBlock());
    }

    private boolean screenResourcesClosed;

    @Override
    public void onClose() {
        persistViewState();
        if (this.refreshRequestPending) {
            this.refreshRequestPending = false;
            expectRefreshedScreen = false;
        }
        releaseScreenResources();
        super.onClose();
    }

    @Override
    public void removed() {
        try {
            releaseScreenResources();
        }
        finally {
            super.removed();
        }
    }

    private void releaseScreenResources() {
        if (this.screenResourcesClosed)
            return;
        this.screenResourcesClosed = true;
        shutdownMeshWorkers();
        if (this.chunkOutlineVertexBuffer != null) {
            this.chunkOutlineVertexBuffer.close();
            this.chunkOutlineVertexBuffer = null;
        }
        this.chunkOutlineVertexBufferReady = false;
        clearAllRenderEntries();
        clearGpuTerrainBatches();
        this.visibleTerrainRenderTypes.clear();
        this.visibleOreBatch.clear();
        this.resourceFilterLookup.clear();
        this.greedyUniformSpriteCache.clear();
        this.quadTemplates.clear();
        this.visibleChunkMaskValid = false;
        this.visibleGlobalStatisticsCache.clear();
        this.surfaceSnapshotLevel = null;
        this.surfaceSnapshotBuilt = false;
        this.snapshotPivotReady = false;
        this.snapshotWork = null;
        Arrays.fill(this.snapshotTileReady, false);
    }

    @Override
    public void updateTick() {
        super.updateTick();
        if (this.refreshRequestPending) {
            this.refreshWaitTicks++;
            if (this.refreshWaitTicks > 40 && this.minecraft != null && this.minecraft.screen == this) {
                this.refreshRequestPending = false;
                expectRefreshedScreen = false;
                this.scanStatus = tr("status.refresh_failed");
            }
        }

        if (this.minecraft == null || this.minecraft.player == null)
            return;
        this.playerX = Mth.floor(this.minecraft.player.getX()) - this.scanMinChunkX * 16;
        this.playerY = Mth.floor(this.minecraft.player.getZ()) - this.scanMinChunkZ * 16;
    }

    @Override
    protected void drawBackgroundAndTitle(PoseStack graphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.getGuiLeft();
        int y = this.getGuiTop();
        int right = x + this.imageWidth;
        int bottom = y + this.imageHeight;

        GuiComponent.fill(graphics, x, y, right, bottom, COLOR_BACKGROUND);
        GuiComponent.fill(graphics, x + 2, y + 2, right - 2, bottom - 2, 0x750A111A);
        frame(graphics, x, y, this.imageWidth, this.imageHeight, COLOR_BORDER);
        GuiComponent.fill(graphics, x + 1, y + 1, right - 1, y + HEADER_HEIGHT, 0xA0101D29);
        GuiComponent.fill(graphics, x + 8, y + HEADER_HEIGHT, right - 8, y + HEADER_HEIGHT + 1, COLOR_CYAN);

        String itemName = this.sensorStack.isEmpty() ? this.title.getString() : this.sensorStack.getHoverName().getString();
        int titleAvailable = Math.max(48, resetButtonX() - (x + 22));
        drawClippedString(graphics, itemName, x + 11, y + 7, titleAvailable, COLOR_CYAN);
        if (this.imageWidth >= 350) {
            drawClippedString(graphics, trArgs("header.grid_info", this.renderGridSize, this.renderGridSize,
                    this.renderGridSize * 16, this.renderGridSize * 16), x + 11, y + 18, titleAvailable, COLOR_MUTED);
        }

        drawButton(graphics, resetButtonX(), y + 5, resetButtonWidth(), 20, resetButtonLabel(), COLOR_BLUE,
                false);
        drawButton(graphics, statisticsButtonX(), y + 5, statisticsButtonWidth(), 20, this.showStatistics ? statisticsButtonShortLabel()
                : statisticsButtonLabel(), COLOR_AMBER, this.showStatistics);
        drawButton(graphics, refreshButtonX(), y + 5, refreshButtonWidth(), 20, refreshButtonLabel(), COLOR_GREEN,
                this.refreshRequestPending);

        drawPanel(graphics, mapPanelX(), mapPanelY(), mapPanelWidth(), mapPanelHeight());
        drawPanel(graphics, sidePanelX(), sidePanelY(), sidePanelWidth(), sidePanelHeight());
        if (!this.showStatistics) {
            int searchY = searchFieldY();
            GuiComponent.fill(graphics, sidePanelX() + 8, searchY - 1, sidePanelX() + sidePanelWidth() - 8,
                    searchY + 14, COLOR_PANEL_INNER);
            frame(graphics, sidePanelX() + 8, searchY - 1, Math.max(1, sidePanelWidth() - 16), 15, COLOR_BORDER);
        }
        String mapTitle = mapPanelWidth() >= 220 ? tr("header.map_title") : tr("header.map_title_short");
        if (mapPanelWidth() >= 205) {
            int mapTitleWidth = Math.max(1, oreOverlayButtonX() - (mapPanelX() + 7) - 5);
            drawClippedString(graphics, mapTitle, mapPanelX() + 7, mapPanelY() + 7,
                    mapTitleWidth, COLOR_TEXT);
        }
        drawButton(graphics, oreOverlayButtonX(), mapPanelY() + 3, mapControlButtonWidth(), 16,
                oreOverlayButtonLabel(), oreOverlayButtonColor(), oreOverlayButtonActive());
        if (this.viewMode == ScannerViewMode.THREE_D
                && mouseOver(oreOverlayButtonX(), mapPanelY() + 3, mapControlButtonWidth(), 16)) {
            this.hoveredTextTooltip = List.of(
                    Component.literal(sceneContentModeText()),
                    Component.literal(modeText("button.content.cycle_hint", "Click to change 3D layers")));
        }
        drawButton(graphics, viewModeButtonX(), mapPanelY() + 3, mapControlButtonWidth(), 16,
                viewModeButtonLabel(), this.viewMode == ScannerViewMode.TWO_D ? COLOR_AMBER : COLOR_BLUE,
                this.viewMode == ScannerViewMode.TWO_D);
        drawButton(graphics, topViewButtonX(), mapPanelY() + 3, mapControlButtonWidth(), 16,
                topViewButtonLabel(), isTopCompassView() ? COLOR_CYAN : COLOR_MUTED, isTopCompassView());
        drawButton(graphics, chunkOutlineButtonX(), mapPanelY() + 3, mapControlButtonWidth(), 16,
                chunkOutlineButtonLabel(), showHoveredChunkOutline ? COLOR_BLUE : COLOR_MUTED,
                showHoveredChunkOutline);
        GuiComponent.fill(graphics, sceneX(), sceneY(), sceneX() + sceneWidth(), sceneY() + sceneHeight(),
                0xE009131D);
        drawSceneGrid(graphics);
        drawClippedString(graphics, tr("label.chunks"), sceneX() + 8, renderRangeSliderY() - 10, Math.max(1,
                sceneWidth() - 16), COLOR_MUTED);

        GuiComponent.fill(graphics, x + 1, footerY(), right - 1, bottom - 1, 0xFF0C1721);
        GuiComponent.fill(graphics, x + 8, footerY(), right - 8, footerY() + 1, COLOR_BORDER);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(PoseStack graphics, float partialTicks, int mouseX, int mouseY) {
        renderScene(graphics);
    }

    @Override
    protected void drawForegroundLayer(PoseStack graphics, int mouseX, int mouseY) {
        super.drawForegroundLayer(graphics, mouseX, mouseY);
        graphics.pushPose();
        graphics.translate(-this.getGuiLeft(), -this.getGuiTop(), 0.0F);
        try {
            renderChunkDetails(graphics);
            renderRightPanel(graphics);
            renderFooter(graphics);
        } finally {
            graphics.popPose();
        }
    }

    @Override
    public void render(@NotNull PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        this.renderProfiler.beginFrame();
        beginPreparationFrame();
        this.gpuMeshUploadsThisFrame = 0;
        try {
            advanceLocalScan();
            if (this.viewMode == ScannerViewMode.THREE_D && this.threeDimensionalRendererInitialized
                    && this.minecraft != null && this.minecraft.level != null
                    && (!this.surfaceSnapshotBuilt || this.surfaceSnapshotLevel != this.minecraft.level
                    || this.snapshotAtlasGeneration != currentScannerAtlasGeneration())) {
                rebuildSurfaceSnapshot();
            }
            if (this.viewMode == ScannerViewMode.THREE_D && this.snapshotPivotReady) {
                prepareLocalOreGeometry();
            }
            this.currentMouseX = mouseX;
            this.currentMouseY = mouseY;
            this.hoveredItem = ItemStack.EMPTY;
            this.hoveredTextTooltip = List.of();
            updateHoveredChunk(mouseX, mouseY);
            super.render(graphics, mouseX, mouseY, partialTick);

            if (!this.hoveredTextTooltip.isEmpty()) {
                renderScannerTooltipPass(graphics, mouseX, mouseY, false);
            } else if (!this.hoveredItem.isEmpty()) {
                renderScannerTooltipPass(graphics, mouseX, mouseY, false);
            } else if (!this.hoveredChunkTooltip.isEmpty() && insideScene(mouseX, mouseY)
                    && !this.cameraDragging && !this.cameraPanning) {
                renderScannerTooltipPass(graphics, mouseX, mouseY, true);
            }
        } finally {
            this.renderProfiler.endFrame();
            endPreparationFrame();
        }
    }

    private void renderScannerTooltipPass(PoseStack graphics, int mouseX, int mouseY, boolean chunk) {
        mcFlushGuiBuffers();
        boolean depthEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
        boolean depthWrite = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
        boolean blendEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        boolean cullEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_CULL_FACE);
        graphics.pushPose();
        if (chunk) {
            pushScannerScissor(sidePanelX(), sidePanelY(), sidePanelX() + sidePanelWidth(),
                    sidePanelY() + sidePanelHeight());
        }
        try {
            RenderSystem.depthMask(true);
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.disableDepthTest();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            if (chunk) {
                renderDockedChunkTooltip(graphics);
            } else if (!this.hoveredTextTooltip.isEmpty()) {
                this.renderComponentTooltip(graphics, this.hoveredTextTooltip, mouseX, mouseY);
            } else if (!this.hoveredItem.isEmpty()) {
                this.renderTooltip(graphics, this.hoveredItem, mouseX, mouseY);
            }
            mcFlushGuiBuffers();
        } finally {
            try {
                if (chunk)
                    popScannerScissor();
            } finally {
                graphics.popPose();
                RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
                RenderSystem.depthMask(depthWrite);
                if (depthEnabled)
                    RenderSystem.enableDepthTest();
                else
                    RenderSystem.disableDepthTest();
                if (blendEnabled)
                    RenderSystem.enableBlend();
                else
                    RenderSystem.disableBlend();
                if (cullEnabled)
                    RenderSystem.enableCull();
                else
                    RenderSystem.disableCull();
            }
        }
    }

    private int chunkTooltipTextWidth() {
        return Math.max(1, sidePanelWidth() - 22);
    }

    private int chunkTooltipLineHeight() {
        return this.font.lineHeight + 2;
    }

    private int chunkTooltipVisibleRows() {
        return Math.max(1,(sidePanelHeight() - 30) / chunkTooltipLineHeight());
    }

    private List<FormattedCharSequence> wrappedChunkTooltipLines() {
        int width = chunkTooltipTextWidth();
        if (this.wrappedChunkTooltipSource != this.hoveredChunkTooltip
                || this.wrappedChunkTooltipWidth != width) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component line : this.hoveredChunkTooltip) {
                lines.addAll(this.font.split(line, width));
            }
            this.wrappedChunkTooltip = List.copyOf(lines);
            this.wrappedChunkTooltipSource = this.hoveredChunkTooltip;
            this.wrappedChunkTooltipWidth = width;
        }
        return this.wrappedChunkTooltip;
    }

    private void renderDockedChunkTooltip(PoseStack graphics) {
        int x = sidePanelX();
        int y = sidePanelY();
        int w = sidePanelWidth();
        int h = sidePanelHeight();
        GuiComponent.fill(graphics, x, y, x + w, y + h, 0xFF0C1722);
        frame(graphics, x, y, w, h, COLOR_BORDER);
        List<FormattedCharSequence> lines = wrappedChunkTooltipLines();
        int visible = chunkTooltipVisibleRows();
        this.chunkTooltipScroll = Mth.clamp(this.chunkTooltipScroll, 0, Math.max(0, lines.size() - visible));
        int end = Math.min(lines.size(), this.chunkTooltipScroll + visible);
        int rowY = y + 7;
        for (int i = this.chunkTooltipScroll; i < end; i++) {
            this.font.draw(graphics, lines.get(i), x + 7, rowY, COLOR_TEXT);
            rowY += chunkTooltipLineHeight();
        }
        if (lines.size() > visible) {
            int trackHeight = visible * chunkTooltipLineHeight();
            renderScrollbar(graphics, x + w - 7, y + 7, trackHeight,
                    lines.size(), visible, this.chunkTooltipScroll);
            int footerY = y + h - 21;
            GuiComponent.fill(graphics, x + 5, footerY - 2, x + w - 5, footerY - 1, COLOR_BORDER);
            drawClippedString(graphics,(this.chunkTooltipScroll + 1) + "–" + end + " / " + lines.size(),
                    x + 7, footerY, w - 14, COLOR_MUTED);
            drawClippedString(graphics, modeText("tooltip.chunk_scroll_hint", "Shift + wheel"),
                    x + 7, footerY + 10, w - 14, COLOR_MUTED);
        }
    }

    private record ScannerScissor(int left, int top, int right, int bottom) {
        ScannerScissor intersect(ScannerScissor other) {
            int x = Math.max(left, other.left);
            int y = Math.max(top, other.top);
            return new ScannerScissor(x, y, Math.max(x, Math.min(right, other.right)),
                    Math.max(y, Math.min(bottom, other.bottom)));
        }
    }

    private final Deque<ScannerScissor> scannerScissors = new ArrayDeque<>();
    private final int[] previousScissorBox = new int[4];
    private boolean previousScissorEnabled;

    private void pushScannerScissor(int left, int top, int right, int bottom) {
        RenderSystem.assertOnRenderThread();
        if (this.scannerScissors.isEmpty()) {
            this.previousScissorEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
            if (this.previousScissorEnabled) {
                org.lwjgl.opengl.GL11.glGetIntegerv(org.lwjgl.opengl.GL11.GL_SCISSOR_BOX, this.previousScissorBox);
            }
        }
        ScannerScissor rect = new ScannerScissor(left, top, Math.max(left, right), Math.max(top, bottom));
        if (!this.scannerScissors.isEmpty())
            rect = rect.intersect(this.scannerScissors.peek());
        this.scannerScissors.push(rect);
        applyScannerScissor(rect);
    }

    private void applyScannerScissor(ScannerScissor rect) {
        var window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        int left = Mth.clamp((int) Math.floor(rect.left * scale), 0, window.getWidth());
        int right = Mth.clamp((int) Math.ceil(rect.right * scale), left, window.getWidth());
        int bottom = Mth.clamp(window.getHeight() - (int) Math.ceil(rect.bottom * scale), 0, window.getHeight());
        int top = Mth.clamp(window.getHeight() - (int) Math.floor(rect.top * scale), bottom, window.getHeight());
        if (this.previousScissorEnabled) {
            int[] old = this.previousScissorBox;
            left = Math.max(left, old[0]);
            bottom = Math.max(bottom, old[1]);
            right = Math.min(right, old[0] + old[2]);
            top = Math.min(top, old[1] + old[3]);
        }
        RenderSystem.enableScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
    }

    private void popScannerScissor() {
        if (this.scannerScissors.isEmpty())
            throw new IllegalStateException("Unbalanced vein sensor scissor");
        this.scannerScissors.pop();
        if (!this.scannerScissors.isEmpty())
            applyScannerScissor(this.scannerScissors.peek());
        else if (this.previousScissorEnabled) {
            int[] old = this.previousScissorBox;
            RenderSystem.enableScissor(old[0], old[1], old[2], old[3]);
        } else
            RenderSystem.disableScissor();
    }

    private static void mcFlushGuiBuffers() {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }

    private static void renderScannerItem(PoseStack pose, ItemStack stack, int x, int y) {
        if (stack.isEmpty())
            return;

        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            modelView.mulPoseMatrix(pose.last().pose());
            RenderSystem.applyModelViewMatrix();
            Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private Matrix4f composeViewMatrix(PoseStack pose) {
        Matrix4f matrix = this.gpuViewMatrixScratch;
        matrix.load(RenderSystem.getModelViewMatrix());
        matrix.multiply(pose.last().pose());
        return matrix;
    }

    private Matrix4f invertViewMatrix(Matrix4f view) {
        Matrix4f inverse = this.gpuInverseViewMatrixScratch;
        inverse.load(view);
        if (!inverse.invert())
            inverse.setIdentity();
        return inverse;
    }

    private Matrix4f copyBaseMatrix(Matrix4f source) {
        this.renderBaseMatrixScratch.load(source);
        return this.renderBaseMatrixScratch;
    }

    private static Vector4f transformPoint(Vector4f target, Matrix4f matrix,
            float x, float y, float z, float w) {
        target.set(x, y, z, w);
        target.transform(matrix);
        return target;
    }

    private Matrix4f createSceneMatrix(float x, float y, float z, float scale) {
        Matrix4f matrix = Matrix4f.createTranslateMatrix(x, y, z);
        matrix.multiply(Matrix4f.createScaleMatrix(scale, -scale, sceneDepthScale(scale)));
        matrix.multiply(Vector3f.XP.rotationDegrees(this.pitch));
        matrix.multiply(Vector3f.YP.rotationDegrees(this.yaw));
        return matrix;
    }

    private void renderScene(PoseStack graphics) {
        int sx = sceneX();
        int sy = sceneY();
        int sw = sceneWidth();
        int sh = sceneHeight();
        if (sw < 40 || sh < 40)
            return;

        pushScannerScissor(sx, sy, sx + sw, sy + sh);
        try {
            if (this.viewMode == ScannerViewMode.TWO_D) {
                renderTwoDimensionalGrid(graphics);
            } else {
                float scale = sceneScale();
                Matrix4f projection = sceneMatrix(scale);
                if (hasPrecomputedOreGeometry()) {
                    mcFlushGuiBuffers();
                    boolean previousDepthTest = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
                    boolean previousDepthWrite = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
                    int previousDepthFunc = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_DEPTH_FUNC);
                    try {
                        clearScannerSceneDepth();
                        renderThreeDimensionalGrid(graphics, scale);

                        mcFlushGuiBuffers();
                        clearScannerSceneDepth();
                        RenderSystem.disableDepthTest();
                        renderProjectedChunkLabels(graphics, projection);
                        renderPlayerMarker(graphics, projection);
                        if (isTopCompassView())
                            renderTopCompassOverlay(graphics);
                        mcFlushGuiBuffers();
                    } finally {
                        RenderSystem.depthMask(previousDepthWrite);
                        RenderSystem.depthFunc(previousDepthFunc);
                        if (previousDepthTest)
                            RenderSystem.enableDepthTest();
                        else
                            RenderSystem.disableDepthTest();
                    }
                }
            }
        } finally {
            popScannerScissor();
        }
    }

    private static void clearScannerSceneDepth() {
        RenderSystem.depthMask(true);
        RenderSystem.clearDepth(1.0D);
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
    }

    private void renderTopCompassOverlay(PoseStack graphics) {
        int left = sceneX() + 3;
        int top = sceneY() + 2;
        int right = sceneX() + sceneWidth() - 3;
        int bottom = sceneY() + sceneHeight() - 14;
        int centerX = (left + right) / 2;
        int centerY = (top + bottom) / 2;
        drawMapBadge(graphics, centerX - 11, top, 22, 12, "N ↑", COLOR_CYAN);
        drawMapBadge(graphics, centerX - 11, bottom, 22, 12, "S ↓", COLOR_MUTED);
        drawMapBadge(graphics, left, centerY - 6, 17, 12, "W", COLOR_MUTED);
        drawMapBadge(graphics, right - 17, centerY - 6, 17, 12, "E", COLOR_MUTED);
    }

    private int twoDimensionalSideGutter() {
        return Math.min(20, Math.max(10, sceneWidth() / 12));
    }

    private int twoDimensionalTopGutter() {
        return 15;
    }

    private int twoDimensionalBottomGutter() {
        return 16;
    }

    private int twoDimensionalViewportX() {
        return sceneX() + twoDimensionalSideGutter();
    }

    private int twoDimensionalViewportY() {
        return sceneY() + twoDimensionalTopGutter();
    }

    private int twoDimensionalViewportWidth() {
        return Math.max(1, sceneWidth() - twoDimensionalSideGutter() * 2);
    }

    private int twoDimensionalViewportHeight() {
        return Math.max(1, sceneHeight() - twoDimensionalTopGutter() - twoDimensionalBottomGutter());
    }

    private boolean insideTwoDimensionalViewport(double mouseX, double mouseY) {
        return mouseX >= twoDimensionalViewportX()
                && mouseX < twoDimensionalViewportX() + twoDimensionalViewportWidth()
                && mouseY >= twoDimensionalViewportY()
                && mouseY < twoDimensionalViewportY() + twoDimensionalViewportHeight();
    }

    private void drawMapBadge(PoseStack graphics, int x, int y, int width, int height,
            String label, int accent) {
        if (width <= 2 || height <= 2)
            return;
        GuiComponent.fill(graphics, x, y, x + width, y + height, 0xF012202C);
        frame(graphics, x, y, width, height, accent);
        String shown = label == null ? "" : label;
        int textWidth = this.font.width(shown);
        int textX = x + Math.max(2,(width - textWidth) / 2);
        int textY = y + (height - this.font.lineHeight) / 2;
        drawClippedString(graphics, shown, textX, textY,
                Math.max(1, x + width - 2 - textX), COLOR_TEXT);
    }

    private void renderTwoDimensionalMapChrome(PoseStack graphics, int viewportCenterX, int viewportCenterY) {
        int outerX = sceneX();
        int outerY = sceneY();
        int outerRight = outerX + sceneWidth();
        int outerBottom = outerY + sceneHeight();

        drawMapBadge(graphics, viewportCenterX - 11, outerY + 1, 22, 12, "N ↑", COLOR_CYAN);
        drawMapBadge(graphics, outerX + 2, viewportCenterY - 6, 16, 12, "W", COLOR_MUTED);
        drawMapBadge(graphics, outerRight - 18, viewportCenterY - 6, 16, 12, "E", COLOR_MUTED);

        int bottomY = outerBottom - 13;
        drawMapBadge(graphics, outerX + 2, bottomY, 22, 12, "S ↓", COLOR_MUTED);
        int coordinateX = outerX + 27;
        int coordinateWidth = Math.max(1, outerRight - coordinateX - 2);
        GuiComponent.fill(graphics, coordinateX, bottomY, coordinateX + coordinateWidth, bottomY + 12, 0xF012202C);
        frame(graphics, coordinateX, bottomY, coordinateWidth, 12, COLOR_BORDER);

        ChunkCell selected = this.selectedGridX >= 0 && this.selectedGridX < GRID_SIZE
                && this.selectedGridZ >= 0 && this.selectedGridZ < GRID_SIZE
                ? this.cells[this.selectedGridX][this.selectedGridZ] : null;
        String coordinateText = "Chunk —";
        if (selected != null) {
            int minX = selected.worldChunkX * 16;
            int minZ = selected.worldChunkZ * 16;
            String compact = String.format(Locale.ROOT, "C %d,%d", selected.worldChunkX, selected.worldChunkZ);
            String ranges = String.format(Locale.ROOT, "X:%d..%d  Z:%d..%d",
                    minX, minX + 15, minZ, minZ + 15);
            String detailed = compact + "  |  " + ranges;
            int availableTextWidth = Math.max(1, coordinateWidth - 8);
            coordinateText = this.font.width(detailed) <= availableTextWidth ? detailed
                    : this.font.width(ranges) <= availableTextWidth ? ranges : compact;
        }
        drawClippedString(graphics, coordinateText, coordinateX + 4, bottomY + 2,
                Math.max(1, coordinateWidth - 8), COLOR_TEXT);
    }

    private float twoDimensionalCellSize() {
        float available = Math.max(24.0F, Math.min(twoDimensionalViewportWidth() - 8.0F,
                twoDimensionalViewportHeight() - 8.0F));
        float base = available / Math.max(1, this.renderGridSize);
        return Mth.clamp(base * (this.zoom / 1.48F), 1.5F, 64.0F);
    }

    private float twoDimensionalGridLeft(float cellSize) {
        return twoDimensionalViewportX()
                + (twoDimensionalViewportWidth() - cellSize * this.renderGridSize) * 0.5F + this.panX;
    }

    private float twoDimensionalGridTop(float cellSize) {
        return twoDimensionalViewportY()
                + (twoDimensionalViewportHeight() - cellSize * this.renderGridSize) * 0.5F + this.panY;
    }

    private void clampTwoDimensionalPan() {
        if (this.viewMode != ScannerViewMode.TWO_D)
            return;
        float mapExtent = twoDimensionalCellSize() * this.renderGridSize;
        float maxPanX = Math.max(0.0F,(mapExtent - twoDimensionalViewportWidth()) * 0.5F);
        float maxPanY = Math.max(0.0F,(mapExtent - twoDimensionalViewportHeight()) * 0.5F);
        float clampedPanX = Mth.clamp(this.panX, -maxPanX, maxPanX);
        float clampedPanY = Mth.clamp(this.panY, -maxPanY, maxPanY);
        if (Float.compare(clampedPanX, this.panX) != 0 || Float.compare(clampedPanY, this.panY) != 0) {
            this.panX = clampedPanX;
            this.panY = clampedPanY;
            this.pickCacheReady = false;
        }
    }

    private static final BufferBuilder TWO_DIMENSIONAL_MAP_BUFFER = new BufferBuilder(4096);

    private static void appendMapRect(BufferBuilder builder, Matrix4f pose,
            int left, int top, int right, int bottom, int argb) {
        if (right <= left || bottom <= top)
            return;
        int a = argb >>> 24, r = (argb >>> 16) & 255, g = (argb >>> 8) & 255,
                b = argb & 255;
        builder.vertex(pose, left, bottom, 0).color(r, g, b, a).endVertex();
        builder.vertex(pose, right, bottom, 0).color(r, g, b, a).endVertex();
        builder.vertex(pose, right, top, 0).color(r, g, b, a).endVertex();
        builder.vertex(pose, left, top, 0).color(r, g, b, a).endVertex();
    }

    private net.minecraft.client.renderer.texture.DynamicTexture mapTexture;
    private boolean mapTextureDirty = true;
    private boolean mapTextureFailed;
    private boolean mapTextureOverlay;
    private static final int MAP_TEXTURE_SIDE = GRID_SIZE * 16;

    private void releaseMapTexture() {
        if (this.mapTexture != null) {
            this.mapTexture.close();
            this.mapTexture = null;
        }
        this.mapTextureDirty = true;
    }

    private static int mapArgbToAbgr(int color) {
        return (color & 0xFF00FF00) | ((color & 0xFF) << 16) | ((color >>> 16) & 0xFF);
    }

    private boolean prepareMapTexture() {
        if (this.mapTexture == null) {
            this.mapTexture = new net.minecraft.client.renderer.texture.DynamicTexture(MAP_TEXTURE_SIDE, MAP_TEXTURE_SIDE,
                    false);
            this.mapTextureDirty = true;
        }
        if (!this.mapTextureDirty && this.mapTextureOverlay == this.showOreOverlay)
            return true;
        com.mojang.blaze3d.platform.NativeImage pixels = this.mapTexture.getPixels();
        if (pixels == null)
            return false;
        for (int gx = 0; gx < GRID_SIZE; gx++)
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                int background = cell == null || !cell.scanned ? 0xFF18232D
                        : cell.surfaceLoaded ? 0xFF263B42 : 0xFF30333A;
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        ResourceVoxel voxel = this.showOreOverlay && cell != null && cell.scanned
                                ? cell.visibleOreByColumn[z * 16 + x] : null;
                        pixels.setPixelRGBA(gx * 16 + x, gz * 16 + z, mapArgbToAbgr(voxel == null ? background
                                : voxel.color));
                    }
            }
        this.mapTexture.upload();
        this.mapTexture.setFilter(false, false);
        this.mapTextureDirty = false;
        this.mapTextureOverlay = this.showOreOverlay;
        return true;
    }

    private boolean drawCachedMapTexture(PoseStack graphics, int start, int totalCells, float left, float top,
            float cellSize) {
        if (this.mapTextureFailed || Boolean.getBoolean("industrialupgrade.veinsensor.disableMapTexture"))
            return false;
        mcFlushGuiBuffers();
        try {
            if (!prepareMapTexture())
                return false;
        } catch (RuntimeException failure) {
            this.mapTextureFailed = true;
            releaseMapTexture();
            LOGGER.warn("[VeinSensor] map texture unavailable; using original 2D renderer", failure);
            return false;
        }
        Matrix4f matrix = graphics.last().pose();
        float u0 = start * 16.0F / MAP_TEXTURE_SIDE;
        float v0 = u0;
        float u1 = (start + totalCells) * 16.0F / MAP_TEXTURE_SIDE;
        float v1 = u1;
        int x0 = Math.round(left), y0 = Math.round(top);
        int x1 = Math.round(left + totalCells * cellSize), y1 = Math.round(top + totalCells * cellSize);
        boolean depth = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
        boolean blend = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        boolean cull = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_CULL_FACE);
        int previousTexture = RenderSystem.getShaderTexture(0);
        float[] previousColor = RenderSystem.getShaderColor().clone();
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        try {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, this.mapTexture.getId());
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            builder.vertex(matrix, x0, y1, 0).uv(u0, v1).endVertex();
            builder.vertex(matrix, x1, y1, 0).uv(u1, v1).endVertex();
            builder.vertex(matrix, x1, y0, 0).uv(u1, v0).endVertex();
            builder.vertex(matrix, x0, y0, 0).uv(u0, v0).endVertex();
            BufferUploader.drawWithShader(builder.end());
        } finally {
            RenderSystem.setShaderTexture(0, previousTexture);
            RenderSystem.setShaderColor(previousColor[0], previousColor[1], previousColor[2], previousColor[3]);
            if (depth)
                RenderSystem.enableDepthTest();
            else
                RenderSystem.disableDepthTest();
            if (blend)
                RenderSystem.enableBlend();
            else
                RenderSystem.disableBlend();
            if (cull)
                RenderSystem.enableCull();
            else
                RenderSystem.disableCull();
        }
        return true;
    }

    private void renderTwoDimensionalGrid(PoseStack graphics) {
        clampTwoDimensionalPan();
        int start = GRID_CENTER - this.renderGridSize / 2;
        float cellSize = twoDimensionalCellSize();
        float left = twoDimensionalGridLeft(cellSize);
        float top = twoDimensionalGridTop(cellSize);
        int totalCells = this.renderGridSize;
        int sceneRight = sceneX() + sceneWidth();
        int sceneBottom = sceneY() + sceneHeight();

        pushScannerScissor(twoDimensionalViewportX(), twoDimensionalViewportY(),
                twoDimensionalViewportX() + twoDimensionalViewportWidth(),
                twoDimensionalViewportY() + twoDimensionalViewportHeight());
        BufferBuilder mapBuffer = TWO_DIMENSIONAL_MAP_BUFFER;
        try {
            boolean cachedMap = drawCachedMapTexture(graphics, start, totalCells, left, top, cellSize);
            mapBuffer.begin(VertexFormat.Mode.QUADS, POSITION_COLOR);

            if (!cachedMap)
                for (int column = 0; column < totalCells; column++) {
                    int gx = start + column;
                    for (int row = 0; row < totalCells; row++) {
                        int gz = start + row;
                        if (!isGridCellInRenderRange(gx, gz))
                            continue;

                        int x0 = Math.round(left + column * cellSize);
                        int y0 = Math.round(top + row * cellSize);
                        int x1 = Math.round(left + (column + 1) * cellSize);
                        int y1 = Math.round(top + (row + 1) * cellSize);
                        if (x1 <= x0 || y1 <= y0)
                            continue;
                        if (x1 <= sceneX() || x0 >= sceneRight || y1 <= sceneY() || y0 >= sceneBottom)
                            continue;

                        ChunkCell cell = this.cells[gx][gz];
                        int background = cell == null || !cell.scanned ? 0xFF18232D
                                : cell.surfaceLoaded ? 0xFF263B42 : 0xFF30333A;
                        appendMapRect(mapBuffer, graphics.last().pose(), x0, y0, x1, y1, background);

                        if (this.showOreOverlay && cell != null && cell.scanned) {
                            renderChunkOreColumns2D(mapBuffer, graphics, cell, x0, y0, x1, y1);
                        }
                    }
                }

            if (this.showHoveredChunkOutline) {
                int gridLeft = Math.round(left);
                int gridTop = Math.round(top);
                int gridRight = Math.round(left + totalCells * cellSize);
                int gridBottom = Math.round(top + totalCells * cellSize);
                int boundaryColor = 0x5539A8B8;
                for (int boundary = 0; boundary <= totalCells; boundary++) {
                    int x = boundary == totalCells ? gridRight - 1
                            : Math.round(left + boundary * cellSize);
                    int y = boundary == totalCells ? gridBottom - 1
                            : Math.round(top + boundary * cellSize);
                    appendMapRect(mapBuffer, graphics.last().pose(), x, gridTop, x + 1, gridBottom, boundaryColor);
                    appendMapRect(mapBuffer, graphics.last().pose(), gridLeft, y, gridRight, y + 1, boundaryColor);
                }
            }

            if (isGridCellInRenderRange(this.selectedGridX, this.selectedGridZ)) {
                int column = this.selectedGridX - start;
                int row = this.selectedGridZ - start;
                int x0 = Math.round(left + column * cellSize);
                int y0 = Math.round(top + row * cellSize);
                int x1 = Math.round(left + (column + 1) * cellSize);
                int y1 = Math.round(top + (row + 1) * cellSize);
                drawFlatCellBorder(mapBuffer, graphics, x0, y0, x1, y1, COLOR_CYAN, 2);
            }
            if (isGridCellInRenderRange(this.hoveredGridX, this.hoveredGridZ)
                    && (this.hoveredGridX != this.selectedGridX || this.hoveredGridZ != this.selectedGridZ)) {
                int column = this.hoveredGridX - start;
                int row = this.hoveredGridZ - start;
                int x0 = Math.round(left + column * cellSize);
                int y0 = Math.round(top + row * cellSize);
                int x1 = Math.round(left + (column + 1) * cellSize);
                int y1 = Math.round(top + (row + 1) * cellSize);
                drawFlatCellBorder(mapBuffer, graphics, x0, y0, x1, y1, 0xFFFFD166, 1);
            }

            if (this.minecraft != null && this.minecraft.player != null) {
                double playerGridX = (this.minecraft.player.getX() / 16.0D)
                        - this.mapCenterChunkX + GRID_CENTER;
                double playerGridZ = (this.minecraft.player.getZ() / 16.0D)
                        - this.mapCenterChunkZ + GRID_CENTER;
                double localColumn = playerGridX - start;
                double localRow = playerGridZ - start;
                if (localColumn >= 0.0D && localColumn < totalCells
                        && localRow >= 0.0D && localRow < totalCells) {
                    int px = Mth.floor(left + localColumn * cellSize);
                    int py = Mth.floor(top + localRow * cellSize);
                    double heading = Math.toRadians(this.minecraft.player.getYRot());
                    drawPlayerFacingArrow((x0, y0, x1, y1, color) -> appendMapRect(mapBuffer, graphics.last().pose(),
                            x0, y0, x1, y1, color),
                            px, py, -Math.sin(heading), Math.cos(heading), COLOR_CYAN);
                    appendMapRect(mapBuffer, graphics.last().pose(), px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
                    appendMapRect(mapBuffer, graphics.last().pose(), px - 1, py - 1, px + 2, py + 2, COLOR_CYAN);
                }
            }
        } finally {
            try {
                if (mapBuffer.building()) {
                    BufferBuilder.RenderedBuffer mapMesh = mapBuffer.endOrDiscardIfEmpty();
                    if (mapMesh != null) {
                        boolean depthEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
                        boolean blendEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
                        RenderSystem.enableBlend();
                        RenderSystem.defaultBlendFunc();
                        RenderSystem.disableDepthTest();
                        RenderSystem.setShader(GameRenderer::getPositionColorShader);
                        try {
                            BufferUploader.drawWithShader(mapMesh);
                        }
                        finally {
                            if (depthEnabled)
                                RenderSystem.enableDepthTest();
                            else
                                RenderSystem.disableDepthTest();
                            if (blendEnabled)
                                RenderSystem.enableBlend();
                            else
                                RenderSystem.disableBlend();
                        }
                    }
                }
            } finally {
                popScannerScissor();
            }
        }

        renderTwoDimensionalMapChrome(graphics,
                twoDimensionalViewportX() + twoDimensionalViewportWidth() / 2,
                twoDimensionalViewportY() + twoDimensionalViewportHeight() / 2);
    }

    private void renderChunkOreColumns2D(BufferBuilder mapBuffer, PoseStack graphics, ChunkCell cell,
            int x0, int y0, int x1, int y1) {
        int pixelWidth = x1 - x0;
        int pixelHeight = y1 - y0;
        if (pixelWidth <= 0 || pixelHeight <= 0)
            return;

        ResourceVoxel[] highest = cell.visibleOreByColumn;
        for (int pixelY = 0; pixelY < pixelHeight; pixelY++) {
            int localZ = Math.min(15,(pixelY * 16) / pixelHeight);
            int runStart = -1;
            int runColor = 0;

            for (int pixelX = 0; pixelX < pixelWidth; pixelX++) {
                int localX = Math.min(15,(pixelX * 16) / pixelWidth);
                ResourceVoxel voxel = highest[localZ * 16 + localX];
                int color = voxel == null ? 0 : voxel.color;

                if (color != runColor) {
                    if (runColor != 0 && runStart >= 0) {
                        appendMapRect(mapBuffer, graphics.last().pose(), x0 + runStart, y0 + pixelY,
                                x0 + pixelX, y0 + pixelY + 1, runColor);
                    }
                    runColor = color;
                    runStart = color == 0 ? -1 : pixelX;
                }
            }

            if (runColor != 0 && runStart >= 0) {
                appendMapRect(mapBuffer, graphics.last().pose(), x0 + runStart, y0 + pixelY,
                        x1, y0 + pixelY + 1, runColor);
            }
        }
    }

    private void drawFlatCellBorder(BufferBuilder mapBuffer, PoseStack graphics, int x0, int y0, int x1, int y1,
            int color, int thickness) {
        int t = Math.max(1, Math.min(thickness, Math.min(x1 - x0, y1 - y0)));
        appendMapRect(mapBuffer, graphics.last().pose(), x0, y0, x1, y0 + t, color);
        appendMapRect(mapBuffer, graphics.last().pose(), x0, y1 - t, x1, y1, color);
        appendMapRect(mapBuffer, graphics.last().pose(), x0, y0, x0 + t, y1, color);
        appendMapRect(mapBuffer, graphics.last().pose(), x1 - t, y0, x1, y1, color);
    }

    private boolean hasVisibleOreVoxels() {
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null || cell.oreVoxels.isEmpty())
                    continue;
                for (ResourceVoxel voxel : cell.oreVoxels) {
                    if (isResourceVisible(voxel.id))
                        return true;
                }
            }
        }
        return false;
    }

    private boolean hasPrecomputedOreGeometry() {
        return this.snapshotPivotReady
                && (this.loadedSurfaceChunkCount > 0 || this.oreRenderEntryCount > 0);
    }

    private void renderThreeDimensionalGrid(PoseStack graphics, float scale) {
        Minecraft mc = this.minecraft == null ? Minecraft.getInstance() : this.minecraft;
        if (mc.level == null || !hasPrecomputedOreGeometry())
            return;

        mcFlushGuiBuffers();

        Object currentModelManager = mc.getModelManager();
        TextureAtlasSprite blockAtlasGenerationSprite = mc.getModelManager()
                .getAtlas(InventoryMenu.BLOCK_ATLAS)
                .getSprite(MissingTextureAtlasSprite.getLocation());
        if (sharedModelManagerIdentity != currentModelManager
                || sharedBlockAtlasGenerationSprite != blockAtlasGenerationSprite) {
            sharedModelManagerIdentity = currentModelManager;
            sharedBlockAtlasGenerationSprite = blockAtlasGenerationSprite;
            SHARED_BLOCK_MODEL_RENDER_CACHE.clear();
            SHARED_FLUID_RENDER_CACHE.clear();
            this.greedyUniformSpriteCache.clear();
            this.quadTemplates.clear();
            clearGpuTerrainBatches();
            invalidateGpuTerrainGeometry();
            invalidateGpuOreGeometry();
            clearEntryModelRenderData();
            this.visibleTerrainRenderTypes.clear();
            this.visibleOreBatch.clear();
            invalidateVisibleRenderBatches();
        }

        processCompletedGpuMeshBuilds();
        if (shows3dTerrain())
            updateTerrainLodTier(scale);
        updateVisibleChunkMask(scale);
        boolean bottomVisibleNow = this.pitch > 90.0F;
        if (shows3dTerrain() && bottomVisibleNow != this.terrainBottomVisible) {
            this.terrainBottomVisible = bottomVisibleNow;
            invalidateVisibleRenderBatches();
            invalidateTerrainDetailKeepingReady();
        }
        if (this.visibleRenderListsDirty)
            rebuildVisibleRenderLists();
        enforceGpuCacheBudget();

        if ((shows3dTerrain() && !this.modelWarmupComplete)
                || (shows3dOres() && !this.oreModelWarmupComplete)) {
            processModelWarmupBudget(mc, MODEL_WARMUP_MAX_STATES_PER_FRAME, MODEL_WARMUP_BUDGET_NANOS_PER_FRAME);
        }
        reportModelWarmupProgress();

        if (!(GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED) && (!shows3dTerrain()
                || this.modelWarmupComplete) && this.visibleRenderBatchesDirty) {
            rebuildVisibleRenderBatches(mc);
        }
        this.preparationDeadlineNanos = System.nanoTime() + Math.max(500_000L,
                this.preparationBudgetNanos - (System.nanoTime() - this.scannerFrameStartNanos));
        processCompletedGpuMeshBuilds();
        boolean oreFirst = this.activeGpuMeshCapture != null ? this.activeGpuMeshCapture.task.ore
                : (this.scannerFrameNumber & 1L) == 0L;
        if (oreFirst && shows3dOres())
            processGpuOreBuildBudget();
        if (shows3dTerrain() && ((GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED)
                || this.modelWarmupComplete)) {
            boolean activeTerrainCapture = this.activeGpuMeshCapture != null && !this.activeGpuMeshCapture.task.ore;
            if (!activeTerrainCapture && this.gpuTerrainGeometryDirty && System.nanoTime() < this.preparationDeadlineNanos)
                scheduleGpuTerrainBatchBuilds();
            if (activeTerrainCapture || System.nanoTime() < this.preparationDeadlineNanos)
                processGpuTerrainBuildBudget();
        }
        if (!oreFirst && shows3dOres() && (this.activeGpuMeshCapture != null && this.activeGpuMeshCapture.task.ore
                || System.nanoTime() < this.preparationDeadlineNanos))
            processGpuOreBuildBudget();

        PoseStack pose = graphics;
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        Lighting.setupFor3DItems();

        pose.pushPose();
        try {
            applySceneTransform(pose, scale);
            processCompletedGpuSortBuilds();
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            RandomSource random = this.blockRenderRandom;

            if (shows3dTerrain()) {
                if (GPU_TERRAIN_VBO_ENABLED) {
                    if ((GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED) || (this.modelWarmupComplete
                            && !this.visibleRenderBatchesDirty)) {
                        renderTerrainBatches(mc, pose, buffers);
                    }
                } else if (GPU_CPU_FALLBACK_ENABLED) {
                    renderTerrainLayer(mc, pose, buffers, random, 0);
                    renderTerrainLayer(mc, pose, buffers, random, 1);
                    renderTerrainLayer(mc, pose, buffers, random, 2);
                    buffers.endBatch();
                }
            }

            if (shows3dOres()) {
                RenderSystem.disableDepthTest();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, ORE_XRAY_ALPHA / 255.0F);
                try {
                    if (GPU_ORE_VBO_ENABLED && !this.gpuOreBatches.isEmpty()) {
                        Matrix4f oreGpuViewMatrix = composeViewMatrix(pose);
                        SortDirection direction = scannerSortDirection();
                        float cameraX = direction.x;
                        float cameraY = direction.y;
                        float cameraZ = direction.z;
                        this.gpuOreDrawEntries.clear();

                        Iterator<Map.Entry<Integer, Map<Integer, GpuRenderBatch>>> oreIterator = this.gpuOreBatches.entrySet()
                                .iterator();
                        while (oreIterator.hasNext()) {
                            Map.Entry<Integer, Map<Integer, GpuRenderBatch>> oreEntry = oreIterator.next();
                            int tileIndex = oreEntry.getKey();
                            Iterator<GpuRenderBatch> parts = oreEntry.getValue().values().iterator();
                            while (parts.hasNext()) {
                                GpuRenderBatch oreGpu = parts.next();
                                if (oreGpu.vertexBuffer.isInvalid()) {
                                    oreGpu.close();
                                    parts.remove();
                                    this.gpuOreDirtyTiles[tileIndex] = true;
                                    this.gpuOreGeometryDirty = true;
                                    continue;
                                }
                                if (!this.visibleOreGpuTiles[tileIndex] || !oreGpu.ready)
                                    continue;
                                if (!sortGpuBatchForCamera(tileIndex, true, oreGpu.renderType, oreGpu, cameraX,
                                        cameraY, cameraZ))
                                    continue;
                                this.gpuOreDrawEntries.add(Map.entry(tileIndex, oreGpu));
                            }
                            if (oreEntry.getValue().isEmpty())
                                oreIterator.remove();
                        }
                        this.gpuOreDrawEntries.sort(Comparator.comparingDouble(
                                (Map.Entry<Integer, GpuRenderBatch> entry) -> terrainBatchDepthSortKey(entry,
                                cameraX, cameraY, cameraZ)).reversed());
                        drawGpuTerrainBatches(oreGpuViewMatrix, ORE_XRAY_GPU, this.gpuOreDrawEntries);
                    }

                    boolean needsOreCpuFallback = !GPU_ORE_VBO_ENABLED;
                    if (GPU_ORE_VBO_ENABLED && GPU_CPU_FALLBACK_ENABLED) {
                        for (int tileIndex = 0; tileIndex < GPU_TILE_COUNT; tileIndex++) {
                            if (!this.visibleOreGpuTiles[tileIndex])
                                continue;
                            if (!isGpuOreTileReady(tileIndex)) {
                                needsOreCpuFallback = true;
                                break;
                            }
                        }
                    }
                    if (needsOreCpuFallback && (!GPU_ORE_VBO_ENABLED || GPU_CPU_FALLBACK_ENABLED)) {
                        if ((!shows3dTerrain() || this.modelWarmupComplete)
                                && this.oreModelWarmupComplete && !this.visibleRenderBatchesDirty) {
                            VertexConsumer oreConsumer = buffers.getBuffer(ORE_XRAY);
                            MultiBufferSource oreBuffers = renderType -> oreConsumer;
                            renderBatchedOre(mc, pose, oreBuffers, this.visibleOreBatch, GPU_ORE_VBO_ENABLED);
                        } else if (GPU_CPU_FALLBACK_ENABLED) {
                            renderOreLayer(mc, pose, buffers, random);
                        }
                        buffers.endBatch(ORE_XRAY);
                    }
                } finally {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RenderSystem.enableDepthTest();
                }
            }

            renderChunkOutlinePass(pose);
        } finally {
            pose.popPose();
            VertexBuffer.unbind();
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            Lighting.setupForFlatItems();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
        }
    }

    private void updateTerrainLodTier(float scale) {
        int nextTier;
        if (this.terrainLodTier < 0) {
            nextTier = scale >= GPU_LOD_FULL_SCALE ? 0
                    : scale >= GPU_LOD_REDUCED_SCALE ? 1 : 2;
        } else if (this.terrainLodTier == 0) {
            nextTier = scale < GPU_LOD_FULL_SCALE * 0.88F
                    ? (scale < GPU_LOD_REDUCED_SCALE * 0.88F ? 2 : 1) : 0;
        } else if (this.terrainLodTier == 1) {
            nextTier = scale > GPU_LOD_FULL_SCALE * 1.12F ? 0
                    : scale < GPU_LOD_REDUCED_SCALE * 0.88F ? 2 : 1;
        } else {
            nextTier = scale > GPU_LOD_FULL_SCALE * 1.12F ? 0
                    : scale > GPU_LOD_REDUCED_SCALE * 1.12F ? 1 : 2;
        }
        if (nextTier == this.terrainLodTier)
            return;
        this.terrainLodTier = nextTier;
        invalidateVisibleRenderBatches();
        invalidateTerrainDetailKeepingReady();
        if (gpuCacheDebugEnabled) {
            LOGGER.info("[VeinSensor] terrain LOD changed: tier={}, scale={}, detailedRadius={}",
                    nextTier, scale, nextTier == 0 ? THREE_D_MAX_GRID_SIZE : nextTier == 1
                    ? GPU_LOD_REDUCED_RADIUS : GPU_LOD_MINIMAL_RADIUS);
        }
    }

    private boolean shouldRenderTerrainBodyForChunk(int gridX, int gridZ) {
        if (this.terrainLodTier <= 0)
            return true;
        int start = GRID_CENTER - this.renderGridSize / 2, end = start + this.renderGridSize - 1;
        if (gridX == start || gridX == end || gridZ == start || gridZ == end)
            return true;
        int radius = Math.max(Math.abs(gridX - this.selectedGridX), Math.abs(gridZ - this.selectedGridZ));
        return radius <= (this.terrainLodTier == 1 ? GPU_LOD_REDUCED_RADIUS : GPU_LOD_MINIMAL_RADIUS);
    }

    private void updateVisibleChunkMask(float scale) {
        int currentSceneX = sceneX();
        int currentSceneY = sceneY();
        int currentSceneWidth = sceneWidth();
        int currentSceneHeight = sceneHeight();

        if (this.visibleChunkMaskValid && !hasVisibilityCameraMovedEnough(scale, currentSceneX, currentSceneY,
                currentSceneWidth, currentSceneHeight)) {
            return;
        }

        long visibilityStartedAt = System.nanoTime();
        boolean visibilityChanged = !this.visibleChunkMaskValid;
        Matrix4f matrix = sceneMatrix(scale);
        Vector4f projectedScratch = this.visibleMaskProjectionScratch;
        float guard = VISIBILITY_CULL_GUARD_PIXELS;
        float minScreenX = currentSceneX - guard;
        float minScreenY = currentSceneY - guard;
        float maxScreenX = currentSceneX + currentSceneWidth + guard;
        float maxScreenY = currentSceneY + currentSceneHeight + guard;
        int globalTopWorldY = Math.max(this.surfaceReferenceY, this.surfaceMinY);

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (!isGridCellInRenderRange(gx, gz)) {
                    if (this.visibleChunkMask[gx][gz])
                        visibilityChanged = true;
                    this.visibleChunkMask[gx][gz] = false;
                    if (cell != null) {
                        for (RenderSection section : cell.renderSections) {
                            if (section.visible)
                                visibilityChanged = true;
                            section.visible = false;
                        }
                    }
                    continue;
                }
                if (cell == null) {
                    this.visibleChunkMask[gx][gz] = false;
                    continue;
                }

                float chunkOriginX = (gx - GRID_CENTER) * 16.0F - 8.0F;
                float chunkOriginZ = (gz - GRID_CENTER) * 16.0F - 8.0F;
                int chunkBottomWorldY = this.worldBottomY;
                int chunkTopWorldY = Math.max(globalTopWorldY, cell.maxTopY);
                if (cell.minOreY != Integer.MAX_VALUE) {
                    chunkBottomWorldY = Math.min(chunkBottomWorldY, cell.minOreY);
                    chunkTopWorldY = Math.max(chunkTopWorldY, cell.maxOreY);
                }

                boolean chunkVisible = isProjectedAabbVisible(matrix, projectedScratch, chunkOriginX - 2.0F,
                        sceneYForWorldY(chunkBottomWorldY) - 3.0F, chunkOriginZ - 2.0F, chunkOriginX + 18.0F,
                        sceneYForWorldY(chunkTopWorldY) + 3.0F, chunkOriginZ + 18.0F, minScreenX, minScreenY,
                        maxScreenX, maxScreenY);
                if (this.visibleChunkMask[gx][gz] != chunkVisible) {
                    visibilityChanged = true;
                }
                this.visibleChunkMask[gx][gz] = chunkVisible;

                if (!chunkVisible) {
                    for (RenderSection section : cell.renderSections) {
                        if (section.visible)
                            visibilityChanged = true;
                        section.visible = false;
                    }
                    continue;
                }

                for (RenderSection section : cell.renderSections) {
                    float sectionY0 = Math.min(sceneYForWorldY(section.minWorldY), sceneYForWorldY(section.maxWorldY))
                            - 1.5F;
                    float sectionY1 = Math.max(sceneYForWorldY(section.minWorldY), sceneYForWorldY(section.maxWorldY))
                            + 1.5F;

                    boolean sectionVisible = isProjectedAabbVisible(matrix, projectedScratch, chunkOriginX
                            - 1.5F, sectionY0, chunkOriginZ - 1.5F, chunkOriginX + 17.5F, sectionY1, chunkOriginZ
                            + 17.5F, minScreenX, minScreenY, maxScreenX, maxScreenY);
                    if (section.visible != sectionVisible)
                        visibilityChanged = true;
                    section.visible = sectionVisible;
                }
            }
        }

        this.visibleMaskYaw = this.yaw;
        this.visibleMaskPitch = this.pitch;
        this.visibleMaskPanX = this.panX;
        this.visibleMaskPanY = this.panY;
        this.visibleMaskScale = scale;
        this.visibleMaskSceneX = currentSceneX;
        this.visibleMaskSceneY = currentSceneY;
        this.visibleMaskSceneWidth = currentSceneWidth;
        this.visibleMaskSceneHeight = currentSceneHeight;
        this.visibleChunkMaskValid = true;
        if (visibilityChanged)
            invalidateVisibleRenderBatches();
        this.renderProfiler.record(ProfileSection.VISIBILITY_CULL, System.nanoTime() - visibilityStartedAt);
    }

    private boolean hasVisibilityCameraMovedEnough(float scale, int currentSceneX, int currentSceneY, int currentSceneWidth,
            int currentSceneHeight) {
        if (this.visibleMaskSceneX != currentSceneX || this.visibleMaskSceneY != currentSceneY || this.visibleMaskSceneWidth != currentSceneWidth
                || this.visibleMaskSceneHeight != currentSceneHeight) {
            return true;
        }

        float yawDelta = Math.abs(Mth.wrapDegrees(this.yaw - this.visibleMaskYaw));
        float pitchDelta = Math.abs(this.pitch - this.visibleMaskPitch);
        float angleDeltaRadians = (float) Math.toRadians(yawDelta + pitchDelta);

        float verticalHalfRange = Math.max(8.0F,(this.surfaceReferenceY - this.worldBottomY) * 0.5F);
        float radius = (float) Math.sqrt(120.0F * 120.0F * 2.0F + verticalHalfRange * verticalHalfRange) + 16.0F;

        float effectiveScale = Math.max(Math.abs(scale), Math.abs(this.visibleMaskScale));
        float rotationMotionPixels = angleDeltaRadians * radius * effectiveScale;
        float scaleMotionPixels = Math.abs(scale - this.visibleMaskScale) * radius;
        float panMotionPixels = Math.max(Math.abs(this.panX - this.visibleMaskPanX), Math.abs(this.panY - this.visibleMaskPanY));

        return rotationMotionPixels + scaleMotionPixels + panMotionPixels
        >= VISIBILITY_UPDATE_SCREEN_DELTA;
    }

    private boolean isProjectedAabbVisible(Matrix4f matrix, Vector4f scratch, float x0, float y0, float z0,
            float x1, float y1, float z1, float minScreenX, float minScreenY, float maxScreenX, float maxScreenY) {
        float projectedMinX = Float.POSITIVE_INFINITY;
        float projectedMinY = Float.POSITIVE_INFINITY;
        float projectedMaxX = Float.NEGATIVE_INFINITY;
        float projectedMaxY = Float.NEGATIVE_INFINITY;

        for (int corner = 0; corner < 8; corner++) {
            float x = (corner & 1) == 0 ? x0 : x1;
            float y = (corner & 2) == 0 ? y0 : y1;
            float z = (corner & 4) == 0 ? z0 : z1;
            transformPoint(scratch, matrix, x, y, z, 1.0F);
            projectedMinX = Math.min(projectedMinX, scratch.x());
            projectedMinY = Math.min(projectedMinY, scratch.y());
            projectedMaxX = Math.max(projectedMaxX, scratch.x());
            projectedMaxY = Math.max(projectedMaxY, scratch.y());
        }

        return projectedMaxX >= minScreenX
                && projectedMinX <= maxScreenX
                && projectedMaxY >= minScreenY
                && projectedMinY <= maxScreenY;
    }

    private void clearVisibleRenderBatchContents() {
        this.visibleTerrainRenderTypes.clear();
        for (RenderTypeBatch batch : this.visibleTerrainFallbackBatches.values())
            clearRenderTypeBatch(batch);
        for (Map<RenderType, RenderTypeBatch> tileBatches : this.visibleTerrainTileBatches.values()) {
            for (RenderTypeBatch batch : tileBatches.values())
                clearRenderTypeBatch(batch);
        }
        this.visibleOreBatch.clear();
        this.visibleOreQuadArrays.clear();
    }

    private static void clearRenderTypeBatch(RenderTypeBatch batch) {
        batch.modelEntries.clear();
        batch.modelQuadArrays.clear();
        batch.fluidEntries.clear();
        batch.fluidProfiles.clear();
    }

    private static void appendRenderTypeBatch(RenderTypeBatch target, RenderTypeBatch source) {
        target.modelEntries.addAll(source.modelEntries);
        target.modelQuadArrays.addAll(source.modelQuadArrays);
        target.fluidEntries.addAll(source.fluidEntries);
        target.fluidProfiles.addAll(source.fluidProfiles);
    }

    private void invalidateVisibleRenderBatches() {
        this.visibleRenderBatchesDirty = true;
        this.visibleRenderListsDirty = true;
        clearVisibleRenderBatchContents();
    }

    private void invalidateTerrainDetailKeepingReady() {
        List<GpuRenderBatch> usable = new ArrayList<>();
        for (Map<TerrainBatchKey, GpuRenderBatch> tile : this.gpuTerrainBatches.values()) {
            for (GpuRenderBatch batch : tile.values()) {
                if (batch.ready && !batch.vertexBuffer.isInvalid())
                    usable.add(batch);
            }
        }
        invalidateGpuTerrainGeometry();
        for (GpuRenderBatch batch : usable)
            batch.ready = true;
    }

    private void invalidateGpuTerrainGeometry() {
        invalidateAsyncMeshGeneration();
        System.arraycopy(this.snapshotTileReady, 0, this.gpuTerrainDirtyTiles, 0, GPU_TILE_COUNT);
        this.gpuTerrainGeometryDirty = true;
        this.gpuTerrainSourceScanStarted = false;
        this.gpuTerrainSourceScanCursor = 0;
        this.gpuTerrainSourceChunkCursor = 0;
        this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                = 0;
        this.gpuTerrainActiveSourceBatches.clear();
        this.gpuTerrainBuildQueue.clear();
        this.gpuTerrainTileScanOrder.clear();
        this.gpuTerrainBuildCursor = 0;
        for (Map<TerrainBatchKey, GpuRenderBatch> tileBatches : this.gpuTerrainBatches.values()) {
            for (GpuRenderBatch batch : tileBatches.values())
                batch.ready = false;
        }
    }

    private void invalidateGpuOreGeometry() {
        invalidateAsyncMeshGeneration();
        if (this.localScan)
            System.arraycopy(this.localOreTileReady, 0, this.gpuOreDirtyTiles, 0, GPU_TILE_COUNT);
        else
            Arrays.fill(this.gpuOreDirtyTiles, true);
        this.gpuOreGeometryDirty = anyDirty(this.gpuOreDirtyTiles);
        this.gpuOreBuildQueue.clear();
        resetOreSourceScan();
        this.gpuOreBuildCursor = 0;
        this.gpuOreBuildQueueInitialized = false;
        Arrays.fill(this.gpuOreFailedTiles, false);
        for (Map<Integer, GpuRenderBatch> parts : this.gpuOreBatches.values())
            for (GpuRenderBatch batch : parts.values())
                batch.ready = false;
    }

    private void invalidateGpuOreTiles(BitSet dirtyTiles) {
        if (dirtyTiles == null || dirtyTiles.isEmpty())
            return;
        invalidateAsyncMeshGeneration();
        for (int tileIndex = dirtyTiles.nextSetBit(0); tileIndex >= 0;
                tileIndex = dirtyTiles.nextSetBit(tileIndex + 1)) {
            if (tileIndex >= GPU_TILE_COUNT || (this.localScan && !this.localOreTileReady[tileIndex]))
                continue;
            this.gpuOreDirtyTiles[tileIndex] = true;
            this.gpuOreFailedTiles[tileIndex] = false;
            Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.get(tileIndex);
            if (parts != null)
                for (GpuRenderBatch batch : parts.values())
                    batch.ready = false;
        }
        this.gpuOreGeometryDirty = anyDirty(this.gpuOreDirtyTiles);
        this.gpuOreBuildQueue.clear();
        resetOreSourceScan();
        this.gpuOreBuildCursor = 0;
        this.gpuOreBuildQueueInitialized = false;
    }

    private static boolean anyDirty(boolean[] flags) {
        for (boolean dirty : flags)
            if (dirty)
                return true;
        return false;
    }

    private void clearGpuTerrainBatches() {
        Arrays.fill(this.gpuTerrainRetryCount, 0);
        this.gpuTerrainBuildQueue.clear();
        this.gpuTerrainTileScanOrder.clear();
        this.gpuTerrainBuildCursor = 0;
        this.gpuTerrainSourceScanCursor = 0;
        this.gpuTerrainSourceChunkCursor = 0;
        this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                = 0;
        this.gpuTerrainSourceScanStarted = false;
        this.gpuTerrainActiveSourceBatches.clear();
        for (Map<TerrainBatchKey, GpuRenderBatch> tileBatches : this.gpuTerrainBatches.values()) {
            for (GpuRenderBatch batch : tileBatches.values())
                batch.close();
        }
        this.gpuTerrainBatches.clear();
        for (Map<Integer, GpuRenderBatch> parts : this.gpuOreBatches.values())
            for (GpuRenderBatch batch : parts.values())
                batch.close();
        this.gpuOreBatches.clear();
        this.gpuOreBuildQueue.clear();
        resetOreSourceScan();
        this.gpuOreBuildCursor = 0;
        this.gpuOreBuildQueueInitialized = false;
        Arrays.fill(this.gpuOreFailedTiles, false);
        Arrays.fill(this.visibleOreGpuTiles, false);
        this.gpuTerrainGeometryDirty = true;
        this.gpuOreGeometryDirty = true;
    }

    private void rebuildVisibleRenderLists() {
        this.visibleRenderSections.clear();
        this.visibleTerrainBodyEntries.clear();
        this.visibleTerrainSurfaceEntries.clear();
        this.visibleTerrainBottomEntries.clear();
        this.visibleOreFallbackEntries.clear();
        Arrays.fill(this.visibleOreGpuTiles, false);

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                if (!this.visibleChunkMask[gx][gz])
                    continue;
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;

                for (RenderSection section : cell.renderSections) {
                    if (!section.visible)
                        continue;
                    this.visibleRenderSections.add(section);
                    if (shows3dTerrain() && !(GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED)) {
                        if (shouldRenderTerrainBodyForChunk(gx, gz)) {
                            this.visibleTerrainBodyEntries.addAll(section.terrainBodyEntries);
                        }
                        this.visibleTerrainSurfaceEntries.addAll(section.terrainSurfaceEntries);
                        if (this.terrainBottomVisible) {
                            this.visibleTerrainBottomEntries.addAll(section.terrainBottomEntries);
                        }
                    }
                    if (shows3dOres()) {
                        if (!section.oreEntries.isEmpty()) {
                            this.visibleOreGpuTiles[section.gpuTileIndex] = true;
                        }
                        if (!(GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED))
                            this.visibleOreFallbackEntries.addAll(section.oreEntries);
                    }
                }
            }
        }

        this.visibleRenderListsDirty = false;
    }

    private void rebuildVisibleRenderBatches(Minecraft mc) {
        long rebuildStartedAt = System.nanoTime();
        clearVisibleRenderBatchContents();

        for (RenderSection section : this.visibleRenderSections) {
            if (shows3dTerrain()) {
                Map<RenderType, RenderTypeBatch> sectionBatches = new LinkedHashMap<>();
                if (shouldRenderTerrainBodyForChunk(section.gridX, section.gridZ)) {
                    addEntriesToRenderTypeBatches(mc, section.terrainBodyEntries, sectionBatches);
                }
                addEntriesToRenderTypeBatches(mc, section.terrainSurfaceEntries, sectionBatches);
                if (this.terrainBottomVisible) {
                    addEntriesToRenderTypeBatches(mc, section.terrainBottomEntries, sectionBatches);
                }

                for (Map.Entry<RenderType, RenderTypeBatch> sectionBatchEntry : sectionBatches.entrySet()) {
                    RenderType renderType = sectionBatchEntry.getKey();
                    RenderTypeBatch sectionBatch = sectionBatchEntry.getValue();
                    if (sectionBatch.modelEntries.isEmpty() && sectionBatch.fluidEntries.isEmpty())
                        continue;
                    this.visibleTerrainRenderTypes.put(renderType, Boolean.TRUE);

                    if (isGpuCacheableTerrainType(renderType)) {
                        Map<RenderType, RenderTypeBatch> tileBatches = this.visibleTerrainTileBatches.computeIfAbsent(section
                                .gpuTileIndex, ignored -> new LinkedHashMap<>());
                        RenderTypeBatch tileBatch = tileBatches.computeIfAbsent(renderType, ignored -> new RenderTypeBatch());
                        appendRenderTypeBatch(tileBatch, sectionBatch);
                    } else {
                        RenderTypeBatch fallbackBatch = this.visibleTerrainFallbackBatches.computeIfAbsent(renderType,
                                ignored -> new RenderTypeBatch());
                        appendRenderTypeBatch(fallbackBatch, sectionBatch);
                    }
                }
            }

            if (shows3dOres() && this.oreModelWarmupComplete) {
                for (BlockRenderEntry entry : section.oreEntries) {
                    if (entry.visibleFaceMask == 0)
                        continue;
                    BlockModelRenderData data = ensureEntryModelData(mc, entry);
                    if (data == null)
                        continue;

                    for (RenderType renderType : data.renderTypes) {
                        CachedBlockQuadSet quadSet = data.quadsByRenderType.get(renderType);
                        BakedQuad[] quadArray = quadSet == null ? null
                                : quadSet.getVisibleQuads(entry.visibleFaceMask);
                        if (data.quadCacheComplete && quadArray != null && quadArray.length == 0)
                            continue;
                        this.visibleOreBatch.add(entry);
                        this.visibleOreQuadArrays.add(quadArray);
                    }
                }
            }
        }

        this.visibleTerrainTileBatches.entrySet().removeIf(tileEntry -> tileEntry.getValue().isEmpty());
        this.visibleRenderBatchesDirty = false;
        long entries = (long) this.visibleTerrainBodyEntries.size() + this.visibleTerrainSurfaceEntries.size()
                + this.visibleTerrainBottomEntries.size() + this.visibleOreFallbackEntries.size();
        long quadCount = 0L;
        for (BakedQuad[] quads : this.visibleOreQuadArrays)
            if (quads != null)
                quadCount += quads.length;
        for (RenderTypeBatch batch : this.visibleTerrainFallbackBatches.values()) {
            for (BakedQuad[] quads : batch.modelQuadArrays)
                if (quads != null)
                    quadCount += quads.length;
        }
        for (Map<RenderType, RenderTypeBatch> tile : this.visibleTerrainTileBatches.values()) {
            for (RenderTypeBatch batch : tile.values()) {
                for (BakedQuad[] quads : batch.modelQuadArrays)
                    if (quads != null)
                        quadCount += quads.length;
            }
        }
        this.renderProfiler.setSceneCounts(entries, this.visibleRenderSections.size(),
                this.visibleTerrainTileBatches.size(), quadCount);
        this.renderProfiler.record(ProfileSection.VISIBLE_BATCH_REBUILD, System.nanoTime() - rebuildStartedAt);
    }

    private void buildGpuTerrainTileScanOrder() {
        this.gpuTerrainTileScanOrder.clear();

        BitSet pendingTerrainTiles = new BitSet(GPU_TILE_COUNT);
        for (PendingGpuMeshBuild pending : this.pendingGpuMeshBuilds.values()) {
            if (!pending.task.ore)
                pendingTerrainTiles.set(pending.task.tileIndex);
        }
        for (int tileIndex = 0; tileIndex < GPU_TILE_COUNT; tileIndex++) {
            if (!pendingTerrainTiles.get(tileIndex)
                    && this.snapshotTileReady[tileIndex] && this.gpuTerrainDirtyTiles[tileIndex]
                    && (!this.visibleTilesOnly || isGpuTerrainTileVisible(tileIndex)))
                this.gpuTerrainTileScanOrder.add(tileIndex);
        }
        this.gpuTerrainTileScanOrder.sort(Comparator
                .comparingInt(this::gpuTileDistanceFromCenter)
                .thenComparingInt(tileIndex -> isGpuTerrainTileVisible(tileIndex) ? 0 : 1)
                .thenComparingInt(Integer::intValue));
    }

    private boolean isGpuTerrainTileVisible(int tileIndex) {
        int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
        int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
        int startX = tileX * GPU_TILE_CHUNKS;
        int startZ = tileZ * GPU_TILE_CHUNKS;
        int endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
        int endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
        for (int gx = startX; gx < endX; gx++) {
            for (int gz = startZ; gz < endZ; gz++) {
                if (this.visibleChunkMask[gx][gz])
                    return true;
            }
        }
        return false;
    }

    private int gpuTileDistanceFromCenter(int tileIndex) {
        int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
        int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
        int centerGridX = tileX * GPU_TILE_CHUNKS + GPU_TILE_CHUNKS / 2;
        int centerGridZ = tileZ * GPU_TILE_CHUNKS + GPU_TILE_CHUNKS / 2;
        int minX = tileX * GPU_TILE_CHUNKS;
        int minZ = tileZ * GPU_TILE_CHUNKS;
        int maxX = Math.min(GRID_SIZE - 1, minX + GPU_TILE_CHUNKS - 1);
        int maxZ = Math.min(GRID_SIZE - 1, minZ + GPU_TILE_CHUNKS - 1);
        int dx = Math.max(0, Math.max(minX - GRID_CENTER, GRID_CENTER - maxX));
        int dz = Math.max(0, Math.max(minZ - GRID_CENTER, GRID_CENTER - maxZ));
        return Math.max(dx, dz);
    }

    private void scheduleGpuTerrainBatchBuilds() {
        if (!shows3dTerrain())
            return;
        if (!this.gpuTerrainGeometryDirty)
            return;

        if (this.gpuTerrainBuildCursor < this.gpuTerrainBuildQueue.size())
            return;

        if (!this.gpuTerrainSourceScanStarted) {
            this.gpuTerrainBuildQueue.clear();
            this.gpuTerrainBuildCursor = 0;
            this.gpuTerrainSourceScanCursor = 0;
            this.gpuTerrainSourceChunkCursor = 0;
            this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                    = 0;
            this.gpuTerrainActiveSourceBatches.clear();
            buildGpuTerrainTileScanOrder();
            this.gpuTerrainSourceScanStarted = true;
        }

        Minecraft mc = this.minecraft == null ? Minecraft.getInstance() : this.minecraft;
        long scanStartedAt = System.nanoTime();
        while (this.gpuTerrainSourceScanCursor < this.gpuTerrainTileScanOrder.size()) {
            int tileIndex = this.gpuTerrainTileScanOrder.get(this.gpuTerrainSourceScanCursor);
            int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
            int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
            int startX = tileX * GPU_TILE_CHUNKS;
            int startZ = tileZ * GPU_TILE_CHUNKS;
            int endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
            int endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
            int tileWidthZ = endZ - startZ;
            int tileChunkCount = (endX - startX) * tileWidthZ;

            if (this.gpuTerrainSourceChunkCursor >= tileChunkCount) {
                finishGpuTerrainTileScan(tileIndex, this.gpuTerrainActiveSourceBatches);
                this.gpuTerrainActiveSourceBatches.clear();
                this.gpuTerrainSourceScanCursor++;
                this.gpuTerrainSourceChunkCursor = 0;
                this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                        = 0;
                if (this.gpuTerrainBuildCursor < this.gpuTerrainBuildQueue.size())
                    break;
                continue;
            }

            if (System.nanoTime() >= this.preparationDeadlineNanos)
                break;

            int localX = this.gpuTerrainSourceChunkCursor / tileWidthZ;
            int localZ = this.gpuTerrainSourceChunkCursor % tileWidthZ;
            int gx = startX + localX;
            int gz = startZ + localZ;
            ChunkCell cell = this.cells[gx][gz];
            if (cell == null || !isGridCellInRenderRange(gx, gz)
                    || this.gpuTerrainSourceSectionCursor >= cell.renderSections.size()) {
                this.gpuTerrainSourceChunkCursor++;
                this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                        = 0;
                continue;
            }
            RenderSection section = cell.renderSections.get(this.gpuTerrainSourceSectionCursor);
            List<BlockRenderEntry> entries = switch (this.gpuTerrainSourceLayerCursor) {
                case 0 -> shouldRenderTerrainBodyForChunk(gx, gz) ? section.terrainBodyEntries : List.of();
                case 1 -> section.terrainSurfaceEntries;
                default -> this.terrainBottomVisible ? section.terrainBottomEntries : List.of();
            };
            if (this.gpuTerrainSourceEntryCursor < entries.size()) {
                addEntryToRenderTypeBatches(mc, entries.get(this.gpuTerrainSourceEntryCursor++), this.gpuTerrainActiveSourceBatches);
            } else {
                this.gpuTerrainSourceEntryCursor = 0;
                if (++this.gpuTerrainSourceLayerCursor == 3) {
                    this.gpuTerrainSourceLayerCursor = 0;
                    this.gpuTerrainSourceSectionCursor++;
                }
            }
        }

        if (this.gpuTerrainSourceScanCursor >= this.gpuTerrainTileScanOrder.size()) {
            this.gpuTerrainSourceScanStarted = false;
            this.gpuTerrainGeometryDirty = anyDirty(this.gpuTerrainDirtyTiles);
        }
    }

    private static List<RenderTypeBatch> splitTerrainBatch(RenderTypeBatch source) {
        long total = source.fluidEntries.size();
        boolean allSupported = true;
        for (BakedQuad[] quads : source.modelQuadArrays) {
            if (quads == null)
                allSupported = false;
            else
                total += quads.length;
        }
        if (allSupported && total <= TERRAIN_BATCH_QUAD_LIMIT)
            return List.of(source);

        List<RenderTypeBatch> parts = new ArrayList<>();
        RenderTypeBatch part = new RenderTypeBatch();
        int used = 0;
        for (int i = 0; i < source.modelEntries.size(); i++) {
            BlockRenderEntry entry = source.modelEntries.get(i);
            BakedQuad[] quads = source.modelQuadArrays.get(i);
            if (quads == null) {
                RenderTypeBatch unsupported = new RenderTypeBatch();
                unsupported.modelEntries.add(entry);
                unsupported.modelQuadArrays.add(null);
                parts.add(unsupported);
                continue;
            }
            for (int offset = 0; offset < quads.length;) {
                if (used == TERRAIN_BATCH_QUAD_LIMIT) {
                    parts.add(part);
                    part = new RenderTypeBatch();
                    used = 0;
                }
                int take = Math.min(quads.length - offset, TERRAIN_BATCH_QUAD_LIMIT - used);
                part.modelEntries.add(entry);
                part.modelQuadArrays.add(offset == 0 && take == quads.length ? quads
                        : Arrays.copyOfRange(quads, offset, offset + take));
                offset += take;
                used += take;
            }
        }
        for (int i = 0; i < source.fluidEntries.size(); i++) {
            if (used == TERRAIN_BATCH_QUAD_LIMIT) {
                parts.add(part);
                part = new RenderTypeBatch();
                used = 0;
            }
            part.fluidEntries.add(source.fluidEntries.get(i));
            part.fluidProfiles.add(source.fluidProfiles.get(i));
            used++;
        }
        if (used > 0)
            parts.add(part);
        return parts;
    }

    private void finishGpuTerrainTileScan(int tileIndex, Map<RenderType, RenderTypeBatch> tileSourceBatches) {
        HashSet<TerrainBatchKey> scheduledTypes = new HashSet<>();
        for (Map.Entry<RenderType, RenderTypeBatch> batchEntry : tileSourceBatches.entrySet()) {
            RenderType renderType = batchEntry.getKey();
            RenderTypeBatch batch = batchEntry.getValue();
            if (batch.modelEntries.isEmpty() && batch.fluidEntries.isEmpty())
                continue;
            if (!isGpuCacheableTerrainType(renderType)) {
                continue;
            }

            List<RenderTypeBatch> parts = splitTerrainBatch(batch);
            for (int part = 0; part < parts.size(); part++) {
                GpuRenderBuildTask task = new GpuRenderBuildTask(tileIndex, renderType, parts.get(part), false,
                        part);
                scheduledTypes.add(task.terrainKey());
                this.gpuTerrainBuildQueue.add(task);
            }
        }

        Map<TerrainBatchKey, GpuRenderBatch> existingTileBatches = this.gpuTerrainBatches.get(tileIndex);
        if (existingTileBatches != null) {
            for (TerrainBatchKey cachedType : new ArrayList<>(existingTileBatches.keySet())) {
                if (!scheduledTypes.contains(cachedType)) {
                    GpuRenderBatch removed = existingTileBatches.remove(cachedType);
                    if (removed != null)
                        removed.close();
                }
            }
            if (existingTileBatches.isEmpty())
                this.gpuTerrainBatches.remove(tileIndex);
        }
        this.gpuTerrainDirtyTiles[tileIndex] = false;
        this.gpuTerrainGeometryDirty = anyDirty(this.gpuTerrainDirtyTiles);
    }

    private void processGpuTerrainBuildBudget() {
        if (!shows3dTerrain())
            return;
        processCompletedGpuMeshBuilds();
        if (this.meshWorkersClosed || this.meshWorkerExecutor.isShutdown())
            return;

        if (this.activeGpuMeshCapture != null) {
            if (this.activeGpuMeshCapture.task.ore)
                return;
            if (!advanceGpuMeshCapture(this.activeGpuMeshCapture))
                return;
            finishGpuMeshCapture(this.activeGpuMeshCapture);
            this.activeGpuMeshCapture = null;
            return;
        }

        if (this.gpuTerrainBuildCursor >= this.gpuTerrainBuildQueue.size()
                || this.pendingGpuMeshBuilds.size() >= MESH_MAX_IN_FLIGHT_BUILDS) {
            if (this.gpuTerrainBuildCursor >= this.gpuTerrainBuildQueue.size()) {
                this.gpuTerrainBuildQueue.clear();
                this.gpuTerrainBuildCursor = 0;
            }
            return;
        }

        GpuRenderBuildTask task = this.gpuTerrainBuildQueue.get(this.gpuTerrainBuildCursor);
        if (task == null) {
            this.gpuTerrainBuildCursor++;
            return;
        }
        long taskId = this.nextMeshBuildTaskId.getAndIncrement();
        this.activeGpuMeshCapture = new GpuMeshCapture(task, taskId, this.meshGenerationId, this.meshGenerationToken);
        if (advanceGpuMeshCapture(this.activeGpuMeshCapture)) {
            finishGpuMeshCapture(this.activeGpuMeshCapture);
            this.activeGpuMeshCapture = null;
        }
    }

    private static final int MAX_QUAD_TEMPLATES = 8192;
    private final IdentityHashMap<BakedQuad, BakedQuad> quadTemplates = new IdentityHashMap<>();

    private static boolean isStaticSimpleModel(BlockModelRenderData data, BlockState state) {
        return data != null && data.model.getClass() == net.minecraft.client.resources.model.SimpleBakedModel.class
                && data.modelData == ModelData.EMPTY && !state.hasBlockEntity();
    }

    private BakedQuad captureQuadTemplate(BakedQuad quad, int[] vertices, BlockRenderEntry entry) {
        boolean share = isStaticSimpleModel(entry.modelRenderData, entry.state);
        BakedQuad cached = share ? this.quadTemplates.get(quad) : null;
        if (cached != null)
            return cached;
        BakedQuad snapshot = new BakedQuad(vertices.clone(), quad.getTintIndex(),
                quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());

        if (share && this.quadTemplates.size() < MAX_QUAD_TEMPLATES)
            this.quadTemplates.put(quad, snapshot);
        return snapshot;
    }

    private boolean advanceGpuMeshCapture(GpuMeshCapture capture) {
        if (capture == null || capture.unsupported)
            return true;
        long startedAt = System.nanoTime();
        int processedQuads = 0;
        RenderTypeBatch batch = capture.task.batch;
        Minecraft mc = this.minecraft == null ? Minecraft.getInstance() : this.minecraft;

        while (capture.entryCursor < batch.modelEntries.size()
                && processedQuads < this.preparationCaptureLimit
                && (processedQuads == 0 || System.nanoTime() < this.preparationDeadlineNanos)) {
            BlockRenderEntry entry = batch.modelEntries.get(capture.entryCursor);
            BlockModelRenderData data = entry.modelRenderData;
            BakedQuad[] quads = batch.modelQuadArrays.get(capture.entryCursor);
            if (data == null || !data.quadCacheComplete || quads == null) {
                capture.unsupported = true;
                break;
            }
            if (capture.currentQuads == null)
                capture.currentQuads = new ArrayList<>(quads.length);

            while (capture.quadCursor < quads.length
                    && processedQuads < this.preparationCaptureLimit
                    && (processedQuads == 0 || System.nanoTime() < this.preparationDeadlineNanos)) {
                BakedQuad quad = quads[capture.quadCursor++];
                if (quad == null)
                    continue;
                int[] sourceVertices = quad.getVertices();
                if (sourceVertices == null || sourceVertices.length != BLOCK_VERTEX_STRIDE_INTS * 4
                        || capture.fluidQuadCount + capture.copiedModelQuadCount + 1L > GPU_MAX_QUADS_PER_BATCH) {
                    capture.unsupported = true;
                    break;
                }
                boolean greedyMergeSafe = !needsQuadSorting(capture.task.renderType)
                        && isGreedyMergeSafe(quad);
                if (greedyMergeSafe)
                    capture.safeGreedyQuadCount++;
                TextureAtlasSprite sprite = quad.getSprite();
                BakedQuad snapshot = captureQuadTemplate(quad, sourceVertices, entry);
                float centerU = sprite == null ? 0.0F : (sprite.getU0() + sprite.getU1()) * 0.5F;
                float centerV = sprite == null ? 0.0F : (sprite.getV0() + sprite.getV1()) * 0.5F;
                capture.currentQuads.add(new WorkerQuadInput(snapshot, getBlockQuadTint(mc, entry, quad),
                        greedyMergeSafe, centerU, centerV));
                capture.copiedModelQuadCount++;
                processedQuads++;
            }
            if (capture.unsupported)
                break;
            if (capture.quadCursor >= quads.length) {
                if (!capture.currentQuads.isEmpty()) {
                    capture.blocks.add(new WorkerBlockInput(capture.entryCursor, entry.x, entry.y,
                            entry.z, List.copyOf(capture.currentQuads)));
                }
                capture.currentQuads = null;
                capture.quadCursor = 0;
                capture.entryCursor++;
            }
        }
        this.renderProfiler.record(ProfileSection.MESH_CAPTURE, System.nanoTime() - startedAt);
        return capture.isComplete();
    }

    private void finishGpuMeshCapture(GpuMeshCapture capture) {
        if (capture == null)
            return;
        WorkerMeshBuildInput input = capture.toInput(scannerSortDirection());
        if (input == null) {
            this.renderProfiler.addWorkerFailure();
            gpuTerrainFailedTask(capture.task);
            LOGGER.warn("[VeinSensor] {} GPU mesh capture rejected; tile={}, type={}, modelQuads={}, fluidQuads={}, limit={}",
                    capture.task.ore ? "ore" : "terrain", capture.task.tileIndex, capture.task.renderType,
                    capture.copiedModelQuadCount, capture.fluidQuadCount, GPU_MAX_QUADS_PER_BATCH);
            advanceGpuMeshBuildCursor(capture.task);
            return;
        }

        this.pendingGpuMeshBuilds.put(capture.taskId,
                new PendingGpuMeshBuild(capture.task, capture.generationId));
        try {
            this.meshWorkerExecutor.execute(() -> {
                try {
                    publishGpuMeshBuildResult(buildWorkerMesh(input), input);
                } catch (Throwable failure) {
                    if (failure instanceof VirtualMachineError fatal)
                        throw fatal;
                    if (failure instanceof ThreadDeath fatal)
                        throw fatal;
                    publishGpuMeshBuildResult(WorkerMeshBuildResult.failed(input.taskId, input.generationId),
                            input);
                    LOGGER.error("[VeinSensor] asynchronous mesh worker failed for task {}", input.taskId,
                            failure);
                }
            });
        } catch (RejectedExecutionException rejected) {
            this.renderProfiler.addQueueRejection();
            this.pendingGpuMeshBuilds.remove(capture.taskId);

            return;
        }
        advanceGpuMeshBuildCursor(capture.task);
    }

    private void publishGpuMeshBuildResult(WorkerMeshBuildResult result, WorkerMeshBuildInput input) {
        if (result == null)
            return;
        if (input.generationToken.get() != input.generationId) {
            result.close();
            return;
        }
        this.completedGpuMeshBuilds.offer(result);
        if (input.generationToken.get() != input.generationId && this.completedGpuMeshBuilds.remove(result)) {
            result.close();
        }
    }

    private void advanceGpuMeshBuildCursor(GpuRenderBuildTask task) {
        if (task.ore) {
            if (++this.currentOrePart >= this.currentOreParts.size()) {
                this.gpuOreDirtyTiles[task.tileIndex] = false;
                this.gpuOreBuildCursor++;
                resetOreSourceScan();
            }
        } else {
            if (this.gpuTerrainBuildCursor < this.gpuTerrainBuildQueue.size()) {
                this.gpuTerrainBuildQueue.set(this.gpuTerrainBuildCursor, null);
            }
            this.gpuTerrainBuildCursor++;
            if (this.gpuTerrainBuildCursor >= this.gpuTerrainBuildQueue.size()) {
                this.gpuTerrainBuildQueue.clear();
                this.gpuTerrainBuildCursor = 0;
            }
        }
    }

    private int gpuMeshUploadsThisFrame;

    private void processCompletedGpuMeshBuilds() {
        int processed = this.gpuMeshUploadsThisFrame;
        while (processed < GPU_BATCH_UPLOADS_PER_FRAME) {
            WorkerMeshBuildResult result = this.completedGpuMeshBuilds.poll();
            if (result == null)
                break;
            processed++;
            this.gpuMeshUploadsThisFrame = processed;
            try {
                PendingGpuMeshBuild pending = this.pendingGpuMeshBuilds.remove(result.taskId);
                if (pending == null || result.generationId != this.meshGenerationId
                        || pending.generationId != this.meshGenerationId) {
                    this.renderProfiler.addStaleResult();
                    continue;
                }
                if (result.quadCount == -2) {
                    this.renderProfiler.addStaleResult();
                    markGpuTaskDirty(pending.task);
                    continue;
                }
                if (result.quadCount < 0) {
                    this.renderProfiler.addWorkerFailure();
                    this.gpuTerrainFailedTask(pending.task);
                    continue;
                }
                this.renderProfiler.record(ProfileSection.MESH_WORKER, result.buildNanos);
                this.renderProfiler.addWorkerBuild(result.quadCount, result.outputBytes);
                this.renderProfiler.addGreedyReduction(result.sourceQuadCount, result.quadCount);
                try {
                    uploadPreparedGpuTerrainBatch(pending.task, result);
                } catch (RuntimeException failure) {
                    this.renderProfiler.addWorkerFailure();
                    gpuTerrainFailedTask(pending.task);
                    {
                        LOGGER.warn("[VeinSensor] {} GPU async upload failed: tile={}, type={}",
                                pending.task.ore ? "ore" : "terrain", pending.task.tileIndex, pending.task.renderType,
                                failure);
                    }
                }
            } finally {
                result.close();
            }
        }
    }

    private void gpuTerrainFailedTask(GpuRenderBuildTask task) {
        if (task.tileIndex < 0 || task.tileIndex >= GPU_TILE_COUNT)
            return;
        if (task.ore) {
            removeOrePart(task.tileIndex, task.part);
            this.gpuOreFailedTiles[task.tileIndex] = true;
        } else {
            Map<TerrainBatchKey, GpuRenderBatch> tile = this.gpuTerrainBatches.get(task.tileIndex);
            GpuRenderBatch old = tile == null ? null : tile.get(task.terrainKey());
            if (old == null || !old.ready || old.vertexBuffer.isInvalid())
                removeGpuTerrainBatch(task.tileIndex, task.terrainKey());
            if (!this.gpuTerrainDirtyTiles[task.tileIndex]
                    && this.gpuTerrainRetryCount[task.tileIndex] < GPU_TERRAIN_MAX_RETRIES) {
                this.gpuTerrainRetryCount[task.tileIndex]++;
                this.gpuTerrainDirtyTiles[task.tileIndex] = true;
            }
            this.gpuTerrainGeometryDirty = anyDirty(this.gpuTerrainDirtyTiles);
        }
        LOGGER.warn("[VeinSensor] {} GPU async mesh build returned an invalid result: tile={}, type={}",
                task.ore ? "ore" : "terrain", task.tileIndex, task.renderType);
    }

    private void uploadPreparedGpuTerrainBatch(GpuRenderBuildTask task, WorkerMeshBuildResult result) {
        if (result.quadCount > 0 && result.meshData == null) {
            gpuTerrainFailedTask(task);
            return;
        }
        if (result.quadCount == 0) {
            if (task.ore) {
                removeOrePart(task.tileIndex, task.part);
            } else {
                removeGpuTerrainBatch(task.tileIndex, task.terrainKey());
            }
            return;
        }

        Map<TerrainBatchKey, GpuRenderBatch> terrainTileBatches = null;
        GpuRenderBatch existing;
        if (task.ore) {
            existing = getOrePart(task.tileIndex, task.part);
        } else {
            terrainTileBatches = this.gpuTerrainBatches.computeIfAbsent(task.tileIndex,
                    ignored -> new LinkedHashMap<>());
            existing = terrainTileBatches.get(task.terrainKey());
        }

        VertexBuffer vertexBuffer = new VertexBuffer();
        try {
            uploadMeshToVertexBuffer(vertexBuffer, result.takeBuffer());
        } catch (RuntimeException | Error failure) {
            vertexBuffer.close();
            throw failure;
        }
        GpuRenderBatch created = new GpuRenderBatch(task.renderType, vertexBuffer, result.quadCount,
                result.outputBytes, result.sortState);
        if (task.ore) {
            setTerrainBatchBounds(created, task);
            this.gpuOreBatches.computeIfAbsent(task.tileIndex, ignored -> new LinkedHashMap<>()).put(task.part,
                    created);
        }
        else {
            setTerrainBatchBounds(created, task);
            terrainTileBatches.put(task.terrainKey(), created);
        }
        if (existing != null)
            existing.close();
    }

    private static void setTerrainBatchBounds(GpuRenderBatch gpu, GpuRenderBuildTask task) {
        gpu.terrainPart = task.part;
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY,
                minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY,
                maxZ = Float.NEGATIVE_INFINITY;
        for (List<BlockRenderEntry> entries : List.of(task.batch.modelEntries, task.batch.fluidEntries)) {
            for (BlockRenderEntry entry : entries) {
                minX = Math.min(minX, entry.x);
                maxX = Math.max(maxX, entry.x + 1);
                minY = Math.min(minY, entry.y);
                maxY = Math.max(maxY, entry.y + 1);
                minZ = Math.min(minZ, entry.z);
                maxZ = Math.max(maxZ, entry.z + 1);
            }
        }
        gpu.terrainCenterX = (minX + maxX) * 0.5F;
        gpu.terrainCenterY = (minY + maxY) * 0.5F;
        gpu.terrainCenterZ = (minZ + maxZ) * 0.5F;
    }

    private double terrainBatchDepthSortKey(Map.Entry<Integer, GpuRenderBatch> entry,
            float cameraX, float cameraY, float cameraZ) {
        GpuRenderBatch batch = entry.getValue();
        if (!Float.isFinite(batch.terrainCenterX)) {
            return gpuTileDepthSortKey(entry.getKey(), cameraX, cameraY, cameraZ);
        }
        return - (double) batch.terrainCenterX * cameraX
                - (double) batch.terrainCenterY * cameraY - (double) batch.terrainCenterZ * cameraZ;
    }

    private void markGpuTaskDirty(GpuRenderBuildTask task) {
        if (task == null || task.tileIndex < 0 || task.tileIndex >= GPU_TILE_COUNT)
            return;
        if (task.ore) {
            this.gpuOreDirtyTiles[task.tileIndex] = true;
            this.gpuOreFailedTiles[task.tileIndex] = false;
            this.gpuOreGeometryDirty = true;
        } else {
            this.gpuTerrainDirtyTiles[task.tileIndex] = true;
            this.gpuTerrainGeometryDirty = true;
        }
    }

    private void invalidateAsyncMeshGeneration() {
        if (this.activeGpuMeshCapture != null)
            markGpuTaskDirty(this.activeGpuMeshCapture.task);
        for (PendingGpuMeshBuild pending : this.pendingGpuMeshBuilds.values())
            markGpuTaskDirty(pending.task);
        for (int i = this.gpuTerrainBuildCursor; i < this.gpuTerrainBuildQueue.size(); i++) {
            markGpuTaskDirty(this.gpuTerrainBuildQueue.get(i));
        }
        for (int i = this.gpuOreBuildCursor; i < this.gpuOreBuildQueue.size(); i++) {
            int tileIndex = this.gpuOreBuildQueue.get(i);
            if (tileIndex >= 0 && tileIndex < GPU_TILE_COUNT) {
                this.gpuOreDirtyTiles[tileIndex] = true;
                this.gpuOreFailedTiles[tileIndex] = false;
            }
        }

        this.meshGenerationId++;
        this.meshGenerationToken.set(this.meshGenerationId);
        for (Map<TerrainBatchKey, GpuRenderBatch> tile : this.gpuTerrainBatches.values()) {
            for (GpuRenderBatch batch : tile.values()) {
                batch.sortInFlight = false;
                batch.sortRevision++;
            }
        }
        for (Map<Integer, GpuRenderBatch> parts : this.gpuOreBatches.values()) {
            for (GpuRenderBatch batch : parts.values()) {
                batch.sortInFlight = false;
                batch.sortRevision++;
            }
        }
        GpuSortBuildResult abandonedSort;
        while ((abandonedSort = this.completedGpuSortBuilds.poll()) != null)
            abandonedSort.close();
        this.activeGpuMeshCapture = null;
        this.pendingGpuMeshBuilds.clear();
        WorkerMeshBuildResult abandonedResult;
        while ((abandonedResult = this.completedGpuMeshBuilds.poll()) != null)
            abandonedResult.close();
        this.meshWorkerExecutor.getQueue().clear();
        this.meshWorkerExecutor.purge();

        this.gpuTerrainGeometryDirty = anyDirty(this.gpuTerrainDirtyTiles);
        this.gpuTerrainSourceScanStarted = false;
        this.gpuTerrainSourceScanCursor = 0;
        this.gpuTerrainSourceChunkCursor = 0;
        this.gpuTerrainSourceSectionCursor = this.gpuTerrainSourceLayerCursor = this.gpuTerrainSourceEntryCursor
                = 0;
        this.gpuTerrainActiveSourceBatches.clear();
        this.gpuTerrainBuildQueue.clear();
        this.gpuTerrainTileScanOrder.clear();
        this.gpuTerrainBuildCursor = 0;

        this.gpuOreGeometryDirty = anyDirty(this.gpuOreDirtyTiles);
        this.gpuOreBuildQueue.clear();
        resetOreSourceScan();
        this.gpuOreBuildCursor = 0;
        this.gpuOreBuildQueueInitialized = false;
    }

    private void shutdownMeshWorkers() {
        releaseMapTexture();
        this.orePositionIndex = null;
        this.oreResourceIndex = null;
        this.snapshotWork = null;
        this.quadTemplates.clear();
        if (this.meshWorkersClosed)
            return;
        this.meshWorkersClosed = true;
        invalidateAsyncMeshGeneration();
        this.meshWorkerExecutor.shutdownNow();
    }

    private void processGpuOreBuildBudget() {
        if (!shows3dOres())
            return;
        if (!GPU_ORE_VBO_ENABLED || !this.gpuOreGeometryDirty || (!(GPU_TERRAIN_VBO_ENABLED && GPU_ORE_VBO_ENABLED
                && !GPU_CPU_FALLBACK_ENABLED) && !this.oreModelWarmupComplete)
                || this.meshWorkersClosed || this.meshWorkerExecutor.isShutdown())
            return;

        processCompletedGpuMeshBuilds();
        if (!this.gpuOreBuildQueueInitialized) {
            this.gpuOreBuildQueue.clear();
            resetOreSourceScan();
            this.gpuOreBuildCursor = 0;
            for (int tileIndex = 0; tileIndex < GPU_TILE_COUNT; tileIndex++) {
                if (this.gpuOreDirtyTiles[tileIndex] && (!this.localScan || this.localOreTileReady[tileIndex])
                        && (!this.visibleTilesOnly || this.visibleOreGpuTiles[tileIndex]))
                    this.gpuOreBuildQueue.add(tileIndex);
            }
            this.gpuOreBuildQueue.sort(Comparator
                    .comparingInt(this::gpuTileDistanceFromCenter)
                    .thenComparingInt(tileIndex -> this.visibleOreGpuTiles[tileIndex] ? 0 : 1)
                    .thenComparingInt(Integer::intValue));
            this.gpuOreBuildQueueInitialized = true;
        }

        if (this.activeGpuMeshCapture != null) {
            if (!this.activeGpuMeshCapture.task.ore)
                return;
            if (!advanceGpuMeshCapture(this.activeGpuMeshCapture))
                return;
            finishGpuMeshCapture(this.activeGpuMeshCapture);
            this.activeGpuMeshCapture = null;
        } else if (this.gpuOreBuildCursor < this.gpuOreBuildQueue.size()
                && this.pendingGpuMeshBuilds.size() < MESH_MAX_IN_FLIGHT_BUILDS) {
            int tileIndex = this.gpuOreBuildQueue.get(this.gpuOreBuildCursor);
            if (this.currentOreParts.isEmpty()) {
                if (this.oreSourceScan == null)
                    this.oreSourceScan = new OreSourceScan(tileIndex);
                if (!this.oreSourceScan.advance(this.minecraft == null ? Minecraft.getInstance() : this.minecraft))
                    return;
                this.currentOreParts = splitTerrainBatch(this.oreSourceScan.batch);
                this.oreSourceScan = null;
                this.currentOrePart = 0;
                this.gpuOreFailedTiles[tileIndex] = false;

                removeOreTile(tileIndex);
                if (this.currentOreParts.isEmpty()) {
                    this.gpuOreDirtyTiles[tileIndex] = false;
                    this.gpuOreBuildCursor++;
                    return;
                }
            }
            RenderTypeBatch oreBatch = this.currentOreParts.get(this.currentOrePart);
            GpuRenderBuildTask task = new GpuRenderBuildTask(tileIndex, ORE_XRAY_GPU, oreBatch, true, this.currentOrePart);
            long taskId = this.nextMeshBuildTaskId.getAndIncrement();
            this.activeGpuMeshCapture = new GpuMeshCapture(task, taskId, this.meshGenerationId, this.meshGenerationToken);
            if (advanceGpuMeshCapture(this.activeGpuMeshCapture)) {
                finishGpuMeshCapture(this.activeGpuMeshCapture);
                this.activeGpuMeshCapture = null;
            }
        }

        if (this.gpuOreBuildCursor >= this.gpuOreBuildQueue.size() && !hasPendingOreMeshBuilds()
                && (this.activeGpuMeshCapture == null || !this.activeGpuMeshCapture.task.ore)) {
            this.gpuOreBuildQueue.clear();
            resetOreSourceScan();
            this.gpuOreBuildCursor = 0;
            this.gpuOreBuildQueueInitialized = false;
            this.gpuOreGeometryDirty = anyDirty(this.gpuOreDirtyTiles);
        }

        if (gpuCacheDebugEnabled && !this.gpuOreGeometryDirty) {
            LOGGER.info("[VeinSensor] ore GPU batches ready: buffers={}, failedTiles={}, tileChunks={}",
                    this.gpuOreBatches.size(), countTrue(this.gpuOreFailedTiles), GPU_TILE_CHUNKS);
        }
    }

    private final class OreSourceScan {
        final int tile, startX, startZ, endX, endZ;
        final RenderTypeBatch batch = new RenderTypeBatch();
        int chunk, section, entry;
        List<RenderSection> currentSections;

        OreSourceScan(int tile) {
            this.tile = tile;
            this.startX = tile / GPU_TILE_AXIS_COUNT * GPU_TILE_CHUNKS;
            this.startZ = tile % GPU_TILE_AXIS_COUNT * GPU_TILE_CHUNKS;
            this.endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
            this.endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
        }

        boolean advance(Minecraft mc) {
            int widthZ = endZ - startZ, count = (endX - startX) * widthZ;
            int steps = 0;
            while (chunk < count && (steps == 0 || System.nanoTime() < preparationDeadlineNanos) && steps++ < preparationCaptureLimit) {
                int gx = startX + chunk / widthZ, gz = startZ + chunk % widthZ;
                ChunkCell cell = cells[gx][gz];
                if (cell == null || !isGridCellInRenderRange(gx, gz)) {
                    chunk++;
                    section = entry = 0;
                    currentSections = null;
                    continue;
                }
                if (currentSections == null)
                    currentSections = List.copyOf(cell.renderSections);
                if (section >= currentSections.size()) {
                    chunk++;
                    section = entry = 0;
                    currentSections = null;
                    continue;
                }
                List<BlockRenderEntry> entries = currentSections.get(section).oreEntries;
                if (entry >= entries.size()) {
                    section++;
                    entry = 0;
                    continue;
                }
                BlockRenderEntry item = entries.get(entry++);
                if (item.visibleFaceMask == 0)
                    continue;
                BlockModelRenderData data = ensureEntryModelData(mc, item);
                if (data == null || !data.quadCacheComplete) {
                    batch.modelEntries.add(item);
                    batch.modelQuadArrays.add(null);
                    continue;
                }
                for (RenderType modelType : data.renderTypes) {
                    CachedBlockQuadSet quadSet = data.quadsByRenderType.get(modelType);
                    BakedQuad[] quads = quadSet == null ? null : quadSet.getVisibleQuads(item.visibleFaceMask);
                    if (quads != null && quads.length == 0)
                        continue;
                    batch.modelEntries.add(item);
                    batch.modelQuadArrays.add(quads);
                }
            }
            return chunk >= count;
        }
    }

    private boolean hasPendingOreMeshBuilds() {
        for (PendingGpuMeshBuild pending : this.pendingGpuMeshBuilds.values()) {
            if (pending.task.ore)
                return true;
        }
        return false;
    }

    private static int countTrue(boolean[] values) {
        int count = 0;
        for (boolean value : values)
            if (value)
                count++;
        return count;
    }

    private void uploadMeshToVertexBuffer(VertexBuffer vertexBuffer, BufferBuilder.RenderedBuffer meshData) {
        long uploadStartedAt = System.nanoTime();
        boolean handedToUpload = false;
        try {
            RenderSystem.assertOnRenderThread();
            vertexBuffer.bind();
            handedToUpload = true;

            vertexBuffer.upload(meshData);
        } finally {
            if (!handedToUpload)
                meshData.release();
            VertexBuffer.unbind();
            this.renderProfiler.record(ProfileSection.GPU_UPLOAD, System.nanoTime() - uploadStartedAt);
        }
    }

    private boolean hasOreEntriesInGpuTile(int tileIndex) {
        int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
        int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
        int startX = tileX * GPU_TILE_CHUNKS;
        int startZ = tileZ * GPU_TILE_CHUNKS;
        int endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
        int endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
        for (int gx = startX; gx < endX; gx++) {
            for (int gz = startZ; gz < endZ; gz++) {
                if (!isGridCellInRenderRange(gx, gz))
                    continue;
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;
                for (RenderSection section : cell.renderSections) {
                    if (!section.oreEntries.isEmpty())
                        return true;
                }
            }
        }
        return false;
    }

    private void removeGpuTerrainBatch(int tileIndex, TerrainBatchKey key) {
        Map<TerrainBatchKey, GpuRenderBatch> tileBatches = this.gpuTerrainBatches.get(tileIndex);
        if (tileBatches == null)
            return;
        GpuRenderBatch removed = tileBatches.remove(key);
        if (removed != null)
            removed.close();
        if (tileBatches.isEmpty())
            this.gpuTerrainBatches.remove(tileIndex);
    }

    private static boolean isGpuCacheableTerrainType(RenderType renderType) {
        return GPU_TERRAIN_VBO_ENABLED
                && renderType.format() == DefaultVertexFormat.BLOCK
                && renderType.mode() == VertexFormat.Mode.QUADS;
    }

    private double gpuTileDepthSortKey(int tileIndex, float cameraX, float cameraY, float cameraZ) {
        int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
        int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
        int startX = tileX * GPU_TILE_CHUNKS;
        int startZ = tileZ * GPU_TILE_CHUNKS;
        int endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
        int endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
        float centerX = (((startX + endX) * 0.5F) - GRID_CENTER) * 16.0F;
        float centerZ = (((startZ + endZ) * 0.5F) - GRID_CENTER) * 16.0F;
        float centerY = sceneYForWorldY((this.worldBottomY + this.surfaceReferenceY) / 2);
        return - (double) centerX * cameraX - (double) centerY * cameraY - (double) centerZ * cameraZ;
    }

    private boolean isGpuOreTileReady(int tileIndex) {
        if (tileIndex < 0 || tileIndex >= GPU_TILE_COUNT)
            return false;
        Map<Integer, GpuRenderBatch> parts = this.gpuOreBatches.get(tileIndex);
        if (parts == null)
            return false;
        for (GpuRenderBatch batch : parts.values()) {
            if (batch.ready && !batch.vertexBuffer.isInvalid() && batch.sortState != null)
                return true;
        }
        return false;
    }

    private boolean sortGpuBatchForCamera(int tileIndex, boolean ore, RenderType renderType,
            GpuRenderBatch batch, float cameraX, float cameraY, float cameraZ) {
        if (batch.sortState == null || batch.vertexBuffer.isInvalid())
            return false;
        float dx = cameraX - batch.lastSortedCameraX;
        float dy = cameraY - batch.lastSortedCameraY;
        float dz = cameraZ - batch.lastSortedCameraZ;
        if (Float.isFinite(batch.lastSortedCameraX)
                && dx * dx + dy * dy + dz * dz <= GPU_TRANSPARENT_SORT_EPSILON * GPU_TRANSPARENT_SORT_EPSILON) {
            return true;
        }
        if (batch.sortInFlight || this.meshWorkersClosed || this.meshWorkerExecutor.isShutdown())
            return true;

        if ((shows3dTerrain() && this.gpuTerrainGeometryDirty || shows3dOres() && this.gpuOreGeometryDirty)
                && this.meshWorkerExecutor.getQueue().remainingCapacity() <= 1)
            return true;
        if (this.completedGpuSortBuilds.size() >= MESH_MAX_IN_FLIGHT_BUILDS)
            return true;
        long now = System.nanoTime();
        if (batch.lastSortRequestNanos != 0L
                && now - batch.lastSortRequestNanos < GPU_TRANSPARENT_SORT_MIN_INTERVAL_NANOS)
            return true;

        long revision = ++batch.sortRevision;
        long generation = this.meshGenerationId;
        BufferBuilder.SortState sortState = batch.sortState;
        batch.sortInFlight = true;
        batch.lastSortRequestNanos = now;
        try {
            this.meshWorkerExecutor.execute(() -> {
                long startedAt = System.nanoTime();
                BuilderLease lease = null;
                BufferBuilder.RenderedBuffer sortedIndices = null;
                boolean transferred = false;
                try {
                    lease = SORT_BUILDERS.acquire(this.meshGenerationToken, generation);
                    if (lease == null || this.meshGenerationToken.get() != generation)
                        return;
                    BufferBuilder builder = lease.builder;
                    builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);

                    builder.restoreSortState(sortState);
                    builder.setQuadSortOrigin(cameraX * 65536.0F, cameraY * 65536.0F, cameraZ * 65536.0F);
                    sortedIndices = builder.end();
                    GpuSortBuildResult result = new GpuSortBuildResult(tileIndex, ore, renderType, batch,
                            generation, revision, cameraX, cameraY, cameraZ, lease, sortedIndices,
                            System.nanoTime() - startedAt, null);
                    transferred = true;
                    publishGpuSortBuildResult(result, generation);
                } catch (Throwable failure) {
                    if (failure instanceof VirtualMachineError fatal)
                        throw fatal;
                    if (failure instanceof ThreadDeath fatal)
                        throw fatal;
                    GpuSortBuildResult result = new GpuSortBuildResult(tileIndex, ore, renderType, batch,
                            generation, revision, cameraX, cameraY, cameraZ, null, null,
                            System.nanoTime() - startedAt, failure);
                    publishGpuSortBuildResult(result, generation);
                } finally {
                    if (!transferred && lease != null) {
                        try {
                            if (sortedIndices != null)
                                sortedIndices.release();
                        }
                        finally {
                            lease.close();
                        }
                    }
                }
            });
        } catch (RejectedExecutionException rejected) {
            batch.sortInFlight = false;
            this.renderProfiler.addQueueRejection();
        }
        return true;
    }

    private void publishGpuSortBuildResult(GpuSortBuildResult result, long generation) {
        if (result == null)
            return;
        if (this.meshGenerationToken.get() != generation) {
            result.close();
            return;
        }
        this.completedGpuSortBuilds.offer(result);
        if (this.meshGenerationToken.get() != generation && this.completedGpuSortBuilds.remove(result)) {
            result.close();
        }
    }

    private GpuRenderBatch findGpuBatch(GpuSortBuildResult result) {
        if (result.ore)
            return getOrePart(result.tileIndex, result.batch.terrainPart);
        Map<TerrainBatchKey, GpuRenderBatch> tile = this.gpuTerrainBatches.get(result.tileIndex);
        return tile == null ? null : tile.get(new TerrainBatchKey(result.renderType, result.batch.terrainPart));
    }

    private void processCompletedGpuSortBuilds() {
        int processed = 0;
        while (processed < GPU_SORT_UPLOADS_PER_FRAME) {
            GpuSortBuildResult result = this.completedGpuSortBuilds.poll();
            if (result == null)
                break;
            processed++;
            try {
                GpuRenderBatch liveBatch = findGpuBatch(result);
                boolean current = result.generationId == this.meshGenerationId
                        && liveBatch == result.batch
                        && result.batch.sortRevision == result.sortRevision;
                if (!current) {
                    if (result.batch.sortRevision == result.sortRevision)
                        result.batch.sortInFlight = false;
                    this.renderProfiler.addStaleResult();
                    continue;
                }
                if (result.failure != null || result.sortedIndices == null || result.batch.vertexBuffer.isInvalid()) {
                    result.batch.sortInFlight = false;
                    this.renderProfiler.addWorkerFailure();
                    if (gpuCacheDebugEnabled) {
                        LOGGER.warn("[VeinSensor] asynchronous transparent sort failed: tile={}, type={}",
                                result.tileIndex, result.renderType, result.failure);
                    }
                    continue;
                }

                long uploadStartedAt = System.nanoTime();
                try {
                    uploadMeshToVertexBuffer(result.batch.vertexBuffer, result.takeBuffer());
                    result.batch.lastSortedCameraX = result.cameraX;
                    result.batch.lastSortedCameraY = result.cameraY;
                    result.batch.lastSortedCameraZ = result.cameraZ;
                    result.batch.lastSortedAtNanos = System.nanoTime();
                } finally {
                    VertexBuffer.unbind();
                    result.batch.sortInFlight = false;
                    this.renderProfiler.record(ProfileSection.GPU_TRANSPARENT_SORT,
                            result.buildNanos + System.nanoTime() - uploadStartedAt);
                }
            } catch (RuntimeException failure) {
                result.batch.sortInFlight = false;
                this.renderProfiler.addWorkerFailure();
                if (gpuCacheDebugEnabled) {
                    LOGGER.warn("[VeinSensor] transparent index upload failed: tile={}, type={}",
                            result.tileIndex, result.renderType, failure);
                }
            } finally {
                result.close();
            }
        }
    }

    private void drawGpuTerrainBatches(Matrix4f gpuViewMatrix, RenderType renderType,
            List<Map.Entry<Integer, GpuRenderBatch>> batches) {
        if (batches.isEmpty())
            return;
        boolean oreLayer = renderType == ORE_XRAY_GPU;
        long now = System.nanoTime();
        long waveStart = oreLayer ? this.oreWaveStart : this.terrainWaveStart;
        if (waveStart == 0L) {
            int firstReadyRing = GRID_SIZE;
            for (var entry : batches)
                if (entry.getValue() != null && entry.getValue().ready)
                    firstReadyRing = Math.min(firstReadyRing, gpuTileDistanceFromCenter(entry.getKey()));
            if (firstReadyRing == GRID_SIZE)
                return;
            waveStart = now - firstReadyRing * 70_000_000L;
            if (oreLayer)
                this.oreWaveStart = waveStart;
            else
                this.terrainWaveStart = waveStart;
        }
        int revealRing = (int) Math.min(GRID_SIZE, Math.max(0L,(now - waveStart) / 70_000_000L));

        long drawStartedAt = System.nanoTime();
        long submittedBytes = 0L;
        renderType.setupRenderState();

        RenderSystem.disableCull();
        try {
            Matrix4f projectionMatrix = RenderSystem.getProjectionMatrix();
            var shader = Objects.requireNonNull(RenderSystem.getShader());
            for (int i = 0, size = batches.size(); i < size; i++) {
                if (gpuTileDistanceFromCenter(batches.get(i).getKey()) > revealRing)
                    continue;
                GpuRenderBatch batch = batches.get(i).getValue();
                if (batch == null || !batch.ready || batch.vertexBuffer.isInvalid())
                    continue;
                batch.vertexBuffer.bind();
                try {
                    batch.vertexBuffer.drawWithShader(gpuViewMatrix, projectionMatrix, shader);
                    submittedBytes += batch.estimatedBytes;
                    this.renderProfiler.addGpuDraw(batch.estimatedBytes);
                } finally {
                    VertexBuffer.unbind();
                }
            }
        } finally {
            VertexBuffer.unbind();
            renderType.clearRenderState();
            RenderSystem.disableCull();
            if (submittedBytes > 0L)
                this.renderProfiler.record(ProfileSection.GPU_DRAW, System.nanoTime() - drawStartedAt);
        }
    }

    private void addEntriesToRenderTypeBatches(Minecraft mc, List<BlockRenderEntry> entries, Map<RenderType,
            RenderTypeBatch> batches) {
        for (BlockRenderEntry entry : entries)
            addEntryToRenderTypeBatches(mc, entry, batches);
    }

    private void addEntryToRenderTypeBatches(Minecraft mc, BlockRenderEntry entry, Map<RenderType, RenderTypeBatch> batches) {
        if (entry.visibleFaceMask == 0)
            return;

        if (entry.surface != null && !entry.surface.fluidState.isEmpty()) {
            FluidRenderProfile profile = getFluidRenderProfile(mc, entry.surface);
            if (profile.isValid()) {
                RenderTypeBatch batch = batches.computeIfAbsent(profile.renderType, ignored -> new RenderTypeBatch());
                batch.fluidEntries.add(entry);
                batch.fluidProfiles.add(profile);
            }
            return;
        }

        BlockModelRenderData data = ensureEntryModelData(mc, entry);
        if (data == null)
            return;
        for (RenderType renderType : data.renderTypes) {
            RenderTypeBatch batch = batches.computeIfAbsent(renderType, ignored -> new RenderTypeBatch());
            batch.modelEntries.add(entry);

            CachedBlockQuadSet quadSet = data.quadsByRenderType.get(renderType);
            BakedQuad[] quadArray = quadSet == null ? null
                    : quadSet.getVisibleQuads(entry.visibleFaceMask);

            if (data.quadCacheComplete && quadArray != null && quadArray.length == 0) {
                batch.modelEntries.remove(batch.modelEntries.size() - 1);
                continue;
            }
            batch.modelQuadArrays.add(quadArray);
        }
    }

    private BlockModelRenderData ensureEntryModelData(Minecraft mc, BlockRenderEntry entry) {
        if (entry.modelRenderData != null)
            return entry.modelRenderData;
        BlockModelRenderData data = resolveBlockModelRenderData(mc, this.blockRenderRandom, entry);
        entry.modelRenderData = data;
        return data;
    }

    private void emitTerrainCpuBatch(Minecraft mc, PoseStack pose, VertexConsumer rawConsumer, RenderTypeBatch batch,
            PoseStack.Pose batchPose, Matrix4f baseMatrix, Matrix4f entryMatrix) {
        for (int i = 0, size = batch.modelEntries.size(); i < size; i++) {
            BlockRenderEntry entry = batch.modelEntries.get(i);
            BlockModelRenderData data = entry.modelRenderData;
            if (data == null || entry.visibleFaceMask == 0)
                continue;
            BakedQuad[] quadArray = batch.modelQuadArrays.get(i);
            if (quadArray == null || quadArray.length == 0)
                continue;
            entryMatrix.load(baseMatrix);
            entryMatrix.multiplyWithTranslation(entry.x, entry.y, entry.z);
            emitCachedOrFallbackModelQuads(mc, batchPose, rawConsumer, entry, data, quadArray);
        }

        for (int i = 0, size = batch.fluidEntries.size(); i < size; i++) {
            BlockRenderEntry entry = batch.fluidEntries.get(i);
            SurfaceBlock surface = entry.surface;
            if (surface == null || surface.fluidState.isEmpty())
                continue;
            FluidRenderProfile profile = batch.fluidProfiles.get(i);
            if (profile == null || !profile.isValid())
                continue;
            entryMatrix.load(baseMatrix);
            entryMatrix.multiplyWithTranslation(entry.x, entry.y, entry.z);
            writeSurfaceFluid(rawConsumer, pose, surface, profile);
        }
    }

    private void renderTerrainBatches(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers) {
        if (RENDER_PROFILER_ENABLED) {
            long gpuBuffers = 0L;
            long gpuBytes = 0L;
            for (Map<TerrainBatchKey, GpuRenderBatch> tile : this.gpuTerrainBatches.values()) {
                gpuBuffers += tile.size();
                for (GpuRenderBatch batch : tile.values())
                    gpuBytes += batch.estimatedBytes;
            }
            for (Map<Integer, GpuRenderBatch> parts : this.gpuOreBatches.values()) {
                gpuBuffers += parts.size();
                for (GpuRenderBatch batch : parts.values())
                    gpuBytes += batch.estimatedBytes;
            }
            this.renderProfiler.setGpuBufferStats(gpuBuffers, gpuBytes);
        }

        Matrix4f gpuViewMatrix = composeViewMatrix(pose);
        SortDirection direction = scannerSortDirection();
        float cameraX = direction.x;
        float cameraY = direction.y;
        float cameraZ = direction.z;

        if (GPU_TERRAIN_VBO_ENABLED && !GPU_CPU_FALLBACK_ENABLED) {
            Set<RenderType> cachedTypes = new LinkedHashSet<>();
            for (Map<TerrainBatchKey, GpuRenderBatch> tile : this.gpuTerrainBatches.values()) {
                for (TerrainBatchKey key : tile.keySet())
                    cachedTypes.add(key.renderType());
            }
            List<RenderType> ordered = new ArrayList<>(cachedTypes);
            ordered.sort(Comparator.comparingInt(type -> needsQuadSorting(type) ? 3
                    : type == RenderType.solid() ? 0 : type == RenderType.cutoutMipped() ? 1 : 2));
            for (RenderType type : ordered) {
                this.gpuTerrainDrawEntries.clear();
                for (Map.Entry<Integer, Map<TerrainBatchKey, GpuRenderBatch>> tile : this.gpuTerrainBatches.entrySet()) {
                    int tileIndex = tile.getKey();
                    if (!isGpuTerrainTileVisible(tileIndex))
                        continue;
                    for (Map.Entry<TerrainBatchKey, GpuRenderBatch> part : tile.getValue().entrySet()) {
                        if (!Objects.equals(part.getKey().renderType(), type))
                            continue;
                        GpuRenderBatch batch = part.getValue();
                        if (batch == null || !batch.ready)
                            continue;
                        if (batch.vertexBuffer.isInvalid()) {
                            batch.ready = false;
                            this.gpuTerrainDirtyTiles[tileIndex] = true;
                            this.gpuTerrainGeometryDirty = true;
                            continue;
                        }
                        if (batch.sortState != null && !sortGpuBatchForCamera(tileIndex, false, type, batch,
                                cameraX, cameraY, cameraZ))
                            continue;
                        this.gpuTerrainDrawEntries.add(Map.entry(tileIndex, batch));
                    }
                }
                if (needsQuadSorting(type)) {
                    this.gpuTerrainDrawEntries.sort(Comparator.comparingDouble(
                            (Map.Entry<Integer, GpuRenderBatch> e) -> terrainBatchDepthSortKey(e, cameraX,
                            cameraY, cameraZ)).reversed());
                }
                drawGpuTerrainBatches(gpuViewMatrix, type, this.gpuTerrainDrawEntries);
            }
            return;
        }

        List<RenderType> orderedTypes = new ArrayList<>(this.visibleTerrainRenderTypes.keySet());
        orderedTypes.sort(Comparator.comparingInt(type -> type == RenderType.solid() ? 0
                : type == RenderType.cutoutMipped() ? 1 : type == RenderType.cutout() ? 2 : 3));
        for (int translucentPass = 0; translucentPass < 2; translucentPass++) {
            boolean translucent = translucentPass == 1;
            for (RenderType renderType : orderedTypes) {
                if (needsQuadSorting(renderType) != translucent)
                    continue;
                if (!isGpuCacheableTerrainType(renderType)) {
                    if (GPU_CPU_FALLBACK_ENABLED) {
                        renderTerrainCpuFallbackForType(mc, pose, buffers, renderType);
                    }
                    continue;
                }

                this.gpuTerrainDrawEntries.clear();
                for (Map.Entry<Integer, Map<RenderType, RenderTypeBatch>> visibleTileEntry : this.visibleTerrainTileBatches
                        .entrySet()) {
                    int tileIndex = visibleTileEntry.getKey();
                    RenderTypeBatch tileSource = visibleTileEntry.getValue().get(renderType);
                    if (tileSource == null || (tileSource.modelEntries.isEmpty() && tileSource.fluidEntries.isEmpty()))
                        continue;

                    Map<TerrainBatchKey, GpuRenderBatch> gpuTile = this.gpuTerrainBatches.get(tileIndex);
                    boolean anyReadyPart = false;
                    if (gpuTile != null) {
                        Iterator<Map.Entry<TerrainBatchKey, GpuRenderBatch>> iterator = gpuTile.entrySet().iterator();
                        while (iterator.hasNext()) {
                            Map.Entry<TerrainBatchKey, GpuRenderBatch> part = iterator.next();
                            if (!Objects.equals(part.getKey().renderType, renderType))
                                continue;
                            GpuRenderBatch gpuBatch = part.getValue();
                            if (gpuBatch == null || gpuBatch.vertexBuffer.isInvalid()) {
                                if (gpuBatch != null)
                                    gpuBatch.close();
                                iterator.remove();
                                this.gpuTerrainDirtyTiles[tileIndex] = true;
                                this.gpuTerrainGeometryDirty = true;
                                continue;
                            }
                            if (!gpuBatch.ready)
                                continue;
                            if (gpuBatch.sortState != null && !sortGpuBatchForCamera(tileIndex, false,
                                    renderType, gpuBatch, cameraX, cameraY, cameraZ)) {
                                gpuBatch.ready = false;
                                this.gpuTerrainDirtyTiles[tileIndex] = true;
                                this.gpuTerrainGeometryDirty = true;
                                continue;
                            }
                            this.gpuTerrainDrawEntries.add(Map.entry(tileIndex, gpuBatch));
                            anyReadyPart = true;
                        }
                        if (gpuTile.isEmpty())
                            this.gpuTerrainBatches.remove(tileIndex);
                    }

                    if (!anyReadyPart && GPU_CPU_FALLBACK_ENABLED) {
                        renderTerrainCpuFallbackForTile(mc, pose, buffers, tileIndex, renderType, tileSource);
                    }
                }

                if (needsQuadSorting(renderType)) {
                    this.gpuTerrainDrawEntries.sort(Comparator.comparingDouble(
                            (Map.Entry<Integer, GpuRenderBatch> entry) ->
                            terrainBatchDepthSortKey(entry, cameraX, cameraY, cameraZ))
                            .reversed());
                }
                drawGpuTerrainBatches(gpuViewMatrix, renderType, this.gpuTerrainDrawEntries);
            }
        }
    }

    private void renderTerrainCpuFallbackForType(Minecraft mc, PoseStack pose,
            MultiBufferSource.BufferSource buffers, RenderType renderType) {
        RenderTypeBatch fallbackBatch = this.visibleTerrainFallbackBatches.get(renderType);
        if (fallbackBatch == null || (fallbackBatch.modelEntries.isEmpty() && fallbackBatch.fluidEntries.isEmpty()))
            return;
        long startedAt = System.nanoTime();
        this.renderProfiler.addCpuFallback(fallbackBatch.modelEntries.size() + fallbackBatch.fluidEntries.size());
        VertexConsumer consumer = buffers.getBuffer(renderType);
        PoseStack.Pose batchPose = pose.last();
        Matrix4f baseMatrix = copyBaseMatrix(batchPose.pose());
        try {
            emitTerrainCpuBatch(mc, pose, consumer, fallbackBatch, batchPose, baseMatrix, batchPose.pose());
        } finally {
            batchPose.pose().load(baseMatrix);
        }
        buffers.endBatch(renderType);
        this.renderProfiler.record(ProfileSection.CPU_FALLBACK, System.nanoTime() - startedAt);
    }

    private void renderTerrainCpuFallbackForTile(Minecraft mc, PoseStack pose,
            MultiBufferSource.BufferSource buffers, int tileIndex,
            RenderType renderType, RenderTypeBatch batch) {
        if (batch == null || (batch.modelEntries.isEmpty() && batch.fluidEntries.isEmpty()))
            return;
        long startedAt = System.nanoTime();
        this.renderProfiler.addCpuFallback(batch.modelEntries.size() + batch.fluidEntries.size());
        VertexConsumer consumer = buffers.getBuffer(renderType);
        PoseStack.Pose batchPose = pose.last();
        Matrix4f baseMatrix = copyBaseMatrix(batchPose.pose());
        try {
            emitTerrainCpuBatch(mc, pose, consumer, batch, batchPose, baseMatrix, batchPose.pose());
        } finally {
            batchPose.pose().load(baseMatrix);
        }
        buffers.endBatch(renderType);
        this.renderProfiler.record(ProfileSection.CPU_FALLBACK, System.nanoTime() - startedAt);
    }

    private int gpuTileIndexForWorldPos(BlockPos worldPos) {
        if (worldPos == null)
            return -1;

        int gridX = (worldPos.getX() >> 4) - this.mapCenterChunkX + GRID_CENTER;
        int gridZ = (worldPos.getZ() >> 4) - this.mapCenterChunkZ + GRID_CENTER;
        if (gridX < 0 || gridX >= GRID_SIZE || gridZ < 0 || gridZ >= GRID_SIZE)
            return -1;
        return gpuTileIndexForChunk(gridX, gridZ);
    }

    private void renderBatchedOre(Minecraft mc, PoseStack pose, MultiBufferSource buffers, List<BlockRenderEntry> entries,
            boolean skipReadyGpuTiles) {
        if (entries.isEmpty())
            return;
        VertexConsumer rawConsumer = buffers.getBuffer(ORE_XRAY);

        pose.pushPose();
        PoseStack.Pose batchPose = pose.last();
        Matrix4f baseMatrix = copyBaseMatrix(batchPose.pose());
        Matrix4f entryMatrix = batchPose.pose();
        try {
            for (int i = 0, size = entries.size(); i < size; i++) {
                BlockRenderEntry entry = entries.get(i);
                if (skipReadyGpuTiles) {
                    int tileIndex = gpuTileIndexForWorldPos(entry.worldPos);
                    if (isGpuOreTileReady(tileIndex))
                        continue;
                }
                BlockModelRenderData data = entry.modelRenderData;
                if (data == null || entry.visibleFaceMask == 0)
                    continue;

                BakedQuad[] quadArray = this.visibleOreQuadArrays.get(i);
                entryMatrix.load(baseMatrix);
                entryMatrix.multiplyWithTranslation(entry.x, entry.y, entry.z);
                emitCachedOrFallbackModelQuads(mc, batchPose, rawConsumer, entry, data, quadArray);
            }
        } finally {
            entryMatrix.load(baseMatrix);
            pose.popPose();
        }
    }

    private void renderTerrainLayer(Minecraft mc, PoseStack pose, MultiBufferSource buffers, RandomSource random,
            int layer) {
        List<BlockRenderEntry> entries = switch (layer) {
            case 0 -> this.visibleTerrainBodyEntries;
            case 1 -> this.visibleTerrainSurfaceEntries;
            case 2 -> this.visibleTerrainBottomEntries;
            default -> List.of();
        };
        if (!entries.isEmpty())
            renderBlockEntryList(mc, pose, buffers, random, entries);
    }

    private void renderOreLayer(Minecraft mc, PoseStack pose, MultiBufferSource buffers, RandomSource random) {
        if (!this.visibleOreFallbackEntries.isEmpty()) {
            renderBlockEntryList(mc, pose, buffers, random, this.visibleOreFallbackEntries);
        }
    }

    private void renderBlockEntryList(Minecraft mc, PoseStack pose, MultiBufferSource buffers, RandomSource random,
            List<BlockRenderEntry> entries) {
        pose.pushPose();
        PoseStack.Pose listPose = pose.last();
        Matrix4f baseMatrix = copyBaseMatrix(listPose.pose());
        Matrix4f entryMatrix = listPose.pose();
        try {
            for (BlockRenderEntry entry : entries) {
                if (entry.visibleFaceMask == 0)
                    continue;
                if (entry.surface != null && !entry.surface.fluidState.isEmpty() && (entry.visibleFaceMask & UP_FACE_MASK) == 0)
                    continue;

                entryMatrix.load(baseMatrix);
                entryMatrix.multiplyWithTranslation(entry.x, entry.y, entry.z);
                if (entry.surface != null && !entry.surface.fluidState.isEmpty()) {
                    renderSurfaceFluid(mc, pose, buffers, entry.surface);
                } else {
                    renderBlockModel(mc, pose, buffers, random, entry);
                }
            }
        } finally {
            entryMatrix.load(baseMatrix);
            pose.popPose();
        }
    }

    private void renderChunkOutlinePass(PoseStack pose) {
        boolean selectedValid = isGridCellInRenderRange(this.selectedGridX, this.selectedGridZ);
        boolean hoveredValid = this.showHoveredChunkOutline
                && isGridCellInRenderRange(this.hoveredGridX, this.hoveredGridZ)
                && (this.hoveredGridX != this.selectedGridX || this.hoveredGridZ != this.selectedGridZ);
        long signature = 0xCBF29CE484222325L;
        signature = (signature ^ this.selectedGridX) * 0x100000001B3L;
        signature = (signature ^ this.selectedGridZ) * 0x100000001B3L;
        signature = (signature ^ this.hoveredGridX) * 0x100000001B3L;
        signature = (signature ^ this.hoveredGridZ) * 0x100000001B3L;
        signature = (signature ^ (selectedValid ? 1 : 0)) * 0x100000001B3L;
        signature = (signature ^ (hoveredValid ? 1 : 0)) * 0x100000001B3L;
        signature = (signature ^ (this.viewMode == ScannerViewMode.TWO_D ? 1 : 0)) * 0x100000001B3L;
        signature = (signature ^ (this.showHoveredChunkOutline ? 1 : 0)) * 0x100000001B3L;
        ChunkCell selected = selectedValid ? this.cells[this.selectedGridX][this.selectedGridZ] : null;
        ChunkCell hovered = hoveredValid ? this.cells[this.hoveredGridX][this.hoveredGridZ] : null;
        signature = (signature ^ (selected == null ? Integer.MIN_VALUE : selected.maxTopY)) * 0x100000001B3L;
        signature = (signature ^ (selected != null && selected.surfaceLoaded ? 1 : 0)) * 0x100000001B3L;
        signature = (signature ^ (hovered == null ? Integer.MIN_VALUE : hovered.maxTopY)) * 0x100000001B3L;
        signature = (signature ^ (hovered != null && hovered.surfaceLoaded ? 1 : 0)) * 0x100000001B3L;

        if (signature != this.chunkOutlineGeometrySignature) {
            this.chunkOutlineGeometrySignature = signature;
            rebuildChunkOutlineGpuBuffer(selectedValid ? selected : null, hoveredValid ? hovered : null);
        }
        if (!this.chunkOutlineVertexBufferReady || this.chunkOutlineVertexBuffer == null
                || this.chunkOutlineVertexBuffer.isInvalid())
            return;

        Matrix4f outlineViewMatrix = composeViewMatrix(pose);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        try {
            this.chunkOutlineVertexBuffer.bind();
            this.chunkOutlineVertexBuffer.drawWithShader(outlineViewMatrix, RenderSystem.getProjectionMatrix(),
                    Objects.requireNonNull(RenderSystem.getShader()));
        } finally {
            VertexBuffer.unbind();
            RenderSystem.depthMask(true);
        }
    }

    private void rebuildChunkOutlineGpuBuffer(ChunkCell selected, ChunkCell hovered) {
        if (selected == null && hovered == null) {
            this.chunkOutlineVertexBufferReady = false;
            return;
        }
        BufferBuilder lines = Tesselator.getInstance().getBuilder();
        lines.begin(VertexFormat.Mode.DEBUG_LINES, POSITION_COLOR);
        if (selected != null)
            addChunkOutlineLines(lines, selected, COLOR_CYAN);
        if (hovered != null && hovered != selected)
            addChunkOutlineLines(lines, hovered, 0xFF90D8FF);
        BufferBuilder.RenderedBuffer meshData = lines.end();
        boolean handedOff = false;
        try {
            if (this.chunkOutlineVertexBuffer == null || this.chunkOutlineVertexBuffer.isInvalid()) {
                if (this.chunkOutlineVertexBuffer != null)
                    this.chunkOutlineVertexBuffer.close();
                this.chunkOutlineVertexBuffer = new VertexBuffer();
            }
            handedOff = true;
            uploadMeshToVertexBuffer(this.chunkOutlineVertexBuffer, meshData);
            this.chunkOutlineVertexBufferReady = true;
        } catch (RuntimeException | Error failure) {
            this.chunkOutlineVertexBufferReady = false;
            if (this.chunkOutlineVertexBuffer != null) {
                this.chunkOutlineVertexBuffer.close();
                this.chunkOutlineVertexBuffer = null;
            }
            throw failure;
        } finally {
            if (!handedOff)
                meshData.release();
        }
    }

    private void addChunkOutlineLines(BufferBuilder buffer, ChunkCell cell, int color) {
        float x0 = (cell.gridX - GRID_CENTER) * 16.0F - 8.0F;
        float x1 = x0 + 16.0F;
        float z0 = (cell.gridZ - GRID_CENTER) * 16.0F - 8.0F;
        float z1 = z0 + 16.0F;

        if (!cell.surfaceLoaded) {
            float y = 0.58F;
            addLine(buffer, x0, y, z0, x1, y, z0, color);
            addLine(buffer, x1, y, z0, x1, y, z1, color);
            addLine(buffer, x1, y, z1, x0, y, z1, color);
            addLine(buffer, x0, y, z1, x0, y, z0, color);
            return;
        }

        float bottomY = sceneYForWorldY(this.worldBottomY) - 0.02F;
        float topY = sceneYForWorldY(cell.maxTopY) + 1.0F;
        addLine(buffer, x0, bottomY, z0, x1, bottomY, z0, color);
        addLine(buffer, x1, bottomY, z0, x1, bottomY, z1, color);
        addLine(buffer, x1, bottomY, z1, x0, bottomY, z1, color);
        addLine(buffer, x0, bottomY, z1, x0, bottomY, z0, color);
        addLine(buffer, x0, topY, z0, x1, topY, z0, color);
        addLine(buffer, x1, topY, z0, x1, topY, z1, color);
        addLine(buffer, x1, topY, z1, x0, topY, z1, color);
        addLine(buffer, x0, topY, z1, x0, topY, z0, color);
        addLine(buffer, x0, bottomY, z0, x0, topY, z0, color);
        addLine(buffer, x1, bottomY, z0, x1, topY, z0, color);
        addLine(buffer, x1, bottomY, z1, x1, topY, z1, color);
        addLine(buffer, x0, bottomY, z1, x0, topY, z1, color);
    }

    private void addLine(BufferBuilder buffer, float x0, float y0, float z0, float x1, float y1, float z1,
            int color) {
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        int alpha = (color >>> 24) & 0xFF;
        buffer.vertex(x0, y0, z0).color(red, green, blue, alpha).endVertex();
        buffer.vertex(x1, y1, z1).color(red, green, blue, alpha).endVertex();
    }

    private void renderBlockModel(Minecraft mc, PoseStack pose, MultiBufferSource buffers, RandomSource random,
            BlockRenderEntry entry) {
        BlockState state = entry.state;
        if (state == null || state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE || entry.visibleFaceMask == 0) {
            return;
        }

        BlockModelRenderData data = entry.modelRenderData;
        if (data == null || data.renderTypes.isEmpty())
            return;

        for (RenderType renderType : data.renderTypes) {
            VertexConsumer consumer = buffers.getBuffer(renderType);
            emitCachedOrFallbackModelQuads(mc, pose.last(), consumer, entry, data, renderType);
        }
    }

    private void emitCachedOrFallbackModelQuads(Minecraft mc, PoseStack.Pose pose, VertexConsumer consumer,
            BlockRenderEntry entry, BlockModelRenderData data,
            RenderType renderType) {
        CachedBlockQuadSet quadSet = data.quadsByRenderType.get(renderType);
        BakedQuad[] visibleQuads = quadSet == null ? null : quadSet.getVisibleQuads(entry.visibleFaceMask);
        emitCachedOrFallbackModelQuads(mc, pose, consumer, entry, data, visibleQuads);
    }

    private void emitCachedOrFallbackModelQuads(Minecraft mc, PoseStack.Pose pose, VertexConsumer consumer,
            BlockRenderEntry entry, BlockModelRenderData data,
            BakedQuad[] visibleQuads) {
        if (data.quadCacheComplete && visibleQuads != null) {
            for (BakedQuad quad : visibleQuads) {
                int tint = getBlockQuadTint(mc, entry, quad);
                float red = ((tint >> 16) & 0xFF) / 255.0F;
                float green = ((tint >> 8) & 0xFF) / 255.0F;
                float blue = (tint & 0xFF) / 255.0F;
                consumer.putBulkData(pose, quad, red, green, blue, 1.0F,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false);
            }
            return;
        }

        this.faceFilterVertexConsumer.configure(consumer, entry.visibleFaceMask, mc, entry);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose, this.faceFilterVertexConsumer,
                entry.state, data.model, 1.0F, 1.0F, 1.0F,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, data.modelData, null);
    }

    private static int getBlockQuadTint(Minecraft mc, BlockRenderEntry entry, BakedQuad quad) {
        int tintIndex = quad.getTintIndex();
        if (tintIndex < 0 || mc.level == null || entry.worldPos == null)
            return 0xFFFFFF;
        return mc.getBlockColors().getColor(entry.state, mc.level, entry.worldPos, tintIndex);
    }

    private ModelData getEntryModelData(Minecraft mc, BlockRenderEntry entry, BakedModel model) {
        if (entry.modelData != null)
            return entry.modelData;
        ClientLevel level = mc.level;
        if (level == null || entry.worldPos == null || !level.hasChunkAt(entry.worldPos)) {
            entry.modelData = ModelData.EMPTY;
            return entry.modelData;
        }

        ModelData blockEntityData = level.getBlockState(entry.worldPos).getBlock() == entry.state.getBlock()
                ? level.getModelDataManager().getAt(entry.worldPos) : ModelData.EMPTY;
        ModelData resolved = model.getModelData(level, entry.worldPos, entry.state,
                blockEntityData == null ? ModelData.EMPTY : blockEntityData);
        entry.modelData = resolved == null ? ModelData.EMPTY : resolved;
        return entry.modelData;
    }

    private BlockModelRenderData resolveBlockModelRenderData(Minecraft mc, RandomSource random,
            BlockRenderEntry entry) {
        BlockState state = entry.state;
        if (state == null || state.isAir() || state.getRenderShape() == RenderShape.INVISIBLE)
            return null;

        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        ModelData modelData = getEntryModelData(mc, entry, model);
        long positionSeed = entry.worldPos == null ? MODEL_QUAD_RANDOM_SEED : state.getSeed(entry.worldPos);
        boolean sharedCacheable = model.getClass() == net.minecraft.client.resources.model.SimpleBakedModel.class
                && !state.hasBlockEntity() && modelData == ModelData.EMPTY;
        BlockModelCacheKey cacheKey = new BlockModelCacheKey(state, sharedCacheable ? MODEL_QUAD_RANDOM_SEED
                : positionSeed);
        if (sharedCacheable) {
            BlockModelRenderData cached = SHARED_BLOCK_MODEL_RENDER_CACHE.get(cacheKey);
            if (cached != null)
                return cached;
        }

        random.setSeed(positionSeed);
        List<RenderType> renderTypes = new ArrayList<>();
        for (RenderType renderType : model.getRenderTypes(state, random, modelData)) {
            renderTypes.add(renderType);
        }
        List<RenderType> immutableRenderTypes = List.copyOf(renderTypes);

        Map<RenderType, CachedBlockQuadSet> quadCache = new LinkedHashMap<>();
        boolean quadCacheComplete = true;
        try {
            for (RenderType renderType : immutableRenderTypes) {
                List<List<BakedQuad>> directional = new ArrayList<>(DIRECTIONS.length);

                for (Direction direction : DIRECTIONS) {
                    random.setSeed(positionSeed);
                    List<BakedQuad> quads = model.getQuads(state, direction, random, modelData, renderType);
                    directional.add(quads.isEmpty() ? List.of() : List.copyOf(quads));
                }

                random.setSeed(positionSeed);
                List<BakedQuad> unculled = model.getQuads(state, null, random, modelData, renderType);
                quadCache.put(renderType, new CachedBlockQuadSet(List.copyOf(directional),
                        unculled.isEmpty() ? List.of() : List.copyOf(unculled)));
            }
        } catch (RuntimeException modelQuadFailure) {
            quadCache.clear();
            quadCacheComplete = false;
        }

        BlockModelRenderData created = new BlockModelRenderData(model, modelData, immutableRenderTypes,
                quadCache, quadCacheComplete);
        if (sharedCacheable)
            SHARED_BLOCK_MODEL_RENDER_CACHE.put(cacheKey, created);
        return created;
    }

    private void clearEntryModelRenderData() {
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;
                for (RenderSection section : cell.renderSections) {
                    clearEntryModelData(section.terrainBodyEntries);
                    clearEntryModelData(section.terrainSurfaceEntries);
                    clearEntryModelData(section.terrainBottomEntries);
                    clearEntryModelData(section.oreEntries);
                }
            }
        }
        rebuildModelWarmupQueue();
    }

    private static void clearEntryModelData(List<BlockRenderEntry> entries) {
        for (BlockRenderEntry entry : entries) {
            entry.modelRenderData = null;
            entry.modelData = null;
        }
    }

    private final FaceFilterVertexConsumer faceFilterVertexConsumer = new FaceFilterVertexConsumer();

    private static final class FaceFilterVertexConsumer implements VertexConsumer {
        private VertexConsumer delegate;
        private int visibleFaceMask = ALL_FACE_MASK;
        private Minecraft minecraft;
        private BlockRenderEntry entry;

        private void configure(VertexConsumer delegate, int visibleFaceMask, Minecraft minecraft,
                BlockRenderEntry entry) {
            this.delegate = delegate;
            this.visibleFaceMask = visibleFaceMask;
            this.minecraft = minecraft;
            this.entry = entry;
        }

        private boolean isVisible(BakedQuad quad) {
            Direction direction = quad.getDirection();
            return direction == null || (visibleFaceMask & (1 << direction.ordinal())) != 0;
        }

        @Override
        public @NotNull
        VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public @NotNull
        VertexConsumer color(int r, int g, int b, int a) {
            delegate.color(r, g, b, a);
            return this;
        }

        @Override
        public @NotNull
        VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public @NotNull
        VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public @NotNull
        VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public @NotNull
        VertexConsumer normal(float x, float y, float z) {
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
        public VertexConsumer misc(com.mojang.blaze3d.vertex.VertexFormatElement element, int... rawData) {
            delegate.misc(element, rawData);
            return this;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad,
                float red, float green, float blue, int light, int overlay) {
            putBulkData(pose, quad, red, green, blue, 1.0F, light, overlay, false);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad,
                float red, float green, float blue, float alpha, int light, int overlay,
                boolean useQuadColor) {
            if (isVisible(quad)) {
                int tint = getBlockQuadTint(this.minecraft, this.entry, quad);
                delegate.putBulkData(pose, quad, red * ((tint >> 16) & 0xFF) / 255.0F,
                        green * ((tint >> 8) & 0xFF) / 255.0F, blue * (tint & 0xFF) / 255.0F,
                        alpha, light, overlay, useQuadColor);
            }
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightnesses,
                float red, float green, float blue, int[] lights, int overlay, boolean useQuadColor) {
            putBulkData(pose, quad, brightnesses, red, green, blue, 1.0F, lights, overlay, useQuadColor);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightnesses,
                float red, float green, float blue, float alpha, int[] lights,
                int overlay, boolean useQuadColor) {
            if (isVisible(quad)) {
                int tint = getBlockQuadTint(this.minecraft, this.entry, quad);
                delegate.putBulkData(pose, quad, brightnesses, red * ((tint >> 16) & 0xFF) / 255.0F,
                        green * ((tint >> 8) & 0xFF) / 255.0F, blue * (tint & 0xFF) / 255.0F,
                        alpha, lights, overlay, useQuadColor);
            }
        }
    }

    private FluidRenderProfile getFluidRenderProfile(Minecraft mc, SurfaceBlock surface) {
        if (surface == null || surface.fluidState == null || surface.fluidState.isEmpty()) {
            return FluidRenderProfile.EMPTY;
        }
        Fluid fluid = surface.fluidState.getType();
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
        RenderType layer = ItemBlockRenderTypes.getRenderLayer(surface.fluidState);
        if (mc.level != null && surface.worldPos != null) {
            ResourceLocation texture = extensions.getStillTexture(surface.fluidState, mc.level, surface.worldPos);
            if (texture != null) {
                TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
                int tint = extensions.getTintColor(surface.fluidState, mc.level, surface.worldPos);
                return new FluidRenderProfile(sprite, layer, tint);
            }
        }
        FluidRenderProfile profile = SHARED_FLUID_RENDER_CACHE.get(fluid);
        if (profile == null) {
            FluidStack fluidStack = new FluidStack(fluid, 1000);
            ResourceLocation texture = extensions.getStillTexture(fluidStack);
            if (texture == null)
                return FluidRenderProfile.EMPTY;
            TextureAtlasSprite sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
            profile = new FluidRenderProfile(sprite, layer, extensions.getTintColor(fluidStack));
            SHARED_FLUID_RENDER_CACHE.put(fluid, profile);
        }
        return new FluidRenderProfile(profile.sprite, layer, profile.tint);
    }

    private void renderSurfaceFluid(Minecraft mc, PoseStack pose, MultiBufferSource buffers, SurfaceBlock surface) {
        FluidRenderProfile profile = getFluidRenderProfile(mc, surface);
        if (!profile.isValid())
            return;
        VertexConsumer vertex = buffers.getBuffer(profile.renderType);
        writeSurfaceFluid(vertex, pose, surface, profile);
    }

    private void writeSurfaceFluid(VertexConsumer vertex, PoseStack pose, SurfaceBlock surface, FluidRenderProfile profile) {
        int tint = profile.tint;
        int alpha = (tint >>> 24) & 0xFF;
        int red = (tint >> 16) & 0xFF;
        int green = (tint >> 8) & 0xFF;
        int blue = tint & 0xFF;
        Matrix4f matrix = pose.last().pose();
        float y = surface.topOffset;

        vertex.vertex(matrix, 0.0F, y, 0.0F).color(red, green, blue, alpha)
                .uv(profile.sprite.getU0(), profile.sprite.getV0())
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0.0F, 1.0F, 0.0F).endVertex();
        vertex.vertex(matrix, 0.0F, y, 1.0F).color(red, green, blue, alpha)
                .uv(profile.sprite.getU0(), profile.sprite.getV1())
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0.0F, 1.0F, 0.0F).endVertex();
        vertex.vertex(matrix, 1.0F, y, 1.0F).color(red, green, blue, alpha)
                .uv(profile.sprite.getU1(), profile.sprite.getV1())
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0.0F, 1.0F, 0.0F).endVertex();
        vertex.vertex(matrix, 1.0F, y, 0.0F).color(red, green, blue, alpha)
                .uv(profile.sprite.getU1(), profile.sprite.getV0())
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }

    private it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<ResourceVoxel> orePositionIndex;
    private Map<Integer, List<ResourceVoxel>> oreResourceIndex;

    private it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<ResourceVoxel> orePositionIndex() {
        if (this.orePositionIndex != null)
            return this.orePositionIndex;
        this.orePositionIndex = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
        this.oreResourceIndex = new HashMap<>();
        for (ChunkCell[] row : this.cells)
            for (ChunkCell cell : row) {
                if (cell == null)
                    continue;
                for (ResourceVoxel voxel : cell.oreVoxels) {
                    this.orePositionIndex.put(voxel.worldPos.asLong(), voxel);
                    this.oreResourceIndex.computeIfAbsent(voxel.id, ignored -> new ArrayList<>()).add(voxel);
                }
            }
        return this.orePositionIndex;
    }

    private void rebuildOreFaceMasks() {
        it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<ResourceVoxel> byPosition = orePositionIndex();
        ClientLevel level = this.minecraft != null ? this.minecraft.level : null;
        it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap fullFaceOcclusionCache = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        fullFaceOcclusionCache.defaultReturnValue(-1);
        long culledFaces = 0L;
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;
                for (ResourceVoxel voxel : cell.oreVoxels) {
                    int mask = ALL_FACE_MASK;
                    int currentOcclusionMask = level != null && GPU_ORE_INTERNAL_FACE_CULLING_ENABLED
                            ? getOreFullFaceOcclusionMask(level, voxel, fullFaceOcclusionCache) : 0;
                    for (Direction direction : DIRECTIONS) {
                        ResourceVoxel neighbor = byPosition.get(voxel.worldPos.relative(direction).asLong());
                        if (neighbor == null || !isResourceVisible(neighbor.id))
                            continue;
                        boolean sameRenderOcclusion = voxel.state.skipRendering(neighbor.state, direction);
                        boolean sharedOpaqueInterior = false;
                        if (level != null && GPU_ORE_INTERNAL_FACE_CULLING_ENABLED
                                && (currentOcclusionMask & (1 << direction.ordinal())) != 0) {
                            int neighborOcclusionMask = getOreFullFaceOcclusionMask(level, neighbor,
                                    fullFaceOcclusionCache);
                            int oppositeFaceBit = 1 << direction.getOpposite().ordinal();
                            sharedOpaqueInterior = (neighborOcclusionMask & oppositeFaceBit) != 0;
                        }
                        if (sameRenderOcclusion || sharedOpaqueInterior) {
                            mask &= ~(1 << direction.ordinal());
                            culledFaces++;
                        }
                    }
                    voxel.visibleFaceMask = mask;
                }
            }
        }
        this.lastOreInternalFacesCulled = culledFaces;
        if (gpuCacheDebugEnabled) {
            LOGGER.info("[VeinSensor] ore internal faces removed: {}", culledFaces);
        }
    }

    private static int getOreFullFaceOcclusionMask(ClientLevel level, ResourceVoxel voxel,
            it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap cache) {
        long positionKey = voxel.worldPos.asLong();
        int cached = cache.get(positionKey);
        if (cached >= 0)
            return cached;
        int faceMask = 0;
        try {
            BlockState state = voxel.state;
            if (state.getRenderShape() == RenderShape.MODEL && state.canOcclude()
                    && state.isSolidRender(level, voxel.worldPos)) {
                for (Direction direction : DIRECTIONS) {
                    if (Block.isFaceFull(state.getFaceOcclusionShape(level, voxel.worldPos, direction), direction)) {
                        faceMask |= 1 << direction.ordinal();
                    }
                }
            }
        } catch (Throwable ignored) {
            faceMask = 0;
        }
        cache.put(positionKey, faceMask);
        return faceMask;
    }

    private BitSet collectOreTilesAffectedByResource(int resourceId) {
        it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<ResourceVoxel> byPosition = orePositionIndex();
        BitSet affected = new BitSet(GPU_TILE_COUNT);
        for (ResourceVoxel voxel : this.oreResourceIndex.getOrDefault(resourceId, List.of())) {
            int ownTile = gpuTileIndexForWorldPos(voxel.worldPos);
            if (ownTile >= 0)
                affected.set(ownTile);
            for (Direction direction : DIRECTIONS) {
                ResourceVoxel neighbor = byPosition.get(voxel.worldPos.relative(direction).asLong());
                if (neighbor == null)
                    continue;
                int neighborTile = gpuTileIndexForWorldPos(neighbor.worldPos);
                if (neighborTile >= 0)
                    affected.set(neighborTile);
            }
        }
        return affected;
    }

    private void rebuildOreRenderCache() {
        rebuildOreRenderCache(null);
    }

    private void rebuildOreRenderCache(BitSet dirtyTiles) {
        if (dirtyTiles != null && dirtyTiles.isEmpty())
            return;
        boolean fullRebuild = dirtyTiles == null || dirtyTiles.cardinality() >= GPU_TILE_COUNT;

        if (fullRebuild) {
            for (int gx = 0; gx < GRID_SIZE; gx++) {
                for (int gz = 0; gz < GRID_SIZE; gz++) {
                    ChunkCell cell = this.cells[gx][gz];
                    if (cell == null)
                        continue;
                    for (RenderSection section : cell.renderSections)
                        section.oreEntries.clear();
                    cell.renderSections.removeIf(RenderSection::isEmpty);
                    cell.renderSectionByY.entrySet().removeIf(entry -> entry.getValue().isEmpty());
                }
            }
        } else {
            for (int tileIndex = dirtyTiles.nextSetBit(0); tileIndex >= 0;
                    tileIndex = dirtyTiles.nextSetBit(tileIndex + 1)) {
                if (tileIndex >= GPU_TILE_COUNT)
                    continue;
                int tileX = tileIndex / GPU_TILE_AXIS_COUNT;
                int tileZ = tileIndex % GPU_TILE_AXIS_COUNT;
                int startX = tileX * GPU_TILE_CHUNKS;
                int startZ = tileZ * GPU_TILE_CHUNKS;
                int endX = Math.min(GRID_SIZE, startX + GPU_TILE_CHUNKS);
                int endZ = Math.min(GRID_SIZE, startZ + GPU_TILE_CHUNKS);
                for (int gx = startX; gx < endX; gx++) {
                    for (int gz = startZ; gz < endZ; gz++) {
                        ChunkCell cell = this.cells[gx][gz];
                        if (cell == null)
                            continue;
                        for (RenderSection section : cell.renderSections)
                            section.oreEntries.clear();
                        cell.renderSections.removeIf(RenderSection::isEmpty);
                        cell.renderSectionByY.entrySet().removeIf(entry -> entry.getValue().isEmpty());
                    }
                }
            }
        }

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null || !cell.scanned || !isGridCellInRenderRange(gx, gz))
                    continue;
                if (!fullRebuild) {
                    int tileIndex = gpuTileIndexForChunk(gx, gz);
                    if (!dirtyTiles.get(tileIndex))
                        continue;
                }

                float chunkOriginX = (gx - GRID_CENTER) * 16.0F - 8.0F;
                float chunkOriginZ = (gz - GRID_CENTER) * 16.0F - 8.0F;
                for (ResourceVoxel voxel : cell.oreVoxels) {
                    if (voxel.visibleFaceMask == 0 || !isResourceVisible(voxel.id))
                        continue;
                    BlockRenderEntry entry = new BlockRenderEntry(chunkOriginX + voxel.localX,
                            sceneYForWorldY(voxel.worldPos.getY()), chunkOriginZ + voxel.localZ,
                            voxel.state, voxel.worldPos, voxel.visibleFaceMask, null);
                    getOrCreateRenderSection(cell, voxel.worldPos.getY()).oreEntries.add(entry);
                }
                sortRenderSections(cell);
            }
        }

        this.oreRenderEntryCount = 0;
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;
                for (RenderSection section : cell.renderSections) {
                    this.oreRenderEntryCount += section.oreEntries.size();
                }
            }
        }

        this.visibleChunkMaskValid = false;
        this.visibleRenderListsDirty = true;
        invalidateVisibleRenderBatches();
        if (fullRebuild)
            invalidateGpuOreGeometry();
        else
            invalidateGpuOreTiles(dirtyTiles);
        rebuildOreModelWarmupQueue();
    }

    private void sortGlobalStatistics() {
        List<ResourceCount> sorted = new ArrayList<>(this.globalStatistics.values());
        sorted.sort(Comparator.comparingLong((ResourceCount count) -> count.blocks).reversed().thenComparingInt(count
                -> count.id));
        this.globalStatistics.clear();
        for (ResourceCount count : sorted)
            this.globalStatistics.put(count.id, count);
    }

    private void rebuildVisibleResourceCache() {
        this.mapTextureDirty = true;
        this.hoveredChunkTooltip = List.of();
        this.pickCacheReady = false;
        this.chunkTooltipScroll = 0;
        Comparator<ResourceCount> order = Comparator
                .comparingLong((ResourceCount count) -> count.blocks).reversed()
                .thenComparingInt(count -> count.id);
        this.visibleGlobalStatisticsCache.clear();
        this.visibleGlobalBlocksCache = 0L;
        for (ResourceCount resource : this.globalStatistics.values()) {
            if (isResourceVisible(resource.id)) {
                this.visibleGlobalStatisticsCache.add(resource);
                this.visibleGlobalBlocksCache += resource.blocks;
            }
        }
        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                ChunkCell cell = this.cells[gx][gz];
                if (cell == null)
                    continue;

                cell.sortedResources.clear();
                cell.sortedResources.addAll(cell.resources.values());
                cell.sortedResources.sort(order);
                cell.filteredResources.clear();
                Arrays.fill(cell.visibleOreByColumn, null);

                for (ResourceCount resource : cell.sortedResources) {
                    if (isResourceVisible(resource.id))
                        cell.filteredResources.add(resource);
                }

                for (ResourceVoxel voxel : cell.oreVoxels) {
                    if (!isResourceVisible(voxel.id)
                            || voxel.localX < 0 || voxel.localX >= 16
                            || voxel.localZ < 0 || voxel.localZ >= 16) {
                        continue;
                    }
                    int columnIndex = voxel.localZ * 16 + voxel.localX;
                    ResourceVoxel currentTop = cell.visibleOreByColumn[columnIndex];
                    if (currentTop == null
                            || voxel.worldPos.getY() > currentTop.worldPos.getY()) {
                        cell.visibleOreByColumn[columnIndex] = voxel;
                    }
                }
            }
        }
    }

    private List<ResourceCount> visibleResources(ChunkCell cell) {
        return cell == null ? List.of() : cell.filteredResources;
    }

    private boolean isResourceVisible(int id) {
        return this.resourceFilterLookup.isEmpty() || this.resourceFilterLookup.contains(id);
    }

    private List<ResourceCount> visibleGlobalStatistics() {
        return this.visibleGlobalStatisticsCache;
    }

    private long visibleGlobalResourceBlocks() {
        return this.visibleGlobalBlocksCache;
    }

    private void renderProjectedChunkLabels(PoseStack graphics, Matrix4f matrix) {
        renderProjectedChunkLabel(graphics, matrix, this.selectedGridX, this.selectedGridZ, true);
        if (this.hoveredGridX >= 0 && this.hoveredGridZ >= 0 && (this.hoveredGridX != this.selectedGridX || this.hoveredGridZ != this
                .selectedGridZ)) {
            renderProjectedChunkLabel(graphics, matrix, this.hoveredGridX, this.hoveredGridZ, false);
        }
    }

    private void renderProjectedChunkLabel(PoseStack graphics, Matrix4f matrix, int gx, int gz, boolean selected) {
        if (!isGridCellInRenderRange(gx, gz))
            return;
        ChunkCell cell = this.cells[gx][gz];
        if (cell == null)
            return;
        float lift = selected ? 0.48F : 0.22F;
        float chunkY = this.pitch > 90.0F ? sceneYForWorldY(this.worldBottomY)
                : cell.surfaceLoaded ? sceneYForWorldY(cell.maxTopY) : 0.0F;
        ProjectedPoint point = projectPoint(matrix,(gx - GRID_CENTER) * 16.0F, chunkY + lift + 5.2F,(gz - GRID_CENTER) * 16.0F);
        if (!cell.scanned) {
            this.font.draw(graphics, "?",(int) point.x - 2,(int) point.y - 5, COLOR_AMBER);
        } else if (cell.resourceBlocks() > 0L) {
            GuiComponent.fill(graphics,(int) point.x + 2,(int) point.y - 2,(int) point.x + 6,(int) point.y
                    + 2, COLOR_GREEN);
        }
    }

    private void renderPlayerMarker(PoseStack graphics, Matrix4f matrix) {
        if (this.minecraft == null || this.minecraft.player == null)
            return;
        double localX = this.minecraft.player.getX() - (this.mapCenterChunkX * 16.0D + 8.0D);
        double localZ = this.minecraft.player.getZ() - (this.mapCenterChunkZ * 16.0D + 8.0D);
        double renderHalfSize = this.renderGridSize * 8.0D;
        if (localX < -renderHalfSize || localX > renderHalfSize || localZ < -renderHalfSize || localZ > renderHalfSize)
            return;

        float markerY = (float)(this.minecraft.player.getY() - scenePivotY() + 1.0D);
        ProjectedPoint center = projectPoint(matrix,(float) localX, markerY,(float) localZ);

        double heading = Math.toRadians(this.minecraft.player.getYRot());
        ProjectedPoint end = projectPoint(matrix,
                (float)(localX - Math.sin(heading) * 7.0D), markerY,
                (float)(localZ + Math.cos(heading) * 7.0D));
        double directionX = end.x - center.x;
        double directionY = end.y - center.y;
        drawPlayerFacingArrow((x0, y0, x1, y1, color) -> GuiComponent.fill(graphics, x0, y0, x1, y1, color),
                center.x, center.y, directionX, directionY, COLOR_GREEN);
        GuiComponent.fill(graphics,(int) center.x - 4,(int) center.y - 4,(int) center.x + 5,(int) center.y
                + 5, 0xFF07131B);
        GuiComponent.fill(graphics,(int) center.x - 2,(int) center.y - 2,(int) center.x + 3,(int) center.y
                + 3, COLOR_GREEN);
        String playerLabel = tr("label.player");
        int labelX = directionX > 0.0D ? (int) center.x - 6 - this.font.width(playerLabel)
                : (int) center.x + 6;
        this.font.draw(graphics, playerLabel, labelX,(int) center.y - 10, COLOR_GREEN);
    }

    @FunctionalInterface
    private interface PlayerArrowPixels {
        void fill(int x0, int y0, int x1, int y1, int color);
    }

    private static void drawPlayerFacingArrow(PlayerArrowPixels pixels, double cx, double cy,
            double dx, double dy, int color) {
        double length = Math.hypot(dx, dy);
        if (!Double.isFinite(length) || length < 1.0E-6D)
            return;
        double ux = dx / length;
        double uy = dy / length;

        fillPlayerArrowTriangle(pixels, cx, cy, ux, uy, 5.5D, 16.0D, 5.0D, 0xFF07131B);
        fillPlayerArrowTriangle(pixels, cx, cy, ux, uy, 7.0D, 13.5D, 3.0D, color);
    }

    private static void fillPlayerArrowTriangle(PlayerArrowPixels pixels, double cx, double cy,
            double ux, double uy, double base, double tip,
            double halfWidth, int color) {
        double ax = cx + ux * tip, ay = cy + uy * tip;
        double bx = cx + ux * base - uy * halfWidth, by = cy + uy * base + ux * halfWidth;
        double cx2 = cx + ux * base + uy * halfWidth, cy2 = cy + uy * base - ux * halfWidth;
        int minX = (int) Math.floor(Math.min(ax, Math.min(bx, cx2)));
        int maxX = (int) Math.ceil(Math.max(ax, Math.max(bx, cx2)));
        int minY = (int) Math.floor(Math.min(ay, Math.min(by, cy2)));
        int maxY = (int) Math.ceil(Math.max(ay, Math.max(by, cy2)));
        for (int y = minY; y < maxY; y++) {
            int run = Integer.MIN_VALUE;
            for (int x = minX; x < maxX; x++) {
                double px = x + 0.5D, py = y + 0.5D;
                double e0 = (bx - ax) * (py - ay) - (by - ay) * (px - ax);
                double e1 = (cx2 - bx) * (py - by) - (cy2 - by) * (px - bx);
                double e2 = (ax - cx2) * (py - cy2) - (ay - cy2) * (px - cx2);
                boolean inside = (e0 >= 0 && e1 >= 0 && e2 >= 0)
                        || (e0 <= 0 && e1 <= 0 && e2 <= 0);
                if (inside && run == Integer.MIN_VALUE)
                    run = x;
                if (!inside && run != Integer.MIN_VALUE) {
                    pixels.fill(run, y, x, y + 1, color);
                    run = Integer.MIN_VALUE;
                }
            }
            if (run != Integer.MIN_VALUE)
                pixels.fill(run, y, maxX, y + 1, color);
        }
    }

    private void renderChunkDetails(PoseStack graphics) {
        ChunkCell cell = activeCell();
        int sx = sidePanelX();
        int sy = sidePanelY();
        int sw = sidePanelWidth();
        drawClippedString(graphics, tr("chunk_data.title"), sx + 8, sy + 7, Math.max(1, sw - 74), COLOR_CYAN);
        boolean following = cell != null && OreSensorOverlayRenderer.isFollowingChunk(cell.worldChunkX, cell.worldChunkZ);
        drawButton(graphics, sx + sw - 62, sy + 3, 57, 16,
                following ? modeText("button.stop_follow", "Stop") : modeText("button.follow", "Follow"),
                following ? COLOR_GREEN : COLOR_BLUE, following);
        if (cell == null) {
            this.font.draw(graphics, tr("chunk_data.none_selected"), sx + 8, sy + 23, COLOR_MUTED);
            return;
        }

        int statusColor = !cell.scanned ? COLOR_AMBER
                : visibleResources(cell).isEmpty() ? COLOR_MUTED : COLOR_GREEN;
        String status = !cell.scanned ? tr("chunk_data.status.not_scanned")
                : !this.localScan && !cell.surfaceLoaded ? tr("chunk_data.status.chunk_not_loaded")
                : !this.oreVolumeScanComplete && cell.resources.isEmpty() ? tr("chunk_data.status.building_veins")
                : visibleResources(cell).isEmpty()
                ? (cell.resources.isEmpty() ? tr("chunk_data.status.no_resources") : tr("chunk_data.status.no_filter_match"))
                : tr("chunk_data.status.resources_found");
        drawCoordinateString(graphics, trArgs("coordinates.chunk", cell.worldChunkX, cell.worldChunkZ), sx
                + 8, sy + 20, sw - 16, COLOR_TEXT);
        drawClippedString(graphics, status, sx + 8, sy + 30, sw - 16, statusColor);
        int minX = cell.worldChunkX * 16;
        int minZ = cell.worldChunkZ * 16;
        drawCoordinateString(graphics, trArgs("coordinates.x_range", minX, minX + 15), sx + 8, sy + 40, sw
                - 16, COLOR_MUTED);
        drawCoordinateString(graphics, trArgs("coordinates.z_range", minZ, minZ + 15), sx + 8, sy + 50, sw
                - 16, COLOR_MUTED);

        List<ResourceCount> resources = visibleResources(cell);
        int rowY = sy + 62;
        int detailBottom = sy + sideDividerOffset() - 4;
        int visibleRows = Math.max(0,(detailBottom - rowY) / 15);
        this.detailScroll = Mth.clamp(this.detailScroll, 0, Math.max(0, resources.size() - Math.max(1, visibleRows)));
        int shown = Math.min(visibleRows, Math.max(0, resources.size() - this.detailScroll));
        for (int i = 0; i < shown; i++) {
            ResourceCount resource = resources.get(this.detailScroll + i);
            ItemStack stack = this.ItemStackMap.get(resource.id);
            if (stack != null)
                renderScannerItem(graphics, stack, sx + 7, rowY - 2);
            String name = stack == null ? trArgs("resource.id", resource.id) : stack.getHoverName().getString();
            drawClippedString(graphics, name, sx + 27, rowY + 1, Math.max(12, sw - 54), resource.color);
            int infoX = sx + sw - 21;
            drawInfoIcon(graphics, infoX, rowY - 1);
            if (this.isMouseOverScreen(sx + 7, rowY - 2)) {
                this.hoveredItem = stack == null ? ItemStack.EMPTY : stack;
            }
            if (mouseOver(infoX, rowY - 1, 12, 12))
                this.hoveredTextTooltip = resourceInfoTooltip(resource, false);
            rowY += 15;
        }
        renderScrollbar(graphics, sx + sw - 7, sy + 62, Math.max(0, detailBottom - (sy + 62)), resources.size(),
                visibleRows, this.detailScroll);
        if (cell.scanned && resources.isEmpty()) {
            drawClippedString(graphics, cell.resources.isEmpty() ? tr("resource.none_found") : tr("resource.none_match_filter"),
                    sx + 8, Math.min(detailBottom - 8, rowY + 1), sw - 16, COLOR_MUTED);
        } else if (!cell.scanned) {
            drawClippedString(graphics, tr("resource.chunk_data_unavailable"), sx + 8, Math.min(detailBottom
                    - 8, rowY + 1), sw - 16, COLOR_AMBER);
        }
    }

    private void renderRightPanel(PoseStack graphics) {
        int sx = sidePanelX();
        int sy = sidePanelY();
        int sw = sidePanelWidth();
        int dividerY = sy + sideDividerOffset();
        int listY = rightListY();
        int listBottom = sy + sidePanelHeight() - 19;
        GuiComponent.fill(graphics, sx + 7, dividerY, sx + sw - 7, dividerY + 1, COLOR_BORDER);
        String heading = this.showStatistics ? tr("panel.statistics") : tr("panel.resource_filter");
        if (this.showStatistics) {
            this.font.draw(graphics, heading, sx + 8, dividerY + 22, COLOR_TEXT);
        } else {
            int resetX = filterResetButtonX();
            int headingWidth = Math.max(1, resetX - (sx + 12));
            drawClippedString(graphics, heading, sx + 8, dividerY + 22, headingWidth, COLOR_TEXT);
            drawButton(graphics, resetX, filterResetButtonY(), filterResetButtonWidth(),
                    filterResetButtonHeight(), filterResetButtonLabel(),
                    this.integerList.isEmpty() ? COLOR_MUTED : COLOR_AMBER,
                    !this.integerList.isEmpty());
        }

        if (this.showStatistics) {
            drawClippedString(graphics, trArgs("statistics.chunk_data", this.knownChunkCount), sx + 8, dividerY
                    + 34, sw - 16, COLOR_MUTED);
            drawClippedString(graphics, trArgs("statistics.missing_chunks", Math.max(0, expectedChunkCount()
                    - this.knownChunkCount)), sx + 8, dividerY + 44, sw - 16, COLOR_AMBER);
            List<ResourceCount> stats = visibleGlobalStatistics();
            drawClippedString(graphics, trArgs("statistics.resource_types", stats.size()), sx + 8, dividerY
                    + 54, sw - 16, COLOR_GREEN);
            drawClippedString(graphics, trArgs("statistics.ore_blocks", compactNumber(visibleGlobalResourceBlocks())),
                    sx + 8, dividerY + 64, sw - 16, COLOR_TEXT);
            listY = dividerY + 78;
            int visibleRows = Math.max(0,(listBottom - listY) / 15);
            this.statisticsScroll = Mth.clamp(this.statisticsScroll, 0, Math.max(0, stats.size() - Math.max(1,
                    visibleRows)));
            for (int row = 0; row < visibleRows; row++) {
                int index = this.statisticsScroll + row;
                if (index >= stats.size())
                    break;
                ResourceCount stat = stats.get(index);
                drawResourceRow(graphics, stat.id, stat.blocks, listY + row * 15, sx, Math.max(24, sw - 18),
                        stat.color, false);
            }
            renderScrollbar(graphics, sx + sw - 8, listY, Math.max(0, listBottom - listY), stats.size(), visibleRows,
                    this.statisticsScroll);
            drawClippedString(graphics, this.oreVolumeScanComplete ? tr("statistics.metric.complete") : tr("statistics.metric.building"),
                    sx + 8, sy + sidePanelHeight() - 15, sw - 16, COLOR_AMBER);
            return;
        }

        if (this.searchField != null) {
            String query = this.searchField.getValue().toLowerCase(Locale.ROOT).trim();
            List<Map.Entry<Integer, ItemStack>> filtered = filteredCatalog(query);
            int visibleRows = Math.max(0,(listBottom - listY) / 15);
            this.resourceScroll = Mth.clamp(this.resourceScroll, 0, Math.max(0, filtered.size() - Math.max(1,
                    visibleRows)));
            for (int row = 0; row < visibleRows; row++) {
                int index = this.resourceScroll + row;
                if (index >= filtered.size())
                    break;
                Map.Entry<Integer, ItemStack> entry = filtered.get(index);
                ResourceCount total = this.globalStatistics.get(entry.getKey());
                drawResourceRow(graphics, entry.getKey(), total == null ? -1L : total.blocks, listY + row * 15,
                        sx, Math.max(24, sw - 18), COLOR_TEXT, this.integerList.isEmpty() || this.integerList.contains(entry
                        .getKey()));
            }
            renderScrollbar(graphics, sx + sw - 8, listY, Math.max(0, listBottom - listY), filtered.size(),
                    visibleRows, this.resourceScroll);
            if (filtered.isEmpty()) {
                drawClippedString(graphics, tr("filter.no_results"), sx + 8, listY + 3, sw - 18, COLOR_MUTED);
            }
            drawClippedString(graphics, this.integerList.isEmpty() ? tr("filter.all_resources") : tr("filter.selected_resources"),
                    sx + 8, sy + sidePanelHeight() - 15, sw - 16, COLOR_MUTED);
        }
    }

    private List<Map.Entry<Integer, ItemStack>> filteredCatalog(String query) {
        if (query.equals(this.cachedCatalogQuery))
            return this.filteredCatalogCache;
        List<Map.Entry<Integer, ItemStack>> filtered = new ArrayList<>();
        for (Map.Entry<Integer, ItemStack> entry : this.ItemStackMap.entrySet()) {
            String name = entry.getValue().getHoverName().getString().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || name.contains(query) || Integer.toString(entry.getKey()).equals(query)) {
                filtered.add(entry);
            }
        }
        this.cachedCatalogQuery = query;
        this.filteredCatalogCache = List.copyOf(filtered);
        return this.filteredCatalogCache;
    }

    private void drawResourceRow(PoseStack graphics, int id, long amount, int y, int panelX, int panelWidth,
            int textColor, boolean selected) {
        ItemStack stack = this.ItemStackMap.get(id);
        if (selected) {
            GuiComponent.fill(graphics, panelX + 5, y - 1, panelX + panelWidth - 2, y + 14, 0xFF183F4A);
            GuiComponent.fill(graphics, panelX + 5, y - 1, panelX + 7, y + 14, COLOR_CYAN);
        }
        if (stack != null)
            renderScannerItem(graphics, stack, panelX + 7, y - 1);
        String label = stack == null ? trArgs("resource.id", id) : stack.getHoverName().getString();
        drawClippedString(graphics, label, panelX + 27, y + 3, Math.max(8, panelWidth - 48), textColor);
        int infoX = panelX + panelWidth - 15;
        drawInfoIcon(graphics, infoX, y);
        if (mouseOver(panelX + 7, y - 1, 16, 16))
            this.hoveredItem = stack == null ? ItemStack.EMPTY : stack;
        if (mouseOver(infoX, y, 12, 12)) {
            ResourceCount count = this.globalStatistics.get(id);
            this.hoveredTextTooltip = count == null
                    ? unknownResourceInfoTooltip(id, amount)
                    : resourceInfoTooltip(count, true);
        }
    }

    private void drawInfoIcon(PoseStack graphics, int x, int y) {
        boolean hovered = mouseOver(x, y, 12, 12);
        GuiComponent.fill(graphics, x, y, x + 12, y + 12, hovered ? 0xFF285D69 : 0xFF142D3A);
        frame(graphics, x, y, 12, 12, hovered ? COLOR_CYAN : COLOR_BORDER);
        this.font.draw(graphics, "i", x + 4, y + 2, hovered ? COLOR_TEXT : COLOR_CYAN);
    }

    private List<Component> resourceInfoTooltip(ResourceCount resource, boolean global) {
        List<Component> lines = new ArrayList<>();
        ItemStack stack = this.ItemStackMap.get(resource.id);
        lines.add((stack == null ? trComponent("tooltip.resource_id", resource.id) : Component.literal(stack.getHoverName()
                .getString())).withStyle(ChatFormatting.AQUA));
        lines.add(trComponent("tooltip.actual_blocks",
                Long.toString(resource.blocks)).withStyle(ChatFormatting.GREEN));
        lines.add(Component.literal(global ? tr("tooltip.available_area") : tr("tooltip.selected_chunk")).withStyle(ChatFormatting
                .GRAY));
        lines.add(Component.literal(tr("tooltip.resource_description")).withStyle(ChatFormatting.YELLOW));
        if (this.knownChunkCount < expectedChunkCount()) {
            lines.add(Component.literal(tr("tooltip.partial_chunk_data")).withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }

    private List<Component> unknownResourceInfoTooltip(int id, long amount) {
        List<Component> lines = new ArrayList<>();
        ItemStack stack = this.ItemStackMap.get(id);
        lines.add((stack == null ? trComponent("tooltip.resource_id", id) : Component.literal(stack.getHoverName().getString()))
                .withStyle(ChatFormatting.AQUA));
        if (amount < 0L) {
            lines.add(Component.literal(tr("tooltip.resource_data_unavailable")).withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.literal(tr("tooltip.resource_not_found_in_columns")).withStyle(ChatFormatting.GRAY));
            if (this.knownChunkCount < expectedChunkCount()) {
                lines.add(Component.literal(tr("tooltip.partial_resource_columns")).withStyle(ChatFormatting.GOLD));
            }
        }
        return lines;
    }

    private void renderFooter(PoseStack graphics) {
        int y = footerY() + 5;
        int x = this.getGuiLeft() + 10;
        int right = this.getGuiLeft() + this.imageWidth - 10;
        String metrics = trArgs("footer.metrics", this.knownChunkCount, this.loadedSurfaceChunkCount, visibleGlobalStatistics()
                .size(), compactNumber(visibleGlobalResourceBlocks()));
        int statusWidth = Math.min(138, Math.max(70,(right - x) / 3));
        int metricsWidth = Math.max(0, right - x - statusWidth - 10);
        drawClippedString(graphics, metrics, x, y, metricsWidth, COLOR_TEXT);
        int statusX = x + metricsWidth + 10;
        drawClippedString(graphics, this.scanStatus, statusX, y, Math.max(0, right - statusX), this.knownChunkCount < expectedChunkCount()
                || !this.oreVolumeScanComplete ? COLOR_AMBER : COLOR_GREEN);
    }

    private void drawSceneGrid(PoseStack graphics) {
        int sx = sceneX();
        int sy = sceneY();
        int sw = sceneWidth();
        int sh = sceneHeight();
        for (int i = 1; i < 10; i++) {
            int x = sx + sw * i / 10;
            int y = sy + sh * i / 10;
            GuiComponent.fill(graphics, x, sy + 1, x + 1, sy + sh - 1, 0x302C8E9A);
            GuiComponent.fill(graphics, sx + 1, y, sx + sw - 1, y + 1, 0x302C8E9A);
        }
        frame(graphics, sx, sy, sw, sh, COLOR_BORDER);
    }

    private void drawButton(PoseStack graphics, int x, int y, int width, int height,
            String label, int accent, boolean active) {
        int fill = active ? 0xFF1B3E47 : 0xFF142330;
        GuiComponent.fill(graphics, x, y + 1, x + width, y + height + 1, 0x99000000);
        GuiComponent.fill(graphics, x, y, x + width, y + height, fill);
        frame(graphics, x, y, width, height, accent);
        if (width > 5 && height > 4) {
            GuiComponent.fill(graphics, x + 2, y + 2, x + width - 2, y + 3, 0x33FFFFFF);
        }

        String text = label == null ? "" : label;
        int clipLeft = x + 4;
        int clipRight = x + width - 4;
        int clipTop = y + 1;
        int clipBottom = y + height - 1;
        int availableWidth = Math.max(1, clipRight - clipLeft);
        if (clipRight <= clipLeft || clipBottom <= clipTop || text.isEmpty())
            return;

        int textWidth = this.font.width(text);
        int textY = y + (height - this.font.lineHeight) / 2;
        int textColor = active ? 0xFFFFFFFF : accent;

        pushScannerScissor(clipLeft, clipTop, clipRight, clipBottom);
        try {
            if (textWidth <= availableWidth) {
                this.font.draw(graphics, text, x + (width - textWidth) / 2,
                        textY, textColor);
                return;
            }

            String separator = "  •  ";
            String loopText = text + separator;
            int loopWidth = Math.max(1, this.font.width(loopText));
            long phase = (System.nanoTime() / 1_000_000L) % 5_000L;
            float offset;
            if (phase < 650L) {
                offset = 0.0F;
            } else if (phase < 4_350L) {
                float progress = (phase - 650L) / 3_700.0F;
                offset = loopWidth * Mth.clamp(progress, 0.0F, 1.0F);
            } else {
                offset = loopWidth;
            }

            int drawX = clipLeft - Mth.floor(offset);
            this.font.draw(graphics, loopText, drawX, textY, textColor);
            this.font.draw(graphics, loopText, drawX + loopWidth, textY, textColor);
        } finally {
            popScannerScissor();
        }
    }

    private void drawPanel(PoseStack graphics, int x, int y, int width, int height) {
        GuiComponent.fill(graphics, x, y, x + width, y + height, 0xC0121E2A);
        GuiComponent.fill(graphics, x + 1, y + 1, x + width - 1, y + height - 1, 0xA00C1722);
        frame(graphics, x, y, width, height, COLOR_BORDER);
        GuiComponent.fill(graphics, x + 5, y + 19, x + width - 5, y + 20, 0xAA162A37);
    }

    private void drawCoordinateString(PoseStack graphics, String text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0)
            return;
        int width = this.font.width(text);
        if (width <= maxWidth) {
            this.font.draw(graphics, text, x, y, color);
            return;
        }
        float scale = maxWidth / (float) Math.max(1, width);
        graphics.pushPose();
        try {
            graphics.translate(x, y, 0.0F);
            graphics.scale(scale, scale, 1.0F);
            this.font.draw(graphics, text, 0.0F, 0.0F, color);
        } finally {
            graphics.popPose();
        }
    }

    private void drawClippedString(PoseStack graphics, String text, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0)
            return;
        String shown = text == null ? "" : text;
        if (this.font.width(shown) > maxWidth) {
            while (!shown.isEmpty() && this.font.width(shown + "…") > maxWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            shown += "…";
        }
        this.font.draw(graphics, shown, x, y, color);
    }

    private ChunkCell activeCell() {
        if (this.hoveredGridX >= 0 && this.hoveredGridZ >= 0) {
            return this.cells[this.hoveredGridX][this.hoveredGridZ];
        }
        if (this.selectedGridX < 0 || this.selectedGridX >= GRID_SIZE || this.selectedGridZ < 0 || this.selectedGridZ >= GRID_SIZE)
            return null;
        return this.cells[this.selectedGridX][this.selectedGridZ];
    }

    private List<Component> makeChunkTooltip(ChunkCell cell) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(trComponent("tooltip.chunk_coordinates", cell.worldChunkX, cell.worldChunkZ).withStyle(ChatFormatting
                .AQUA));
        int minX = cell.worldChunkX * 16;
        int minZ = cell.worldChunkZ * 16;
        tooltip.add(trComponent("tooltip.chunk_bounds", minX, minX + 15, minZ, minZ + 15).withStyle(ChatFormatting.GRAY));
        if (!cell.scanned) {
            tooltip.add(Component.literal(modeText("tooltip.chunk_data_not_received", "Chunk data not received")).withStyle(ChatFormatting
                    .GOLD));
            if (!cell.surfaceLoaded)
                tooltip.add(Component.literal(modeText("tooltip.surface_not_loaded_client", "Surface not loaded on client"))
                        .withStyle(ChatFormatting.GRAY));
            return tooltip;
        }
        tooltip.add(Component.literal(cell.surfaceLoaded ? modeText("tooltip.surface_available", "Surface available")
                : modeText("tooltip.surface_not_loaded", "Surface not loaded")).withStyle(cell.surfaceLoaded
                ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        List<ResourceCount> resources = visibleResources(cell);
        if (resources.isEmpty()) {
            String emptyText = !this.oreVolumeScanComplete && cell.scanned
                    ? modeText("tooltip.searching_vein_blocks", "Searching vein blocks…")
                    : cell.resources.isEmpty() ? modeText("tooltip.no_resources_found", "No resources found")
                    : modeText("tooltip.no_resources_after_filter", "No resources match the filter");
            tooltip.add(Component.literal(emptyText).withStyle(!this.oreVolumeScanComplete ? ChatFormatting.YELLOW
                    : ChatFormatting.GRAY));
        } else {
            for (ResourceCount resource : resources) {
                ItemStack stack = this.ItemStackMap.get(resource.id);
                String name = stack == null || stack.isEmpty() ? "#" + resource.id : stack.getHoverName().getString();
                if (name.isBlank())
                    name = "#" + resource.id;
                tooltip.add(trComponent("tooltip.resource_block_count",
                        name, Long.toString(resource.blocks)).withStyle(colorFormatting(resource.color)));
            }
            if (!this.oreVolumeScanComplete) {
                tooltip.add(Component.literal(modeText("tooltip.volume_scan_in_progress", "Volume scan in progress…")).withStyle(ChatFormatting
                        .YELLOW));
            } else {
                tooltip.add(Component.literal(modeText("tooltip.real_blocks_counted_at_y", "Actual scanned ore blocks"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        return tooltip;
    }

    private ChatFormatting colorFormatting(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        if (g > r * 1.25 && g > b * 1.1)
            return ChatFormatting.GREEN;
        if (b > r * 1.15)
            return ChatFormatting.AQUA;
        if (r > g * 1.25)
            return ChatFormatting.GOLD;
        return ChatFormatting.GRAY;
    }

    private void updateHoveredChunk(double mouseX, double mouseY) {
        boolean inside = insideScene(mouseX, mouseY);
        if (this.pickCacheReady && this.lastPickInsideScene == inside && Double.compare(this.lastPickX, mouseX) == 0
                && Double.compare(this.lastPickY, mouseY) == 0 && Float.compare(this.lastPickYaw, this.yaw) == 0
                && Float.compare(this.lastPickPitch, this.pitch) == 0 && Float.compare(this.lastPickZoom, this.zoom) == 0
                && Float.compare(this.lastPickPanX, this.panX) == 0 && Float.compare(this.lastPickPanY, this.panY) == 0
                && this.lastPickSelectedX == this.selectedGridX && this.lastPickSelectedZ == this.selectedGridZ)
            return;

        boolean cachedDescriptionValid = this.pickCacheReady;
        this.pickCacheReady = true;
        this.lastPickInsideScene = inside;
        this.lastPickX = mouseX;
        this.lastPickY = mouseY;
        this.lastPickYaw = this.yaw;
        this.lastPickPitch = this.pitch;
        this.lastPickZoom = this.zoom;
        this.lastPickPanX = this.panX;
        this.lastPickPanY = this.panY;
        this.lastPickSelectedX = this.selectedGridX;
        this.lastPickSelectedZ = this.selectedGridZ;

        int previousHoveredX = this.hoveredGridX;
        int previousHoveredZ = this.hoveredGridZ;
        this.hoveredGridX = -1;
        this.hoveredGridZ = -1;
        if (!inside) {
            this.chunkTooltipScroll = 0;
            this.hoveredChunkTooltip = List.of();
            return;
        }
        int[] picked = this.viewMode == ScannerViewMode.TWO_D
                ? pickChunkTwoDimensional(mouseX, mouseY) : pickChunk(mouseX, mouseY);
        if (picked != null && this.cells[picked[0]][picked[1]] != null) {
            this.hoveredGridX = picked[0];
            this.hoveredGridZ = picked[1];
            if (previousHoveredX != this.hoveredGridX || previousHoveredZ != this.hoveredGridZ) {
                this.chunkTooltipScroll = 0;
            }
            if (!cachedDescriptionValid || previousHoveredX != this.hoveredGridX
                    || previousHoveredZ != this.hoveredGridZ || this.hoveredChunkTooltip.isEmpty()) {
                this.hoveredChunkTooltip = makeChunkTooltip(this.cells[picked[0]][picked[1]]);
            }
        } else {
            this.chunkTooltipScroll = 0;
            this.hoveredChunkTooltip = List.of();
        }
    }

    private int[] pickChunkTwoDimensional(double mouseX, double mouseY) {
        if (!insideTwoDimensionalViewport(mouseX, mouseY))
            return null;
        float cellSize = twoDimensionalCellSize();
        float left = twoDimensionalGridLeft(cellSize);
        float top = twoDimensionalGridTop(cellSize);
        int column = -1;
        int row = -1;

        for (int index = 0; index < this.renderGridSize; index++) {
            int x0 = Math.round(left + index * cellSize);
            int x1 = Math.round(left + (index + 1) * cellSize);
            int y0 = Math.round(top + index * cellSize);
            int y1 = Math.round(top + (index + 1) * cellSize);
            if (column < 0 && mouseX >= x0 && mouseX < x1)
                column = index;
            if (row < 0 && mouseY >= y0 && mouseY < y1)
                row = index;
            if (column >= 0 && row >= 0)
                break;
        }
        if (column < 0 || row < 0)
            return null;

        int start = GRID_CENTER - this.renderGridSize / 2;
        int gridX = start + column;
        int gridZ = start + row;
        if (!isGridCellInRenderRange(gridX, gridZ))
            return null;
        return new int[]{gridX, gridZ};
    }

    private int[] pickChunk(double mouseX, double mouseY) {
        Matrix4f matrix = sceneMatrix(sceneScale());
        int bestX = -1;
        int bestZ = -1;
        float bestDepth = -Float.MAX_VALUE;

        for (int gx = 0; gx < GRID_SIZE; gx++) {
            for (int gz = 0; gz < GRID_SIZE; gz++) {
                if (!isGridCellInRenderRange(gx, gz))
                    continue;
                ChunkCell cell = this.cells[gx][gz];
                float lift = (gx == this.selectedGridX && gz == this.selectedGridZ) ? 0.48F
                        : (gx == this.hoveredGridX && gz == this.hoveredGridZ) ? 0.22F : 0.0F;
                float chunkY = this.pitch > 90.0F ? sceneYForWorldY(this.worldBottomY)
                        : cell == null || !cell.surfaceLoaded ? 0.0F : sceneYForWorldY(cell.maxTopY);
                float cx = (gx - GRID_CENTER) * 16.0F;
                float cz = (gz - GRID_CENTER) * 16.0F;
                float y = chunkY + lift;

                projectPickCorner(matrix, cx - 8.0F, y, cz - 8.0F, 0);
                projectPickCorner(matrix, cx + 8.0F, y, cz - 8.0F, 1);
                projectPickCorner(matrix, cx + 8.0F, y, cz + 8.0F, 2);
                projectPickCorner(matrix, cx - 8.0F, y, cz + 8.0F, 3);

                if (pointInPickQuad(mouseX, mouseY)) {
                    transformPoint(this.pickProjectionScratch, matrix, cx, y, cz, 1.0F);
                    float depth = this.pickProjectionScratch.z();
                    if (depth > bestDepth) {
                        bestDepth = depth;
                        bestX = gx;
                        bestZ = gz;
                    }
                }
            }
        }

        if (bestX < 0)
            return null;
        this.pickResult[0] = bestX;
        this.pickResult[1] = bestZ;
        return this.pickResult;
    }

    private void projectPickCorner(Matrix4f matrix, float x, float y, float z, int index) {
        transformPoint(this.pickProjectionScratch, matrix, x, y, z, 1.0F);
        this.pickQuadScreenX[index] = this.pickProjectionScratch.x();
        this.pickQuadScreenY[index] = this.pickProjectionScratch.y();
    }

    private boolean pointInPickQuad(double x, double y) {
        return pointInPickTriangle(x, y, 1, 2)
                || pointInPickTriangle(x, y, 2, 3);
    }

    private boolean pointInPickTriangle(double x, double y, int b, int c) {
        double d1 = sign(x, y, this.pickQuadScreenX[0], this.pickQuadScreenY[0], this.pickQuadScreenX[b], this.pickQuadScreenY[b]);
        double d2 = sign(x, y, this.pickQuadScreenX[b], this.pickQuadScreenY[b], this.pickQuadScreenX[c], this.pickQuadScreenY[c]);
        double d3 = sign(x, y, this.pickQuadScreenX[c], this.pickQuadScreenY[c], this.pickQuadScreenX[0], this.pickQuadScreenY[0]);
        boolean hasNegative = d1 < 0.0D || d2 < 0.0D || d3 < 0.0D;
        boolean hasPositive = d1 > 0.0D || d2 > 0.0D || d3 > 0.0D;
        return !(hasNegative && hasPositive);
    }

    private double sign(double px, double py, double ax, double ay, double bx, double by) {
        return (px - bx) * (ay - by) - (ax - bx) * (py - by);
    }

    private ProjectedPoint projectPoint(Matrix4f matrix, float x, float y, float z) {
        Vector4f vector = new Vector4f(x, y, z, 1.0F);
        vector.transform(matrix);
        return new ProjectedPoint(vector.x(), vector.y(), vector.z());
    }

    private Matrix4f sceneMatrix(float scale) {
        return createSceneMatrix(sceneX() + sceneWidth() / 2.0F + this.panX, sceneY() + sceneHeight() / 2.0F
                + this.panY + 6.0F, 320.0F, scale);
    }

    private void applySceneTransform(PoseStack pose, float scale) {
        pose.translate(sceneX() + sceneWidth() / 2.0F + this.panX, sceneY() + sceneHeight() / 2.0F + this.panY
                + 6.0F, 320.0F);
        pose.scale(scale, -scale, sceneDepthScale(scale));
        pose.mulPose(Vector3f.XP.rotationDegrees(this.pitch));
        pose.mulPose(Vector3f.YP.rotationDegrees(this.yaw));
    }

    private int scenePivotY() {
        return this.worldBottomY + (this.surfaceReferenceY - this.worldBottomY) / 2;
    }

    private float sceneYForWorldY(int worldY) {
        return worldY - scenePivotY();
    }

    private float sceneDepthScale(float xyScale) {
        double halfWidth = this.renderGridSize * 8.0D + 16.0D;
        double pivot = scenePivotY();
        double extentY = Math.max(Math.abs(this.worldBottomY - pivot),
                Math.abs(this.surfaceReferenceY + 2.0D - pivot));
        if (this.minecraft != null && this.minecraft.level != null) {
            extentY = Math.max(extentY, Math.abs(this.minecraft.level.getMaxBuildHeight() + 2.0D - pivot));
            extentY = Math.max(extentY, Math.abs(this.minecraft.level.getMinBuildHeight() - pivot));
        }
        double radius = Math.sqrt(2.0D * halfWidth * halfWidth + extentY * extentY);
        return Math.min(xyScale,(float)(150.0D / Math.max(1.0D, radius)));
    }

    private float sceneScale() {
        double yawRad = Math.toRadians(this.yaw);
        double pitchRad = Math.toRadians(this.pitch);
        double mapWidthBlocks = this.renderGridSize * 16.0D;
        double projectedWidth = mapWidthBlocks
        * (Math.abs(Math.cos(yawRad)) + Math.abs(Math.sin(yawRad)));
        double verticalRange = Math.max(12.0D, this.surfaceReferenceY - this.worldBottomY + 12.0D);
        double projectedHeight = mapWidthBlocks * Math.abs(Math.sin(pitchRad))
        * (Math.abs(Math.sin(yawRad)) + Math.abs(Math.cos(yawRad)))
                + verticalRange * Math.abs(Math.cos(pitchRad));
        float fitWidth = (float)((sceneWidth() - 12.0D) / Math.max(1.0D, projectedWidth));
        float fitHeight = (float)((sceneHeight() - 12.0D) / Math.max(1.0D, projectedHeight));
        return Mth.clamp(Math.min(fitWidth, fitHeight) * this.zoom, 0.08F, 12.0F);
    }

    private boolean handleClick(double mouseX, double mouseY, int button) {
        if (button == 0 && isInsideButton(mouseX, mouseY,
                sidePanelX() + sidePanelWidth() - 62, sidePanelY() + 3, 57, 16)) {
            toggleOreTracking();
            return true;
        }
        if (button == 0 && beginScrollbarDrag(mouseX, mouseY))
            return true;
        if (isInsideButton(mouseX, mouseY, resetButtonX(), this.getGuiTop() + 5, resetButtonWidth(), 20) && button == 0) {
            resetCamera();
            return true;
        }
        if (isInsideButton(mouseX, mouseY, statisticsButtonX(), this.getGuiTop() + 5, statisticsButtonWidth(),
                20) && button == 0) {
            this.showStatistics = !this.showStatistics;
            this.resourceScroll = 0;
            this.statisticsScroll = 0;
            this.scrollbarDragging = false;
            if (this.searchField != null) {
                this.searchField.setFocus(false);
                this.searchField.setVisible(!this.showStatistics);
            }
            return true;
        }
        if (isInsideButton(mouseX, mouseY, refreshButtonX(), this.getGuiTop() + 5, refreshButtonWidth(), 20)
                && button == 0) {
            requestRefresh();
            return true;
        }
        if (!this.showStatistics && button == 0
                && isInsideButton(mouseX, mouseY, filterResetButtonX(), filterResetButtonY(),
                filterResetButtonWidth(), filterResetButtonHeight())) {
            if (this.searchField != null)
                this.searchField.setFocus(false);
            this.scrollbarDragging = false;
            resetResourceFilter();
            return true;
        }
        if (isInsideButton(mouseX, mouseY, oreOverlayButtonX(), mapPanelY() + 3,
                mapControlButtonWidth(), 16) && button == 0) {
            cycleSceneContentMode();
            return true;
        }
        if (isInsideButton(mouseX, mouseY, viewModeButtonX(), mapPanelY() + 3,
                mapControlButtonWidth(), 16) && button == 0) {
            setViewMode(this.viewMode == ScannerViewMode.THREE_D
                    ? ScannerViewMode.TWO_D : ScannerViewMode.THREE_D);
            return true;
        }
        if (isInsideButton(mouseX, mouseY, topViewButtonX(), mapPanelY() + 3,
                mapControlButtonWidth(), 16) && button == 0) {
            setTopCompassView();
            return true;
        }
        if (isInsideButton(mouseX, mouseY, chunkOutlineButtonX(), mapPanelY() + 3,
                mapControlButtonWidth(), 16) && button == 0) {
            this.showHoveredChunkOutline = !this.showHoveredChunkOutline;
            persistViewState();
            return true;
        }

        if (insideScene(mouseX, mouseY) && (button == 0 || button == 1)) {
            this.cameraDragging = button == 0;
            this.cameraPanning = button == 1;
            this.previewMoved = false;
            this.mouseDownX = mouseX;
            this.mouseDownY = mouseY;
            this.lastMouseX = mouseX;
            this.lastMouseY = mouseY;
            return true;
        }

        if (button == 0 && !this.showStatistics && this.searchField != null && !this.searchField.isMouseOver(mouseX,
                mouseY)) {
            int listY = rightListY();
            int listBottom = sidePanelY() + sidePanelHeight() - 19;
            int rows = Math.max(0,(listBottom - listY) / 15);
            if (mouseX >= sidePanelX() + 5 && mouseX <= sidePanelX() + sidePanelWidth() - 5 && mouseY >= listY
                    && mouseY < listY + rows * 15) {
                List<Map.Entry<Integer, ItemStack>> filtered = filteredCatalog(this.searchField.getValue().toLowerCase(Locale
                        .ROOT).trim());
                int row = (int)((mouseY - listY) / 15.0D);
                int index = this.resourceScroll + row;
                if (index >= 0 && index < filtered.size()) {
                    int infoX = sidePanelX() + Math.max(24, sidePanelWidth() - 18) - 15;
                    if (mouseOver(infoX, listY + row * 15, 12, 12))
                        return true;
                    toggleResourceFilter(filtered.get(index).getKey());
                    this.searchField.setFocus(false);
                    return true;
                }
            }
        }

        if (this.searchField != null && !this.searchField.isMouseOver(mouseX, mouseY)) {
            this.searchField.setFocus(false);
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (handleClick(mouseX, mouseY, button))
            return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (handleClick(mouseX, mouseY, button))
            return;
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.scrollbarDragging) {
            this.scrollbarDragging = false;
            this.draggedScrollbarMode = 0;
            return true;
        }
        if (button == 0 && this.cameraDragging) {
            updateHoveredChunk(mouseX, mouseY);
            if (!this.previewMoved && this.hoveredGridX >= 0 && this.hoveredGridZ >= 0) {
                int nextSelectedX = this.hoveredGridX;
                int nextSelectedZ = this.hoveredGridZ;
                boolean selectionChanged = nextSelectedX != this.selectedGridX || nextSelectedZ != this.selectedGridZ;
                this.selectedGridX = nextSelectedX;
                this.selectedGridZ = nextSelectedZ;
                if (hasShiftDown())
                    toggleOreTracking();
                if (selectionChanged && this.terrainLodTier > 0) {
                    invalidateVisibleRenderBatches();
                    invalidateTerrainDetailKeepingReady();
                }
            }
            this.cameraDragging = false;
            this.previewMoved = false;
            return true;
        }
        if (button == 1 && this.cameraPanning) {
            this.cameraPanning = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private record CameraPanPoint(double x, double y) {}

    private static double cameraPanCross(CameraPanPoint a, CameraPanPoint b, CameraPanPoint c) {
        return (b.x() - a.x()) * (c.y() - a.y()) - (b.y() - a.y()) * (c.x() - a.x());
    }

    private static CameraPanPoint constrainCameraPan(List<CameraPanPoint> points, double x, double y) {
        List<CameraPanPoint> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble(CameraPanPoint::x).thenComparingDouble(CameraPanPoint::y));
        List<CameraPanPoint> unique = new ArrayList<>(sorted.size());
        for (CameraPanPoint point : sorted) {
            if (unique.isEmpty() || !point.equals(unique.get(unique.size() - 1)))
                unique.add(point);
        }
        if (unique.isEmpty())
            return new CameraPanPoint(0.0D, 0.0D);
        if (unique.size() == 1)
            return unique.get(0);

        List<CameraPanPoint> hull = new ArrayList<>(unique.size() * 2);
        for (CameraPanPoint point : unique) {
            while (hull.size() >= 2 && cameraPanCross(hull.get(hull.size() - 2), hull.get(hull.size() - 1),
                    point) <= 0.0D) {
                hull.remove(hull.size() - 1);
            }
            hull.add(point);
        }
        int lowerSize = hull.size();
        for (int i = unique.size() - 2; i >= 0; i--) {
            CameraPanPoint point = unique.get(i);
            while (hull.size() > lowerSize && cameraPanCross(hull.get(hull.size() - 2), hull.get(hull.size()
                    - 1), point) <= 0.0D) {
                hull.remove(hull.size() - 1);
            }
            hull.add(point);
        }
        hull.remove(hull.size() - 1);

        CameraPanPoint requested = new CameraPanPoint(x, y);
        boolean inside = hull.size() >= 3;
        for (int i = 0; inside && i < hull.size(); i++) {
            if (cameraPanCross(hull.get(i), hull.get((i + 1) % hull.size()), requested) < 0.0D)
                inside = false;
        }
        if (inside)
            return requested;

        CameraPanPoint closest = hull.get(0);
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < hull.size(); i++) {
            CameraPanPoint a = hull.get(i);
            CameraPanPoint b = hull.get((i + 1) % hull.size());
            double dx = b.x() - a.x();
            double dy = b.y() - a.y();
            double lengthSquared = dx * dx + dy * dy;
            double t = lengthSquared == 0.0D ? 0.0D : Math.max(0.0D, Math.min(1.0D,
                    ((x - a.x()) * dx + (y - a.y()) * dy) / lengthSquared));
            double px = a.x() + t * dx;
            double py = a.y() + t * dy;
            double distance = (x - px) * (x - px) + (y - py) * (y - py);
            if (distance < bestDistance) {
                bestDistance = distance;
                closest = new CameraPanPoint(px, py);
            }
        }
        return closest;
    }

    private void clampThreeDimensionalPan() {
        if (this.viewMode != ScannerViewMode.THREE_D || sceneWidth() <= 0 || sceneHeight() <= 0)
            return;
        if (!Float.isFinite(this.panX) || !Float.isFinite(this.panY)) {
            this.panX = 0.0F;
            this.panY = 0.0F;
        }
        float scale = sceneScale();
        if (!Float.isFinite(scale) || scale <= 0.0F)
            return;
        float halfSize = Math.max(1, this.renderGridSize) * 8.0F;
        float minY = sceneYForWorldY(this.worldBottomY);
        float maxY = sceneYForWorldY(Math.max(this.worldBottomY,
                Math.max(this.surfaceReferenceY, this.surfaceMinY))) + 2.0F;
        Matrix4f projection = createSceneMatrix(0.0F, 0.0F, 0.0F, scale);
        List<CameraPanPoint> limits = new ArrayList<>(8);
        for (int corner = 0; corner < 8; corner++) {
            float x = (corner & 1) == 0 ? -halfSize : halfSize;
            float y = (corner & 2) == 0 ? minY : maxY;
            float z = (corner & 4) == 0 ? -halfSize : halfSize;
            Vector4f projected = transformPoint(this.pickProjectionScratch, projection, x, y, z, 1.0F);
            float px = projected.x();
            float py = projected.y();
            if (!Float.isFinite(px) || !Float.isFinite(py))
                return;

            limits.add(new CameraPanPoint(-px, -py));
        }
        CameraPanPoint clamped = constrainCameraPan(limits, this.panX, this.panY);
        float nextX = (float) clamped.x();
        float nextY = (float) clamped.y();
        if (Float.compare(this.panX, nextX) != 0 || Float.compare(this.panY, nextY) != 0) {
            this.panX = nextX;
            this.panY = nextY;
            this.pickCacheReady = false;
            this.visibleChunkMaskValid = false;
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.scrollbarDragging && button == 0) {
            dragScrollbar(mouseY);
            return true;
        }
        if (this.cameraDragging && button == 0) {
            double moved = Math.abs(mouseX - this.mouseDownX) + Math.abs(mouseY - this.mouseDownY);
            if (moved > 3.0D) {
                this.previewMoved = true;
                if (this.viewMode == ScannerViewMode.THREE_D) {
                    this.yaw = Mth.wrapDegrees(this.yaw + (float)(mouseX - this.lastMouseX) * 0.78F);
                    this.pitch = Mth.clamp(this.pitch + (float)(mouseY - this.lastMouseY) * 0.62F, 8.0F, 90.0F);
                    clampThreeDimensionalPan();
                    this.visibleChunkMaskValid = false;
                } else {
                    this.panX += (float)(mouseX - this.lastMouseX);
                    this.panY += (float)(mouseY - this.lastMouseY);
                    clampTwoDimensionalPan();
                }
                persistViewState();
                this.pickCacheReady = false;
            }
            this.lastMouseX = mouseX;
            this.lastMouseY = mouseY;
            return true;
        }
        if (this.cameraPanning && button == 1) {
            this.panX += (float)(mouseX - this.lastMouseX);
            this.panY += (float)(mouseY - this.lastMouseY);
            if (this.viewMode == ScannerViewMode.TWO_D) {
                clampTwoDimensionalPan();
            } else {
                clampThreeDimensionalPan();
            }
            this.visibleChunkMaskValid = false;
            persistViewState();
            this.pickCacheReady = false;
            this.lastMouseX = mouseX;
            this.lastMouseY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaY) {
        if (insideScene(mouseX, mouseY) && deltaY != 0.0D) {
            if (hasShiftDown() && !this.cameraDragging && !this.cameraPanning) {
                updateHoveredChunk(mouseX, mouseY);
                if (!this.hoveredChunkTooltip.isEmpty()) {
                    int maximum = Math.max(0, wrappedChunkTooltipLines().size() - chunkTooltipVisibleRows());
                    int step = deltaY < 0.0D ? 3 : -3;
                    this.chunkTooltipScroll = Mth.clamp(this.chunkTooltipScroll + step, 0, maximum);
                    return true;
                }
            }
            if (this.viewMode == ScannerViewMode.THREE_D) {
                float oldScale = sceneScale();
                float nextZoom = Mth.clamp(this.zoom * (deltaY > 0 ? 1.20F : 1.0F / 1.20F),
                        0.25F, 16.0F);
                this.zoom = nextZoom;
                float newScale = sceneScale();
                if (oldScale > 1.0E-5F && Float.isFinite(oldScale) && Float.isFinite(newScale)) {
                    float ratio = newScale / oldScale;
                    float centerX = sceneX() + sceneWidth() * 0.5F;
                    float centerY = sceneY() + sceneHeight() * 0.5F + 6.0F;
                    this.panX = (float) mouseX - centerX
                            - ((float) mouseX - centerX - this.panX) * ratio;
                    this.panY = (float) mouseY - centerY
                            - ((float) mouseY - centerY - this.panY) * ratio;
                }
                clampThreeDimensionalPan();
            } else {
                float oldCellSize = twoDimensionalCellSize();
                this.zoom = Mth.clamp(this.zoom * (deltaY > 0 ? 1.20F : 1.0F / 1.20F), 0.25F, 16.0F);
                float ratio = twoDimensionalCellSize() / oldCellSize;
                float centerX = twoDimensionalViewportX() + twoDimensionalViewportWidth() * 0.5F;
                float centerY = twoDimensionalViewportY() + twoDimensionalViewportHeight() * 0.5F;
                this.panX = (float) mouseX - centerX - ((float) mouseX - centerX - this.panX) * ratio;
                this.panY = (float) mouseY - centerY - ((float) mouseY - centerY - this.panY) * ratio;
                clampTwoDimensionalPan();
            }
            this.pickCacheReady = false;
            this.visibleChunkMaskValid = false;
            persistViewState();
            return true;
        }
        if (insideSidePanel(mouseX, mouseY) && deltaY != 0.0D) {
            int step = deltaY < 0.0D ? 1 : -1;
            if (mouseY < sidePanelY() + sideDividerOffset()) {
                ChunkCell cell = activeCell();
                int resourceCount = visibleResources(cell).size();
                int visibleRows = Math.max(0,(sideDividerOffset() - 66) / 15);
                this.detailScroll = Mth.clamp(this.detailScroll + step, 0, Math.max(0, resourceCount - Math.max(1,
                        visibleRows)));
            } else if (this.showStatistics) {
                int total = visibleGlobalStatistics().size();
                int visible = Math.max(0,(sidePanelY() + sidePanelHeight() - 19 - statisticsListY()) / 15);
                this.statisticsScroll = Mth.clamp(this.statisticsScroll + step, 0, Math.max(0, total - Math.max(1,
                        visible)));
            } else {
                int total = filteredCatalog(this.searchField == null ? "" : this.searchField.getValue().toLowerCase(Locale
                        .ROOT).trim()).size();
                int visible = Math.max(0,(sidePanelY() + sidePanelHeight() - 19 - rightListY()) / 15);
                this.resourceScroll = Mth.clamp(this.resourceScroll + step, 0, Math.max(0, total - Math.max(1,
                        visible)));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.searchField != null && this.searchField.charTyped(codePoint, modifiers)) {
            this.resourceScroll = 0;
            this.statisticsScroll = 0;
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchField != null && this.searchField.keyPressed(keyCode, scanCode, modifiers)) {
            this.resourceScroll = 0;
            this.statisticsScroll = 0;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void toggleResourceFilter(int id) {
        this.localOreWork = null;
        boolean filterWasActive = !this.resourceFilterLookup.isEmpty();
        BitSet affectedOreTiles = this.viewMode == ScannerViewMode.THREE_D
                && this.threeDimensionalRendererInitialized
                ? collectOreTilesAffectedByResource(id) : null;

        if (this.resourceFilterLookup.remove(id)) {
            this.integerList.removeIf(value -> value != null && value == id);
        } else {
            this.resourceFilterLookup.add(id);
            if (!this.integerList.contains(id))
                this.integerList.add(id);
        }

        boolean filterIsActive = !this.resourceFilterLookup.isEmpty();
        boolean requiresFullOreRebuild = filterWasActive != filterIsActive;

        rebuildVisibleResourceCache();
        if (this.viewMode == ScannerViewMode.THREE_D && this.threeDimensionalRendererInitialized) {
            rebuildOreFaceMasks();
            if (requiresFullOreRebuild || affectedOreTiles == null || affectedOreTiles.isEmpty()) {
                rebuildOreRenderCache();
            } else {
                rebuildOreRenderCache(affectedOreTiles);
            }
        }
        this.resourceScroll = 0;
        this.statisticsScroll = 0;
        this.detailScroll = 0;
        this.pickCacheReady = false;
        if (this.minecraft != null && this.minecraft.player != null) {
            new PacketItemStackEvent(id, this.minecraft.player);
        }
        this.update = true;
    }

    private void resetResourceFilter() {
        this.localOreWork = null;
        Set<Integer> previouslySelected = new LinkedHashSet<>();
        for (Integer id : this.resourceFilterLookup) {
            if (id != null)
                previouslySelected.add(id);
        }
        for (Integer id : this.integerList) {
            if (id != null)
                previouslySelected.add(id);
        }
        if (previouslySelected.isEmpty() && this.integerList.isEmpty()
                && this.resourceFilterLookup.isEmpty())
            return;

        this.integerList.clear();
        this.resourceFilterLookup.clear();
        rebuildVisibleResourceCache();

        if (this.viewMode == ScannerViewMode.THREE_D && this.threeDimensionalRendererInitialized) {
            rebuildOreFaceMasks();
            rebuildOreRenderCache();
        }

        this.resourceScroll = 0;
        this.statisticsScroll = 0;
        this.detailScroll = 0;
        this.pickCacheReady = false;
        if (this.minecraft != null && this.minecraft.player != null) {
            for (Integer id : previouslySelected) {
                new PacketItemStackEvent(id, this.minecraft.player);
            }
        }
        this.update = true;
    }

    private void requestRefresh() {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.gameMode == null) {
            this.scanStatus = tr("status.no_connection");
            return;
        }
        if (this.minecraft.options.keyShift.isDown()) {
            this.scanStatus = tr("status.release_shift");
            return;
        }

        InteractionHand hand = null;
        ItemStack mainHand = this.minecraft.player.getMainHandItem();
        ItemStack offHand = this.minecraft.player.getOffhandItem();
        if (!mainHand.isEmpty() && mainHand.getItem() == this.sensorStack.getItem()) {
            hand = InteractionHand.MAIN_HAND;
        } else if (!offHand.isEmpty() && offHand.getItem() == this.sensorStack.getItem()) {
            hand = InteractionHand.OFF_HAND;
        }
        if (hand == null || !(this.sensorStack.getItem() instanceof ItemVeinSensor<?>)) {
            this.scanStatus = tr("status.hold_sensor");
            return;
        }

        this.refreshRequestPending = true;
        this.refreshWaitTicks = 0;
        refreshYaw = this.yaw;
        refreshPitch = this.pitch;
        refreshZoom = this.zoom;
        refreshPanX = this.panX;
        refreshPanY = this.panY;
        refreshSelectedGridX = this.selectedGridX;
        refreshSelectedGridZ = this.selectedGridZ;
        expectRefreshedScreen = true;
        persistViewState();
        this.scanStatus = tr("status.scan_requested");
        invalidateAsyncMeshGeneration();
        this.minecraft.gameMode.useItem(this.minecraft.player, hand);
    }

    private void resetCamera() {
        this.yaw = -36.0F;
        this.pitch = 62.0F;
        this.zoom = 1.48F;
        this.panX = 0.0F;
        this.panY = 0.0F;
        this.pickCacheReady = false;
        this.visibleChunkMaskValid = false;
        persistViewState();
    }

    private void setTopCompassView() {
        this.yaw = 0.0F;
        this.pitch = 90.0F;
        this.panX = 0.0F;
        this.panY = 0.0F;
        this.pickCacheReady = false;
        this.visibleChunkMaskValid = false;
        persistViewState();
    }

    private boolean isTopCompassView() {
        return Math.abs(Mth.wrapDegrees(this.yaw)) < 0.5F
                && Math.abs(this.pitch - 90.0F) < 0.5F;
    }

    private boolean isInsideButton(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private boolean insideScene(double mouseX, double mouseY) {
        if (this.viewMode == ScannerViewMode.TWO_D) {
            return insideTwoDimensionalViewport(mouseX, mouseY);
        }
        return mouseX >= sceneX() && mouseX < sceneX() + sceneWidth()
                && mouseY >= sceneY() && mouseY < sceneY() + sceneHeight();
    }

    private boolean insideSidePanel(double mouseX, double mouseY) {
        return mouseX >= sidePanelX() && mouseX < sidePanelX() + sidePanelWidth()
                && mouseY >= sidePanelY() && mouseY < sidePanelY() + sidePanelHeight();
    }

    private boolean mouseOver(int x, int y, int width, int height) {
        return this.currentMouseX >= x && this.currentMouseX < x + width
                && this.currentMouseY >= y && this.currentMouseY < y + height;
    }

    private boolean isMouseOverScreen(int x, int y) {
        return mouseOver(x, y, 16, 16);
    }

    private int originX() {
        return this.getGuiLeft();
    }

    private int originY() {
        return this.getGuiTop();
    }

    private int mapPanelX() {
        return originX() + 8;
    }

    private int mapPanelY() {
        return originY() + HEADER_HEIGHT + 2;
    }

    private int mapPanelWidth() {
        int proportional = Math.round((this.imageWidth - 28) * 0.57F);
        int maximum = this.imageWidth - 8 - 8 - 88 - 8;
        return Mth.clamp(Math.min(proportional, maximum), 96, Math.max(96, this.imageWidth - 112));
    }

    private int mapPanelHeight() {
        return Math.max(80, this.imageHeight - HEADER_HEIGHT - FOOTER_HEIGHT - 6);
    }

    private int sidePanelX() {
        return mapPanelX() + mapPanelWidth() + 8;
    }

    private int sidePanelY() {
        return mapPanelY();
    }

    private int sidePanelWidth() {
        return Math.max(72, originX() + this.imageWidth - 8 - sidePanelX());
    }

    private int sidePanelHeight() {
        return mapPanelHeight();
    }

    private int sceneX() {
        return mapPanelX() + 6;
    }

    private int sceneY() {
        return mapPanelY() + 22;
    }

    private int sceneWidth() {
        return Math.max(40, mapPanelWidth() - 12);
    }

    private int sceneHeight() {
        return Math.max(40, mapPanelHeight() - 58);
    }

    private int renderRangeSliderY() {
        return mapPanelY() + mapPanelHeight() - 21;
    }

    private int footerY() {
        return originY() + this.imageHeight - FOOTER_HEIGHT;
    }

    private int mapControlButtonWidth() {
        int titleReserve = mapPanelWidth() >= 205 ? 104 : 0;
        int gaps = 3 * 3;
        int margins = 12;
        return Mth.clamp((mapPanelWidth() - titleReserve - gaps - margins) / 4, 16, 58);
    }

    private int chunkOutlineButtonX() {
        return mapPanelX() + mapPanelWidth() - mapControlButtonWidth() - 7;
    }

    private int topViewButtonX() {
        return chunkOutlineButtonX() - 3 - mapControlButtonWidth();
    }

    private int viewModeButtonX() {
        return topViewButtonX() - 3 - mapControlButtonWidth();
    }

    private int oreOverlayButtonX() {
        return viewModeButtonX() - 3 - mapControlButtonWidth();
    }

    private boolean oreOverlayButtonActive() {
        return this.viewMode == ScannerViewMode.TWO_D ? this.showOreOverlay : shows3dOres();
    }

    private int oreOverlayButtonColor() {
        if (this.viewMode == ScannerViewMode.TWO_D)
            return this.showOreOverlay ? COLOR_GREEN : COLOR_MUTED;
        return switch (this.sceneContentMode) {
            case TERRAIN_AND_ORES -> COLOR_GREEN;
            case ORES_ONLY -> COLOR_CYAN;
            case TERRAIN_ONLY -> COLOR_MUTED;
        };
    }

    private static String modeText(String key, String fallback) {
        String translated = tr(key);
        String fullKey = "screen.industrialupgrade.vein_sensor." + key;
        return translated == null || translated.isEmpty() || translated.equals(fullKey)
                || translated.equals(key) ? fallback : translated;
    }

    private String sceneContentModeText() {
        return switch (this.sceneContentMode) {
            case TERRAIN_AND_ORES -> modeText("button.content.all", "Terrain + ores");
            case ORES_ONLY -> modeText("button.content.ores_only", "Ores only");
            case TERRAIN_ONLY -> modeText("button.content.terrain_only", "Terrain only");
        };
    }

    private String oreOverlayButtonLabel() {
        if (this.viewMode == ScannerViewMode.THREE_D) {
            if (mapControlButtonWidth() < 25) {
                return switch (this.sceneContentMode) {
                    case TERRAIN_AND_ORES -> "+";
                    case ORES_ONLY -> "O";
                    case TERRAIN_ONLY -> "T";
                };
            }
            if (mapControlButtonWidth() < 42) {
                return switch (this.sceneContentMode) {
                    case TERRAIN_AND_ORES -> modeText("button.content.all_short", "ALL");
                    case ORES_ONLY -> modeText("button.content.ores_short", "ORE");
                    case TERRAIN_ONLY -> modeText("button.content.terrain_short", "LAND");
                };
            }
            return sceneContentModeText();
        }
        if (mapControlButtonWidth() < 25)
            return this.showOreOverlay ? "O" : "○";
        if (mapControlButtonWidth() < 35)
            return this.showOreOverlay ? "ORE" : "OFF";
        return this.showOreOverlay ? tr("button.ores.on") : tr("button.ores.off");
    }

    private String viewModeButtonLabel() {
        if (mapControlButtonWidth() < 24)
            return this.viewMode == ScannerViewMode.TWO_D ? "2" : "3";
        return this.viewMode == ScannerViewMode.TWO_D ? "2D" : "3D";
    }

    private String topViewButtonLabel() {
        return mapControlButtonWidth() < 25 ? "N" : mapControlButtonWidth() < 35 ? "N↑" : "TOP N↑";
    }

    private String chunkOutlineButtonLabel() {
        if (mapControlButtonWidth() < 25)
            return this.showHoveredChunkOutline ? "□" : "·";
        if (mapControlButtonWidth() < 35)
            return this.showHoveredChunkOutline ? "GRID" : "—";
        return this.showHoveredChunkOutline ? tr("button.outline.on") : tr("button.outline.off");
    }

    private int sideDividerOffset() {
        return Mth.clamp(sidePanelHeight() - 70, 78, 118);
    }

    private int filterResetButtonWidth() {
        return sidePanelWidth() >= 120 ? 44 : 20;
    }

    private int filterResetButtonHeight() {
        return 14;
    }

    private int filterResetButtonX() {
        return sidePanelX() + sidePanelWidth() - 8 - filterResetButtonWidth();
    }

    private int filterResetButtonY() {
        return sidePanelY() + sideDividerOffset() + 22;
    }

    private String filterResetButtonLabel() {
        return filterResetButtonWidth() >= 30 ? tr("button.reset") : "↺";
    }

    private int searchFieldY() {
        return sidePanelY() + sideDividerOffset() + 7;
    }

    private int rightListY() {
        return sidePanelY() + sideDividerOffset() + 38;
    }

    private int statisticsListY() {
        return sidePanelY() + sideDividerOffset() + 78;
    }

    private int scrollbarThumbHeight(int trackHeight, int totalItems, int visibleItems) {
        if (trackHeight <= 0 || visibleItems <= 0 || totalItems <= visibleItems)
            return trackHeight;
        return Mth.clamp((int) Math.round(trackHeight * (visibleItems / (double) totalItems)), Math.min(12,
                trackHeight), trackHeight);
    }

    private int scrollbarThumbY(int trackY, int trackHeight, int totalItems, int visibleItems, int scroll) {
        int thumbHeight = scrollbarThumbHeight(trackHeight, totalItems, visibleItems);
        int range = Math.max(0, trackHeight - thumbHeight);
        int maxScroll = Math.max(0, totalItems - Math.max(1, visibleItems));
        if (range == 0 || maxScroll == 0)
            return trackY;
        return trackY + Math.round(range * (scroll / (float) maxScroll));
    }

    private void renderScrollbar(PoseStack graphics, int x, int y, int height, int totalItems, int visibleItems,
            int scroll) {
        if (height <= 4)
            return;
        GuiComponent.fill(graphics, x, y, x + 4, y + height, 0xFF09131C);
        frame(graphics, x, y, 4, height, COLOR_BORDER);
        if (totalItems <= visibleItems || visibleItems <= 0)
            return;
        int thumbHeight = scrollbarThumbHeight(height, totalItems, visibleItems);
        int thumbY = scrollbarThumbY(y, height, totalItems, visibleItems, scroll);
        GuiComponent.fill(graphics, x + 1, thumbY, x + 3, thumbY + thumbHeight, COLOR_CYAN);
    }

    private boolean beginScrollbarDrag(double mouseX, double mouseY) {
        if (!insideSidePanel(mouseX, mouseY))
            return false;
        int sx = sidePanelX();
        int sw = sidePanelWidth();
        int trackX = sx + sw - 8;
        if (mouseX < trackX - 2 || mouseX >= trackX + 6)
            return false;

        if (mouseY < sidePanelY() + sideDividerOffset() - 2) {
            int top = sidePanelY() + 62;
            int bottom = sidePanelY() + sideDividerOffset() - 4;
            int total = visibleResources(activeCell()).size();
            int visible = Math.max(0,(bottom - top) / 15);
            if (total <= visible || bottom <= top)
                return false;
            this.draggedScrollbarMode = 3;
            this.scrollbarDragging = true;
            int thumbY = scrollbarThumbY(top, bottom - top, total, visible, this.detailScroll);
            int thumbH = scrollbarThumbHeight(bottom - top, total, visible);
            this.scrollbarGrabOffset = mouseY >= thumbY && mouseY < thumbY + thumbH
                    ? (int) mouseY - thumbY : thumbH / 2;
            dragScrollbar(mouseY);
            return true;
        }

        int top = this.showStatistics ? statisticsListY() : rightListY();
        int bottom = sidePanelY() + sidePanelHeight() - 19;
        if (mouseY < top)
            return false;
        int visible = Math.max(0,(bottom - top) / 15);
        int total;
        if (this.showStatistics)
            total = visibleGlobalStatistics().size();
        else {
            String query = this.searchField == null ? ""
                    : this.searchField.getValue().toLowerCase(Locale.ROOT).trim();
            total = filteredCatalog(query).size();
        }
        if (total <= visible || bottom <= top)
            return false;
        this.draggedScrollbarMode = this.showStatistics ? 2 : 1;
        this.scrollbarDragging = true;
        int current = this.showStatistics ? this.statisticsScroll : this.resourceScroll;
        int thumbY = scrollbarThumbY(top, bottom - top, total, visible, current);
        int thumbH = scrollbarThumbHeight(bottom - top, total, visible);
        this.scrollbarGrabOffset = mouseY >= thumbY && mouseY < thumbY + thumbH
                ? (int) mouseY - thumbY : thumbH / 2;
        dragScrollbar(mouseY);
        return true;
    }

    private void dragScrollbar(double mouseY) {
        int top;
        int bottom;
        int total;
        int visible;
        if (this.draggedScrollbarMode == 3) {
            top = sidePanelY() + 62;
            bottom = sidePanelY() + sideDividerOffset() - 4;
            total = visibleResources(activeCell()).size();
            visible = Math.max(0,(bottom - top) / 15);
        } else {
            top = this.draggedScrollbarMode == 2 ? statisticsListY() : rightListY();
            bottom = sidePanelY() + sidePanelHeight() - 19;
            visible = Math.max(0,(bottom - top) / 15);
            if (this.draggedScrollbarMode == 2)
                total = visibleGlobalStatistics().size();
            else
                total = filteredCatalog(this.searchField == null ? "" : this.searchField.getValue().toLowerCase(Locale.ROOT)
                        .trim()).size();
        }
        int trackHeight = Math.max(0, bottom - top);
        int thumbHeight = scrollbarThumbHeight(trackHeight, total, visible);
        int maxPosition = Math.max(1, trackHeight - thumbHeight);
        int thumbTop = Mth.clamp((int) mouseY - this.scrollbarGrabOffset, top, top + maxPosition);
        int maxScroll = Math.max(0, total - Math.max(1, visible));
        int value = Math.round((thumbTop - top) / (float) maxPosition * maxScroll);
        if (this.draggedScrollbarMode == 3)
            this.detailScroll = value;
        else if (this.draggedScrollbarMode == 2)
            this.statisticsScroll = value;
        else if (this.draggedScrollbarMode == 1)
            this.resourceScroll = value;
    }

    private int resetButtonWidth() {
        return this.imageWidth >= 420 ? 78 : this.imageWidth >= 350 ? 58 : 34;
    }

    private int statisticsButtonWidth() {
        return this.imageWidth >= 420 ? 82 : this.imageWidth >= 350 ? 66 : 45;
    }

    private int refreshButtonWidth() {
        return this.imageWidth >= 420 ? 110 : this.imageWidth >= 350 ? 88 : 58;
    }

    private int headerButtonGap() {
        return this.imageWidth >= 420 ? 6 : this.imageWidth >= 350 ? 4 : 3;
    }

    private String resetButtonLabel() {
        return this.imageWidth >= 420 ? tr("button.reset_view") : this.imageWidth >= 350 ? tr("button.reset")
                : "↺";
    }

    private String statisticsButtonLabel() {
        return this.imageWidth >= 420 ? tr("button.statistics") : this.imageWidth >= 350 ? tr("button.statistics_short")
                : tr("button.statistics_tiny");
    }

    private String statisticsButtonShortLabel() {
        return this.imageWidth >= 350 ? tr("button.back_to_map") : tr("button.map");
    }

    private String refreshButtonLabel() {
        return this.imageWidth >= 420 ? tr("button.refresh_scan") : this.imageWidth >= 350 ? tr("button.refresh")
                : tr("button.scan");
    }

    private int refreshButtonX() {
        return originX() + this.imageWidth - 8 - refreshButtonWidth();
    }

    private int statisticsButtonX() {
        return refreshButtonX() - headerButtonGap() - statisticsButtonWidth();
    }

    private int resetButtonX() {
        return statisticsButtonX() - headerButtonGap() - resetButtonWidth();
    }

    private static String compactNumber(long number) {
        if (number >= 1_000_000L)
            return String.format(Locale.ROOT, "%.1fM", number / 1_000_000.0D);
        if (number >= 1_000L)
            return String.format(Locale.ROOT, "%.1fK", number / 1_000.0D);
        return Long.toString(number);
    }

    private static void frame(PoseStack graphics, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0)
            return;
        GuiComponent.fill(graphics, x, y, x + width, y + 1, color);
        GuiComponent.fill(graphics, x, y + height - 1, x + width, y + height, color);
        GuiComponent.fill(graphics, x, y, x + 1, y + height, color);
        GuiComponent.fill(graphics, x + width - 1, y, x + width, y + height, color);
    }

    @Override
    protected ResourceLocation getTexture() {
        return BACKGROUND;
    }

    private static final class ResourceVoxel {
        private final int id;
        private final int localX;
        private final int localZ;
        private final BlockState state;
        private final BlockPos worldPos;
        private final int color;
        private int visibleFaceMask = ALL_FACE_MASK;

        private ResourceVoxel(int id, int localX, int localZ, BlockState state,
                BlockPos worldPos, int color) {
            this.id = id;
            this.localX = localX;
            this.localZ = localZ;
            this.state = state;
            this.worldPos = worldPos;
            this.color = color;
        }
    }
}
