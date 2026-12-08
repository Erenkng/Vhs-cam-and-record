// A flash with a coloured gel over it: what the flash reaches (the middle, near the camera)
// is lit in the gel's colour and the rest of the scene falls into its own dim light. Shot on
// colour negative: a shoulder that keeps the lit faces from clipping, contrast and grain.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uScale;        // short side of the frame / 1200
uniform uint uFrame;
uniform vec3 uGel;
uniform float uFlash;
uniform float uReach;        // in short sides
uniform float uAmbient;
uniform float uContrast;
uniform float uGrain;
uniform float uGrainSize;
uniform float uVignette;

in vec2 vUv;
out vec4 fragColor;

void main() {
    vec3 src = texture(uSrc, vUv).rgb;
    // The flash sits above the lens, so its light centres a little high.
    vec2 p = (vUv - vec2(0.5, 0.53)) * uSrcSize / min(uSrcSize.x, uSrcSize.y);
    float reach = max(uReach, 0.02);
    float lit = exp(-dot(p, p) / (reach * reach));
    // Out of the flash's reach the scene keeps its own light, which looks the gel's opposite
    // colour next to it: red against teal, blue against amber.
    vec3 opposite = 1.0 - uGel;
    opposite /= max(opposite.r, max(opposite.g, opposite.b)) + 0.001;
    vec3 ambient = mix(vec3(1.0), opposite, 0.35);
    ambient *= uAmbient / max(luma(ambient), 0.05);
    vec3 light = ambient + uGel * uFlash * lit * 1.7;
    vec3 c = src * light;
    // Shiny things up close throw the gel's colour straight back.
    c += uGel * uFlash * lit * 0.18 * smoothstep(0.55, 1.0, luma(src));
    // Film's shoulder: the brightest light rolls off instead of clipping.
    c = (1.0 - exp(-c * 1.6)) / (1.0 - exp(-1.6));
    c = clamp((c - 0.5) * uContrast + 0.5, 0.0, 1.0);
    c *= vignette(vUv, uVignette);

    float gray = luma(c);
    vec2 g = gl_FragCoord.xy / max(uGrainSize * uScale, 0.5);
    float grain = (vnoise2(g, uFrame) - 0.5) * 0.7 + (vnoise2(g * 2.3, uFrame + 7u) - 0.5) * 0.3;
    c += grain * uGrain * (0.55 + 0.7 * (1.0 - gray));
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
