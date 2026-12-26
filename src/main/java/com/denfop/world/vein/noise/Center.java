package com.denfop.world.vein.noise;

import java.util.ArrayList;
import java.util.LinkedList;
import net.minecraft.util.RandomSource;
import java.util.HashMap;
import java.util.Map;

class Center {
    double x, y;

    public Center(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public static ArrayList<Center> generateCenters(int maxCenters, double minDist, int width, int height,
            RandomSource rnd) {
        Map<Long, Center> grid = new HashMap<>();
        double cellSize = minDist / Math.sqrt(2.0);
        LinkedList<Center> centers = new LinkedList<>();

        int attempts = 0;
        while (centers.size() < maxCenters && attempts < maxCenters * 10) {
            double cx = rnd.nextDouble() * width;
            double cy = rnd.nextDouble() * height;

            int gx = (int)(cx / cellSize), gy = (int)(cy / cellSize);
            boolean tooClose = false;
            for (int dx = -2; dx <= 2 && !tooClose; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    Center c = grid.get((((long)(gx + dx)) << 32) | ((gy + dy) & 0xffffffffL));
                    if (c != null && Math.hypot(cx - c.x, cy - c.y) < minDist) {
                        tooClose = true;
                        break;
                    }
                }
            }
            if (!tooClose) {
                Center center = new Center(cx, cy);
                centers.add(center);
                grid.put((((long) gx) << 32) | (gy & 0xffffffffL), center);
            }
            attempts++;
        }
        return new ArrayList<>(centers);
    }
}
