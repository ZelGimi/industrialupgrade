package com.denfop.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class SteamRod {


    private final ModelPart rotor1;

    public SteamRod(int radius) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        rotor1 = root.addOrReplaceChild("rotor1", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(0.0F, 0.0F, -4.0F, 1, radius * 8, 8).mirror(),
                PartPose.rotation(0.0F, -0.5F, 0.0F)).bake(32, 256);


    }



    public void submit(PoseStack pose, SubmitNodeCollector collector, RenderType type, int light) {
        collector.submitModelPart(rotor1, pose, type, light, OverlayTexture.NO_OVERLAY, null);
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        rotor1.render(poseStack, buffer, packedLight, packedOverlay, color);
    }


}
