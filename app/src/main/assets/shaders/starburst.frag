// Star filter: rays from every light (star_rays) and a soft halo round them (glow), on a
// picture the filter's etched glass softens a little.
uniform sampler2D uSrc;
uniform sampler2D uRays;
uniform sampler2D uGlow;
uniform float uStrength;
uniform float uGlowAmount;
uniform float uDiffusion;

in vec2 vUv;
out vec4 fragColor;

void main() {
    vec3 c = texture(uSrc, vUv).rgb;
    vec3 glow = texture(uGlow, vUv).rgb;
    // The etched glass scatters a little light into the shadows.
    c = mix(c, c * 0.92 + 0.06 * luma(glow + c), uDiffusion);
    c += glow * uGlowAmount * 0.9;
    vec3 rays = texture(uRays, vUv).rgb * uStrength;
    c = 1.0 - (1.0 - clamp(c, 0.0, 1.0)) * (1.0 - clamp(rays, 0.0, 1.0));
    fragColor = vec4(c, 1.0);
}
