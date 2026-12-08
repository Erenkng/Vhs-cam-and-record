// Medium-format toy camera: a square negative from a plastic body that lets light in at the
// back, one plastic lens that is sharp only in the middle and darkens the corners round, and
// film printed punchy (or cross-processed, or black and white), inside the negative's rough
// black edge.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uScale;        // short side of the frame / 1600
uniform uint uFrame;
uniform float uSeed;         // where light got in, per shot
uniform float uSaturation;
uniform float uContrast;
uniform vec3 uShadowTint;
uniform vec3 uHighlightTint;
uniform float uCross;
uniform float uLeak;
uniform float uVignette;
uniform float uSoftness;
uniform float uBorder;
uniform float uGrain;
uniform float uGrainSize;

in vec2 vUv;
out vec4 fragColor;

// Light from a gap in the back: a red-orange glow from one edge, in a soft band.
vec3 lightLeak(vec2 uv, float seed) {
    float side = floor(fract(seed * 7.13) * 4.0);
    float along = side < 1.0 ? uv.x : (side < 2.0 ? 1.0 - uv.x : (side < 3.0 ? uv.y : 1.0 - uv.y));
    float across = side < 2.0 ? uv.y : uv.x;
    float band = exp(-pow((across - mix(0.25, 0.75, fract(seed * 3.31))) / mix(0.18, 0.4, fract(seed * 5.77)), 2.0));
    float wobble = 0.06 * sin(across * 9.0 + seed * 20.0);
    float a = exp(-(along + wobble) * 4.5) * mix(0.55, 1.0, band);
    vec3 red = vec3(1.0, 0.22, 0.05);
    vec3 amber = vec3(1.0, 0.55, 0.12);
    return mix(red, amber, smoothstep(0.0, 0.5, a) * fract(seed * 11.3)) * a;
}

void main() {
    vec2 px = 1.0 / uSrcSize;
    float aspect = uSrcSize.x / uSrcSize.y;
    vec2 centred = vUv - 0.5;
    float r = length(centred * vec2(aspect, 1.0) / min(aspect, 1.0)) * 1.414;

    vec3 c = texture(uSrc, vUv).rgb;
    float soft = smoothstep(0.2, 1.0, r) * uSoftness;
    if (soft > 0.01) {
        vec3 blur = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.7853982 + 0.2;
            blur += texture(uSrc, vUv + vec2(cos(a), sin(a)) * px * uScale * (2.0 + 9.0 * soft)).rgb;
        }
        c = mix(c, blur / 8.0, min(soft * 1.2, 1.0));
    }

    // The print: an S-curve, then cross-processing's yellow-green lights and hard blue shadows.
    c = clamp((c - 0.5) * uContrast + 0.5, 0.0, 1.0);
    vec3 crossed = vec3(
        smoothstep(0.05, 0.95, c.r),
        smoothstep(0.0, 0.85, c.g),
        0.12 + 0.7 * c.b
    );
    c = mix(c, crossed, uCross);
    float gray = luma(c);
    c = mix(vec3(gray), c, uSaturation);
    c *= mix(uShadowTint, uHighlightTint, smoothstep(0.15, 0.8, gray));

    // The single lens's round fall-off, deep in the corners.
    c *= 1.0 - uVignette * pow(smoothstep(0.3, 1.2, r), 1.4);

    vec3 leak = lightLeak(vUv, uSeed) * uLeak * 1.6;
    c = 1.0 - (1.0 - clamp(c, 0.0, 1.0)) * (1.0 - clamp(leak, 0.0, 1.0));

    vec2 g = gl_FragCoord.xy / max(uGrainSize * uScale, 0.5);
    float grain = (vnoise2(g, uFrame) - 0.5) * 0.7 + (vnoise2(g * 2.3, uFrame + 7u) - 0.5) * 0.3;
    c += grain * uGrain * (0.55 + 0.6 * (1.0 - gray));

    // The negative's black edge: a rough line where the film gate stopped the light.
    if (uBorder > 0.0) {
        vec2 q = vUv * uSrcSize / min(uSrcSize.x, uSrcSize.y);
        vec2 far = uSrcSize / min(uSrcSize.x, uSrcSize.y) - q;
        float along = q.x + q.y;
        float rough = (vnoise(along * 90.0, uint(uSeed * 1000.0)) - 0.5) * 0.006 +
            (vnoise(along * 23.0, uint(uSeed * 1000.0) + 3u) - 0.5) * 0.008;
        float d = min(min(q.x, q.y), min(far.x, far.y)) + rough;
        float edge = 0.034 * uBorder;
        float inside = smoothstep(edge, edge + 0.004, d);
        c *= inside;
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
