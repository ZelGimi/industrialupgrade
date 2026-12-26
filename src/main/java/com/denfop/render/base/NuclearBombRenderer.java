package com.denfop.render.base;

import com.denfop.IUItem;
import com.denfop.entity.EntityNuclearBombPrimed;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;

public class NuclearBombRenderer extends EntityRenderer<EntityNuclearBombPrimed, NuclearBombRenderer.State> {
    private final BlockModelResolver blockModels;

    public NuclearBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.blockModels = context.getBlockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityNuclearBombPrimed bomb, State state, float partialTicks) {
        super.extractRenderState(bomb, state, partialTicks);
        int fuse = bomb.getFuse();
        state.fuseRemainingInTicks = fuse - partialTicks + 1.0F;
        state.flashing = fuse / 5 % 2 == 0;
        blockModels.update(state.blockState, IUItem.nuclear_bomb.getBlock(0).defaultBlockState(),
                TntRenderer.BLOCK_DISPLAY_CONTEXT);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, 0.5F, 0);
        if (state.fuseRemainingInTicks < 10.0F) {
            float pulse = Mth.clamp(1.0F - state.fuseRemainingInTicks / 10.0F, 0.0F, 1.0F);
            pulse *= pulse;
            pulse *= pulse;
            float scale = 1.0F + pulse * 0.3F;
            pose.scale(scale, scale, scale);
        }

        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.translate(-0.5F, -0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        if (!state.blockState.isEmpty()) {
            TntMinecartRenderer.submitWhiteSolidBlock(
                    state.blockState, pose, collector, state.lightCoords, state.flashing, state.outlineColor);
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    public static final class State extends TntRenderState {
        private boolean flashing;
    }
}
