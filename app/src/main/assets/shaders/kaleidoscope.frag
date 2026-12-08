// Kaleidoscope: one slice of the picture, mirrored round and round the middle. Turning the
// tube changes which way the slice looks into the picture; each reflection loses a little
// light and the mirrors' joins show faintly. The tube's round end frames it all.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uTime;
uniform float uSegments;     // mirrored slices
uniform float uZoom;
uniform float uAngle;
uniform float uSpin;         // turns a second
uniform float uTube;
uniform float uSaturation;
uniform float uSeams;

in vec2 vUv;
out vec4 fragColor;

vec2 mirrored(vec2 uv) {
    uv = abs(uv);
    return 1.0 - abs(1.0 - mod(uv, 2.0));
}

void main() {
    float aspect = uSrcSize.x / uSrcSize.y;
    float side = min(aspect, 1.0);
    vec2 toUv = side / vec2(aspect, 1.0);
    vec2 p = (vUv - 0.5) / toUv;
    float r = length(p);
    float slice = 6.2831853 / uSegments;
    float a = atan(p.y, p.x) + 3.14159265;
    float index = floor(a / slice);
    float f = a - index * slice;
    // Every other slice is a mirror image of its neighbours.
    float odd = mod(index, 2.0);
    if (odd > 0.5) f = slice - f;
    float look = uAngle + uTime * uSpin * 6.2831853 + 1.5707963 - slice * 0.5;
    vec2 q = r / uZoom * vec2(cos(look + f), sin(look + f));
    vec3 c = texture(uSrc, mirrored(q * toUv + 0.5)).rgb;

    c = mix(vec3(luma(c)), c, uSaturation);
    // Reflections lose light: the further round from the first slice, the darker.
    float bounces = min(index, uSegments - index);
    c *= mix(1.0, pow(0.95, bounces), uSeams);
    // The mirrors' joins.
    float px = 1.0 / min(uSrcSize.x, uSrcSize.y);
    float join = r * min(f, slice - f);
    c = mix(c, c * 0.7 + 0.12, uSeams * 0.6 * (1.0 - smoothstep(0.0, 1.6 * px, join)) * smoothstep(0.0, 0.02, r));

    if (uTube > 0.5) {
        // The tube's round end: dark at its inside edge, black outside.
        c *= 1.0 - 0.55 * smoothstep(0.36, 0.5, r);
        c += vec3(0.08) * exp(-pow((r - 0.47) / 0.015, 2.0));
        c *= 1.0 - smoothstep(0.5 - px, 0.5 + px, r);
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
