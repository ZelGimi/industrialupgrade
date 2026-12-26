#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;

out vec2 textureUV;
out vec4 heatColor;
out vec3 lightColor;
out float sphericalDistance;
out float cylindricalDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    textureUV = UV0;
    heatColor = Color;
    lightColor = sample_lightmap(Sampler2, UV2).rgb;
    sphericalDistance = fog_spherical_distance(Position);
    cylindricalDistance = fog_cylindrical_distance(Position);
}
