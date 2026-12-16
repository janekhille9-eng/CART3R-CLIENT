#version 150
uniform sampler2D InSampler;
uniform vec2 InSize;
uniform float Intensity;
uniform float Vignette;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec4 source = texture(InSampler, texCoord);
    float lum = dot(source.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 lavender = vec3(0.78, 0.58, 1.0);
    vec3 pink = vec3(1.0, 0.48, 0.78);
    vec3 tint = mix(lavender, pink, smoothstep(0.25, 0.9, lum));
    vec3 color = mix(source.rgb, source.rgb * 0.78 + tint * lum * 0.34, clamp(Intensity, 0.0, 1.0));
    vec2 p = texCoord * 2.0 - 1.0;
    float edge = smoothstep(0.35, 1.35, dot(p, p));
    color *= 1.0 - clamp(Vignette, 0.0, 1.0) * edge;
    fragColor = vec4(clamp(color, 0.0, 1.0), source.a);
}
