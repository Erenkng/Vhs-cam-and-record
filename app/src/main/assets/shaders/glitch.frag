// Broken digital video: bands of lines torn sideways, the colours split apart, 16 px blocks
// left over from another moment or smeared into one colour, and the colours losing bits.
// The pattern breaks anew several times a second when filming.
uniform sampler2D uSrc;
uniform vec2 uSrcSize;
uniform float uScale;        // short side of the frame / 720
uniform uint uFrame;
uniform float uTime;
uniform float uSplit;        // in frame widths
uniform float uTearing;
uniform float uBlocks;
uniform float uCrush;
uniform float uRate;         // new patterns a second
uniform float uNoise;

in vec2 vUv;
out vec4 fragColor;

void main() {
    uint slot = uint(int(floor(uTime * uRate)));
    vec2 uv = vUv;

    // Torn bands: a few stretches of lines pushed sideways, a few single lines jumping.
    float bands = 10.0 + floor(hash2(slot, 1u) * 22.0);
    uint band = uint(int(floor(uv.y * bands)));
    float torn = step(1.0 - 0.45 * min(uTearing, 1.6), hash2(band, slot));
    uv.x += torn * (hash3(band, slot, 2u) - 0.5) * 0.3 * uTearing;
    uint line = uint(int(floor(uv.y * uSrcSize.y / max(uScale, 0.25) * 0.5)));
    uv.x += step(0.985, hash2(line, slot + 11u)) * (hash3(line, slot, 3u) - 0.5) * 0.08 * uTearing;

    // Lost data: from somewhere along a row of 16 px blocks on, the picture comes from the
    // wrong place, some blocks only their own colour, some with their
    // chroma gone green or magenta. A few single blocks jump on their own.
    vec2 blockSize = vec2(16.0 * uScale) / uSrcSize;
    vec2 block = floor(uv / blockSize);
    uint bx = uint(int(block.x));
    uint by = uint(int(block.y));
    float columns = 1.0 / blockSize.x;
    // Once lost, the rest of that row and the next two stay broken.
    uint group = by / 3u;
    float lost = step(1.0 - 0.4 * min(uBlocks, 1.0), hash2(group, slot + 21u)) * step(0.01, uBlocks);
    bool broken = lost > 0.5 && (by > group * 3u || block.x >= floor(hash3(group, slot, 22u) * columns));
    float which = hash3(bx, by, slot);
    if (broken) {
        uv += (vec2(hash3(group, slot, 5u), hash3(group, slot, 6u)) - vec2(0.5, 0.3)) * vec2(0.3, 0.12);
    } else if (which < uBlocks * 0.05) {
        uv += (vec2(hash3(bx, by, slot + 5u), hash3(bx, by, slot + 6u)) - 0.5) * blockSize * 10.0;
    }

    float split = uSplit * (1.0 + 2.5 * torn);
    vec3 c = vec3(
        texture(uSrc, uv + vec2(split, 0.0)).r,
        texture(uSrc, uv).g,
        texture(uSrc, uv - vec2(split, 0.0)).b
    );
    if (broken) {
        if (which < 0.3) {
            c = texture(uSrc, (floor(uv / blockSize) + 0.5) * blockSize).rgb;
        } else if (which > 0.84) {
            float y = luma(c);
            c = which > 0.92 ? y * vec3(0.4, 1.3, 0.5) : y * vec3(1.3, 0.35, 1.2);
        }
    }

    // Lost bits: fewer levels per colour, with the steps dithered.
    float levels = exp2(mix(7.0, 2.0, clamp(uCrush, 0.0, 1.0)));
    uint ux = uint(int(gl_FragCoord.x));
    uint uy = uint(int(gl_FragCoord.y));
    float dither = hash3(ux, uy, slot + 13u) - 0.5;
    c = floor(c * levels + 0.5 + dither * 0.6) / levels;

    c += (hash3(ux, uy, uFrame) - 0.5) * uNoise;
    // A bright scan line now and then.
    c += vec3(0.25) * step(0.996, hash2(uint(int(gl_FragCoord.y / max(uScale, 0.25))), slot + 17u)) * min(uTearing, 1.0);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
