package com.denfop.api.storage.autocrafting.graph;

public final class GraphViewport {
    public int x, y, w, h;
    public double cameraX, cameraY, zoom = 1;

    public void setBounds(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = Math.max(1, w);
        this.h = Math.max(1, h);
    }

    public boolean contains(double mx, double my) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public double worldX(double px) {
        return cameraX + (px - x - w / 2.0) / zoom;
    }

    public double worldY(double py) {
        return cameraY + (py - y - h / 2.0) / zoom;
    }

    public int screenX(double wx) {
        return (int) Math.round(x + w / 2.0 + (wx - cameraX) * zoom);
    }

    public int screenY(double wy) {
        return (int) Math.round(y + h / 2.0 + (wy - cameraY) * zoom);
    }

    public void zoomAt(double mx, double my, double delta) {
        double wx = worldX(mx), wy = worldY(my);
        zoom = Math.max(Math.min(.2, zoom), Math.min(2.5, zoom * Math.pow(1.15, delta)));
        cameraX += wx - worldX(mx);
        cameraY += wy - worldY(my);
    }

    public void pan(double dx, double dy) {
        cameraX -= dx / zoom;
        cameraY -= dy / zoom;
    }
    public static final double READABLE_ZOOM = .65;

    public void fitReadable(double l, double t, double r, double b, double rootX, double rootY) {
        fit(l, t, r, b);
        if (zoom < READABLE_ZOOM) {
            zoom = READABLE_ZOOM;
            cameraX = rootX;
            cameraY = rootY + Math.max(0, h / 2.0 - 8 - CraftGraphLayout.NODE_HEIGHT * zoom / 2) / zoom;
        }
    }

    public record Panels(int graphWidth, int graphHeight, int detailsX, int detailsWidth, int detailsBottom,
            int miniX, int miniY, int miniW, int miniH) {}

    public static Panels panels(int w, int h) {
        int side = w >= 300 ? Math.min(180, Math.max(100, w / 3)) : 0;
        int dx = w - 5 - side, gw = Math.max(1, dx - 12), gh = Math.max(1, h - 76);
        int bottom = h - 27, mx = 0, my = 0, mw = 0, mh = 0;
        if (h >= 200 && gw >= 120) {
            mh = 45;
            if (side > 0) {
                mw = Math.min(96, side - 12);
                mx = dx + (side - mw) / 2;
                my = bottom - mh - 3;
                bottom = my - 4;
            } else {
                mw = Math.min(96, gw / 3);
                mx = 6 + gw - mw;
                my = bottom - mh;
                gh = Math.max(1, my - 49 - 4);
            }
        }
        return new Panels(gw, gh, dx, side, bottom, mx, my, mw, mh);
    }

    public void fit(double l, double t, double r, double b) {
        cameraX = (l + r) / 2;
        cameraY = (t + b) / 2;
        zoom = Math.max(.001, Math.min(2.5, Math.min((w - 12.0) / Math.max(1, r - l),(h - 12.0) / Math.max(1,
                b - t))));
    }
}
