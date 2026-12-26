package com.denfop.screen;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class ScannerQuadGeometry {

    private ScannerQuadGeometry() {}

    static BakedQuad snapshot(BakedQuad quad) {
        return new BakedQuad(
                new Vector3f(quad.position0()), new Vector3f(quad.position1()),
                new Vector3f(quad.position2()), new Vector3f(quad.position3()),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                quad.direction(), quad.materialInfo(), quad.bakedNormals(), quad.bakedColors());
    }

    static BakedQuad mergedFace(BakedQuad source, Vector3fc[] positions, float u, float v) {
        long uv = UVPair.pack(u, v);
        return new BakedQuad(positions[0], positions[1], positions[2], positions[3],
                uv, uv, uv, uv, source.direction(), source.materialInfo(), source.bakedNormals(), source.bakedColors());
    }
}
