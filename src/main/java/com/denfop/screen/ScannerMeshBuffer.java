package com.denfop.screen;

import com.denfop.mixin.access.RenderSetupAccessor;
import com.denfop.mixin.access.RenderTypeAccessor;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;


final class ScannerMeshBuffer implements AutoCloseable {

    private final String label;
    private final MeshData.DrawState drawState;
    private final GpuBuffer vertices;
    private GpuBuffer sortedIndices;

    ScannerMeshBuffer(String label, MeshData mesh) {
        RenderSystem.assertOnRenderThread();
        this.label = label;
        this.drawState = mesh.drawState();
        GpuDevice device = RenderSystem.getDevice();
        this.vertices = device.createBuffer(() -> label + " vertices", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
        try {
            ByteBuffer indices = mesh.indexBuffer();
            if (indices == null) {

                RenderSystem.getSequentialBuffer(this.drawState.mode()).getBuffer(this.drawState.indexCount());
            } else {
                replaceSortedIndices(indices);
            }
        } catch (RuntimeException | Error failure) {
            this.vertices.close();
            throw failure;
        }
    }

    void replaceSortedIndices(ByteBuffer indices) {
        RenderSystem.assertOnRenderThread();
        if (isInvalid()) {
            throw new IllegalStateException("Cannot update a closed scanner mesh");
        }
        if (indices.remaining() != (long) this.drawState.indexCount() * this.drawState.indexType().bytes) {
            throw new IllegalArgumentException("Scanner index data has an unexpected length");
        }
        GpuDevice device = RenderSystem.getDevice();
        if (this.sortedIndices == null) {
            this.sortedIndices = device.createBuffer(() -> this.label + " indices",
                    GpuBuffer.USAGE_INDEX | GpuBuffer.USAGE_COPY_DST, indices);
        } else {
            device.createCommandEncoder().writeToBuffer(this.sortedIndices.slice(), indices);
        }
    }

    void draw(RenderPass pass) {
        pass.setVertexBuffer(0, this.vertices);
        if (this.sortedIndices == null) {
            RenderSystem.AutoStorageIndexBuffer shared = RenderSystem.getSequentialBuffer(this.drawState.mode());
            pass.setIndexBuffer(shared.getBuffer(this.drawState.indexCount()), shared.type());
        } else {
            pass.setIndexBuffer(this.sortedIndices, this.drawState.indexType());
        }
        pass.drawIndexed(0, 0, this.drawState.indexCount(), 1);
    }

    boolean isInvalid() {
        return this.vertices.isClosed();
    }

    @Override
    public void close() {
        RenderSystem.assertOnRenderThread();
        if (!this.vertices.isClosed()) {
            this.vertices.close();
        }
        if (this.sortedIndices != null && !this.sortedIndices.isClosed()) {
            this.sortedIndices.close();
        }
    }

    static RenderPass beginPass(RenderType renderType, Matrix4f modelView, float alpha, GpuBufferSlice projection) {
        RenderSystem.assertOnRenderThread();
        RenderSetup setup = ((RenderTypeAccessor) renderType).industrialupgrade$getRenderSetup();
        RenderSetupAccessor transforms = (RenderSetupAccessor) (Object) setup;
        Consumer<Matrix4fStack> layer = transforms.industrialupgrade$getLayeringTransform().getModifier();
        if (layer != null) {
            Matrix4fStack layered = new Matrix4fStack(2);
            layered.set(modelView);
            layer.accept(layered);
            modelView = layered;
        }
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(modelView,
                new Vector4f(1, 1, 1, alpha), new Vector3f(), transforms.industrialupgrade$getTextureTransform().getMatrix());

        Map<String, RenderSetup.TextureAndSampler> textures = setup.getTextures();
        RenderTarget target = renderType.outputTarget().getRenderTarget();
        GpuTextureView color = RenderSystem.outputColorTextureOverride != null
                ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
        GpuTextureView depth = target.useDepth
                ? (RenderSystem.outputDepthTextureOverride != null
                        ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView())
                : null;
        RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "Industrial Upgrade scanner " + renderType, color, OptionalInt.empty(), depth, OptionalDouble.empty());
        try {
            pass.setPipeline(renderType.pipeline());
            ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
            if (scissor.enabled()) {
                pass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height());
            }
            RenderSystem.bindDefaultUniforms(pass);
            if (projection != null) {
                pass.setUniform("Projection", projection);
            }
            pass.setUniform("DynamicTransforms", dynamicTransforms);
            textures.forEach((name, texture) -> pass.bindTexture(name, texture.textureView(), texture.sampler()));
            return pass;
        } catch (RuntimeException | Error failure) {
            try {
                pass.close();
            } catch (RuntimeException | Error closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
    }
}
