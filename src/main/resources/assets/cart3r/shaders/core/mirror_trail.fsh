#version 150

uniform sampler2D SceneSampler;

in vec4 vertexColor;
in vec2 sceneUv;

out vec4 fragColor;

void main() {
    // A very small animated-looking optical warp bends the captured world image
    // across the ribbon, giving the silver surface a polished mirror appearance.
    float waveA = sin(sceneUv.y * 190.0 + sceneUv.x * 47.0) * 0.0018;
    float waveB = cos(sceneUv.x * 145.0 - sceneUv.y * 61.0) * 0.0012;
    vec2 reflectedUv = clamp(sceneUv + vec2(waveA, waveB), vec2(0.001), vec2(0.999));

    vec3 reflectedScene = texture(SceneSampler, reflectedUv).rgb;
    float luminance = dot(reflectedScene, vec3(0.2126, 0.7152, 0.0722));

    // Preserve recognizable scene colors, then cool the result toward silver.
    vec3 silverScene = mix(reflectedScene, vec3(luminance), 0.16);
    silverScene = mix(silverScene, vec3(0.72, 0.78, 0.86), 0.13);

    float highlight = pow(max(0.0, sin(sceneUv.x * 310.0 + sceneUv.y * 95.0)), 22.0);
    silverScene += vec3(0.30, 0.33, 0.38) * highlight;

    vec3 tint = mix(vec3(0.72, 0.78, 0.88), vertexColor.rgb, 0.28);
    fragColor = vec4(silverScene * tint, vertexColor.a * 0.94);
}
