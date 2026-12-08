// Red and cyan 3D: the picture is seen from two eyes a little apart. With only one picture
// the depth is a guess: lower in the frame is nearer (the ground) and the middle comes
// forward a little (where the subject usually is). Near things come out of the picture and
// far ones go in. The red lens sees one eye's picture and the cyan one the other's; with
// halftone on, it is printed in two inks on newsprint, like a 1950s 3D comic.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uScale;        // short side of the frame / 1200
uniform float uGlasses;      // 0 red and cyan, 1 red and blue, 2 green and magenta
uniform float uDepth;        // in short sides
uniform float uPop;
uniform float uSaturation;
uniform float uHalftone;
uniform float uContrast;

in vec2 vUv;
out vec4 fragColor;

float nearness(vec2 uv, vec2 unit) {
    vec2 c = (uv - vec2(0.5, 0.45)) * unit;
    return clamp(0.6 * (1.0 - uv.y) + 0.5 * exp(-dot(c, c) * 6.0) - 0.1, 0.0, 1.0);
}

// A halftone screen at [angle]: whether [ink] (0..1) covers this pixel.
float dots(float ink, float angle, float cell) {
    vec2 p = gl_FragCoord.xy / cell;
    vec2 q = vec2(cos(angle) * p.x - sin(angle) * p.y, sin(angle) * p.x + cos(angle) * p.y);
    vec2 d = fract(q) - 0.5;
    float radius = sqrt(clamp(ink, 0.0, 1.0)) * 0.62;
    return 1.0 - smoothstep(radius - 0.08, radius + 0.08, length(d));
}

void main() {
    // Short sides, so upright and sideways shots look alike.
    vec2 unit = uSrcSize / min(uSrcSize.x, uSrcSize.y);
    float z = nearness(vUv, unit);
    // Positive: behind the picture's surface, negative: in front of it.
    float parallax = uDepth * mix(0.5, 1.0 - 2.0 * z, uPop);
    vec2 shift = vec2(parallax * 0.5 / unit.x, 0.0);
    vec3 left = texture(uSrc, vUv + shift).rgb;
    vec3 right = texture(uSrc, vUv - shift).rgb;
    left = mix(vec3(luma(left)), left, uSaturation);
    right = mix(vec3(luma(right)), right, uSaturation);

    vec3 c;
    if (uGlasses < 0.5) {
        c = vec3(left.r, right.g, right.b);
    } else if (uGlasses < 1.5) {
        c = vec3(mix(luma(left), left.r, uSaturation), 0.0, mix(luma(right), right.b, uSaturation));
    } else {
        c = vec3(right.r, left.g, right.b);
    }
    c = clamp((c - 0.5) * uContrast + 0.5, 0.0, 1.0);

    if (uHalftone > 0.5) {
        // Two inks on cream newsprint, each with its own screen angle.
        float cell = max(5.0 * uScale * 1.6, 3.0);
        vec3 paper = vec3(0.96, 0.93, 0.84);
        vec3 ink = 1.0 - c;
        vec3 printed = vec3(
            dots(ink.r, 0.2618, cell),
            dots(ink.g, 1.309, cell),
            dots(ink.b, 1.309, cell)
        );
        c = paper * (1.0 - printed * 0.92);
    }
    fragColor = vec4(c, 1.0);
}
