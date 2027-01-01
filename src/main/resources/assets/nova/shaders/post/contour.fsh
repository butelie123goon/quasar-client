#version 330
uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    if (texture(DepthSampler, texCoord).r >= 0.999999) {
        vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
        float edge = 0.0;
        for (int i = 0; i < 16; i++) {
            float a = float(i) * 0.392699;
            vec2 off = vec2(cos(a), sin(a)) * px * (i % 2 == 0 ? 3.0 : 1.5);
            if (texture(DepthSampler, texCoord + off).r < 0.999999) edge += 1.0;
        }
        color = mix(color, vec3(1.0, 0.35, 0.82), clamp(edge / 4.0, 0.0, 0.85));
    }
    fragColor = vec4(color, 1.0);
}
