package com.weilan.app.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer

/**
 * True optical Liquid Glass AGSL RuntimeShader (Android 13 / API 33+):
 * - Computes exact rounded-rectangle SDF (Signed Distance Field) for the Dock capsule
 * - Computes curved glass rim normals & refracts the ACTUAL underlying backdrop pixels inward
 * - Applies true prismatic RGB chromatic dispersion along the curved rim
 * - Adds subtle top specular caustic sheen & edge depth
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private const val LIQUID_GLASS_DOCK_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float rimWidth;
uniform float refractionStrength;
uniform float dispersionStrength;
uniform float highlightStrength;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 calcNormal(float2 p, float2 b, float r) {
    float eps = 1.5;
    float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
    float2 g = float2(dx, dy);
    float len = length(g);
    return len > 0.0001 ? g / len : float2(0.0, 0.0);
}

half4 main(float2 fragCoord) {
    float2 halfSize = resolution * 0.5;
    float2 p = fragCoord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float d = sdRoundedBox(p, halfSize, r);

    // Distance inward from outer glass edge (0 at edge, positive inside)
    float inset = max(0.0, -d);
    float band = max(rimWidth, 2.0);
    // Smooth curved glass rim profile (1.0 right at edge, smoothly decaying to 0 toward flat center)
    float edgeT = 1.0 - smoothstep(0.0, band, inset);
    float curve = edgeT * edgeT;

    // Surface normal pointing outward from capsule
    float2 n = calcNormal(p, halfSize, r);

    // Optical refraction: bend sampling coordinate inward along the curved rim + slight center magnification
    float maxShift = refractionStrength * (band * 0.95);
    float2 centerPull = (p / max(halfSize, float2(1.0))) * (refractionStrength * 4.5);
    float2 refractOffset = -n * (curve * maxShift) - centerPull * (1.0 - curve);

    // Chromatic dispersion: separate R / G / B sample offsets along rim normal
    float dispPx = dispersionStrength * (0.35 + refractionStrength * 0.65) * curve * 14.0;

    float2 coordR = clamp(fragCoord + refractOffset - n * dispPx, float2(0.0), resolution - float2(1.0));
    float2 coordG = clamp(fragCoord + refractOffset, float2(0.0), resolution - float2(1.0));
    float2 coordB = clamp(fragCoord + refractOffset + n * dispPx, float2(0.0), resolution - float2(1.0));

    half rCh = content.eval(coordR).r;
    half gCh = content.eval(coordG).g;
    half bCh = content.eval(coordB).b;
    half aCh = content.eval(coordG).a;

    half3 rgb = half3(rCh, gCh, bCh);

    // Optical top-left grazing specular caustic along the curved glass bevel
    float lightDir = clamp(dot(n, normalize(float2(-0.35, -0.94))), 0.0, 1.0);
    float bottomBounce = clamp(dot(n, normalize(float2(0.25, 0.96))), 0.0, 1.0);
    float rimLine = (1.0 - smoothstep(0.0, max(2.2, band * 0.24), inset));

    rgb += half3(1.0) * half((lightDir * 0.34 + rimLine * 0.24) * highlightStrength * (0.4 + 0.6 * curve));
    rgb += half3(0.92, 0.97, 1.0) * half(bottomBounce * 0.16 * refractionStrength * curve);

    return half4(clamp(rgb, half3(0.0), half3(1.0)), aCh);
}
"""

/**
 * Records the composable's drawn pixels into [layer] so glass overlays (like FloatingPillDock)
 * can sample and optically refract the live scrolling UI underneath.
 */
fun Modifier.captureGlassBackdrop(layer: GraphicsLayer): Modifier = this.drawWithContent {
    layer.record {
        this@drawWithContent.drawContent()
    }
    drawLayer(layer)
}

/**
 * Builds the GPU RenderEffect for Dock backdrop sampling:
 * - "liquid": subtle Gaussian blur chained into the AGSL SDF refraction + RGB dispersion shader (API 33+)
 * - "frosted": strong Gaussian frosted blur (API 31+)
 * - "classic": gentle frosted blur (API 31+)
 */
fun Modifier.applyDockBackdropEffect(
    material: String,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    rimWidthPx: Float,
    refractionStrength: Float,
    dispersionStrength: Float,
    highlightStrength: Float
): Modifier {
    if (widthPx <= 1f || heightPx <= 1f) return this
    return this.graphicsLayer {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && material == "liquid") {
            val blurRadius = (4f + (1f - refractionStrength) * 6f).coerceIn(3f, 12f)
            val blurEffect = RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
            val shader = RuntimeShader(LIQUID_GLASS_DOCK_AGSL).apply {
                setFloatUniform("resolution", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx)
                setFloatUniform("rimWidth", (rimWidthPx * 7.5f).coerceIn(8f, 38f))
                setFloatUniform("refractionStrength", refractionStrength.coerceIn(0f, 1f))
                setFloatUniform("dispersionStrength", dispersionStrength.coerceIn(0f, 1f))
                setFloatUniform("highlightStrength", highlightStrength.coerceIn(0f, 1f))
            }
            val glassEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
            renderEffect = RenderEffect.createChainEffect(glassEffect, blurEffect).asComposeRenderEffect()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurRadius = when (material) {
                "frosted" -> 28f
                "liquid" -> 16f
                else -> 14f
            }
            renderEffect = RenderEffect
                .createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    }
}
