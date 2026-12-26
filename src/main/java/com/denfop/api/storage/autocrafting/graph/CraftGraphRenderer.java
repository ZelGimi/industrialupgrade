package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static com.denfop.api.widget.ScreenWidget.bindBlockTexture;
import static com.denfop.api.widget.ScreenWidget.getBlockTextureMap;
import static net.minecraft.client.gui.GuiComponent.fill;

public class CraftGraphRenderer {
    private static final String I18N_GRAPH = "iu.autocraft.graph";

    private final Minecraft mc;
    private Set<Integer> visibleNodes;
    private Set<Integer> collapsedNodes = java.util.Collections.emptySet();

    public void setCollapsedNodes(Set<Integer> nodes) {
        collapsedNodes = nodes;
    }
    private final CraftGraphRenderCache cache = new CraftGraphRenderCache();
    private boolean filterActive;

    public void setFilterActive(boolean active) {
        filterActive = active;
    }

    public void setVisibleNodes(Set<Integer> nodes) {
        visibleNodes = nodes;
    }

    private boolean visible(int id) {
        return visibleNodes == null || visibleNodes.contains(id);
    }
    private final Font font;
    @SuppressWarnings("unused")
    private final ScreenIndustrialUpgrade<?> gui;

    public CraftGraphRenderer(Minecraft mc, ScreenIndustrialUpgrade<?> gui) {
        this.mc = mc;
        this.font = mc.font;
        this.gui = gui;
    }

    public void render(PoseStack poseStack, CraftGraph graph, int panelX, int panelY, int panelWidth, int panelHeight,
            double cameraX, double cameraY, double zoom, int mouseX, int mouseY,
            Integer hoveredNodeId, Integer selectedNodeId, Set<Integer> highlightedNodes) {
        if (graph == null) {
            return;
        }

        cache.ensure(graph);
        renderEdges(poseStack, graph, panelX, panelY, panelWidth, panelHeight, cameraX, cameraY, zoom, highlightedNodes);
        renderNodes(poseStack, graph, panelX, panelY, panelWidth, panelHeight, cameraX, cameraY, zoom,
                hoveredNodeId, selectedNodeId, highlightedNodes);
    }

    private record EdgeOnScreen(CraftEdge edge, CraftNode from, CraftNode to, ScreenPoint a, ScreenPoint b,
            int color) {}

    private record Segment(int x, int y, int w, int h, int color) {}

    private void renderEdges(PoseStack poseStack, CraftGraph graph, int panelX, int panelY, int panelWidth,
            int panelHeight, double cameraX, double cameraY, double zoom, Set<Integer> highlightedNodes) {
        List<EdgeOnScreen> edges = new ArrayList<>();
        List<Segment> segments = new ArrayList<>();
        for (CraftGraphRenderCache.Route route : cache.routes()) {
            CraftEdge edge = route.edge();
            CraftNode from = route.from(), to = route.to();
            if (!visible(from.getId()) || !visible(to.getId()) || collapsedNodes.contains(from.getId()))
                continue;
            ScreenPoint a = worldToScreen(route.x1(), route.y1(), panelX, panelY, panelWidth, panelHeight,
                    cameraX, cameraY, zoom), b = worldToScreen(route.x2(), route.y2(), panelX, panelY, panelWidth,
                    panelHeight, cameraX, cameraY, zoom);
            if (!lineVisible(a.x, a.y, b.x, b.y, panelX, panelY, panelWidth, panelHeight))
                continue;
            boolean hi = highlightedNodes != null && highlightedNodes.contains(from.getId()) && highlightedNodes.contains(to
                    .getId());
            int color = hi ? 0xFF8BD5FF : edge.isByproduct() ? 0xFFB9A070 : highlightedNodes != null && !highlightedNodes
                    .isEmpty() ? 0xFF586571 : 0xFF9BABB9;
            edges.add(new EdgeOnScreen(edge, from, to, a, b, color));
            int t = zoom >= 1.2 ? 2 : 1, mid = (a.y + b.y) / 2;
            segments.add(new Segment(a.x, Math.min(a.y, mid), t, Math.abs(mid - a.y) + t, color));
            segments.add(new Segment(Math.min(a.x, b.x), mid, Math.abs(b.x - a.x) + t, t, color));
            segments.add(new Segment(b.x, Math.min(mid, b.y), t, Math.abs(b.y - mid) + t, color));
            if (zoom >= .6) {
                segments.add(new Segment(b.x - 2, b.y - 4, 5, 1, color));
                segments.add(new Segment(b.x - 1, b.y - 3, 3, 1, color));
            }
            if (graph.isActive() && to.getPending() > 0 && zoom >= .45) {
                int py = (int)(b.y + (mid - b.y) * ((System.nanoTime() / 40000000L % 30) / 30.0));
                segments.add(new Segment(b.x - 1, py, 3, 3, 0xFFE1BDFF));
            }
        }
        if (!segments.isEmpty()) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (Segment s : segments) {
                int left = s.x, top = s.y, right = s.x + s.w,
                        bottom = s.y + s.h;
                batchVertex(poseStack, buffer, left, bottom, s.color);
                batchVertex(poseStack, buffer, right, bottom, s.color);
                batchVertex(poseStack, buffer, right, top, s.color);
                batchVertex(poseStack, buffer, left, top, s.color);
            }
            BufferUploader.drawWithShader(buffer.end());
        }
        if (zoom >= .8) {
            java.util.Set<Long> occupied = new java.util.HashSet<>();
            for (EdgeOnScreen e : edges) {
                CraftEdge edge = e.edge;
                ScreenPoint a = e.a, b = e.b;
                long cell = ((long) Math.floorDiv((a.x + b.x) / 2, 44) << 32) | (Math.floorDiv((a.y + b.y) / 2,
                        14) & 0xffffffffL);
                if (edge.getAmount() > 0 && occupied.add(cell)) {
                    drawScaledText(poseStack, "×" + edge.getAmount(),(a.x + b.x) / 2 + 2,(a.y + b.y) / 2 - 9,
                            .75f, 0xFFEDF0F5, false);
                }
            }
        }
    }

    private void batchVertex(PoseStack poseStack, BufferBuilder buffer, float x, float y, int color) {
        int a = (color >>> 24) & 255, r = (color >>> 16) & 255,
                g = (color >>> 8) & 255, b = color & 255;
        buffer.vertex(poseStack.last().pose(), x, y, 0).color(r, g, b, a).endVertex();
    }

    private void renderNodes(PoseStack poseStack, CraftGraph graph, int panelX, int panelY, int panelWidth,
            int panelHeight,
            double cameraX, double cameraY, double zoom,
            Integer hoveredNodeId, Integer selectedNodeId, Set<Integer> highlightedNodes) {
        for (CraftNode node : cache.nodes(cameraX - panelWidth / (2 * zoom), cameraY - panelHeight / (2 * zoom),
                cameraX + panelWidth / (2 * zoom), cameraY + panelHeight / (2 * zoom))) {
            if (!visible(node.getId()))
                continue;
            Rect rect = getNodeScreenRect(node, panelX, panelY, panelWidth, panelHeight, cameraX, cameraY,
                    zoom);
            if (!rect.intersects(panelX, panelY, panelWidth, panelHeight)) {
                continue;
            }

            boolean hovered = hoveredNodeId != null && hoveredNodeId == node.getId();
            boolean selected = selectedNodeId != null && selectedNodeId == node.getId();
            boolean highlighted = highlightedNodes != null && highlightedNodes.contains(node.getId());

            renderNode(poseStack, node, rect, zoom, hovered, selected, highlighted);
        }
    }

    private void renderNode(PoseStack poseStack, CraftNode node, Rect rect, double zoom,
            boolean hovered, boolean selected, boolean highlighted) {
        int width = rect.right - rect.left, height = rect.bottom - rect.top;
        if (width < 1 || height < 1)
            return;
        int color = CraftGraphStatus.color(node);
        if (width < 6 || height < 6) {
            fill(poseStack, rect.left, rect.top, rect.right, rect.bottom, color);
            return;
        }
        if (filterActive && !highlighted && !selected && !hovered)
            color = 0xFF89939D;
        fill(poseStack, rect.left, rect.top, rect.right, rect.bottom, 0xFF56616D);
        fillBorder(poseStack, rect.left, rect.top, rect.right, rect.bottom, selected || hovered ? 0xFFF1F8FF
                : color, 1);
        fillThinRect(poseStack, rect.left + 1, rect.top + 1, Math.max(1,(int)(3 * zoom)), Math.max(1, height
                - 2), color);

        int pad = width < 42 ? 2 : Math.max(4,(int)(6 * zoom));
        boolean operation = node.getType() == CraftNodeType.OPERATION;
        int icon = Math.min(16, Math.min(Math.max(4,(int) Math.round(16 * zoom)), height - 2));
        int ix = rect.left + pad, iy = rect.top + Math.max(1,(int)(5 * zoom));
        int tx = ix + icon + (width < 42 ? 1 : 3);
        int textWidth = rect.right - tx - 2;
        int usableHeight = rect.bottom - iy - 1;
        if (icon >= 3 && ix + icon < rect.right && iy + icon <= rect.bottom - 1)
            renderScaledStack(poseStack, node.getStack(), 0, ix, iy, icon / 16.0);
        long amountValue = node.getType() == CraftNodeType.BYPRODUCT ? node.getProduced() : operation ? node.getOperations()
                : node.getRequiredLong();
        String prefix = node.getType() == CraftNodeType.BYPRODUCT ? "+" : "×";
        String unit = operation || node.isItem() ? "" : " mB";
        String amount = prefix + amountValue + unit;
        if (textWidth > 0 && usableHeight >= 5) {
            float ts = (float) Math.min(1, Math.max(.5, zoom));
            boolean twoLines = usableHeight >= Math.ceil(19 * ts);
            if (twoLines) {
                String title = CraftGraphStatus.title(node);
                drawScaledText(poseStack, trimToWidth(title,(int)(textWidth / ts)), tx, iy, ts, 0xFFF4F6F8,
                        false);
            }
            int amountY = iy + (twoLines ? (int) Math.ceil(10 * ts) : Math.max(0,(usableHeight - (int) Math.ceil(9 * ts)) / 2));
            float amountScale = Math.min(ts, textWidth / (float) Math.max(1, font.width(amount)));
            if (amountScale < .5f) {
                amount = prefix + compactAmount(amountValue) + unit;
                amountScale = Math.min(ts, textWidth / (float) Math.max(1, font.width(amount)));
            }
            if (amountScale < .5f && !unit.isEmpty()) {
                amount = prefix + compactAmount(amountValue);
                amountScale = Math.min(ts, textWidth / (float) Math.max(1, font.width(amount)));
            }
            if (amountScale >= .4f && amountY + Math.ceil(9 * amountScale) <= rect.bottom - 1)
                drawScaledText(poseStack, amount, tx, amountY, amountScale, 0xFFF4F6F8, false);
        }
        float ts = (float) Math.min(1, Math.max(.5, zoom));
        if (zoom >= .7) {
            int ty = rect.top + (int)(29 * zoom);
            drawScaledText(poseStack, trimToWidth(CraftGraphStatus.label(node),(int)((width - 12) / ts)), rect.left
                    + 5, ty, ts, color, false);
            if (node.getRequiredLong() > 0 && !node.isLive() && node.getType() != CraftNodeType.OPERATION) {
                int bar = width - 10, bx = rect.left + 5, by = rect.bottom - 5;
                fillThinRect(poseStack, bx, by, bar, 3, 0xFF733E3E);
                int have = (int)(bar * Math.min(1, node.getAllocated() / (double) node.getRequiredLong()));
                int craft = (int)(bar * Math.min(1, node.getToCraft() / (double) node.getRequiredLong()));
                if (have > 0)
                    fillThinRect(poseStack, bx, by, have, 3, 0xFF8FCB83);
                if (craft > 0 && have < bar)
                    fillThinRect(poseStack, bx + have, by, Math.min(bar - have, craft), 3, 0xFF96C7EA);
            }
        }
    }

    private static String compactAmount(long value) {
        if (value < 1000)
            return Long.toString(value);
        String[] suffix = {"", "K", "M", "B", "T", "Q", "E"};
        long divisor = 1;
        int index = 0;
        while (index < suffix.length - 1 && value / divisor >= 1000) {
            divisor *= 1000;
            index++;
        }
        long whole = value / divisor, tenth = (value % divisor) / (divisor / 10);
        return whole + (tenth == 0 ? "" : "." + tenth) + suffix[index];
    }

    private void renderScaledStack(PoseStack poseStack, SameStack sameStack, int count, int x, int y, double zoom) {
        if (sameStack == null || sameStack.isEmpty()) {
            return;
        }

        float itemScale = (float) Mth.clamp(zoom, 0.0625D, 1.0D);

        if (sameStack.isItem()) {
            ItemStack renderStack = sameStack.getStack().copy();
            renderStack.setCount(Math.max(1, sameStack.getAmount()));
            renderItemScaled(poseStack, renderStack, x, y, itemScale);
        } else if (sameStack.isFluid()) {
            renderFluidScaled(poseStack, sameStack.getFluidStack(), x, y, itemScale);
        }

        if (zoom >= 0.42D && count > 1) {
            String text = ModUtils.getString(count);
            float textScale = Math.max(0.38F, itemScale * 0.48F);
            int textX = x + Mth.floor(16.0F * itemScale - this.font.width(text) * textScale);
            int textY = y + Mth.floor(16.0F * itemScale - 7.0F * textScale);
            drawScaledText(poseStack, text, textX, textY, textScale, 0xFFFFFF, true);
        }
    }

    private void renderItemScaled(PoseStack poseStack, ItemStack stack, int x, int y, float scale) {
        poseStack.pushPose();
        poseStack.translate(x, y, 200.0F);
        poseStack.scale(scale, scale, 1.0F);

        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.mulPoseMatrix(poseStack.last().pose());
        RenderSystem.applyModelViewMatrix();

        try {
            Lighting.setupForFlatItems();
            this.mc.getItemRenderer().renderAndDecorateItem(stack, 0, 0);
        } finally {
            Lighting.setupFor3DItems();
            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
            poseStack.popPose();
        }
    }

    private void renderFluidScaled(PoseStack poseStack, FluidStack fluidStack, int x, int y, float scale) {
        if (fluidStack == null || fluidStack.isEmpty()) {
            return;
        }

        Fluid fluid = fluidStack.getFluid();
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
        if (extensions == null) {
            return;
        }

        if (extensions.getStillTexture(fluidStack) == null) {
            return;
        }

        TextureAtlasSprite sprite = getBlockTextureMap().getSprite(extensions.getStillTexture(fluidStack));
        int color = extensions.getTintColor(fluidStack);

        float a = ((color >> 24) & 0xFF) / 255.0F;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;

        if (a <= 0.0F) {
            a = 1.0F;
        }

        float size = 16.0F * scale;
        float left = x;
        float top = y;
        float right = left + size;
        float bottom = top + size;
        float z = 200.0F;

        bindBlockTexture();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        buffer.vertex(poseStack.last().pose(), left, bottom, z).uv(sprite.getU0(), sprite.getV1()).color(r,
                g, b, a).endVertex();
        buffer.vertex(poseStack.last().pose(), right, bottom, z).uv(sprite.getU1(), sprite.getV1()).color(r,
                g, b, a).endVertex();
        buffer.vertex(poseStack.last().pose(), right, top, z).uv(sprite.getU1(), sprite.getV0()).color(r, g,
                b, a).endVertex();
        buffer.vertex(poseStack.last().pose(), left, top, z).uv(sprite.getU0(), sprite.getV0()).color(r, g,
                b, a).endVertex();

        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void drawScaledText(PoseStack poseStack, String text, int x, int y, float scale, int color, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(x, y, 300.0F);
        poseStack.scale(scale, scale, 1.0F);

        if (shadow) {
            this.font.drawShadow(poseStack, text, 0.0F, 0.0F, color);
        } else {
            this.font.draw(poseStack, text, 0.0F, 0.0F, color);
        }

        poseStack.popPose();
    }

    public Integer findHoveredNode(CraftGraph graph, int panelX, int panelY, int panelWidth, int panelHeight,
            double cameraX, double cameraY, double zoom, double mouseX, double mouseY) {
        if (graph == null) {
            return null;
        }

        cache.ensure(graph);
        for (CraftNode node : cache.nodes(cameraX - panelWidth / (2 * zoom), cameraY - panelHeight / (2 * zoom),
                cameraX + panelWidth / (2 * zoom), cameraY + panelHeight / (2 * zoom))) {
            if (!visible(node.getId()))
                continue;
            Rect rect = getNodeScreenRect(node, panelX, panelY, panelWidth, panelHeight, cameraX, cameraY,
                    zoom);
            if (!rect.intersects(panelX, panelY, panelWidth, panelHeight)) {
                continue;
            }
            if (rect.contains((int) mouseX,(int) mouseY)) {
                return node.getId();
            }
        }

        return null;
    }

    public List<Component> buildTooltip(CraftNode node) {
        return CraftGraphStatus.details(node);
    }

    private Component getNodeTypeName(CraftNodeType type) {
        return Component.translatable(I18N_GRAPH + ".node_type." + type.name().toLowerCase(Locale.ROOT));
    }

    private Rect getNodeScreenRect(CraftNode node, int panelX, int panelY, int panelWidth, int panelHeight,
            double cameraX, double cameraY, double zoom) {
        ScreenPoint center = worldToScreen(node.getX(), node.getY(), panelX, panelY, panelWidth, panelHeight,
                cameraX, cameraY, zoom);
        int w = Math.max(1,(int) Math.round(CraftGraphLayout.NODE_WIDTH * zoom));
        int h = Math.max(1,(int) Math.round(CraftGraphLayout.NODE_HEIGHT * zoom));
        return new Rect(center.x - w / 2, center.y - h / 2, center.x + (w + 1) / 2, center.y + (h + 1) / 2);
    }

    private ScreenPoint worldToScreen(double worldX, double worldY, int panelX, int panelY, int panelWidth,
            int panelHeight,
            double cameraX, double cameraY, double zoom) {
        int sx = (int) Math.round(panelX + panelWidth / 2.0 + (worldX - cameraX) * zoom);
        int sy = (int) Math.round(panelY + panelHeight / 2.0 + (worldY - cameraY) * zoom);
        return new ScreenPoint(sx, sy);
    }

    private boolean lineVisible(int x1, int y1, int x2, int y2, int panelX, int panelY, int panelWidth, int panelHeight) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        return !(maxX < panelX || minX > panelX + panelWidth || maxY < panelY || minY > panelY + panelHeight);
    }

    private void drawFastEdge(PoseStack poseStack, int x1, int y1, int x2, int y2, int color, double zoom) {
        int thickness = zoom >= 0.85D ? 2 : 1;
        int midY = y1 + (y2 - y1) / 2;

        fillThinRect(poseStack, x1, Math.min(y1, midY), thickness, Math.abs(midY - y1) + thickness, color);
        fillThinRect(poseStack, Math.min(x1, x2), midY, Math.abs(x2 - x1) + thickness, thickness, color);
        fillThinRect(poseStack, x2, Math.min(midY, y2), thickness, Math.abs(y2 - midY) + thickness, color);
    }

    private void fillThinRect(PoseStack poseStack, int x, int y, int w, int h, int color) {
        GuiComponent.fill(poseStack, x, y, x + Math.max(1, w), y + Math.max(1, h), color);
    }

    private void fillBorder(PoseStack poseStack, int left, int top, int right, int bottom, int color, int thickness) {
        GuiComponent.fill(poseStack, left, top, right, top + thickness, color);
        GuiComponent.fill(poseStack, left, bottom - thickness, right, bottom, color);
        GuiComponent.fill(poseStack, left, top, left + thickness, bottom, color);
        GuiComponent.fill(poseStack, right - thickness, top, right, bottom, color);
    }

    private int lighten(int argb, int add) {
        int a = (argb >> 24) & 0xFF;
        int r = Mth.clamp(((argb >> 16) & 0xFF) + add, 0, 255);
        int g = Mth.clamp(((argb >> 8) & 0xFF) + add, 0, 255);
        int b = Mth.clamp((argb & 0xFF) + add, 0, 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private String trimToWidth(String text, int width) {
        if (width <= 0) {
            return "";
        }
        return font.plainSubstrByWidth(text, width);
    }

    private record ScreenPoint(int x, int y) {
    }

    private static class Rect {
        final int left;
        final int top;
        final int right;
        final int bottom;

        private Rect(int left, int top, int right, int bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        boolean contains(int x, int y) {
            return x >= left && x < right && y >= top && y < bottom;
        }

        boolean intersects(int x, int y, int w, int h) {
            return !(right < x || left > x + w || bottom < y || top > y + h);
        }
    }
}
