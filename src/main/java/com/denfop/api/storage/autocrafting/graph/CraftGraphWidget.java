package com.denfop.api.storage.autocrafting.graph;

import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.integration.jei.JEICompat;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import com.mojang.blaze3d.vertex.PoseStack;
import static net.minecraft.client.gui.GuiComponent.fill;
import java.util.*;

public final class CraftGraphWidget {
    private static final ResourceLocation ATLAS = new ResourceLocation("industrialupgrade", "textures/gui/guicreatecraft.png");
    private static final ResourceLocation FRAME = new ResourceLocation("industrialupgrade", "textures/gui/storageinterface.png");
    private final Minecraft mc = Minecraft.getInstance();
    private final Font font = mc.font;
    private final ScreenIndustrialUpgrade<?> gui;
    private final CraftGraphRenderer renderer;
    private final CraftGraphLayout layout = new CraftGraphLayout();
    private final GraphViewport view = new GraphViewport();
    private CraftGraph base, graph;
    private final Set<Integer> collapsed = new HashSet<>();
    private Set<Integer> visible = Collections.emptySet(), highlight = Collections.emptySet();
    private Integer selected, hovered;
    private String query = "";
    private int filter = 0, processor = -1, width, height, detailX,
            detailW, detailBottom, detailScroll = 0, detailMaxScroll = 0;
    private boolean production = false, searching = false, dragging = false,
            initialized = false, needsFit = true;
    private int dragButton = -1;
    private long lastClick;
    private double minX, minY, maxX, maxY;
    private int miniX, miniY, miniW, miniH;
    private String notice = "";

    public CraftGraphWidget(ScreenIndustrialUpgrade<?> gui, CraftGraph graph) {
        this.gui = gui;
        this.renderer = new CraftGraphRenderer(mc, gui);
        this.base = graph;
        this.graph = graph;
        rebuild();
    }

    public void setProcessor(int id) {
        processor = id;
    }

    public void update(CraftGraph fresh) {
        CraftGraph oldGraph = graph;
        CraftNode old = selected == null ? null : oldGraph.getNode(selected);
        base = fresh;
        graph = production ? CraftGraphViews.production(base) : base;
        boolean same = oldGraph.size() == graph.size() && oldGraph.getEdges().size() == graph.getEdges().size();
        if (same) {
            for (CraftNode n : graph.getNodes()) {
                CraftNode before = oldGraph.getNode(n.getId());
                if (before == null || before.getType() != n.getType() || !Objects.equals(before.getStack(),
                        n.getStack()) || !Objects.equals(before.getPattern(), n.getPattern()) || !before.getChildren().equals(n
                        .getChildren())) {
                    same = false;
                    break;
                }
            }
        }
        if (same) {
            for (CraftNode n : graph.getNodes()) {
                CraftNode before = oldGraph.getNode(n.getId());
                n.setDepth(before.getDepth());
                n.setX(before.getX());
                n.setY(before.getY());
            }
            graph.setLayoutDirty(false);
        }
        else {
            layout.layout(graph);
            selected = null;
            collapsed.clear();
            if (old != null)
                for (CraftNode n : graph.getNodes())
                    if (n.getType() == old.getType() && Objects.equals(n.getStack(), old.getStack()) && Objects.equals(n
                            .getPattern(), old.getPattern())) {
                        selected = n.getId();
                        break;
                    }
        }
        refresh();
    }

    private void rebuild() {
        graph = production ? CraftGraphViews.production(base) : base;
        layout.layout(graph);
        selected = null;
        collapsed.clear();
        refresh();
        needsFit = true;
    }

    private void refresh() {
        Set<Integer> ids = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        if (graph.getRootNodeId() >= 0)
            queue.add(graph.getRootNodeId());
        while (!queue.isEmpty()) {
            int id = queue.removeFirst();
            if (!ids.add(id))
                continue;
            CraftNode n = graph.getNode(id);
            if (n != null && !collapsed.contains(id))
                queue.addAll(n.getChildren());
        }
        visible = ids;
        renderer.setVisibleNodes(visible);
        renderer.setCollapsedNodes(collapsed);
        highlight = new HashSet<>();
        if (selected != null) {
            highlight.addAll(graph.collectDescendantsInclusive(selected));
            highlight.addAll(graph.collectAncestorsInclusive(selected));
        }
        if (!query.isEmpty() || filter != 0) {
            Set<Integer> matches = new HashSet<>();
            for (CraftNode n : graph.getNodes())
                if (matches(n))
                    matches.add(n.getId());
            highlight = matches;
            renderer.setFilterActive(true);
        } else
            renderer.setFilterActive(false);
        minX = minY = Double.POSITIVE_INFINITY;
        maxX = maxY = Double.NEGATIVE_INFINITY;
        for (int id : visible) {
            CraftNode n = graph.getNode(id);
            if (n == null)
                continue;
            minX = Math.min(minX, n.getX() - CraftGraphLayout.NODE_WIDTH / 2);
            maxX = Math.max(maxX, n.getX() + CraftGraphLayout.NODE_WIDTH / 2);
            minY = Math.min(minY, n.getY() - CraftGraphLayout.NODE_HEIGHT / 2);
            maxY = Math.max(maxY, n.getY() + CraftGraphLayout.NODE_HEIGHT / 2);
        }
        if (!Double.isFinite(minX)) {
            minX = minY = -1;
            maxX = maxY = 1;
        }
    }

    private boolean matches(CraftNode n) {
        String status = CraftGraphStatus.status(n);
        return (query.isEmpty() || (CraftGraphStatus.searchText(n) + " " + (n.getStack() == null ? "" : n.getStack().getKey()))
                .toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) && (filter == 0 || filter == 1
                && status.equals("missing") || filter == 2 && (status.equals("craft") || status.equals("running")
                || status.equals("waiting")) || filter == 3 && status.equals("ready") || filter == 4 && status.equals("cycle"));
    }

    private static String t(String key, Object... args) {
        return CraftGraphStatus.t(key, args);
    }

    public void render(PoseStack g, int w, int h, int mx, int my) {
        width = w;
        height = h;
        initialized = true;
        hovered = null;
        miniW = miniH = 0;
        if (w < 165 || h < 112) {
            rect(g, 0, 0, w, h, 0xFF56616D);
            text(g, t("small"), 4, 8, 0xFFFFFFFF, w - 8);
            button(g, 4, 24, Math.max(1, w - 8), 20, t("back"), false);
            return;
        }
        GraphViewport.Panels panels = GraphViewport.panels(w, h);
        detailW = panels.detailsWidth();
        detailX = panels.detailsX();
        detailBottom = panels.detailsBottom();
        miniX = panels.miniX();
        miniY = panels.miniY();
        miniW = panels.miniW();
        miniH = panels.miniH();
        view.setBounds(6, 49, panels.graphWidth(), panels.graphHeight());
        if (needsFit) {
            CraftNode root = graph.getNode(graph.getRootNodeId());
            view.fitReadable(minX, minY, maxX, maxY, root == null ? (minX + maxX) / 2 : root.getX(), root == null
                    ? minY + CraftGraphLayout.NODE_HEIGHT / 2 : root.getY());
            needsFit = false;
        }
        drawFrame(g, 0, 0, w, h);
        rect(g, 6, 6, w - 6, 25, 0xFF4C5864);
        text(g, t("title"), 10, 10, 0xFFF0F4FA, Math.max(1, w - 92));
        button(g, w - 70, 7, 62, 16, t("back"), false);
        int modeW = Math.min(90, Math.max(30,(w - 22) / 4));
        int filterW = modeW;
        button(g, 6, 28, modeW, 18, t(production ? "production" : "compact"), production);
        button(g, 8 + modeW, 28, filterW, 18, t("filter." + filter), filter != 0);
        int searchX = 10 + modeW + filterW;
        rect(g, searchX, 28, w - 6, 46, searching ? 0xFF283E50 : 0xFF3F4D59);
        text(g, query.isEmpty() ? t("search") : query + (searching ? "_" : ""), searchX + 3, 33, query.isEmpty()
                ? 0xFFCCD5DC : 0xFFFFFFFF, w - searchX - 12);
        rect(g, view.x - 1, view.y - 1, view.x + view.w + 1, view.y + view.h + 1, 0xFFB6C1C9);
        rect(g, view.x, view.y, view.x + view.w, view.y + view.h, 0xFF384550);
        double scale = mc.getWindow().getGuiScale();
        RenderSystem.enableScissor((int) Math.floor(view.x * scale),(int) Math.floor(mc.getWindow().getHeight()
                - (view.y + view.h) * scale),(int) Math.ceil(view.w * scale),(int) Math.ceil(view.h * scale));
        try {
            int grid = Math.max(10,(int)(32 * view.zoom));
            int gx = view.x + Math.floorMod(view.screenX(0) - view.x, grid),
                    gy = view.y + Math.floorMod(view.screenY(0) - view.y, grid);
            for (int x = gx; x < view.x + view.w; x += grid)
                for (int y = gy; y < view.y + view.h; y += grid)
                    rect(g, x, y, x + 1, y + 1, 0xFF566470);
            hovered = view.contains(mx, my) ? renderer.findHoveredNode(graph, view.x, view.y, view.w, view.h,
                    view.cameraX, view.cameraY, view.zoom, mx, my) : null;
            renderer.render(g, graph, view.x, view.y, view.w, view.h, view.cameraX, view.cameraY, view.zoom,
                    mx, my, hovered, selected, highlight);
        } finally {
            RenderSystem.disableScissor();
        }
        if (detailW > 0)
            renderDetails(g);
        if (miniW > 0)
            renderMinimap(g);
        int footer = h - 23;
        button(g, 6, footer, 26, 17, "−", false);
        button(g, 34, footer, 26, 17, "+", false);
        button(g, 62, footer, 42, 17, t("fit"), false);
        text(g,(view.zoom < .2 ? String.format(Locale.ROOT, "%.1f%%", view.zoom * 100) : Math.round(view.zoom * 100)
                + "%"), 109, footer + 4, 0xFFE9F1FA, 42);
        if (w > 210) {
            CraftNode root = base.getNode(base.getRootNodeId());
            String status = base.isIncomplete() ? t("incomplete") : base.isBlocked() ? t("blocked") : base.isActive()
                    ? t("processor", processor) : t("nodes", graph.size());
            if (base.isActive() && root != null && root.getInitial() > 0)
                status += " · " + Math.round(100 * Math.max(0, Math.min(1, 1 - root.getRequiredLong() / (double) root.getInitial())))
                        + "%";
            text(g, status, 154, footer + 4, base.isBlocked() ? 0xFFFFC2BC : 0xFFE8F4FF, w - 162);
        }
        if (!notice.isEmpty())
            text(g, notice, 8, 50, 0xFFFFE1A2, view.w - 8);
        if (hovered != null && !dragging && !(miniW > 0 && mx >= miniX && mx < miniX + miniW && my >= miniY
                && my < miniY + miniH)) {
            CraftNode node = graph.getNode(hovered);
            if (node != null) {
                List<Component> tip = renderer.buildTooltip(node);

                int tw = Math.min(w - 12, Math.max(60, tip.stream().mapToInt(c -> font.width(c.getString())).max().orElse(0)
                        + 10));
                int th = Math.min(h - 12, tip.size() * 11 + 8),
                        tx = Math.max(5, Math.min(w - tw - 5, mx + 10)),
                        ty = Math.max(5, Math.min(h - th - 5, my + 10));
                rect(g, tx, ty, tx + tw, ty + th, 0xFF151D26);
                rect(g, tx, ty, tx + tw, ty + 1, CraftGraphStatus.color(node));
                for (int i = 0; i < tip.size() && i * 11 + 17 <= th; i++)
                    text(g, tip.get(i).getString(), tx + 5, ty + 5 + i * 11, i == 1 ? CraftGraphStatus.color(node)
                            : 0xFFF2F7FC, tw - 10);
            }
        }
    }

    private void renderDetails(PoseStack g) {
        rect(g, detailX, 49, width - 6, detailBottom, 0xFF4C5864);
        text(g, t("details"), detailX + 5, 54, 0xFFE6EFF5, detailW - 12);
        CraftNode node = selected == null ? null : graph.getNode(selected);
        if (node == null) {
            text(g, t("select"), detailX + 5, 69, 0xFFD4DFE5, detailW - 12);
            return;
        }
        List<Component> lines = CraftGraphStatus.fullDetails(node);
        List<String> wrapped = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int maxWidth = Math.max(1, detailW - 12);
        for (int i = 0; i < lines.size(); i++) {
            String rest = lines.get(i).getString();
            int color = i == 1 ? CraftGraphStatus.color(node) : 0xFFF0F4FA;
            while (!rest.isEmpty()) {
                String part = font.plainSubstrByWidth(rest, maxWidth);
                if (part.isEmpty())
                    break;
                int cut = part.length();
                if (cut < rest.length()) {
                    int space = part.lastIndexOf(' ');
                    if (space > 0)
                        cut = space;
                }
                wrapped.add(rest.substring(0, cut));
                colors.add(color);
                rest = rest.substring(cut).stripLeading();
            }
        }
        int rows = Math.max(0,(detailBottom - 27 - 69 - 11) / 12 + 1);
        detailMaxScroll = Math.max(0, wrapped.size() - rows);
        detailScroll = Math.min(detailScroll, detailMaxScroll);
        int y = 69;
        for (int i = detailScroll; i < wrapped.size() && i < detailScroll + rows && y + 10 < detailBottom - 27; i++,
                y += 12)
            text(g, wrapped.get(i), detailX + 5, y, colors.get(i), maxWidth);
        button(g, detailX + 4, detailBottom - 22, Math.max(1, detailW - 9), 18, t("jei"), false);
    }

    private void renderMinimap(PoseStack g) {
        rect(g, miniX, miniY, miniX + miniW, miniY + miniH, 0xFF222F3B);
        double sx = (miniW - 6) / Math.max(1, maxX - minX), sy = (miniH - 6) / Math.max(1, maxY - minY),
                s = Math.min(sx, sy);
        double ox = miniX + (miniW - (maxX - minX) * s) / 2, oy = miniY + (miniH - (maxY - minY) * s) / 2;

        int stride = Math.max(1,(visible.size() + 699) / 700),
                index = 0;
        for (int id : visible) {
            if (index++ % stride != 0)
                continue;
            CraftNode n = graph.getNode(id);
            if (n == null)
                continue;
            int x = (int)(ox + (n.getX() - minX) * s), y = (int)(oy + (n.getY() - minY) * s);
            rect(g, x, y, x + 2, y + 2, CraftGraphStatus.color(n));
        }
        int l = Math.max(miniX,(int)(ox + (view.worldX(view.x) - minX) * s)),
                r = Math.min(miniX + miniW,(int)(ox + (view.worldX(view.x + view.w) - minX) * s));
        int top = Math.max(miniY,(int)(oy + (view.worldY(view.y) - minY) * s)),
                bottom = Math.min(miniY + miniH,(int)(oy + (view.worldY(view.y + view.h) - minY) * s));
        if (r > l && bottom > top) {
            rect(g, l, top, r, top + 1, 0xFFF1F6FC);
            rect(g, l, bottom - 1, r, bottom, 0xFFF1F6FC);
            rect(g, l, top, l + 1, bottom, 0xFFF1F6FC);
            rect(g, r - 1, top, r, bottom, 0xFFF1F6FC);
        }
    }

    private void fit() {
        view.fit(minX, minY, maxX, maxY);
    }

    public boolean click(double x, double y, int button) {
        if (!initialized)
            return false;
        if (width < 165 || height < 112)
            return button == 0 && y >= 24 && y < 44;
        if (button == 0 && x >= width - 70 && x < width - 8 && y >= 7 && y < 23)
            return true;
        int modeW = Math.min(90, Math.max(30,(width - 22) / 4));
        if (button == 0 && y >= 28 && y < 46) {
            if (x >= 6 && x < 6 + modeW) {
                production = !production;
                rebuild();
            } else if (x >= 8 + modeW && x < 8 + 2 * modeW) {
                filter = (filter + 1) % 5;
                refresh();
            } else if (x >= 10 + 2 * modeW)
                searching = true;
            return false;
        }
        if (button == 0 && y >= height - 23 && y < height - 6) {
            if (x >= 6 && x < 32)
                view.zoomAt(view.x + view.w / 2.0, view.y + view.h / 2.0, -1);
            else if (x >= 34 && x < 60)
                view.zoomAt(view.x + view.w / 2.0, view.y + view.h / 2.0, 1);
            else if (x >= 62 && x < 104)
                fit();
            return false;
        }
        if (button == 0 && detailW > 0 && x >= detailX + 4 && x < width - 9 && y >= detailBottom - 22 && y < detailBottom
                - 4) {
            openJei();
            return false;
        }
        if (miniW > 0 && x >= miniX && x < miniX + miniW && y >= miniY && y < miniY + miniH) {
            double s = Math.min((miniW - 6) / Math.max(1, maxX - minX),(miniH - 6) / Math.max(1, maxY - minY));
            double ox = miniX + (miniW - (maxX - minX) * s) / 2,
                    oy = miniY + (miniH - (maxY - minY) * s) / 2;
            view.cameraX = minX + (x - ox) / s;
            view.cameraY = minY + (y - oy) / s;
            return false;
        }
        if (!view.contains(x, y))
            return false;
        searching = false;
        notice = "";
        if (button == 1 || button == 2) {
            dragging = true;
            dragButton = button;
            return false;
        }
        if (button != 0)
            return false;
        Integer id = renderer.findHoveredNode(graph, view.x, view.y, view.w, view.h, view.cameraX, view.cameraY,
                view.zoom, x, y);
        if (id != null) {
            CraftNode node = graph.getNode(id);
            if (net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
                if (!collapsed.add(id))
                    collapsed.remove(id);
            }
            else if (id.equals(selected) && System.nanoTime() - lastClick < 400000000L) {
                view.cameraX = node.getX();
                view.cameraY = node.getY();
            }
            selected = id;
            lastClick = System.nanoTime();
            detailScroll = 0;
            refresh();
            if (detailW == 0)
                notice = CraftGraphStatus.title(node) + " · " + CraftGraphStatus.label(node) + " · " + node.getRequiredLong();
        } else {
            selected = null;
            refresh();
            dragging = true;
            dragButton = button;
        }
        return false;
    }

    public void drag(double x, double y, int button, double dx, double dy) {
        if (dragging && dragButton == button)
            view.pan(dx, dy);
    }

    public void release(int button) {
        if (button == dragButton) {
            dragging = false;
            dragButton = -1;
        }
    }

    public void scroll(double x, double y, double delta) {
        if (view.contains(x, y))
            view.zoomAt(x, y, delta);
        else if (detailW > 0 && x >= detailX && y >= 49 && y < detailBottom)
            detailScroll = Math.max(0, Math.min(detailMaxScroll, detailScroll - (int) Math.signum(delta)));
    }

    public boolean key(int key, int scan, int modifiers) {
        if (key == 256) {
            if (searching) {
                searching = false;
                return false;
            }
            return true;
        }
        if (searching) {
            if (key == 65 && (modifiers & 2) != 0) {
                query = "";
                refresh();
            } else if (key == 259 && !query.isEmpty()) {
                query = query.substring(0, query.length() - 1);
                refresh();
            } else if (key == 257) {
                searching = false;
                for (CraftNode n : graph.getNodes())
                    if (visible.contains(n.getId()) && matches(n)) {
                        selected = n.getId();
                        view.cameraX = n.getX();
                        view.cameraY = n.getY();
                        refresh();
                        break;
                    }
            }
            return false;
        }
        if (key == 70 && (modifiers & 2) != 0) {
            searching = true;
            return false;
        }
        if (key == 70)
            fit();
        else if (key == 268) {
            CraftNode root = graph.getNode(graph.getRootNodeId());
            if (root != null) {
                view.cameraX = root.getX();
                view.cameraY = root.getY();
                view.zoom = 1;
            }
        } else if (key == 258) {
            production = !production;
            rebuild();
        } else if (key == 82)
            openJei();
        return false;
    }

    public void type(char ch) {
        if (searching && !Character.isISOControl(ch) && query.length() < 100) {
            query += ch;
            refresh();
        }
    }

    private void openJei() {
        CraftNode n = selected == null ? null : graph.getNode(selected);
        if (n == null)
            return;
        try {
            if (!ModList.get().isLoaded("jei") || !JEICompat.openCraftGraphRecipe(n.getStack()))
                notice = t("jei_unavailable");
        } catch (LinkageError | RuntimeException e) {
            notice = t("jei_unavailable");
        }
    }

    public static void drawOpenButton(ScreenIndustrialUpgrade<?> gui, PoseStack g, int x, int y) {
        drawAtlas(gui, g, x, y, 55, 20);
        Font f = Minecraft.getInstance().font;
        String label = t("open");
        label = f.plainSubstrByWidth(label, 51);
        int tx = x + (55 - f.width(label)) / 2;
        f.draw(g, label, tx, y + 6, 0xFFF2F7FB);
    }

    private void button(PoseStack g, int x, int y, int w, int h, String label, boolean pressed) {
        drawAtlas(gui, g, x, y, w, h);
        if (pressed)
            rect(g, x + 1, y + 1, x + w - 1, y + 2, 0xFFA9DCFF);
        text(g, label, x + 3, y + (h - 9) / 2, 0xFFF2F7FB, w - 6);
    }

    private static void drawAtlas(ScreenIndustrialUpgrade<?> gui, PoseStack g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0)
            return;
        RenderSystem.setShaderColor(1, 1, 1, 1);
        ScreenIndustrialUpgrade.bindTexture(ATLAS);
        g.pushPose();
        try {
            g.translate(x, y, 0);
            g.scale(w / 55f, h / 21f, 1);
            gui.drawTexturedModalRect(g, 0, 0, 9, 170, 55, 21);
        } finally {
            g.popPose();
        }
    }

    private void drawFrame(PoseStack g, int x, int y, int w, int h) {
        int edge = 4;
        int[] destX = {x, x + edge, x + w - edge, x + w}, destY = {y, y + edge, y + h - edge, y + h};
        int[] uv = {0, 4, 252, 256};
        ScreenIndustrialUpgrade.bindTexture(FRAME);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 3; col++) {
                int px = destX[col], py = destY[row], pw = destX[col + 1] - px,
                        ph = destY[row + 1] - py, sw = uv[col + 1] - uv[col],
                        sh = uv[row + 1] - uv[row];
                if (pw <= 0 || ph <= 0)
                    continue;
                g.pushPose();
                try {
                    g.translate(px, py, 0);
                    g.scale(pw / (float) sw, ph / (float) sh, 1);
                    gui.drawTexturedModalRect(g, 0, 0, uv[col], uv[row], sw, sh);
                } finally {
                    g.popPose();
                }
            }
    }

    private void rect(PoseStack g, int x, int y, int r, int b, int c) {
        if (r > x && b > y) {
            fill(g, x, y, r, b, c);
        }
    }

    private void text(PoseStack g, String s, int x, int y, int c, int max) {
        if (max <= 0)
            return;
        s = font.plainSubstrByWidth(s, max);
        font.draw(g, s, x, y, c);
    }
}
