// Star filter, second step (half size): every light's rays, added up along each line through
// it. The rays fade as they go and, with a diffraction filter, split into rainbow colours.
uniform sampler2D uPoints;
uniform vec2 uSrcSize;       // working size
uniform uint uFrame;
uniform float uLines;        // lines through each light: half its rays
uniform float uLength;       // in short sides
uniform float uAngle;
uniform float uRainbow;

in vec2 vUv;
out vec4 fragColor;

vec3 spectrum(float t) {
    return clamp(abs(fract(t + vec3(0.0, 0.6667, 0.3333)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

void main() {
    vec2 toUv = min(uSrcSize.x, uSrcSize.y) / uSrcSize;
    const int STEPS = 24;
    // Every pixel starts its steps a little further on, so they never line up into dots.
    float jitter = hash3(uint(gl_FragCoord.x), uint(gl_FragCoord.y), uFrame);
    vec3 acc = vec3(0.0);
    for (int l = 0; l < 4; l++) {
        if (float(l) >= uLines) break;
        float a = uAngle + float(l) * 3.14159265 / uLines;
        vec2 dir = vec2(cos(a), sin(a)) * toUv * uLength;
        vec3 sum = vec3(0.0);
        float lit = 0.0;
        for (int i = 0; i < STEPS; i++) {
            float t = (float(i) + jitter) / float(STEPS);
            float w = (1.0 - t) * (1.0 - t);
            vec3 tint = mix(vec3(1.0), spectrum(0.05 + t * 1.6) * 1.6, uRainbow * smoothstep(0.04, 0.25, t));
            vec3 ahead = texture(uPoints, vUv + dir * t).rgb;
            vec3 behind = texture(uPoints, vUv - dir * t).rgb;
            sum += (ahead + behind) * w * tint;
            lit += luma(ahead + behind);
        }
        // The sun sends rays only a little brighter than a lamp's: in a photo both are just
        // white, though one is far brighter.
        acc += sum / max(1.0, pow(lit, 0.45));
    }
    fragColor = vec4(acc * (1.0 / float(STEPS)) * (4.0 + uLength * 50.0), 1.0);
}
