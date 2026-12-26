package com.denfop.render.base;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import java.util.Map;
import net.minecraft.client.renderer.rendertype.RenderType;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

import com.denfop.Constants;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.IIsMolecular;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.Serializable;
import java.util.List;
import java.util.*;

import static net.minecraft.world.item.ItemDisplayContext.FIXED;

public class RenderCoreProcess<T extends BlockEntityBase & IIsMolecular>
        implements BlockEntityRenderer<T, RenderCoreProcess.State> {
    private static final Map<List<Serializable>, Integer> textureSizeCache = new HashMap<>();
    private static final Identifier plazmaTextloc =
            Identifier.tryBuild(Constants.MOD_ID, "textures/block/plazma.png");
    private static final Identifier particlesTextloc =
            Identifier.tryBuild(Constants.MOD_ID, "textures/block/particles.png");
    public static int size1 = -1;
    public static int size2 = -1;
    private final ItemModelResolver itemModels;
    private final Random random = new Random();
    public int ticker;
    float rotation;
    float prevRotation;

    public RenderCoreProcess(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    public static int getTextureSize(String s, int dv) {
        Integer textureSize = textureSizeCache.get(Arrays.asList(s, dv));
        if (textureSize != null) {
            return textureSize;
        }
        try {
            InputStream inputstream =
                    Minecraft.getInstance()
                            .getResourceManager()
                            .getResource(Identifier.tryBuild(Constants.MOD_ID, s))
                            .get()
                            .open();
            BufferedImage bi = ImageIO.read(inputstream);
            int size = bi.getWidth() / dv;
            textureSizeCache.put(Arrays.asList(new Serializable[] {s, dv}), size);
            return size;
        } catch (Exception var5) {
            var5.printStackTrace();
            return 16;
        }
    }

    private void prepareRenderState(
            T te,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        if (te.getActive()) {
            renderCore(te, poseStack, bufferSource, packedLight, combinedOverlay, partialTicks);
            renderItem(te, poseStack, bufferSource, packedLight, combinedOverlay, partialTicks);
        }
    }

    public void renderItem(
            IIsMolecular te,
            PoseStack poseStack,
            State buffer,
            int light,
            int overlay,
            float partialTicks) {
        ItemStack itemStack = te.getRenderItemStack();
        if (itemStack.isEmpty()) return;
        poseStack.pushPose();
        try {
            transformModelCount(itemStack, poseStack, partialTicks);
            this.itemModels.updateForTopItem(
                    buffer.item, itemStack, FIXED, te.getEntityBlock().getLevel(), null, 0);
            buffer.itemTransform.set(poseStack.last().pose());
            buffer.itemLight = light;
            buffer.itemOverlay = overlay;
        } finally {
            poseStack.popPose();
        }
    }

    private int transformModelCount(ItemStack itemStack, PoseStack poseStack, float partialTicks) {
        Item item = itemStack.getItem();

        if (item == Items.AIR) {
            return 0;
        }

        int modelCount = 1;
        float offsetY = 1.0F;

        poseStack.translate(0.5, 0.25F * offsetY + 0.25, 0.5);

        poseStack.scale(0.4F, 0.4F, 0.4F);

        rotation = (prevRotation + (rotation - prevRotation) * (partialTicks)) % 360;

        prevRotation = rotation;
        rotation += 0.15F;

        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        return modelCount;
    }

    private void renderCore(
            T te, PoseStack pose, State commands, int light, int overlay, float partialTicks) {
        ticker++;
        if (ticker % 2 != 0) return;
        if (ticker > 161) ticker = 1;

        Quaternionf rotation =
                new Quaternionf(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        Vector3f right = rotation.transform(new Vector3f(1, 0, 0));
        Vector3f up = rotation.transform(new Vector3f(0, 1, 0));
        int plasmaFrame = ticker % 16;
        commands.geometry(
                pose,
                RenderTypes.eyes(plazmaTextloc),
                (placement, output) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(placement);
                    billboard(local, output, right, up, 0.35F, plasmaFrame, 4, light);
                });
        Identifier particleTexture =
                te.getMode() == 0
                        ? particlesTextloc
                        : Identifier.tryBuild(
                                Constants.MOD_ID,
                                "textures/models/particles" + te.getMode() + ".png");
        float size = 0.4F + Mth.sin(ticker / 10.0F) * 0.1F;
        int particleFrame = 24 + ticker % 16;
        commands.geometry(
                pose,
                RenderTypes.eyes(particleTexture),
                (placement, output) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(placement);
                    billboard(local, output, right, up, size, particleFrame, 8, light);
                });
    }

    private static void billboard(
            PoseStack pose,
            VertexConsumer vertices,
            Vector3f right,
            Vector3f up,
            float size,
            int frame,
            int grid,
            int light) {
        float u0 = (frame % grid) / (float) grid;
        float v0 = (frame / grid) / (float) grid;
        float u1 = u0 + 1.0F / grid - 0.00001F;
        float v1 = v0 + 1.0F / grid - 0.00001F;
        vertex(pose, vertices, right, up, -size, -size, u1, v1, light);
        vertex(pose, vertices, right, up, -size, size, u1, v0, light);
        vertex(pose, vertices, right, up, size, size, u0, v0, light);
        vertex(pose, vertices, right, up, size, -size, u0, v1, light);
    }

    private static void vertex(
            PoseStack pose,
            VertexConsumer vertices,
            Vector3f right,
            Vector3f up,
            float x,
            float y,
            float u,
            float v,
            int light) {
        vertices.addVertex(
                        pose.last(),
                        0.5F + right.x * x + up.x * y,
                        0.5F + right.y * x + up.y * y,
                        0.5F + right.z * x + up.z * y)
                .setColor(0xFFC0FFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose.last(), 0, 0, 1);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            T tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.item.clear();
        state.geometry.clear();
        prepareRenderState(
                tile,
                partialTicks,
                new PoseStack(),
                state,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.item.isEmpty()) {
            pose.pushPose();
            try {
                pose.mulPose(state.itemTransform);
                state.item.submit(pose, collector, state.itemLight, state.itemOverlay, 0);
            } finally {
                pose.popPose();
            }
        }
        for (var part : state.geometry) {
            pose.pushPose();
            try {
                pose.mulPose(part.transform());
                collector.submitCustomGeometry(pose, part.type(), part.renderer());
            } finally {
                pose.popPose();
            }
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private final Matrix4f itemTransform = new Matrix4f();
        private int itemLight;
        private int itemOverlay;
        private final List<GeometryPlacement> geometry = new ArrayList<>();

        private void geometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer renderer) {
            geometry.add(new GeometryPlacement(new Matrix4f(pose.last().pose()), type, renderer));
        }
    }

    private record GeometryPlacement(
            Matrix4f transform,
            RenderType type,
            SubmitNodeCollector.CustomGeometryRenderer renderer) {}
}
