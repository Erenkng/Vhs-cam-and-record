// Thermal imaging camera: what is warm glows. Heat is guessed from the picture: skin and
// sunlit things are warm, the sky and leaves are cold. The sensor sees it blurred and grainy,
// in false colour, and the camera traces the visible picture's edges over the heat. The
// crosshair and the colour scale are drawn crisp on top (OSD overlay).
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform uint uFrame;
uniform vec3 uPalette[5];    // coldest first
uniform float uBodyHeat;
uniform float uContrast;
uniform float uEdge;
uniform float uNoise;

in vec2 vUv;
out vec4 fragColor;

float warmth(vec3 c) {
    float l = luma(c);
    // Skin: reddish, between brown and pink (YCbCr).
    float cb = 0.5 - 0.168736 * c.r - 0.331264 * c.g + 0.5 * c.b;
    float cr = 0.5 + 0.5 * c.r - 0.418688 * c.g - 0.081312 * c.b;
    float skin = smoothstep(0.52, 0.56, cr) * (1.0 - smoothstep(0.66, 0.7, cr)) *
        smoothstep(0.27, 0.31, cb) * (1.0 - smoothstep(0.49, 0.53, cb)) * smoothstep(0.12, 0.3, l);
    // A clear sky is the coldest thing a heat camera sees; leaves are cooled by the air, and
    // lamps and the sun burn white.
    float sky = clamp((c.b - max(c.r, c.g)) * 4.0, 0.0, 1.0) * smoothstep(0.35, 0.6, l);
    float leaves = clamp((c.g - max(c.r, c.b)) * 2.0, 0.0, 1.0);
    float glare = smoothstep(0.86, 1.0, l);
    return 0.2 + 0.45 * l + 0.2 * glare - 0.5 * sky - 0.18 * leaves + 0.55 * uBodyHeat * skin;
}

vec3 palette(float t) {
    float s = clamp(t, 0.0, 1.0) * 4.0;
    vec3 c = mix(uPalette[0], uPalette[1], clamp(s, 0.0, 1.0));
    c = mix(c, uPalette[2], clamp(s - 1.0, 0.0, 1.0));
    c = mix(c, uPalette[3], clamp(s - 2.0, 0.0, 1.0));
    return mix(c, uPalette[4], clamp(s - 3.0, 0.0, 1.0));
}

void main() {
    vec2 px = 1.0 / uSrcSize;
    // The germanium lens and the small sensor blur the heat.
    float heat = 0.0;
    float lumas[9];
    int k = 0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec3 s = texture(uSrc, vUv + vec2(float(x), float(y)) * px * 1.5).rgb;
            float w = (x == 0 && y == 0) ? 4.0 : ((x == 0 || y == 0) ? 2.0 : 1.0);
            heat += warmth(s) * w;
            lumas[k] = luma(s);
            k++;
        }
    }
    heat /= 16.0;
    heat = (heat - 0.45) * uContrast + 0.45;

    uint ux = uint(int(gl_FragCoord.x));
    uint uy = uint(int(gl_FragCoord.y));
    // Grain that changes every frame, and the sensor's columns, each a little off.
    heat += (hash3(ux, uy, uFrame) - 0.5) * uNoise + (hash2(ux, 77u) - 0.5) * uNoise * 0.6;
    vec3 c = palette(heat);

    // The visible camera's edges, traced over the heat.
    float gx = lumas[2] + 2.0 * lumas[5] + lumas[8] - lumas[0] - 2.0 * lumas[3] - lumas[6];
    float gy = lumas[6] + 2.0 * lumas[7] + lumas[8] - lumas[0] - 2.0 * lumas[1] - lumas[2];
    float edge = smoothstep(0.08, 0.5, length(vec2(gx, gy)));
    c = mix(c, vec3(1.0) - 0.15 * c, edge * uEdge * 0.7);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
