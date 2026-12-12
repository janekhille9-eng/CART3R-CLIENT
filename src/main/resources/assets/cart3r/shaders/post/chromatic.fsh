#version 150
uniform sampler2D InSampler;
uniform vec2 InSize;
uniform float Strength;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 radial = texCoord - vec2(0.5);
    vec2 dimensions = vec2(textureSize(InSampler, 0));
    float amount = Strength / max(dimensions.x, dimensions.y);
    vec2 offset = radial * amount;
    float red = texture(InSampler, texCoord + offset).r;
    float green = texture(InSampler, texCoord).g;
    float blue = texture(InSampler, texCoord - offset).b;
    vec4 base = texture(InSampler, texCoord);
    fragColor = vec4(red, green, blue, base.a);
}
