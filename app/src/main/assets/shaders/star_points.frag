// Star filter, first step (quarter size): the lights that make stars. Small, bright points
// count the most; a bright sky counts less than the sun in it.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;       // size of uSrc
uniform float uThreshold;

in vec2 vUv;
out vec4 fragColor;

void main() {
    vec2 px = 1.0 / uSrcSize;
    // The light here: what this quarter-size pixel covers.
    vec3 core = 0.25 * (
        texture(uSrc, vUv + vec2(-px.x, -px.y)).rgb + texture(uSrc, vUv + vec2(px.x, -px.y)).rgb +
        texture(uSrc, vUv + vec2(-px.x, px.y)).rgb + texture(uSrc, vUv + vec2(px.x, px.y)).rgb
    );
    // White light counts more than a bright colour: a yellow flower is not a lamp.
    float level = max(luma(core), 0.85 * max(core.r, max(core.g, core.b)));
    float bright = smoothstep(uThreshold, 1.0, level);
    // How much around it is just as bright: a lamp or the sun fades off all round, while a
    // white cloud or wall is as bright all over, and makes no star.
    float crowd = 0.0;
    for (int ring = 0; ring < 2; ring++) {
        float radius = min(uSrcSize.x, uSrcSize.y) * (ring == 0 ? 0.07 : 0.12);
        for (int i = 0; i < 10; i++) {
            float a = float(i) * 0.6283185 + float(ring) * 0.314;
            float there = luma(texture(uSrc, vUv + vec2(cos(a), sin(a)) * px * radius).rgb);
            crowd += smoothstep(level - 0.07, level - 0.025, there);
        }
    }
    float isolated = 1.0 - smoothstep(1.0, 6.0, crowd);
    // Lights are their own colour, but always whiter than they look.
    vec3 light = mix(core, vec3(level), 0.35);
    fragColor = vec4(light * bright * bright * bright * isolated, 1.0);
}
