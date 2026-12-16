#version 150
uniform sampler2D InSampler;
uniform vec2 InSize;
uniform float Threshold;
uniform float Intensity;
in vec2 texCoord;
out vec4 fragColor;
vec3 bright(vec2 uv) {
    vec3 c = texture(InSampler, uv).rgb;
    float l = max(max(c.r, c.g), c.b);
    return c * max(l - Threshold, 0.0) / max(l, 0.0001);
}
void main() {
    vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 glow = vec3(0.0);
    glow += bright(texCoord + px * vec2(-2.0,-2.0));
    glow += bright(texCoord + px * vec2( 0.0,-2.0));
    glow += bright(texCoord + px * vec2( 2.0,-2.0));
    glow += bright(texCoord + px * vec2(-2.0, 0.0));
    glow += bright(texCoord);
    glow += bright(texCoord + px * vec2( 2.0, 0.0));
    glow += bright(texCoord + px * vec2(-2.0, 2.0));
    glow += bright(texCoord + px * vec2( 0.0, 2.0));
    glow += bright(texCoord + px * vec2( 2.0, 2.0));
    vec4 base = texture(InSampler, texCoord);
    vec3 purpleGlow = glow / 9.0 * Intensity * vec3(0.82, 0.58, 1.0);
    fragColor = vec4(clamp(base.rgb + purpleGlow, 0.0, 1.0), base.a);
}
