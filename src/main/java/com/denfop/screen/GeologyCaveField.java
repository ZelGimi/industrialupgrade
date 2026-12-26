package com.denfop.screen;

public final class GeologyCaveField {
    private static final int MIN_COMPONENT_SIZE = 8;
    private static final int MIN_REAL_CAVE_CELLS_BEFORE_RECONSTRUCTION = 32;

    private GeologyCaveField() {
    }

    public static Result analyze(boolean[][][] passable, int[][] topY, int bottomWorldY,
            long worldSeed, int chunkX, int chunkZ) {
        validate(passable, topY);
        final int width = passable.length;
        final int height = passable[0].length;
        final int depth = passable[0][0].length;
        final int total = width * height * depth;
        boolean[][][] mask = new boolean[width][height][depth];
        boolean[][][] realMask = new boolean[width][height][depth];
        boolean[][][] proceduralMask = new boolean[width][height][depth];
        boolean[][][] visited = new boolean[width][height][depth];
        int[] queue = new int[total];

        int acceptedRealCells = 0;
        int largestComponentSize = 0;
        double realCenterX = width * 0.5D;
        double realCenterY = bottomWorldY + height * 0.5D;
        double realCenterZ = depth * 0.5D;

        for (int x = 1; x < width - 1; x++) {
            for (int yIndex = 3; yIndex < height - 3; yIndex++) {
                final int worldY = bottomWorldY + yIndex;
                for (int z = 1; z < depth - 1; z++) {
                    if (visited[x][yIndex][z] || !eligible(passable, topY, bottomWorldY,
                            x, yIndex, z)) {
                        continue;
                    }

                    int head = 0;
                    int tail = 0;
                    queue[tail++] = flatten(x, yIndex, z, height, depth);
                    visited[x][yIndex][z] = true;
                    long sumX = 0L;
                    long sumY = 0L;
                    long sumZ = 0L;

                    while (head < tail) {
                        int index = queue[head++];
                        int cz = index % depth;
                        int cy = (index / depth) % height;
                        int cx = index / (depth * height);
                        sumX += cx;
                        sumY += bottomWorldY + cy;
                        sumZ += cz;

                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx - 1, cy, cz, height, depth);
                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx + 1, cy, cz, height, depth);
                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx, cy - 1, cz, height, depth);
                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx, cy + 1, cz, height, depth);
                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx, cy, cz - 1, height, depth);
                        tail = enqueue(passable, topY, bottomWorldY, visited, queue, tail,
                                cx, cy, cz + 1, height, depth);
                    }

                    for (int i = 0; i < tail; i++) {
                        int index = queue[i];
                        int cz = index % depth;
                        int cy = (index / depth) % height;
                        int cx = index / (depth * height);
                        mask[cx][cy][cz] = true;
                        realMask[cx][cy][cz] = true;
                    }
                    if (tail < MIN_COMPONENT_SIZE) {
                        continue;
                    }
                    acceptedRealCells += tail;
                    if (tail > largestComponentSize) {
                        largestComponentSize = tail;
                        realCenterX = sumX / (double) tail;
                        realCenterY = sumY / (double) tail;
                        realCenterZ = sumZ / (double) tail;
                    }
                }
            }
        }

        boolean procedural = acceptedRealCells < MIN_REAL_CAVE_CELLS_BEFORE_RECONSTRUCTION;
        int proceduralCells = 0;
        double modelCenterX = realCenterX;
        double modelCenterY = realCenterY;
        double modelCenterZ = realCenterZ;

        if (procedural) {
            long seed = mix64(worldSeed ^ ((long) chunkX * 0x9E3779B97F4A7C15L)
                    ^ ((long) chunkZ * 0xC2B2AE3D27D4EB4FL));
            double averageSurface = averageSurface(topY, width, depth);
            double span = Math.max(12.0D, averageSurface - bottomWorldY);
            double tunnelY = clamp(averageSurface - span * 0.56D,
                    bottomWorldY + 6.0D, averageSurface - 7.0D);
            double phase = hash01(seed, chunkX, 0, chunkZ, 17) * Math.PI * 2.0D;

            for (int z = 1; z < depth - 1; z++) {
                double wave = Math.sin(z * 0.31D + phase);
                double centerX = width * 0.5D + wave * 1.25D
                        + noise3(seed, z * 0.22D, 2.0D, chunkZ * 0.15D) * 0.55D;
                double centerY = tunnelY + Math.sin(z * 0.27D + phase * 0.73D) * 1.75D
                        + noise3(seed, 13.0D, z * 0.19D, 3.0D) * 0.85D;
                double radiusX = 2.65D + (noise3(seed, 2.0D, z * 0.22D, 7.0D) + 1.0D) * 0.30D;
                double radiusY = 2.05D + (noise3(seed, 9.0D, z * 0.18D, 4.0D) + 1.0D) * 0.30D;

                for (int x = 1; x < width - 1; x++) {
                    for (int yIndex = 3; yIndex < height - 3; yIndex++) {
                        int worldY = bottomWorldY + yIndex;
                        if (worldY >= topY[x][z] - 5)
                            continue;
                        double dx = (x - centerX) / radiusX;
                        double dy = (worldY - centerY) / radiusY;
                        double roughness = noise3(seed, x * 0.53D, worldY * 0.47D, z * 0.53D) * 0.105D;
                        if (dx * dx + dy * dy < 1.0D + roughness) {
                            if (!mask[x][yIndex][z]) {
                                proceduralCells++;
                                proceduralMask[x][yIndex][z] = true;
                            }
                            mask[x][yIndex][z] = true;
                        }
                    }
                }
            }

            for (int chamber = 0; chamber < 2; chamber++) {
                int chamberZ = (int) Math.round(depth * (chamber == 0 ? 0.36D : 0.68D));
                double chamberX = width * 0.5D + (chamber == 0 ? -1.4D : 1.5D)
                        + noise3(seed, chamber * 3.0D, 5.0D, 1.0D) * 0.65D;
                double chamberY = tunnelY + (chamber == 0 ? 1.0D : -0.7D);
                double radiusX = 3.1D + hash01(seed, chamber, 2, 8, 31) * 0.55D;
                double radiusY = 2.55D + hash01(seed, chamber, 5, 4, 32) * 0.50D;
                double radiusZ = 2.0D + hash01(seed, chamber, 6, 7, 33) * 0.65D;

                for (int x = 1; x < width - 1; x++) {
                    for (int z = 1; z < depth - 1; z++) {
                        double dz = (z - chamberZ) / radiusZ;
                        if (dz * dz >= 1.15D)
                            continue;
                        for (int yIndex = 3; yIndex < height - 3; yIndex++) {
                            int worldY = bottomWorldY + yIndex;
                            if (worldY >= topY[x][z] - 5)
                                continue;
                            double dx = (x - chamberX) / radiusX;
                            double dy = (worldY - chamberY) / radiusY;
                            double roughness = noise3(seed, x * 0.48D, worldY * 0.51D, z * 0.48D) * 0.095D;
                            if (dx * dx + dy * dy + dz * dz < 1.0D + roughness) {
                                if (!mask[x][yIndex][z]) {
                                    proceduralCells++;
                                    proceduralMask[x][yIndex][z] = true;
                                }
                                mask[x][yIndex][z] = true;
                            }
                        }
                    }
                }
            }

            modelCenterX = width * 0.5D;
            modelCenterY = tunnelY;
            modelCenterZ = (depth - 1) * 0.5D;
        }

        return new Result(mask, realMask, proceduralMask, bottomWorldY, acceptedRealCells, proceduralCells,
                acceptedRealCells > 0, proceduralCells > 0,(int) Math.round(modelCenterX),
                (int) Math.round(modelCenterY),(int) Math.round(modelCenterZ),
                (int) Math.round(realCenterX),(int) Math.round(realCenterY),
                (int) Math.round(realCenterZ));
    }

    public static boolean[][][] createOrganicChamberMask(int width, int height, int depth,
            int bottomWorldY, int[][] topY,
            int startX, int startWorldY, int startZ,
            int chamberWidth, int chamberHeight,
            int chamberLength, long seed) {
        boolean[][][] mask = new boolean[width][height][depth];
        if (width <= 0 || height <= 0 || depth <= 0 || topY == null)
            return mask;

        int endX = Math.min(width - 2, startX + chamberWidth - 1);
        int endY = Math.min(bottomWorldY + height - 2, startWorldY + chamberHeight - 1);
        int endZ = Math.min(depth - 2, startZ + chamberLength - 1);
        int firstX = Math.max(1, startX);
        int firstY = Math.max(bottomWorldY + 2, startWorldY);
        int firstZ = Math.max(1, startZ);
        if (endX < firstX || endY < firstY || endZ < firstZ)
            return mask;

        double cx = startX + (chamberWidth - 1) * 0.5D;
        double cy = startWorldY + (chamberHeight - 1) * 0.5D;
        double cz = startZ + (chamberLength - 1) * 0.5D;
        double rx = Math.max(1.0D, chamberWidth * 0.50D - 0.12D);
        double ry = Math.max(0.85D, chamberHeight * 0.50D - 0.12D);
        double rz = Math.max(1.0D, chamberLength * 0.50D - 0.12D);
        long chamberSeed = mix64(seed ^ 0xD1B54A32D192ED03L);

        for (int x = firstX; x <= endX; x++) {
            for (int z = firstZ; z <= endZ; z++) {
                if (x >= topY.length || z >= topY[x].length)
                    continue;
                for (int worldY = firstY; worldY <= endY; worldY++) {
                    if (worldY >= topY[x][z] - 4)
                        continue;
                    int yIndex = worldY - bottomWorldY;
                    if (yIndex < 0 || yIndex >= height)
                        continue;
                    double dx = (x - cx) / rx;
                    double dy = (worldY - cy) / ry;
                    double dz = (z - cz) / rz;
                    double broad = dx * dx + dy * dy + dz * dz;
                    double rough = noise3(chamberSeed, x * 0.67D, worldY * 0.61D, z * 0.67D) * 0.105D;
                    double rib = Math.sin(x * 0.57D + z * 0.29D + worldY * 0.18D) * 0.018D;
                    if (broad < 1.0D + rough + rib) {
                        mask[x][yIndex][z] = true;
                    }
                }
            }
        }
        return mask;
    }

    public static int count(boolean[][][] mask) {
        if (mask == null)
            return 0;
        int count = 0;
        for (boolean[][] plane : mask) {
            for (boolean[] row : plane) {
                for (boolean cell : row)
                    if (cell)
                        count++;
            }
        }
        return count;
    }

    private static int enqueue(boolean[][][] passable, int[][] topY, int bottomWorldY,
            boolean[][][] visited, int[] queue, int tail,
            int x, int yIndex, int z, int height, int depth) {
        if (x <= 0 || x >= passable.length - 1 || z <= 0 || z >= depth - 1
                || yIndex <= 2 || yIndex >= height - 3
                || visited[x][yIndex][z]
                || !eligible(passable, topY, bottomWorldY, x, yIndex, z)) {
            return tail;
        }
        visited[x][yIndex][z] = true;
        queue[tail++] = flatten(x, yIndex, z, height, depth);
        return tail;
    }

    private static boolean eligible(boolean[][][] passable, int[][] topY, int bottomWorldY,
            int x, int yIndex, int z) {
        int worldY = bottomWorldY + yIndex;
        return passable[x][yIndex][z] && x > 0 && x < passable.length - 1
                && z > 0 && z < passable[0][0].length - 1
                && yIndex > 2 && yIndex < passable[0].length - 3
                && worldY < topY[x][z] - 5;
    }

    private static int flatten(int x, int y, int z, int height, int depth) {
        return (x * height + y) * depth + z;
    }

    private static double averageSurface(int[][] topY, int width, int depth) {
        long sum = 0L;
        int count = 0;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                sum += topY[x][z];
                count++;
            }
        }
        return count == 0 ? 64.0D : sum / (double) count;
    }

    private static double clamp(double value, double min, double max) {
        if (max < min)
            return (min + max) * 0.5D;
        return Math.max(min, Math.min(max, value));
    }

    private static double noise3(long seed, double x, double y, double z) {
        int x0 = floor(x), y0 = floor(y), z0 = floor(z);
        int x1 = x0 + 1, y1 = y0 + 1, z1 = z0 + 1;
        double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
        double c000 = hash01(seed, x0, y0, z0, 0);
        double c100 = hash01(seed, x1, y0, z0, 0);
        double c010 = hash01(seed, x0, y1, z0, 0);
        double c110 = hash01(seed, x1, y1, z0, 0);
        double c001 = hash01(seed, x0, y0, z1, 0);
        double c101 = hash01(seed, x1, y0, z1, 0);
        double c011 = hash01(seed, x0, y1, z1, 0);
        double c111 = hash01(seed, x1, y1, z1, 0);
        double zLow = lerp(lerp(c000, c100, fx), lerp(c010, c110, fx), fy);
        double zHigh = lerp(lerp(c001, c101, fx), lerp(c011, c111, fx), fy);
        return lerp(zLow, zHigh, fz);
    }

    private static int floor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }

    private static double smooth(double t) {
        return t * t * (3.0D - 2.0D * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double hash01(long seed, int x, int y, int z, int salt) {
        long value = seed;
        value ^= (long) x * 0x9E3779B97F4A7C15L;
        value = Long.rotateLeft(value, 19);
        value ^= (long) y * 0xC2B2AE3D27D4EB4FL;
        value = Long.rotateLeft(value, 23);
        value ^= (long) z * 0x165667B19E3779F9L;
        value ^= (long) salt * 0x85EBCA77C2B2AE63L;
        value = mix64(value);
        return ((value >>> 11) * 0x1.0p-53) * 2.0D - 1.0D;
    }

    private static long mix64(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static void validate(boolean[][][] passable, int[][] topY) {
        if (passable == null || passable.length < 3 || passable[0] == null
                || passable[0].length < 1 || passable[0][0] == null
                || passable[0][0].length < 3 || topY == null
                || topY.length != passable.length) {
            throw new IllegalArgumentException("Invalid geological snapshot dimensions");
        }
        int height = passable[0].length;
        int depth = passable[0][0].length;
        for (boolean[][] xPlane : passable) {
            if (xPlane == null || xPlane.length != height) {
                throw new IllegalArgumentException("Non-uniform geological snapshot height");
            }
            for (boolean[] row : xPlane) {
                if (row == null || row.length != depth) {
                    throw new IllegalArgumentException("Non-uniform geological snapshot depth");
                }
            }
        }
        for (int[] row : topY) {
            if (row == null || row.length != depth) {
                throw new IllegalArgumentException("Column-height map does not match snapshot");
            }
        }
    }

    public static final class Result {
        private final boolean[][][] mask;
        private final boolean[][][] realMask;
        private final boolean[][][] proceduralMask;
        private final int bottomWorldY;
        private final int realCells;
        private final int proceduralCells;
        private final boolean hasRealCave;
        private final boolean hasProceduralCave;
        private final int centerX;
        private final int centerY;
        private final int centerZ;
        private final int realCenterX;
        private final int realCenterY;
        private final int realCenterZ;

        private Result(boolean[][][] mask, boolean[][][] realMask, boolean[][][] proceduralMask,
                int bottomWorldY, int realCells, int proceduralCells,
                boolean hasRealCave, boolean hasProceduralCave,
                int centerX, int centerY, int centerZ,
                int realCenterX, int realCenterY, int realCenterZ) {
            this.mask = mask;
            this.realMask = realMask;
            this.proceduralMask = proceduralMask;
            this.bottomWorldY = bottomWorldY;
            this.realCells = realCells;
            this.proceduralCells = proceduralCells;
            this.hasRealCave = hasRealCave;
            this.hasProceduralCave = hasProceduralCave;
            this.centerX = centerX;
            this.centerY = centerY;
            this.centerZ = centerZ;
            this.realCenterX = realCenterX;
            this.realCenterY = realCenterY;
            this.realCenterZ = realCenterZ;
        }

        public boolean isVoid(int localX, int worldY, int localZ) {
            return isInMask(mask, localX, worldY, localZ);
        }

        public boolean isRealVoid(int localX, int worldY, int localZ) {
            return isInMask(realMask, localX, worldY, localZ);
        }

        public boolean isProceduralVoid(int localX, int worldY, int localZ) {
            return isInMask(proceduralMask, localX, worldY, localZ);
        }

        private boolean isInMask(boolean[][][] source, int localX, int worldY, int localZ) {
            int yIndex = worldY - bottomWorldY;
            return localX >= 0 && localX < source.length
                    && yIndex >= 0 && yIndex < source[localX].length
                    && localZ >= 0 && localZ < source[localX][yIndex].length
                    && source[localX][yIndex][localZ];
        }

        public boolean hasRealCave() {
            return hasRealCave;
        }

        public boolean hasProceduralCave() {
            return hasProceduralCave;
        }

        public boolean hasCave() {
            return hasRealCave || hasProceduralCave;
        }

        public int realCells() {
            return realCells;
        }

        public int proceduralCells() {
            return proceduralCells;
        }

        public int centerX() {
            return centerX;
        }

        public int centerY() {
            return centerY;
        }

        public int centerZ() {
            return centerZ;
        }

        public int realCenterX() {
            return realCenterX;
        }

        public int realCenterY() {
            return realCenterY;
        }

        public int realCenterZ() {
            return realCenterZ;
        }
    }
}
