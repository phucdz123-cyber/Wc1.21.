#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// High: the picture wobbles in slow waves and a second, faded copy drifts around the first (double vision).
void main() {
    // seconds, GameTime is a fraction of a 24000 tick day
    float t = GameTime * 1200.0;

    // wavy: every row slides sideways a little and every column slides up and down a little
    vec2 wave = vec2(
        sin(texCoord.y * 12.0 + t * 1.8) + 0.5 * sin(texCoord.y * 29.0 - t * 2.6),
        cos(texCoord.x * 9.0 + t * 1.3) + 0.5 * cos(texCoord.x * 23.0 - t * 2.1)
    ) * vec2(0.006, 0.005);
    vec2 uv = texCoord + wave;

    // double vision: the ghost drifts left and right and bobs a little
    vec2 ghost = vec2(0.022 + 0.018 * sin(t * 0.8), 0.008 * cos(t * 0.6));

    vec3 first = texture(InSampler, uv).rgb;
    vec3 second = texture(InSampler, uv + ghost).rgb;
    fragColor = vec4(mix(first, second, 0.5), 1.0);
}
