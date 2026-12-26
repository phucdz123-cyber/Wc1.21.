#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Time Traveller Guy: the picture drains to a cold blue grey, slowly zooms in a little and rings outwards in soft waves,
// with a dark edge. Everything moves smoothly (no flashing).
void main() {
    float t = GameTime * 1200.0; // seconds
    vec2 centered = texCoord - vec2(0.5);
    float dist = length(centered);

    // rings that travel inwards, like the world being pulled back
    float ring = sin(dist * 34.0 + t * 7.0);
    vec2 uv = texCoord - centered * (0.04 + 0.012 * ring) * smoothstep(0.0, 0.7, dist + 0.1);

    // a small colour split that grows towards the edge
    vec2 split = centered * 0.012 * dist;
    float r = texture(InSampler, uv + split).r;
    float g = texture(InSampler, uv).g;
    float b = texture(InSampler, uv - split).b;
    vec3 color = vec3(r, g, b);

    // drain the colour towards a cold blue grey
    float grey = dot(color, vec3(0.299, 0.587, 0.114));
    vec3 cold = vec3(grey * 0.85, grey * 0.95, grey * 1.15);
    color = mix(color, cold, 0.8);

    // darker edges
    color *= 1.0 - smoothstep(0.35, 0.85, dist) * 0.55;
    fragColor = vec4(color, 1.0);
}
