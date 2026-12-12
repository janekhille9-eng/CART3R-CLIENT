#version 150

uniform sampler2D SceneSampler;

in vec4 vertexColor;
in vec2 sceneUv;

out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec2 texel = 1.0 / vec2(textureSize(SceneSampler, 0));
    vec2 uv = clamp(sceneUv, vec2(0.001), vec2(0.999));

    // Soft five-tap blur keeps the reflection smooth without washing out detail.
    vec3 center = texture(SceneSampler, uv).rgb;
    vec3 blurColor = center * 0.40;
    blurColor += texture(SceneSampler, clamp(uv + vec2(texel.x * 1.6, 0.0), vec2(0.001), vec2(0.999))).rgb * 0.15;
    blurColor += texture(SceneSampler, clamp(uv - vec2(texel.x * 1.6, 0.0), vec2(0.001), vec2(0.999))).rgb * 0.15;
    blurColor += texture(SceneSampler, clamp(uv + vec2(0.0, texel.y * 1.6), vec2(0.001), vec2(0.999))).rgb * 0.15;
    blurColor += texture(SceneSampler, clamp(uv - vec2(0.0, texel.y * 1.6), vec2(0.001), vec2(0.999))).rgb * 0.15;

    // Bright-pass bloom is constrained to the reflective ribbon.
    vec3 bright = max(blurColor - vec3(0.62), vec3(0.0));
    vec3 bloom = bright * 0.48;

    // A restrained edge response adds a crisp chrome outline.
    float edge = 0.0;
    edge += abs(luminance(texture(SceneSampler, uv + vec2(texel.x * 2.0, 0.0)).rgb) -
                luminance(texture(SceneSampler, uv - vec2(texel.x * 2.0, 0.0)).rgb));
    edge += abs(luminance(texture(SceneSampler, uv + vec2(0.0, texel.y * 2.0)).rgb) -
                luminance(texture(SceneSampler, uv - vec2(0.0, texel.y * 2.0)).rgb));
    edge = smoothstep(0.06, 0.34, edge);

    // Pink/silver color correction preserves the reflected scene's structure.
    vec3 graded = mix(blurColor, vec3(luminance(blurColor)), 0.13);
    graded *= vec3(1.035, 0.94, 1.025);
    graded += vec3(0.055, 0.012, 0.040);
    graded += bloom;
    graded += vec3(0.34, 0.10, 0.23) * edge * 0.20;

    float highlight = pow(max(0.0, sin(sceneUv.x * 310.0 + sceneUv.y * 95.0)), 22.0);
    graded += vec3(0.30, 0.33, 0.38) * highlight;

    vec3 tint = mix(vec3(0.72, 0.78, 0.88), vertexColor.rgb, 0.28);
    fragColor = vec4(graded * tint, vertexColor.a * 0.94);
}
