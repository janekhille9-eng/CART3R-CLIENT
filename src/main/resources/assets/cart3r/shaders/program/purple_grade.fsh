#version 150

uniform sampler2D DiffuseSampler;
uniform float Intensity;
uniform float Vignette;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 source = texture(DiffuseSampler, texCoord);
    vec3 color = source.rgb;

    // Soft lavender tint: preserve luminance and avoid crushing dark areas.
    float luminance = dot(color, vec3(0.2126, 0.7152, 0.0722));
    vec3 lavender = vec3(0.78, 0.58, 1.0);
    vec3 pink = vec3(1.0, 0.48, 0.78);
    vec3 tint = mix(lavender, pink, smoothstep(0.25, 0.9, luminance));
    color = mix(color, color * 0.72 + tint * luminance * 0.38, clamp(Intensity, 0.0, 1.0));

    // Gentle edge falloff for a cohesive cinematic look.
    vec2 centered = texCoord * 2.0 - 1.0;
    float edge = smoothstep(0.35, 1.35, dot(centered, centered));
    color *= 1.0 - clamp(Vignette, 0.0, 1.0) * edge;

    fragColor = vec4(clamp(color, 0.0, 1.0), source.a);
}
