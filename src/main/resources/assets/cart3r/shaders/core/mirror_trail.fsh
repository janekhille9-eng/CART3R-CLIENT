#version 150

uniform sampler2D SceneSampler;

in vec4 vertexColor;
in vec2 sceneUv;

out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

vec3 sampleClamped(vec2 uv) {
    return texture(SceneSampler, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

void main() {
    vec2 texel = 1.0 / vec2(textureSize(SceneSampler, 0));
    vec2 uv = clamp(sceneUv, vec2(0.001), vec2(0.999));

    // A compact 9-tap tent filter gives the mirror ribbon a softer reflection
    // while keeping the original scene recognizable.
    vec3 blurColor = sampleClamped(uv) * 0.28;
    blurColor += sampleClamped(uv + vec2(texel.x * 1.5, 0.0)) * 0.12;
    blurColor += sampleClamped(uv - vec2(texel.x * 1.5, 0.0)) * 0.12;
    blurColor += sampleClamped(uv + vec2(0.0, texel.y * 1.5)) * 0.12;
    blurColor += sampleClamped(uv - vec2(0.0, texel.y * 1.5)) * 0.12;
    blurColor += sampleClamped(uv + texel * 1.25) * 0.06;
    blurColor += sampleClamped(uv - texel * 1.25) * 0.06;
    blurColor += sampleClamped(uv + vec2(texel.x, -texel.y)) * 0.06;
    blurColor += sampleClamped(uv + vec2(-texel.x, texel.y)) * 0.06;

    // A restrained chromatic split creates a glass-like edge, not a full-screen
    // aberration effect. It is sampled only inside the SILVER MIRROR ribbon.
    float split = 1.15;
    vec3 chroma;
    chroma.r = sampleClamped(uv + vec2(texel.x * split, 0.0)).r;
    chroma.g = blurColor.g;
    chroma.b = sampleClamped(uv - vec2(texel.x * split, 0.0)).b;
    blurColor = mix(blurColor, chroma, 0.24);

    // Bright-pass bloom and a soft multi-directional edge response.
    vec3 bright = max(blurColor - vec3(0.56), vec3(0.0));
    vec3 bloom = bright * 0.62;
    float edge = 0.0;
    edge += abs(luminance(sampleClamped(uv + vec2(texel.x * 2.0, 0.0))) -
                luminance(sampleClamped(uv - vec2(texel.x * 2.0, 0.0))));
    edge += abs(luminance(sampleClamped(uv + vec2(0.0, texel.y * 2.0))) -
                luminance(sampleClamped(uv - vec2(0.0, texel.y * 2.0))));
    edge = smoothstep(0.045, 0.30, edge);

    // Metallic silver grade with a rose-violet reflected-light tint.
    float luma = luminance(blurColor);
    vec3 silver = mix(blurColor, vec3(luma), 0.24);
    silver = (silver - vec3(0.5)) * 1.12 + vec3(0.52);
    silver *= vec3(1.045, 1.005, 1.075);
    silver += vec3(0.045, 0.008, 0.040);
    silver += bloom;
    silver += vec3(0.38, 0.10, 0.27) * edge * 0.25;

    // Fine interference lines and a travelling-looking specular glint are
    // derived from screen coordinates, so no extra per-frame uniform is needed.
    float scan = 0.5 + 0.5 * sin((uv.x * 0.72 + uv.y * 0.28) * 920.0);
    float glint = pow(max(0.0, sin(uv.x * 245.0 + uv.y * 83.0)), 26.0);
    silver += vec3(0.22, 0.23, 0.29) * glint;
    silver += vec3(0.055, 0.018, 0.045) * scan * 0.16;

    // The vertex tint keeps the effect compatible with the trail's animated
    // chrome/pink color ramp and fades cleanly with the ribbon geometry.
    vec3 tint = mix(vec3(0.78, 0.82, 0.94), vertexColor.rgb, 0.32);
    vec3 result = clamp(silver * tint, 0.0, 1.65);
    fragColor = vec4(result, vertexColor.a * 0.96);
}
