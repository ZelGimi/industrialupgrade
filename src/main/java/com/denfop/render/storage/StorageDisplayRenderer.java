package com.denfop.render.storage;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.blockentity.storage.BlockEntityDisplayMonitor;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import com.denfop.api.storage.statistics.MonitorNumberFormat;
import java.util.WeakHashMap;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;

public final class StorageDisplayRenderer implements BlockEntityRenderer<BlockEntityDisplayMonitor> {
    private final BlockEntityRendererProvider.Context context;
    private final WeakHashMap<BlockEntityDisplayMonitor, DisplayText> cache = new WeakHashMap<>();

    private record DisplayText(Object snapshot, int mode, boolean fluid, boolean crafting, String amount, String rate,
            int rateColor) {}

    public StorageDisplayRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    @SuppressWarnings("unchecked")
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var type : new BlockStorageSystemEntity[]{BlockStorageSystemEntity.quantity_monitor, BlockStorageSystemEntity
                    .crafting_status_monitor})
            event.registerBlockEntityRenderer((BlockEntityType<BlockEntityDisplayMonitor>)(BlockEntityType<
                    ?>) type.getBlockType(), StorageDisplayRenderer::new);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public void render(BlockEntityDisplayMonitor tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null)
            return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var facing = tile.getFacing();
        double dx = camera.x - tile.getBlockPos().getX() - .5,
                dy = camera.y - tile.getBlockPos().getY() - .5,
                dz = camera.z - tile.getBlockPos().getZ() - .5;

        if (dx * facing.getStepX() + dy * facing.getStepY() + dz * facing.getStepZ() < .5)
            return;
        boolean far = dx * dx + dy * dy + dz * dz > 24 * 24;
        SameStack selected = tile.selectedResource();
        var s = tile.snapshot();
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-tile.getFacing().toYRot()));
            pose.translate(0, 0, .502);
            if (selected == null || selected.isEmpty()) {
                line(pose, buffers, Component.translatable(tile.crafting() ? (s.powered() ? "iu.storage.display.idle"
                        : "iu.storage.display.offline") : "iu.storage.display.select").getString(), 0, .0f,
                        0x9AC8D3, .74f);
                return;
            }
            pose.pushPose();
            try {
                pose.translate(0, .18, .075);
                pose.scale(.46f, .46f, .12f);
                if (selected.isFluid())
                    fluid(selected.getFluidStack(), pose, buffers);
                else {
                    var stack = selected.getStack();

                    MultiBufferSource iconBuffers = stack.hasFoil() ? buffers : layer -> buffers.getBuffer(unlitLayer(layer));
                    context.getItemRenderer().renderStatic(stack, net.minecraft.world.item.ItemDisplayContext.FIXED,
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, iconBuffers, tile.getLevel(),
                            0);
                }
            } finally {
                pose.popPose();
            }
            if (far)
                return;
            boolean fluid = selected.isFluid();
            DisplayText t = cache.get(tile);
            if (t == null || t.snapshot() != s || t.mode() != tile.mode() || t.fluid() != fluid || t.crafting() != tile
                    .crafting()) {
                String amount = tile.crafting() && s.initialKnown() ?
                        MonitorNumberFormat.format(Math.max(0, s.planned() - s.remaining()), fluid) + " / "
                        + MonitorNumberFormat.format(s.planned(), fluid) :
                        MonitorNumberFormat.format(tile.crafting() ? s.remaining() : s.quantity(), fluid);
                double rate = tile.crafting() ? s.crafted() : switch (tile.mode()) {
                    case 1 -> s.incoming();
                    case 2 -> -s.outgoing();
                    case 3 -> s.incoming() + s.outgoing();
                    default -> s.incoming() - s.outgoing();
                };
                String prefix = rate > 0 && (tile.crafting() || tile.mode() != 3) ? "+" : rate < 0 ? "-" : "";
                t = new DisplayText(s, tile.mode(), fluid, tile.crafting(), amount, prefix + MonitorNumberFormat.format(Math
                        .abs(rate), fluid) + "/s", rate > 0 ? 0x82EDAB : rate < 0 ? 0xFF8585 : 0xA8BBC3);
                cache.put(tile, t);
            }
            String amount = !s.powered() ? Component.translatable("iu.storage.display.offline").getString()
                    :
                    tile.crafting() && s.jobs() == 0 ? Component.translatable("iu.storage.display.idle").getString()
                    :
                    tile.crafting() && !s.initialKnown() ? t.amount() + " " + Component.translatable("iu.storage.display.left")
                    .getString() : t.amount();
            line(pose, buffers, amount, 0, -.105f, 0xFFFFFF, .76f);
            if (s.powered() && s.ready())
                line(pose, buffers, t.rate(), 0, -.275f, t.rateColor(), .76f);
            else if (s.powered())
                line(pose, buffers, "…", 0, -.275f, 0xA8BBC3, .76f);
            if (!tile.crafting() && s.powered())
                line(pose, buffers, switch (tile.mode()) {
                    case 1 -> "IN";
                    case 2 -> "OUT";
                    case 3 -> "I/O";
                    default -> "±";
                }, -.335f, .355f, 0x8EB6C6, .15f);
            if (tile.locked())
                line(pose, buffers, "L", .35f, .355f, 0xE5CA83, .08f);
        } finally {
            pose.popPose();
        }
    }

    private void line(PoseStack pose, MultiBufferSource buffers, String value, float x, float y, int color,
            float width) {
        Font font = context.getFont();
        float scale = Math.min(.0115f, width / Math.max(1, font.width(value)));
        pose.pushPose();
        try {
            pose.translate(x, y, .008);
            pose.scale(scale, -scale, scale);
            font.drawInBatch(value, -font.width(value) / 2f, -font.lineHeight / 2f, color | 0xFF000000, false,
                    pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        } finally {
            pose.popPose();
        }
    }

    private static RenderType unlitLayer(RenderType layer) {
        var atlas = InventoryMenu.BLOCK_ATLAS;
        if (layer == Sheets.solidBlockSheet() || layer == Sheets.cutoutBlockSheet()
                || layer == Sheets.translucentItemSheet() || layer == Sheets.translucentCullBlockSheet()
                || layer == RenderType.entitySolid(atlas) || layer == RenderType.entityCutout(atlas)
                || layer == RenderType.entityCutoutNoCull(atlas)
                || layer == NeoForgeRenderTypes.getItemLayeredSolid(atlas)
                || layer == NeoForgeRenderTypes.getItemLayeredCutout(atlas)
                || layer == NeoForgeRenderTypes.getItemLayeredCutoutMipped(atlas)
                || layer == NeoForgeRenderTypes.getItemLayeredTranslucent(atlas)) {
            return NeoForgeRenderTypes.getUnlitTranslucent(atlas);
        }
        return layer;
    }

    private static void fluid(FluidStack fluid, PoseStack pose, MultiBufferSource buffers) {
        var ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        var texture = ext.getStillTexture(fluid);
        if (texture == null)
            return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        int color = ext.getTintColor(fluid), r = color >> 16 & 255,
                g = color >> 8 & 255, b = color & 255;
        VertexConsumer buffer = buffers.getBuffer(NeoForgeRenderTypes.getUnlitTranslucent(InventoryMenu.BLOCK_ATLAS));
        vertex(buffer, pose, -.37f, -.37f, 0, sprite.getU0(), sprite.getV1(), r, g, b);
        vertex(buffer, pose, .37f, -.37f, 0, sprite.getU1(), sprite.getV1(), r, g, b);
        vertex(buffer, pose, .37f, .37f, 0, sprite.getU1(), sprite.getV0(), r, g, b);
        vertex(buffer, pose, -.37f, .37f, 0, sprite.getU0(), sprite.getV0(), r, g, b);
    }

    private static void vertex(VertexConsumer buffer, PoseStack pose, float x, float y, float z, float u, float v,
            int r, int g, int b) {
        buffer.addVertex(pose.last().pose(), x, y, z).setColor(r, g, b, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }
}
