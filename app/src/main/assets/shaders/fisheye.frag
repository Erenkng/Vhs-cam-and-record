// Circular fisheye: equal angles go to equal distances from the middle, so the middle bulges
// and the edge squeezes a wide view into a round picture on black (or, full frame, into the
// corners). Colours part towards the edge, the lens softens there and the light falls off.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uCircle;       // 1 a round picture on black, 0 the whole frame
uniform float uBulge;
uniform float uFringe;
uniform float uSoftness;
uniform float uVignette;

in vec2 vUv;
out vec4 fragColor;

// Past the frame's edge the picture continues mirrored, so the rim never smears.
vec2 mirrored(vec2 uv) {
    uv = abs(uv);
    return 1.0 - abs(1.0 - uv);
}

void main() {
    float aspect = uSrcSize.x / uSrcSize.y;
    float side = min(aspect, 1.0);
    // Positions in units of the frame's short side, centred.
    vec2 toUv = side / vec2(aspect, 1.0);
    vec2 p = (vUv - 0.5) / toUv;
    float halfDiagonal = 0.5 * length(1.0 / toUv);
    // The round picture fits the short side and sees a little past it; full frame reaches
    // the corners.
    float edge = mix(halfDiagonal, 0.5, uCircle);
    float reach = mix(halfDiagonal, 0.6, uCircle);
    float r = length(p);
    float rho = r / edge;
    float rim = 1.5 / (min(uSrcSize.x, uSrcSize.y) * edge);
    if (uCircle > 0.5 && rho > 1.0 + rim) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    float t = min(rho, 1.0);
    float theta = max(1.45 * (1.0 - exp(-1.6 * uBulge)), 0.001);
    float bend = tan(t * theta) / tan(theta);
    vec2 dir = r > 1e-5 ? p / r : vec2(0.0);
    vec2 q = dir * reach * bend;

    // Lateral colour: red lands a little further out than blue.
    float split = 0.02 * uFringe * t * t;
    vec3 c = vec3(
        texture(uSrc, mirrored(q * (1.0 + split) * toUv + 0.5)).r,
        texture(uSrc, mirrored(q * toUv + 0.5)).g,
        texture(uSrc, mirrored(q * (1.0 - split) * toUv + 0.5)).b
    );
    float soft = uSoftness * t * t * t;
    if (soft > 0.01) {
        vec2 px = 1.0 / uSrcSize;
        vec2 uv = mirrored(q * toUv + 0.5);
        vec3 blur = vec3(0.0);
        for (int i = 0; i < 4; i++) {
            float a = float(i) * 1.5707963 + 0.785;
            blur += texture(uSrc, mirrored(uv + vec2(cos(a), sin(a)) * px * (1.0 + 4.0 * soft))).rgb;
        }
        c = mix(c, blur * 0.25, min(soft * 1.5, 1.0));
    }

    c *= 1.0 - uVignette * 0.9 * pow(smoothstep(0.35, 1.0, t), 1.6);
    if (uCircle > 0.5) {
        // The lens's own rim: a faint purple ring, then black.
        c += vec3(0.35, 0.2, 0.6) * 0.12 * uFringe * exp(-pow((rho - 0.99) / 0.012, 2.0));
        c *= 1.0 - smoothstep(1.0 - rim, 1.0 + rim, rho);
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
