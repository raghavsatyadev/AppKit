package io.github.raghavsatyadev.appkit.energy

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** One compiled runtime shader. Setting uniforms and drawing allocates nothing on Android. */
expect class EnergyShader {
  fun set(name: String, a: Float)

  fun set(name: String, a: Float, b: Float)

  fun set(name: String, a: Float, b: Float, c: Float)

  fun set(name: String, a: Float, b: Float, c: Float, d: Float)

  val brush: Brush
}

/** True when this platform supports AGSL/SkSL runtime shaders (Android 13+, Desktop JVM, iOS). */
expect fun supportsEnergyShaders(): Boolean

/** Null where the platform has no runtime shaders (Android 12 and older): draw gradients instead. */
@Composable expect fun rememberEnergyShader(source: String): EnergyShader?

fun EnergyShader.set(name: String, c: Color) = set(name, c.red, c.green, c.blue)

fun EnergyShader.set(hue: EnergyHue) {
  set("uCore", hue.core)
  set("uMid", hue.mid)
  set("uHigh", hue.high)
}

private const val DITHER =
  """
float grain(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5; }
"""

private const val AURORA_COMMON =
  DITHER +
    """
uniform float2 uRes;
uniform float uTime;
uniform float uLift;
uniform float uGain;
uniform float uDark;
uniform float3 uCore;
uniform float3 uMid;
uniform float3 uHigh;

half4 shadeAurora(float2 xy, float2 uv, float field, float rim, float bias) {
    float drift = 0.5 + 0.5 * sin(uv.x * 3.1 + uTime * 0.75 + cos(uv.y * 2.4 - uTime * 0.5));
    float drift2 = 0.5 + 0.5 * cos(uv.x * 2.2 - uTime * 0.55 + uv.y * 2.6);
    float t = clamp(field * 0.75 + bias + (drift - 0.5) * 0.5, 0.0, 1.0);
    float3 hue = mix(mix(uHigh, uMid, smoothstep(0.0, 0.5, t)), uCore, smoothstep(0.4, 1.0, t));
    hue = mix(hue, uHigh, drift2 * 0.28);
    float3 rimHue = mix(uHigh, float3(1.0), uDark > 0.5 ? 0.35 : 0.0);
    hue = mix(hue, rimHue, clamp(rim, 0.0, 1.0) * 0.7);
    float a = clamp((field + rim * 0.45) * uGain, 0.0, 1.0);
    hue += grain(xy) * 0.018;
    return half4(half3(clamp(hue, 0.0, 1.0) * a), half(a));
}
"""

/** Branchless horizon aurora rising from the bottom edge. */
const val AURORA_HORIZON_SHADER =
  AURORA_COMMON +
    """
half4 main(float2 xy) {
    float2 uv = xy / max(uRes, float2(1.0));
    float x = uv.x - 0.5;
    float edge = 1.0 - uLift + 0.42 * uLift * x * x * 4.0 + 0.03 * sin(uv.x * 4.0 + uTime * 0.9);
    float d = uv.y - edge;
    float field = smoothstep(-0.10, uLift + 0.05, d);
    float rim = exp(-abs(d) * 13.0) * 0.55;
    return shadeAurora(xy, uv, field, rim, 0.0);
}
"""

/** Branchless orbital arc aurora rising from the bottom-right corner. */
const val AURORA_ARC_SHADER =
  AURORA_COMMON +
    """
half4 main(float2 xy) {
    float2 uv = xy / max(uRes, float2(1.0));
    float aspect = uRes.x / max(uRes.y, 1.0);
    float2 p = float2(uv.x * aspect, uv.y);
    float2 c = float2(aspect * (0.98 + 0.03 * sin(uTime * 0.5)), 1.12);
    float d = length(p - c) - (uLift + 0.03 * sin(uTime * 0.8));
    float field = smoothstep(0.10, -0.55, d);
    float rim = exp(-abs(d) * 15.0) * 0.8;
    return shadeAurora(xy, uv, field, rim, 0.0);
}
"""

/** Branchless upper-stage halo aurora that fades out cleanly before the bottom. */
const val AURORA_HALO_SHADER =
  AURORA_COMMON +
    """
half4 main(float2 xy) {
    float2 uv = xy / max(uRes, float2(1.0));
    float aspect = uRes.x / max(uRes.y, 1.0);
    float2 p = float2((uv.x - 0.5) * aspect * 1.15 + 0.03 * sin(uTime * 0.6), uv.y - uLift);
    float r = length(p);
    float field = exp(-r * r * 7.5) * smoothstep(1.0, 0.55, uv.y);
    return shadeAurora(xy, uv, field, 0.0, 0.45);
}
"""

/** Light pooled along the inside of a panel's lower edge, dp-normalized and alpha-premultiplied. */
const val RIM_GLOW_SHADER =
  DITHER +
    """
uniform float2 uRes;
uniform float4 uCorners;
uniform float uDp;
uniform float uTime;
uniform float uGain;
uniform float uDark;
uniform float3 uCore;
uniform float3 uMid;
uniform float3 uHigh;

half4 main(float2 xy) {
    float2 h = uRes * 0.5;
    float2 p = xy - h;
    float r = p.y < 0.0 ? (p.x < 0.0 ? uCorners.x : uCorners.y) : (p.x < 0.0 ? uCorners.w : uCorners.z);
    float2 q = abs(p) - h + float2(r);
    float d = -(length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r) / uDp;
    float2 uv = xy / max(uRes, float2(1.0));
    float low = smoothstep(uDark > 0.5 ? 0.28 : 0.45, 1.0, uv.y);
    float inside = max(d, 0.0);
    float bandSpread = uDark > 0.5 ? 12.0 : 8.0;
    float poolSpread = uDark > 0.5 ? 36.0 : 22.0;
    float band = exp(-inside / bandSpread) * low * (uDark > 0.5 ? 0.40 : 0.26);
    float pool = exp(-inside / poolSpread) * low * low * (uDark > 0.5 ? 0.24 : 0.14);
    float line = exp(-inside / 1.1) * (0.12 + 0.88 * low) * (uDark > 0.5 ? 0.60 : 0.42);
    float a = clamp((band + pool + line) * uGain, 0.0, 1.0);
    if (a < 0.002) return half4(0.0);
    float wave = 0.5 + 0.5 * sin(uv.x * 3.4 - uTime * 0.95);
    float3 hue = uDark > 0.5 ? mix(uCore, uHigh, wave) : mix(uMid, uHigh, wave);
    hue = mix(hue, uDark > 0.5 ? float3(0.95, 0.98, 1.0) : uMid, line * 0.45);
    hue += grain(xy) * 0.014;
    return half4(half3(clamp(hue, 0.0, 1.0) * a), half(a));
}
"""

/** Single-hue orbital laser comet running around a rounded capsule perimeter, dp-normalized. */
const val ORBIT_COMET_SHADER =
  """
uniform float2 uRes;
uniform float uPad;
uniform float uDp;
uniform float uTime;
uniform float uGain;
uniform float uDark;
uniform float3 uCore;
uniform float3 uMid;
uniform float3 uHigh;

half4 main(float2 xy) {
    float2 c = uRes * 0.5;
    float2 h = max(float2(6.0), c - float2(uPad));
    float2 p = xy - c;
    float2 q = abs(p) - h + float2(h.y);
    float d = (length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - h.y) / uDp;
    float angle = fract(atan(p.y / max(h.y, 1.0), p.x / max(h.x, 1.0)) / 6.2831853 + 0.5 - uTime * 0.36);
    float comet = pow(max(1.0 - angle, 0.0), 2.4) * smoothstep(0.0, 0.05, angle);
    float trail = 0.22 + 0.78 * comet;
    float padDp = max(uPad / uDp, 1.0);
    float core = exp(-abs(d) * 1.05);
    float bloom = exp(-max(d, 0.0) * 0.30) * smoothstep(padDp * 0.92, 0.0, d) * step(0.0, d);
    float inner = exp(min(d, 0.0) * 0.24) * 0.34 * step(d, 0.0);
    float a = clamp((core + bloom * 0.56 + inner) * trail * uGain, 0.0, 1.0);
    if (a < 0.002) return half4(0.0);
    float3 col = mix(uCore, uMid, smoothstep(0.0, 0.55, comet));
    col = mix(col, uHigh, smoothstep(0.45, 1.0, comet));
    if (uDark > 0.5) col = mix(col, float3(1.0), core * comet * 0.65);
    return half4(half3(clamp(col, 0.0, 1.0) * a), half(a));
}
"""

/** The four-colour filament round the search pill: opens from the left, dissolves to the right. */
const val FILAMENT_SHADER =
  """
uniform float2 uRes;
uniform float uPad;
uniform float uDp;
uniform float uRadius;
uniform float uTime;
uniform float uOpen;
uniform float uDark;

float3 spectrum(float t) {
    float x = fract(t) * 6.0;
    float3 blue = float3(0.184, 0.518, 0.996);
    float3 peri = float3(0.655, 0.651, 0.992);
    float3 rose = float3(0.992, 0.376, 0.624);
    float3 gold = float3(0.988, 0.776, 0.000);
    float3 mint = float3(0.000, 0.678, 0.333);
    float3 cyan = float3(0.467, 0.776, 0.996);
    if (x < 1.0) return mix(blue, peri, smoothstep(0.0, 1.0, x));
    if (x < 2.0) return mix(peri, rose, smoothstep(0.0, 1.0, x - 1.0));
    if (x < 3.0) return mix(rose, gold, smoothstep(0.0, 1.0, x - 2.0));
    if (x < 4.0) return mix(gold, mint, smoothstep(0.0, 1.0, x - 3.0));
    if (x < 5.0) return mix(mint, cyan, smoothstep(0.0, 1.0, x - 4.0));
    return mix(cyan, blue, smoothstep(0.0, 1.0, x - 5.0));
}

half4 main(float2 xy) {
    float2 c = uRes * 0.5;
    float2 h = max(float2(6.0), c - float2(uPad));
    float r = min(uRadius > 0.0 ? uRadius : min(h.y, 28.0 * uDp), min(h.x, h.y));
    float2 p = xy - c;
    float2 q = abs(p) - h + float2(r);
    float d = (length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r) / uDp;
    float x = clamp((p.x + h.x) / max(2.0 * h.x, 1.0), 0.0, 1.0);
    float along = (1.0 - smoothstep(0.32, 0.98, x)) * smoothstep(x - 0.12, x + 0.16, uOpen * 1.2);
    float core = exp(-abs(d) * (uDark > 0.5 ? 0.95 : 1.15));
    float bloom = exp(-max(d, 0.0) * (uDark > 0.5 ? 0.26 : 0.36)) * smoothstep(uPad / uDp, uPad / uDp * 0.35, d) * step(0.0, d);
    float inner = exp(min(d, 0.0) * 0.26) * (uDark > 0.5 ? 0.28 : 0.14) * step(d, 0.0);
    float a = clamp((core + bloom * (uDark > 0.5 ? 0.60 : 0.38) + inner) * along, 0.0, 1.0);
    if (a < 0.002) return half4(0.0);
    float around = atan(p.y / max(h.y, 1.0), p.x / max(h.x, 1.0)) / 6.2831853 + 0.5;
    float3 hue = spectrum(around - uTime * 0.10);
    if (uDark > 0.5) hue = mix(hue, float3(1.0), core * 0.55 * along);
    return half4(half3(clamp(hue, 0.0, 1.0) * a), half(a));
}
"""

/** Morphing bioluminescent loader: bloom -> squircle -> pebble -> clover closed loop. */
const val BLOB_SHADER =
  """
uniform float2 uRes;
uniform float uTime;
uniform float3 uCore;
uniform float3 uMid;
uniform float3 uHigh;

half4 main(float2 xy) {
    float2 p = (xy - uRes * 0.5) / max(min(uRes.x, uRes.y) * 0.5, 1.0);
    float turn = uTime * 0.55;
    float cs = cos(turn);
    float sn = sin(turn);
    float2 q = float2(p.x * cs - p.y * sn, p.x * sn + p.y * cs);
    float r = length(q);
    float a = atan(q.y, q.x);
    float bloom = 0.62 + 0.075 * cos(10.0 * a);
    float squircle = 0.62 / pow(max(pow(max(abs(cos(a)), 0.0001), 3.2) + pow(max(abs(sin(a)), 0.0001), 3.2), 0.0001), 0.3125);
    float pebble = 0.62 + 0.09 * cos(2.0 * a + 0.5);
    float clover = 0.60 + 0.13 * cos(4.0 * a);
    float t = fract(uTime * 0.22) * 4.0;
    float edge = mix(bloom, squircle, smoothstep(0.0, 1.0, t));
    edge = mix(edge, pebble, smoothstep(1.0, 2.0, t));
    edge = mix(edge, clover, smoothstep(2.0, 3.0, t));
    edge = mix(edge, bloom, smoothstep(3.0, 4.0, t));
    float d = r - edge;
    float soft = 2.5 / max(min(uRes.x, uRes.y), 1.0);
    float body = smoothstep(soft, -soft, d);
    float mist = exp(-max(d, 0.0) * 7.0) * 0.45 * smoothstep(1.0, 0.8, length(p));
    float light = clamp(0.55 - p.x * 0.45 - p.y * 0.55, 0.0, 1.0);
    float3 col = mix(uCore, uMid, smoothstep(0.2, 0.85, light));
    col = mix(col, uHigh, smoothstep(0.45, 0.98, light) * 0.85);
    float alpha = clamp(body + mist * (1.0 - body), 0.0, 1.0);
    return half4(half3(mix(uMid, col, body) * alpha), half(alpha));
}
"""

/** Staggered halftone 4-point star wave matrix with interactive touch ripple, dp-scaled cells. */
const val HALFTONE_SPARKLE_SHADER =
  """
uniform float2 uRes;
uniform float uDp;
uniform float uTime;
uniform float2 uTouch;
uniform float uTouchEnergy;
uniform float uDark;

half4 main(float2 xy) {
    float cell = max(10.0 * uDp, 12.0);
    float2 g = xy / cell;
    float row = floor(g.y);
    g.x += mod(row, 2.0) * 0.5;
    float2 cellIdx = floor(g);
    float2 lp = fract(g) - 0.5;

    float2 cellCenterPx = (cellIdx + 0.5 - float2(mod(row, 2.0) * 0.5, 0.0)) * cell;
    float2 uv = cellCenterPx / max(uRes, float2(1.0));

    float wave = 0.5 + 0.5 * sin(uv.x * 5.2 - uv.y * 3.8 + uTime * 1.65);
    float wave2 = 0.5 + 0.5 * cos(uv.x * 3.1 + uv.y * 4.5 - uTime * 1.15);
    float energy = pow(max(wave * 0.65 + wave2 * 0.35, 0.0001), 1.45);

    float dTouch = length((cellCenterPx - uTouch) / max(min(uRes.x, uRes.y), 1.0));
    float dr = dTouch - (1.0 - uTouchEnergy) * 0.65;
    float ripple = exp(-(dr * dr) * 38.0) * uTouchEnergy * (1.0 - smoothstep(0.86, 1.0, uTouchEnergy));
    float total = clamp(energy * 0.92 + ripple * 1.25, 0.0, 1.3);

    float starMetric = pow(max(abs(lp.x), 0.0001), 0.64) + pow(max(abs(lp.y), 0.0001), 0.64);
    float starRadius = mix(0.16, 0.54, clamp(total, 0.0, 1.0));
    float star = smoothstep(starRadius + 0.06, starRadius - 0.05, starMetric);

    float hueT = fract(uv.x * 0.55 + uv.y * 0.25 + uTime * 0.12 + ripple * 0.35) * 5.0;
    float3 cRose   = float3(0.980, 0.361, 0.561);
    float3 cViolet = float3(0.478, 0.420, 1.000);
    float3 cCobalt = float3(0.184, 0.518, 0.996);
    float3 cCyan   = float3(0.467, 0.776, 0.996);
    float3 cOrchid = float3(0.800, 0.560, 0.980);
    float3 col = mix(cRose, cViolet, smoothstep(0.0, 1.0, hueT));
    col = mix(col, cCobalt, smoothstep(1.0, 2.0, hueT));
    col = mix(col, cCyan, smoothstep(2.0, 3.0, hueT));
    col = mix(col, cOrchid, smoothstep(3.0, 4.0, hueT));
    col = mix(col, cRose, smoothstep(4.0, 5.0, hueT));

    if (uDark > 0.5) {
        float3 haze = col * total * 0.18;
        float3 spark = mix(col, float3(1.0, 0.96, 1.0), clamp(ripple * 0.6 + total * 0.25, 0.0, 0.75)) * star * (0.28 + total * 0.94);
        return half4(clamp(haze + spark, 0.0, 1.0), 1.0);
    } else {
        float3 base = mix(float3(0.975, 0.98, 1.0), mix(col, float3(1.0), 0.78), total * 0.65);
        float3 rgb = mix(base, col, star * (0.25 + total * 0.68));
        return half4(clamp(rgb, 0.0, 1.0), 1.0);
    }
}
"""

/** Soft 4-colour chromatic prism aura orbiting behind floating elevated pills, dp-normalized. */
const val PRISM_HALO_SHADER =
  """
uniform float2 uRes;
uniform float uPad;
uniform float uDp;
uniform float uCorner;
uniform float uTime;
uniform float uIntensity;
uniform float uDark;

float3 prismHue(float t) {
    float x = fract(t) * 4.0;
    float3 cBlue  = float3(0.184, 0.518, 0.996);
    float3 cRose  = float3(0.992, 0.376, 0.624);
    float3 cGold  = float3(0.988, 0.776, 0.000);
    float3 cGreen = float3(0.000, 0.678, 0.333);
    if (x < 1.0) return mix(cBlue, cRose, smoothstep(0.0, 1.0, x));
    if (x < 2.0) return mix(cRose, cGold, smoothstep(0.0, 1.0, x - 1.0));
    if (x < 3.0) return mix(cGold, cGreen, smoothstep(0.0, 1.0, x - 2.0));
    return mix(cGreen, cBlue, smoothstep(0.0, 1.0, x - 3.0));
}

half4 main(float2 xy) {
    float2 center = uRes * 0.5;
    float2 halfBox = max(float2(10.0), center - float2(uPad));
    float r = min(uCorner, min(halfBox.x, halfBox.y));
    float2 p = xy - center;
    float2 q = abs(p) - halfBox + float2(r);
    float dPx = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float dDp = dPx / uDp;
    float padDp = uPad / uDp;

    float angle = atan(p.y, p.x);
    float beam = 0.55 + 0.45 * sin(angle * 2.0 - uTime * 1.7);
    float outerGlow = exp(-max(dDp, 0.0) * 0.22) * smoothstep(padDp * 1.1, 0.0, dDp) * beam;
    float rim = exp(-abs(dDp) * 0.90) * (0.4 + 0.6 * beam);
    float glowAlpha = clamp((outerGlow * 0.72 + rim * 0.55) * uIntensity, 0.0, 1.0);
    if (glowAlpha < 0.002 && dPx > 1.0) return half4(0.0);

    float perim = fract(angle / 6.2831853 + 0.5 - uTime * 0.14);
    float3 col = prismHue(perim);
    float inside = smoothstep(1.0, -1.0, dPx);
    if (uDark > 0.5) {
        float3 surface = float3(0.085, 0.098, 0.135);
        float a = clamp(max(inside, glowAlpha), 0.0, 1.0);
        float3 rgb = mix(col * glowAlpha, surface + col * rim * 0.22 * uIntensity, inside);
        return half4(clamp(rgb, 0.0, 1.0), a);
    } else {
        float3 surface = float3(1.0, 1.0, 1.0);
        float a = clamp(max(inside, glowAlpha * 0.78), 0.0, 1.0);
        float3 rgb = mix(col * glowAlpha * 0.85, surface, inside);
        return half4(clamp(rgb, 0.0, 1.0), a);
    }
}
"""
