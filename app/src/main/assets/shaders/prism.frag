// Multi-image prism filter: the faces of the glass each throw a copy of the picture around
// the middle one (three in a row or a ring of five), or one face mirrors the other half of
// the picture across. The copies are fainter and their edges split into rainbow colours;
// the mirror's edge throws a rainbow of its own.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uShape;        // 0 three in a row, 1 a ring of five, 2 a mirrored half
uniform float uSpread;       // in short sides
uniform float uCopies;
uniform float uDispersion;
uniform float uAngle;
uniform float uContrast;

in vec2 vUv;
out vec4 fragColor;

vec3 spectrum(float t) {
    return clamp(abs(fract(t + vec3(0.0, 0.6667, 0.3333)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

// How much of a copy lands here: none past the frame's edge.
float inside(vec2 uv) {
    vec2 e = smoothstep(vec2(-0.01), vec2(0.03), uv) * smoothstep(vec2(-0.01), vec2(0.03), 1.0 - uv);
    return e.x * e.y;
}

// The picture moved by [offset] (in uv), its colours bent apart along the way.
vec4 copyOf(vec2 uv, vec2 offset) {
    vec2 bend = offset * uDispersion * 0.16;
    vec2 g = uv - offset;
    vec3 c = vec3(
        texture(uSrc, g - bend).r,
        texture(uSrc, g).g,
        texture(uSrc, g + bend).b
    );
    return vec4(c, inside(g));
}

void main() {
    // Offsets are in short sides, so upright and sideways shots look alike.
    vec2 toUv = min(uSrcSize.x, uSrcSize.y) / uSrcSize;
    vec2 dir = vec2(cos(uAngle), sin(uAngle));
    vec3 c = texture(uSrc, vUv).rgb;

    if (uShape < 1.5) {
        vec3 sum = c;
        float weight = 1.0;
        int count = uShape < 0.5 ? 2 : 5;
        for (int i = 0; i < 5; i++) {
            if (i >= count) break;
            float a = uShape < 0.5 ? float(i) * 3.14159265 : float(i) * 1.2566371;
            vec2 o = vec2(cos(uAngle + a), sin(uAngle + a)) * uSpread * toUv;
            vec4 copy = copyOf(vUv, o);
            sum += copy.rgb * copy.a * uCopies;
            weight += copy.a * uCopies;
        }
        c = sum / weight;
    } else {
        // One face mirrors the far side across a line through the middle.
        vec2 p = (vUv - 0.5) / toUv;
        float side = dot(p, dir);
        vec2 mirror = (p - 2.0 * side * dir) - dir * uSpread * 0.4;
        vec4 copy = copyOf(mirror * toUv + 0.5, vec2(0.0));
        vec2 split = dir * toUv * uDispersion * 0.012;
        copy.rgb = vec3(
            texture(uSrc, mirror * toUv + 0.5 - split).r,
            copy.g,
            texture(uSrc, mirror * toUv + 0.5 + split).b
        );
        float face = smoothstep(-0.02, 0.12, side) * copy.a;
        c = mix(c, copy.rgb, face * min(uCopies, 1.5) / (1.0 + min(uCopies, 1.5)) * 1.3);
        // The edge of the glass splits light into a rainbow band.
        float band = exp(-pow((side - 0.03) / 0.05, 2.0));
        c += spectrum(0.15 + side * 4.0) * band * uDispersion * 0.28;
    }

    c = clamp((c - 0.5) * uContrast + 0.5, 0.0, 1.0);
    fragColor = vec4(c, 1.0);
}
