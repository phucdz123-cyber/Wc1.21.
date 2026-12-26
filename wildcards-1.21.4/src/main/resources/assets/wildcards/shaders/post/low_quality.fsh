#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform QualityConfig {
    float BlockSize;
    float ColorLevels;
};

layout(location = 0) out vec4 fragColor;

// Poor Connection: the picture is drawn in big blocks (BlockSize screen pixels wide) with fewer colors, like a video
// that dropped to a lower quality. The worse the health, the bigger the blocks and the fewer the colors.
void main() {
    vec2 grid = InSize / BlockSize;
    vec2 snapped = (floor(texCoord * grid) + 0.5) / grid;
    vec3 color = texture(InSampler, snapped).rgb;
    color = floor(color * ColorLevels + 0.5) / ColorLevels;
    fragColor = vec4(color, 1.0);
}
