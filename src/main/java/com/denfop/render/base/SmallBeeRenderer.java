package com.denfop.render.base;

import com.denfop.Constants;
import com.denfop.entity.SmallBee;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.bee.AdultBeeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class SmallBeeRenderer extends MobRenderer<SmallBee, SmallBeeRenderer.State, AdultBeeModel> {

    private static final Identifier ANGRY_BEE_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/bee/bee_angry.png");
    private static final Identifier ANGRY_NECTAR_BEE_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/bee/bee_angry_nectar.png");
    private static final Identifier BEE_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/bee/bee.png");
    private static final Identifier NECTAR_BEE_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/bee/bee_nectar.png");

    private static final Map<String, Identifier> TEXTURE_CACHE = new HashMap<>();

    public SmallBeeRenderer(EntityRendererProvider.Context context) {
        super(context, new AdultBeeModel(context.bakeLayer(ModelLayers.BEE)), 0.4F);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SmallBee bee, State state, float partialTicks) {
        super.extractRenderState(bee, state, partialTicks);
        state.rollAmount = bee.getRollAmount(partialTicks);
        state.hasStinger = !bee.hasStung();
        state.isOnGround = bee.onGround() && bee.getDeltaMovement().lengthSqr() < 1e-7;
        state.isAngry = bee.isAngry();
        state.hasNectar = bee.hasNectar();
        state.texture = getTexture(bee.getBeeRenderName(), state.isAngry, state.hasNectar);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 0.5F);
        super.submit(state, pose, collector, camera);
        pose.popPose();
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.texture;
    }

    private static Identifier getTexture(String name, boolean angry, boolean nectar) {
        if (name == null || name.isBlank()) {
            if (angry) return nectar ? ANGRY_NECTAR_BEE_TEXTURE : ANGRY_BEE_TEXTURE;
            return nectar ? NECTAR_BEE_TEXTURE : BEE_TEXTURE;
        }

        String variant = angry
                ? (nectar ? "_angry_nectar_bee" : "_angry_bee")
                : (nectar ? "_nectar_bee" : "_bee");
        return TEXTURE_CACHE.computeIfAbsent(name + variant,
                key -> Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/bee/" + key + ".png"));
    }

    public static final class State extends BeeRenderState {
        private Identifier texture = BEE_TEXTURE;
    }
}
