#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:fog.glsl>

uniform sampler2D Sampler0;

in vec2 textureUV;
in vec4 heatColor;
in vec3 lightColor;
in float sphericalDistance;
in float cylindricalDistance;

out vec4 fragColor;

void main() {
    vec4 base = texture(Sampler0, textureUV);
    if (base.a < 0.1) discard;
    float alpha = base.a * heatColor.a * ColorModulator.a;
    float warmth = clamp(heatColor.a / 0.78, 0.0, 1.0);
    vec3 light = mix(lightColor, vec3(1.0), warmth * 0.30);
    vec3 tinted = base.rgb * heatColor.rgb * ColorModulator.rgb * light;
    float fog = total_fog_value(sphericalDistance, cylindricalDistance, FogEnvironmentalStart,
            FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fog = fog * fog * (3.0 - 2.0 * fog);
    fragColor = vec4(mix(tinted, FogColor.rgb, fog), alpha * (1.0 - fog));
}
