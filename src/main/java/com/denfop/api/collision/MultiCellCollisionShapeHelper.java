package com.denfop.api.collision;

import com.denfop.blockentity.base.BlockEntityBase;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class MultiCellCollisionShapeHelper {
    private static final double EPS = 1.0E-6D;
    private static final double MIN_PART_SIZE = 1.0E-4D;
    private static final VoxelShape EMPTY_SHAPE = Shapes.empty();

    private static final Map<BlockEntityBase, MasterCache> CACHE =
            new WeakHashMap<>();

    private MultiCellCollisionShapeHelper() {
    }

    private static synchronized MasterCache getCache(BlockEntityBase master) {
        int id = master.teBlock.getIDBlock();

        MasterCache cache = CACHE.get(master);

        if (cache == null || cache.id != id) {
            cache = new MasterCache(id);
            CACHE.put(master, cache);
        }

        return cache;
    }

    public static VoxelShape buildClippedShapeForCell(
            BlockEntityBase master,
            BlockPos masterPos,
            BlockPos cellPos,
            boolean forCollision
    ) {
        return getCache(master).getShape(
                master,
                masterPos,
                cellPos,
                forCollision
        );
    }

    public static Set<BlockPos> collectCoveredCells(
            BlockEntityBase master,
            BlockPos masterPos,
            boolean forCollision
    ) {
        return getCache(master).getCoveredCells(
                master,
                masterPos,
                forCollision
        );
    }

    public static VoxelShape getFullShape(
            BlockEntityBase master,
            boolean forCollision
    ) {
        return getCache(master).getFullShape(
                master,
                forCollision
        );
    }

    public static synchronized void invalidate(BlockPos pos) {
        CACHE.keySet().removeIf(master -> master.getBlockPos().equals(pos));
    }

    public static synchronized void invalidate(BlockEntityBase master) {
        CACHE.remove(master);
    }

    public static synchronized void clear() {
        CACHE.clear();
    }

    private static VoxelShape clipBox(
            AABB box,
            int dx,
            int dy,
            int dz
    ) {
        double minX = Math.max(box.minX, dx);
        double minY = Math.max(box.minY, dy);
        double minZ = Math.max(box.minZ, dz);

        double maxX = Math.min(box.maxX, dx + 1.0D);
        double maxY = Math.min(box.maxY, dy + 1.0D);
        double maxZ = Math.min(box.maxZ, dz + 1.0D);

        if (maxX - minX <= MIN_PART_SIZE
                || maxY - minY <= MIN_PART_SIZE
                || maxZ - minZ <= MIN_PART_SIZE) {
            return EMPTY_SHAPE;
        }

        double localMinX = snap(minX - dx);
        double localMinY = snap(minY - dy);
        double localMinZ = snap(minZ - dz);

        double localMaxX = snap(maxX - dx);
        double localMaxY = snap(maxY - dy);
        double localMaxZ = snap(maxZ - dz);

        if (localMaxX - localMinX <= MIN_PART_SIZE
                || localMaxY - localMinY <= MIN_PART_SIZE
                || localMaxZ - localMinZ <= MIN_PART_SIZE) {
            return EMPTY_SHAPE;
        }

        return Shapes.box(
                localMinX,
                localMinY,
                localMinZ,
                localMaxX,
                localMaxY,
                localMaxZ
        );
    }

    private static double snap(double value) {
        if (Math.abs(value) < EPS) {
            return 0.0D;
        }

        if (Math.abs(value - 1.0D) < EPS) {
            return 1.0D;
        }

        return value;
    }

    private static int floorCell(double value) {
        return (int) Math.floor(value);
    }

    private static int ceilCell(double value) {
        return (int) Math.floor(value - EPS);
    }

    private static long key(int dx, int dy, int dz) {
        return BlockPos.asLong(dx, dy, dz);
    }

    private static final class MasterCache {
        private final int id;
        private final CellCache renderCache = new CellCache();
        private final CellCache collisionCache = new CellCache();

        private MasterCache(int id) {
            this.id = id;
        }

        private CellCache cache(boolean forCollision) {
            return forCollision ? collisionCache : renderCache;
        }

        private VoxelShape getShape(
                BlockEntityBase master,
                BlockPos masterPos,
                BlockPos cellPos,
                boolean forCollision
        ) {
            return cache(forCollision).getShape(
                    master,
                    masterPos,
                    cellPos,
                    forCollision
            );
        }

        private Set<BlockPos> getCoveredCells(
                BlockEntityBase master,
                BlockPos masterPos,
                boolean forCollision
        ) {
            return cache(forCollision).getCoveredCells(
                    master,
                    masterPos,
                    forCollision
            );
        }

        private VoxelShape getFullShape(
                BlockEntityBase master,
                boolean forCollision
        ) {
            return cache(forCollision).getFullShape(
                    master,
                    forCollision
            );
        }
    }

    private static final class CellCache {
        private int id = Integer.MIN_VALUE;
        private List<AABB> aabbs = List.of();

        private VoxelShape fullShape = EMPTY_SHAPE;
        private boolean fullShapeBuilt;

        private final Long2ObjectOpenHashMap<VoxelShape> clippedShapes =
                new Long2ObjectOpenHashMap<>();

        private final LongOpenHashSet coveredRelativeCells =
                new LongOpenHashSet();

        private boolean clippedShapesBuilt;

        private void ensureAabbs(
                BlockEntityBase master,
                boolean forCollision
        ) {
            int id = master.teBlock.getIDBlock();

            List<AABB> current = master.getAabbs(true);
            if (current == null)
                current = List.of();
            if (this.id == id && aabbs.equals(current)) {
                return;
            }
            this.id = id;

            aabbs = current.isEmpty() ? List.of() : new ArrayList<>(current);
            fullShape = EMPTY_SHAPE;
            fullShapeBuilt = false;
            clippedShapes.clear();
            coveredRelativeCells.clear();
            clippedShapesBuilt = false;
        }

        private void ensureFullShape(
                BlockEntityBase master,
                boolean forCollision
        ) {
            ensureAabbs(master, forCollision);

            if (fullShapeBuilt) {
                return;
            }

            if (aabbs.isEmpty()) {
                fullShape = EMPTY_SHAPE;
                fullShapeBuilt = true;
                return;
            }

            VoxelShape result = EMPTY_SHAPE;

            for (AABB box : aabbs) {
                result = Shapes.or(
                        result,
                        Shapes.create(box)
                );
            }

            fullShape = result.optimize();
            fullShapeBuilt = true;
        }

        private void ensureClippedShapes(
                BlockEntityBase master,
                boolean forCollision
        ) {
            ensureAabbs(master, forCollision);

            if (clippedShapesBuilt) {
                return;
            }

            if (aabbs.isEmpty()) {
                clippedShapesBuilt = true;
                return;
            }

            for (AABB box : aabbs) {
                int minX = floorCell(box.minX);
                int minY = floorCell(box.minY);
                int minZ = floorCell(box.minZ);

                int maxX = ceilCell(box.maxX);
                int maxY = ceilCell(box.maxY);
                int maxZ = ceilCell(box.maxZ);

                for (int x = minX; x <= maxX; x++) {
                    for (int y = minY; y <= maxY; y++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            VoxelShape part = clipBox(box, x, y, z);

                            if (part.isEmpty()) {
                                continue;
                            }

                            long cacheKey = key(x, y, z);
                            VoxelShape existing = clippedShapes.get(cacheKey);

                            if (existing == null) {
                                clippedShapes.put(cacheKey, part);
                            } else {
                                clippedShapes.put(
                                        cacheKey,
                                        Shapes.or(existing, part)
                                );
                            }

                            coveredRelativeCells.add(cacheKey);
                        }
                    }
                }
            }

            clippedShapesBuilt = true;
        }

        private VoxelShape getFullShape(
                BlockEntityBase master,
                boolean forCollision
        ) {
            ensureFullShape(master, forCollision);
            return fullShape;
        }

        private VoxelShape getShape(
                BlockEntityBase master,
                BlockPos masterPos,
                BlockPos cellPos,
                boolean forCollision
        ) {
            ensureClippedShapes(master, forCollision);

            int dx = cellPos.getX() - masterPos.getX();
            int dy = cellPos.getY() - masterPos.getY();
            int dz = cellPos.getZ() - masterPos.getZ();

            VoxelShape cached = clippedShapes.get(
                    key(dx, dy, dz)
            );

            return cached != null ? cached : EMPTY_SHAPE;
        }

        private Set<BlockPos> getCoveredCells(
                BlockEntityBase master,
                BlockPos masterPos,
                boolean forCollision
        ) {
            ensureClippedShapes(master, forCollision);

            if (coveredRelativeCells.isEmpty()) {
                return Collections.emptySet();
            }

            Set<BlockPos> result = new HashSet<>(
                    Math.max(16, coveredRelativeCells.size())
            );

            LongIterator iterator = coveredRelativeCells.iterator();

            while (iterator.hasNext()) {
                BlockPos relative = BlockPos.of(iterator.nextLong());
                result.add(masterPos.offset(relative));
            }

            return result;
        }
    }
}
