// Wet plate collodion, the 1850s. The plate only sees blue light, so skies burn out white
// and reds and skin go dark; a long exposure through a brass portrait lens is sharp in the
// middle and swirls round the edges. The picture lies in the plate's own tones, inside edges
// where the collodion was poured by hand, with dust caught in it. A daguerreotype tarnishes
// from its edges in blue and gold.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uScale;        // short side of the frame / 1600
uniform float uSeed;
uniform float uExposure;     // in stops
uniform float uContrast;
uniform vec3 uShadow;
uniform vec3 uMid;
uniform vec3 uHighlight;
uniform float uEdge;
uniform float uSwirl;
uniform float uDust;
uniform float uTarnish;

in vec2 vUv;
out vec4 fragColor;

// Blue-sensitive (orthochromatic) brightness.
float plateSees(vec3 c) {
    return dot(c, vec3(0.06, 0.3, 0.64));
}

void main() {
    vec2 px = 1.0 / uSrcSize;
    float aspect = uSrcSize.x / uSrcSize.y;
    vec2 centred = (vUv - 0.5) * vec2(aspect, 1.0);
    float r = length(centred) / (0.5 * length(vec2(aspect, 1.0)));
    uint seed = uint(uSeed * 65535.0);

    // The portrait lens: sharp in the middle, swirling round it towards the edges.
    float v = plateSees(texture(uSrc, vUv).rgb);
    float swirl = uSwirl * pow(smoothstep(0.3, 1.0, r), 1.5);
    if (swirl > 0.01) {
        vec2 tangent = normalize(vec2(-centred.y, centred.x) + 1e-5) / vec2(aspect, 1.0);
        float sum = v;
        for (int i = 1; i <= 3; i++) {
            float o = float(i) * swirl * 0.006;
            sum += plateSees(texture(uSrc, vUv + tangent * o).rgb) + plateSees(texture(uSrc, vUv - tangent * o).rgb);
        }
        v = sum / 7.0;
    }

    // Exposure and the collodion's curve: dense highlights, quick shadows.
    v = clamp(v * exp2(uExposure) * 1.15, 0.0, 1.4);
    v = 1.0 - exp(-v * 2.2);
    v = clamp((v - 0.5) * uContrast + 0.5, 0.0, 1.0);
    vec3 c = v < 0.5 ? mix(uShadow, uMid, v * 2.0) : mix(uMid, uHighlight, (v - 0.5) * 2.0);

    // Dust and specks: dark where dust lay, light where the coating was scratched off.
    vec2 cellSize = vec2(14.0 * uScale + 4.0);
    vec2 cell = floor(gl_FragCoord.xy / cellSize);
    uint cx = uint(int(cell.x));
    uint cy = uint(int(cell.y));
    if (hash3(cx, cy, seed) < uDust * 0.12) {
        vec2 at = (cell + vec2(hash3(cx, cy, seed + 1u), hash3(cx, cy, seed + 2u))) * cellSize;
        float size = (0.6 + 1.8 * hash3(cx, cy, seed + 3u)) * (uScale * 1.5 + 0.6);
        float speck = 1.0 - smoothstep(size * 0.6, size, length(gl_FragCoord.xy - at));
        vec3 mark = hash3(cx, cy, seed + 4u) < 0.6 ? uShadow : uHighlight * 1.05;
        c = mix(c, mark, speck * 0.85);
    }

    // The poured edges: uneven, streaked where the collodion flowed, darkest in the corners
    // where the plate holder gripped it.
    vec2 q = vUv * uSrcSize / min(uSrcSize.x, uSrcSize.y);
    vec2 far = uSrcSize / min(uSrcSize.x, uSrcSize.y) - q;
    float d = min(min(q.x, q.y), min(far.x, far.y));
    // Along the nearest edge.
    float along = min(q.x, far.x) < min(q.y, far.y) ? q.y : q.x;
    float wobble = (vnoise(along * 18.0, seed) - 0.5) * 0.035 + (vnoise(along * 70.0, seed + 5u) - 0.5) * 0.012;
    float width = 0.02 + 0.05 * uEdge;
    float coated = smoothstep(0.0, width, d + wobble * uEdge);
    float streak = vnoise2(vec2(along * 55.0, d * 6.0), seed + 9u);
    vec3 bare = uShadow * (0.6 + 0.8 * streak);
    vec2 corner = min(q, far);
    float clip = 1.0 - smoothstep(0.0, 0.09 * uEdge + 0.001, length(corner) - 0.02);
    c = mix(bare, c, coated * (1.0 - clip * 0.8));
    // A thin, brighter rim where the coating thins out before it ends.
    c += (uHighlight - c) * 0.18 * uEdge * exp(-pow((d + wobble * uEdge - width * 0.9) / (width * 0.25), 2.0));

    // A daguerreotype's tarnish, creeping in from the edges in blue, magenta and gold.
    if (uTarnish > 0.0) {
        float t = 1.0 - smoothstep(0.0, 0.2, d + wobble * 0.5);
        vec3 tarnish = mix(vec3(0.25, 0.35, 0.75), vec3(0.75, 0.3, 0.55), smoothstep(0.2, 0.6, t));
        tarnish = mix(tarnish, vec3(0.85, 0.65, 0.3), smoothstep(0.6, 0.95, t));
        c = mix(c, c * 0.5 + tarnish * 0.5, t * uTarnish);
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
