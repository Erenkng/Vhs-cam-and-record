// Mirrors the defaults in core/src/main/kotlin/.../look (VhsPresets, PhotoLookPresets) so the
// lab renders what the app renders. Keep the two in sync when tuning.

export const VHS = {
  SP: {
    lumaBlur: 1.1, sharpen: 0.55, chromaBlur: 5.0, chromaShift: 2.0,
    chromaNoise: 0.035, lumaNoise: 0.035, jitter: 0.5, tracking: 0.12,
    headSwitch: 0.8, dropouts: 0.25, saturation: 0.92, contrast: 0.92,
    blackLift: 0.045, tint: [1.0, 0.985, 0.97], vignette: 0.25, scanlines: 0.10,
  },
  LP: {
    lumaBlur: 1.45, sharpen: 0.65, chromaBlur: 6.5, chromaShift: 2.8,
    chromaNoise: 0.06, lumaNoise: 0.06, jitter: 0.85, tracking: 0.25,
    headSwitch: 1.0, dropouts: 0.5, saturation: 0.86, contrast: 0.9,
    blackLift: 0.06, tint: [1.0, 0.98, 0.95], vignette: 0.28, scanlines: 0.12,
  },
  EP: {
    lumaBlur: 1.9, sharpen: 0.75, chromaBlur: 8.5, chromaShift: 3.8,
    chromaNoise: 0.09, lumaNoise: 0.09, jitter: 1.3, tracking: 0.45,
    headSwitch: 1.2, dropouts: 0.9, saturation: 0.8, contrast: 0.88,
    blackLift: 0.075, tint: [1.0, 0.975, 0.93], vignette: 0.3, scanlines: 0.14,
  },
};

export const CCD = {
  saturation: 1.22, contrast: 1.1, highlightKnee: 0.82, fringe: 1.6, sharpen: 0.7,
  noise: 0.05, tint: [0.97, 1.0, 1.06], vignette: 0.12, jpegQuality: 42,
};

export const FILM = {
  saturation: 0.92, contrast: 0.96, fade: 0.07, warm: [1.06, 1.0, 0.88], grain: 0.085,
  grainSize: 1.6, halation: 0.38, lightLeak: 0.55, vignette: 0.38, cornerSoftness: 0.5,
};

export const POLAROID = {
  saturation: 0.74, contrast: 0.84, fade: 0.12, tint: [1.02, 1.03, 0.94], softness: 1.4,
  bloom: 0.25, chemistry: 0.4, vignette: 0.32,
};

// 8-bit handheld camera: Game Boy LCD greens, darkest to lightest.
export const GAMEBOY = {
  contrast: 1.35, brightness: 0.02, edge: 0.55, dither: 1.0,
  shades: [[0.059, 0.220, 0.059], [0.188, 0.384, 0.188], [0.545, 0.675, 0.059], [0.608, 0.737, 0.059]],
};

export const WEBCAM = {
  exposure: 1.3, contrast: 1.2, saturation: 0.6, tint: [0.88, 1.02, 1.16], noise: 0.11,
  blockiness: 0.95, vignette: 0.4,
};

export const CCTV = {
  contrast: 1.45, noise: 0.1, barrel: 0.22, hum: 0.12, tint: [0.92, 1.0, 0.94], vignette: 0.5,
  scanlines: 0.18,
};

export const SUPER8 = {
  saturation: 1.18, contrast: 1.14, tint: [1.07, 0.99, 0.86], fade: 0.35, grain: 0.11, grainSize: 1.7,
  flicker: 0.6, weave: 0.6, dust: 0.6, scratches: 0.5, softness: 0.8, vignette: 0.5, gate: 1.0,
};

export const DISPOSABLE = {
  flash: 0.6, saturation: 1.3, contrast: 1.1, shadowTint: [0.9, 1.03, 1.0], highlightTint: [1.06, 1.0, 0.9],
  grain: 0.1, grainSize: 1.8, softness: 0.7, fringe: 1.2, vignette: 0.5,
};

// Colour film stocks for filmstock.frag (mirrors FilmStocks in core). Matrices are row-major.
export const FILM_STOCKS = {
  GOLD: {
    exposure: 0.1, contrast: 1.12, fade: 0.02, matrix: [1.06, 0.02, -0.02, 0.02, 1, -0.02, -0.04, 0, 0.86],
    saturation: 1.18, shadowTint: [1, 0.97, 0.92], highlightTint: [1.06, 1, 0.86],
    halation: 0.3, halationTint: [1, 0.35, 0.12], grain: 0.07, grainSize: 1.7, redGrain: 0.55, vignette: 0.22,
  },
  PORTRAIT: {
    exposure: 0.15, contrast: 0.9, fade: 0.03, matrix: [1.03, 0, -0.01, 0.02, 0.97, 0.02, 0, 0.04, 0.95],
    saturation: 0.92, shadowTint: [0.97, 1, 1.03], highlightTint: [1.04, 1, 0.95],
    halation: 0.15, halationTint: [1, 0.3, 0.1], grain: 0.045, grainSize: 1.4, redGrain: 0.35, vignette: 0.12,
  },
  CINE: {
    exposure: 0, contrast: 1.08, fade: 0.025, matrix: [0.92, 0.04, 0, 0, 1, 0.02, 0.02, 0.06, 1.1],
    saturation: 1.05, shadowTint: [0.88, 1, 1.06], highlightTint: [1.06, 1, 0.92],
    halation: 0.95, halationTint: [1, 0.18, 0.06], grain: 0.085, grainSize: 1.9, redGrain: 0.6, vignette: 0.25,
  },
  RED_GRAIN: {
    exposure: 0.05, contrast: 1.05, fade: 0.07, matrix: [1.08, 0.04, 0, 0.02, 0.97, 0, 0, 0.04, 0.86],
    saturation: 1.08, shadowTint: [1.08, 0.94, 0.92], highlightTint: [1.04, 0.99, 0.9],
    halation: 0.4, halationTint: [1, 0.3, 0.1], grain: 0.14, grainSize: 2, redGrain: 1, vignette: 0.3,
  },
  REDSCALE: {
    exposure: 0.15, contrast: 1.15, fade: 0.02, matrix: [0.85, 0.55, 0.25, 0.25, 0.45, 0.12, 0.05, 0.07, 0.04],
    saturation: 1, shadowTint: [1.05, 0.82, 0.75], highlightTint: [1, 0.97, 0.82],
    halation: 0.3, halationTint: [1, 0.3, 0.1], grain: 0.11, grainSize: 1.9, redGrain: 0.8, vignette: 0.35,
  },
};

// Late-90s MiniDV camcorder with a fisheye.
export const MINIDV = {
  fisheye: 0.6, hood: 0.6, comb: 1.2, sharpen: 0.6, saturation: 1.15, contrast: 1.1, noise: 0.03, vignette: 0.25,
};

// Infrared night mode of a camcorder.
export const NIGHTSHOT = { gain: 1.5, glow: 0.6, ghost: 0.35, noise: 0.14, spot: 0.5, scanlines: 0.15 };

// A picture on a curved CRT television.
export const CRT = {
  curvature: 0.6, mask: 0.6, scanlines: 0.5, flicker: 0.4, glow: 0.5, saturation: 1.1, glare: 0.35, vignette: 0.35,
};

// 2004 camera phone filming 3GP.
export const FLIP = {
  blockiness: 0.7, noise: 0.14, saturation: 0.85, contrast: 1.25, tint: [1.04, 1.02, 0.86], sharpen: 0.5,
};

// Thermal receipt printer camera.
export const THERMAL = { contrast: 1.35, brightness: 0.06, dither: 1.0, paper: 0.6, fade: 0.12 };

// Sony Mavica floppy-disk camera.
export const MAVICA = {
  saturation: 0.95, contrast: 1.2, highlightKnee: 0.74, smear: 0.6, sharpen: 0.5, noise: 0.035,
  tint: [0.96, 1.0, 1.06], jpegQuality: 55,
};

// More stocks for filmstock.frag. Silver 400 is black and white (saturation 0 at any strength).
Object.assign(FILM_STOCKS, {
  SILVER: {
    exposure: 0.05, contrast: 1.35, fade: 0, matrix: [1, 0, 0, 0, 1, 0, 0, 0, 0.6],
    saturation: 0, shadowTint: [1, 1, 1], highlightTint: [1, 1, 1],
    halation: 0, halationTint: [1, 0.3, 0.1], grain: 0.16, grainSize: 2.2, redGrain: 0, vignette: 0.7,
  },
  AEROCHROME: {
    exposure: 0.1, contrast: 1.12, fade: 0.02, matrix: [0.3, 1.1, -0.6, 1, 0, 0, 0, 0.6, 0.1],
    saturation: 1.15, shadowTint: [1, 0.96, 1.02], highlightTint: [1.02, 1, 0.96],
    halation: 0.5, halationTint: [1, 0.35, 0.5], grain: 0.07, grainSize: 1.8, redGrain: 0.3, vignette: 0.25,
  },
  CROSS: {
    exposure: 0.1, contrast: 1.35, fade: 0.03, matrix: [1.1, -0.05, -0.05, 0.05, 1.1, -0.05, -0.1, 0.1, 0.85],
    saturation: 1.35, shadowTint: [0.74, 1.16, 0.86], highlightTint: [1.14, 0.9, 1.12],
    halation: 1, halationTint: [1, 0.2, 0.8], grain: 0.08, grainSize: 1.9, redGrain: 0.4, vignette: 0.65,
    softness: 1.3,
  },
  SLIDE: {
    exposure: -0.15, contrast: 1.32, fade: 0, matrix: [1.04, -0.02, 0, -0.02, 1.03, 0, 0, -0.02, 1.06],
    saturation: 1.45, shadowTint: [0.97, 0.95, 1.04], highlightTint: [1.02, 1, 0.98],
    halation: 0.1, halationTint: [1, 0.3, 0.1], grain: 0.035, grainSize: 1.3, redGrain: 0.2, vignette: 0.18,
    mount: 1,
  },
});

// Medium-format toy camera (ToyParams.FILMS): colour, cross-processed, black and white.
export const TOY_FILMS = [
  { saturation: 1.25, contrast: 1.2, shadowTint: [0.92, 1, 1.06], highlightTint: [1.06, 1, 0.88], cross: 0, grain: 0.09, grainSize: 1.8 },
  { saturation: 1.35, contrast: 1.35, shadowTint: [0.84, 0.95, 1.16], highlightTint: [1.08, 1.06, 0.76], cross: 1, grain: 0.09, grainSize: 1.8 },
  { saturation: 0, contrast: 1.3, shadowTint: [1, 1, 1], highlightTint: [1.02, 1, 0.96], cross: 0, grain: 0.12, grainSize: 2 },
];
export const TOY = { ...TOY_FILMS[0], leak: 0.6, vignette: 0.6, softness: 0.8, border: 1 };

// 1850s wet plates (TintypeParams.PLATES): tintype, ambrotype, daguerreotype.
export const PLATES = [
  { shadow: [0.055, 0.048, 0.04], mid: [0.36, 0.32, 0.255], highlight: [0.8, 0.74, 0.6], tarnish: 0 },
  { shadow: [0.035, 0.035, 0.04], mid: [0.42, 0.41, 0.38], highlight: [0.9, 0.87, 0.79], tarnish: 0 },
  { shadow: [0.12, 0.13, 0.15], mid: [0.47, 0.49, 0.51], highlight: [0.86, 0.88, 0.9], tarnish: 0.6 },
];
export const TINTYPE = { ...PLATES[0], exposure: 0, contrast: 1.2, edge: 0.6, swirl: 0.6, dust: 0.5 };

// Thermal imaging camera (HeatParams.PALETTES): iron, rainbow, white hot, black hot.
export const HEAT_PALETTES = [
  [[0.02, 0, 0.07], [0.33, 0, 0.55], [0.85, 0.16, 0.26], [1, 0.6, 0], [1, 0.98, 0.82]],
  [[0.04, 0.02, 0.38], [0, 0.58, 0.92], [0.15, 0.84, 0.22], [1, 0.84, 0], [1, 0.12, 0.08]],
  [[0.03, 0.03, 0.03], [0.26, 0.26, 0.26], [0.5, 0.5, 0.5], [0.75, 0.75, 0.75], [1, 1, 1]],
  [[1, 1, 1], [0.75, 0.75, 0.75], [0.5, 0.5, 0.5], [0.26, 0.26, 0.26], [0.03, 0.03, 0.03]],
];
export const HEAT = { palette: HEAT_PALETTES[0], bodyHeat: 0.6, contrast: 1.25, edges: 0.45, noise: 0.05, hud: true };

// Broken digital video.
export const GLITCH = { split: 0.008, tearing: 0.5, blocks: 0.35, crush: 0.25, rate: 6, noise: 0.05 };

// Lens filters and effects (LensPresets).
export const FISHEYE = { circle: true, bulge: 1, fringe: 1, softness: 0.4, vignette: 0.45 };
export const STARBURST = {
  points: 6, length: 0.2, threshold: 0.82, angle: 0.26, rainbow: 0, strength: 1, glow: 0.45, diffusion: 0.3,
};
export const PRISM = { shape: 0, spread: 0.22, copies: 0.5, dispersion: 0.5, angle: 0, contrast: 1.08 };
export const KALEIDOSCOPE = { segments: 6, zoom: 1, angle: 0, tube: true, spin: 0, saturation: 1.15, seams: 0.5 };
export const ANAGLYPH = { glasses: 0, depth: 0.026, pop: 0.5, saturation: 0.5, halftone: 0, contrast: 1.06 };
// Red, pink, blue, green and yellow gels.
export const GELS = [[1, 0.18, 0.22], [1, 0.3, 0.78], [0.28, 0.5, 1], [0.35, 1, 0.45], [1, 0.85, 0.25]];
export const COLOR_FLASH = {
  gel: GELS[0], flash: 0.75, reach: 0.42, ambient: 0.42, contrast: 1.12, grain: 0.07, grainSize: 1.6, vignette: 0.35,
};
