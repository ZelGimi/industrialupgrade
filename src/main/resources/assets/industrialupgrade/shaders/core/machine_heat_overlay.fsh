#version 150
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec2 textureUV;
in vec4 heatColor;
in vec3 lightColor;
in float fogDistance;
out vec4 fragColor;

void main() {
    vec4 base = texture(Sampler0, textureUV);
    // Discard only transparent texels of the original model, never low heat.
    if (base.a < 0.1) discard;
    float alpha = base.a * heatColor.a * ColorModulator.a;
    float warmth = clamp(heatColor.a / 0.78, 0.0, 1.0);
    vec3 light = mix(lightColor, vec3(1.0), warmth * 0.30);
    vec3 tinted = base.rgb * heatColor.rgb * ColorModulator.rgb * light;
    float fog = clamp((fogDistance - FogStart) / max(FogEnd - FogStart, 0.001), 0.0, 1.0);
    fog = fog * fog * (3.0 - 2.0 * fog);
    fragColor = vec4(mix(tinted, FogColor.rgb, fog), alpha * (1.0 - fog));
}
