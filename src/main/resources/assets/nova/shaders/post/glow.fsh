#version 330
uniform sampler2D InSampler;
layout(std140) uniform GlowConfig { float Strength; };
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 base = texture(InSampler, texCoord).rgb;
    vec3 sum = vec3(0.0);
    for (int ring = 1; ring <= 3; ring++)
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.785398;
            vec3 c = texture(InSampler, texCoord + vec2(cos(a), sin(a)) * px * float(ring * 4)).rgb;
            sum += max(c - 0.45, 0.0) / float(ring);
        }
    fragColor = vec4(base + sum * Strength * 0.2 * vec3(1.15, 0.85, 1.25), 1.0);
}
