package com.denfop.render.storage;

import com.denfop.api.storage.statistics.MonitorNumberFormat;
import com.denfop.blockentity.storage.BlockEntityDisplayMonitor;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.client.fluid.FluidAppearance;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

public final class StorageDisplayRenderer implements BlockEntityRenderer<BlockEntityDisplayMonitor, StorageDisplayRenderer.State> {
    private final Font font;
    private final WeakHashMap<BlockEntityDisplayMonitor, DisplayLines> cachedLines = new WeakHashMap<>();

    public StorageDisplayRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @SuppressWarnings("unchecked")
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var type : List.of(BlockStorageSystemEntity.quantity_monitor, BlockStorageSystemEntity.crafting_status_monitor)) {
            event.registerBlockEntityRenderer((BlockEntityType<BlockEntityDisplayMonitor>) (BlockEntityType<?>) type.getBlockType(),
                    StorageDisplayRenderer::new);
        }
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityDisplayMonitor tile, State state, float partialTick,
                                   Vec3 cameraPosition, @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPosition, breakProgress);
        state.lines = List.of();
        state.sprite = null;
        state.icon.clear();

        Direction facing = tile.getFacing();
        Vec3 offset = cameraPosition.subtract(Vec3.atCenterOf(tile.getBlockPos()));
        state.visible = offset.x * facing.getStepX() + offset.y * facing.getStepY() + offset.z * facing.getStepZ() > 0.5;
        if (!state.visible) return;
        state.rotation = -facing.toYRot();

        var selected = tile.selectedResource();
        var snapshot = tile.snapshot();
        if (selected == null) {
            String key = !snapshot.powered() ? "offline" : tile.crafting() ? "idle" : "select";
            state.lines = List.of(new Line(Component.translatable("iu.storage.display." + key), 0, 0, 0xFF9AC8D3, 0.74F));
            return;
        }
        if (selected.isFluid()) {
            var stack = selected.getFluidStack();
            FluidAppearance appearance = FluidAppearance.of(stack.getFluid());
            state.sprite = appearance.model().stillMaterial().sprite();
            state.tint = appearance.tint(stack);
        } else {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(state.icon, selected.getStack(),
                    ItemDisplayContext.FIXED, tile.getLevel(), null, 0);
        }
        if (offset.lengthSqr() > 24 * 24) return;

        var cache = cachedLines.get(tile);
        if (cache == null || cache.snapshot() != snapshot || cache.mode() != tile.mode()
                || cache.locked() != tile.locked() || cache.fluid() != selected.isFluid()) {
            cache = new DisplayLines(snapshot, tile.mode(), tile.locked(), selected.isFluid(), lines(tile, selected.isFluid()));
            cachedLines.put(tile, cache);
        }
        state.lines = cache.lines();
    }

    private static List<Line> lines(BlockEntityDisplayMonitor tile, boolean fluid) {
        var snapshot = tile.snapshot();
        List<Line> lines = new ArrayList<>();
        Component quantity;
        if (!snapshot.powered()) {
            quantity = Component.translatable("iu.storage.display.offline");
        } else if (tile.crafting() && snapshot.jobs() == 0) {
            quantity = Component.translatable("iu.storage.display.idle");
        } else if (tile.crafting() && snapshot.initialKnown()) {
            quantity = Component.literal(MonitorNumberFormat.format(snapshot.planned() - snapshot.remaining(), fluid)
                    + " / " + MonitorNumberFormat.format(snapshot.planned(), fluid));
        } else {
            double amount = tile.crafting() ? snapshot.remaining() : snapshot.quantity();
            quantity = Component.literal(MonitorNumberFormat.format(amount, fluid));
            if (tile.crafting()) quantity = quantity.copy().append(" ").append(Component.translatable("iu.storage.display.left"));
        }
        lines.add(new Line(quantity, 0, -0.105F, 0xFFFFFFFF, 0.76F));
        if (snapshot.powered()) {
            if (snapshot.ready()) {
                double rate = tile.crafting() ? snapshot.crafted() : switch (tile.mode()) {
                    case 1 -> snapshot.incoming();
                    case 2 -> -snapshot.outgoing();
                    case 3 -> snapshot.incoming() + snapshot.outgoing();
                    default -> snapshot.incoming() - snapshot.outgoing();
                };
                boolean total = !tile.crafting() && tile.mode() == 3;
                String sign = rate < 0 ? "-" : rate > 0 && !total ? "+" : "";
                int color = rate > 0 ? 0xFF82EDAB : rate < 0 ? 0xFFFF8585 : 0xFFA8BBC3;
                lines.add(new Line(Component.literal(sign + MonitorNumberFormat.format(Math.abs(rate), fluid) + "/s"),
                        0, -0.275F, color, 0.76F));
            } else {
                lines.add(new Line(Component.literal("…"), 0, -0.275F, 0xFFA8BBC3, 0.76F));
            }
            if (!tile.crafting()) {
                String mode = switch (tile.mode()) {
                    case 1 -> "IN";
                    case 2 -> "OUT";
                    case 3 -> "I/O";
                    default -> "±";
                };
                lines.add(new Line(Component.literal(mode), -0.335F, 0.355F, 0xFF8EB6C6, 0.15F));
            }
        }
        if (tile.locked()) lines.add(new Line(Component.literal("L"), 0.35F, 0.355F, 0xFFE5CA83, 0.08F));
        return List.copyOf(lines);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.rotation));
        pose.translate(0, 0, 0.502);

        pose.pushPose();
        pose.translate(0, 0.18, 0.075);
        pose.scale(0.46F, 0.46F, 0.12F);
        if (state.sprite != null) {
            TextureAtlasSprite sprite = state.sprite;
            int tint = state.tint;
            collector.submitCustomGeometry(pose, RenderTypes.itemTranslucent(TextureAtlas.LOCATION_BLOCKS),
                    (placement, vertices) -> fluidQuad(placement, vertices, sprite, tint));
        } else if (!state.icon.isEmpty()) {
            state.icon.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        }
        pose.popPose();

        for (Line line : state.lines) {
            float width = font.width(line.text());
            float scale = Math.min(0.0115F, line.width() / Math.max(1, width));
            pose.pushPose();
            pose.translate(line.x(), line.y(), 0.008);
            pose.scale(scale, -scale, scale);
            collector.submitText(pose, -width / 2, -font.lineHeight / 2F, line.text().getVisualOrderText(),
                    false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, line.color(), 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void fluidQuad(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite sprite, int tint) {
        vertex(pose, out, -0.37F, -0.37F, sprite.getU0(), sprite.getV1(), tint);
        vertex(pose, out, 0.37F, -0.37F, sprite.getU1(), sprite.getV1(), tint);
        vertex(pose, out, 0.37F, 0.37F, sprite.getU1(), sprite.getV0(), tint);
        vertex(pose, out, -0.37F, 0.37F, sprite.getU0(), sprite.getV0(), tint);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float u, float v, int tint) {
        out.addVertex(pose.pose(), x, y, 0).setColor(tint | 0xFF000000).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState icon = new ItemStackRenderState();
        private TextureAtlasSprite sprite;
        private List<Line> lines = List.of();
        private boolean visible;
        private float rotation;
        private int tint;
    }

    private record Line(Component text, float x, float y, int color, float width) {}

    private record DisplayLines(com.denfop.api.storage.statistics.StorageMonitorStatistics.Snapshot snapshot,
                                int mode, boolean locked, boolean fluid, List<Line> lines) {}
}
