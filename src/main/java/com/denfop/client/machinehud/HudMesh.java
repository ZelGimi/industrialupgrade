package com.denfop.client.machinehud;

import com.denfop.client.gui.GuiColorMesh;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Arrays;


final class HudMesh implements AutoCloseable {
    private static final int RECTANGLE_SIZE = 5;
    private int[] current = new int[128];
    private int[] pending = new int[128];
    private int size;
    private int written;

    void begin() {
        written = 0;
    }

    void fill(int x, int y, int x2, int y2, int color) {
        if (x == x2 || y == y2) return;
        if (written + RECTANGLE_SIZE > pending.length) pending = Arrays.copyOf(pending, pending.length * 2);
        pending[written++] = Math.min(x, x2);
        pending[written++] = Math.min(y, y2);
        pending[written++] = Math.max(x, x2);
        pending[written++] = Math.max(y, y2);
        pending[written++] = color;
    }

    void finish() {
        if (size == written && Arrays.equals(current, 0, size, pending, 0, written)) return;
        int[] previous = current;
        current = pending;
        pending = previous;
        size = written;
    }

    void submit(GuiGraphicsExtractor graphics) {
        if (size == 0) return;
        var mesh = new GuiColorMesh(VertexFormat.Mode.QUADS, size / RECTANGLE_SIZE * 4);
        for (int i = 0; i < size; i += RECTANGLE_SIZE) {
            int left = current[i], top = current[i + 1], right = current[i + 2], bottom = current[i + 3];
            int color = current[i + 4];
            mesh.vertex(left, bottom, color);
            mesh.vertex(right, bottom, color);
            mesh.vertex(right, top, color);
            mesh.vertex(left, top, color);
        }
        mesh.submit(graphics);
    }

    @Override
    public void close() {
        size = written = 0;
    }
}
