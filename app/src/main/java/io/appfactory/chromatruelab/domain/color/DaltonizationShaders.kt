package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent

/**
 * AGSL RuntimeShader (API 33+) and 4x5 Android ColorMatrix coefficients for real-time
 * CVD simulation and LMS-error daltonization assist (Protanopia, Deuteranopia, Tritanopia).
 */
object DaltonizationShaders {
    /**
     * Hardware-accelerated AGSL fragment shader applied via RenderEffect.createRuntimeShaderEffect.
     * uMode: 0=None, 1=Protan, 2=Deutan, 3=Tritan; uIntent: 0=Assist(Daltonize), 1=Simulate.
     */
    const val AGSL_DALTONIZE_SHADER: String = """
        uniform shader inputShader;
        uniform float uMode;
        uniform float uIntent;

        float toLinear(float c) {
            return (c <= 0.04045) ? (c / 12.92) : pow((c + 0.055) / 1.055, 2.4);
        }

        float toSrgb(float c) {
            float cl = clamp(c, 0.0, 1.0);
            return (cl <= 0.0031308) ? (12.92 * cl) : (1.055 * pow(cl, 1.0 / 2.4) - 0.055);
        }

        half4 main(float2 coord) {
            half4 src = inputShader.eval(coord);
            if (uMode < 0.5) {
                return src;
            }
            float3 rgb = float3(toLinear(src.r), toLinear(src.g), toLinear(src.b));
            float3 lms = float3(
                0.31399022 * rgb.r + 0.63951294 * rgb.g + 0.04649755 * rgb.b,
                0.15537241 * rgb.r + 0.75789446 * rgb.g + 0.08670142 * rgb.b,
                0.01775239 * rgb.r + 0.10944209 * rgb.g + 0.87256922 * rgb.b
            );
            float3 simLms = lms;
            if (uMode < 1.5) {
                simLms.x = 2.02344 * lms.y - 2.52581 * lms.z;
            } else if (uMode < 2.5) {
                simLms.y = 0.494207 * lms.x + 1.24827 * lms.z;
            } else {
                simLms.z = -0.395913 * lms.x + 0.801109 * lms.y;
            }
            float3 simRgb = float3(
                 5.47221206 * simLms.x - 4.64196010 * simLms.y + 0.16963708 * simLms.z,
                -1.12524190 * simLms.x + 2.29317094 * simLms.y - 0.16789520 * simLms.z,
                 0.02980165 * simLms.x - 0.19318073 * simLms.y + 1.16364789 * simLms.z
            );
            float3 outRgb = simRgb;
            if (uIntent < 0.5) {
                float3 err = rgb - simRgb;
                float3 shift;
                if (uMode < 2.5) {
                    shift = float3(0.0, 0.7 * err.r + 0.3 * err.g, 0.7 * err.r + 0.7 * err.g);
                } else {
                    shift = float3(0.7 * err.b, 0.7 * err.b, 0.0);
                }
                outRgb = rgb + shift;
            }
            return half4(toSrgb(outRgb.r), toSrgb(outRgb.g), toSrgb(outRgb.b), src.a);
        }
    """

    /**
     * 4x5 ColorMatrix fallback for Android 8-12 (API 26-32) and Compose CPU previews.
     */
    fun colorMatrix20(
        mode: DaltonizationMode,
        intent: VisionFilterIntent,
    ): FloatArray {
        if (mode == DaltonizationMode.NONE) return identityMatrix()
        return when (intent) {
            VisionFilterIntent.SIMULATE -> simulateMatrix(mode)
            VisionFilterIntent.ASSIST -> assistMatrix(mode)
        }
    }

    /**
     * Pure-Kotlin pixel transform matching the daltonization math for bitmap inspection & unit tests.
     */
    fun applyToArgb(
        argb: Int,
        mode: DaltonizationMode,
        intent: VisionFilterIntent,
    ): Int {
        if (mode == DaltonizationMode.NONE) return argb
        val r = ColorScience.srgbChannelToLinear(ColorScience.red(argb))
        val g = ColorScience.srgbChannelToLinear(ColorScience.green(argb))
        val b = ColorScience.srgbChannelToLinear(ColorScience.blue(argb))

        val l = 0.31399022 * r + 0.63951294 * g + 0.04649755 * b
        val m = 0.15537241 * r + 0.75789446 * g + 0.08670142 * b
        val s = 0.01775239 * r + 0.10944209 * g + 0.87256922 * b

        val (simL, simM, simS) =
            when (mode) {
                DaltonizationMode.NONE -> Triple(l, m, s)
                DaltonizationMode.PROTANOPIA -> Triple(2.02344 * m - 2.52581 * s, m, s)
                DaltonizationMode.DEUTERANOPIA -> Triple(l, 0.494207 * l + 1.24827 * s, s)
                DaltonizationMode.TRITANOPIA -> Triple(l, m, -0.395913 * l + 0.801109 * m)
            }

        val simR = 5.47221206 * simL - 4.64196010 * simM + 0.16963708 * simS
        val simG = -1.12524190 * simL + 2.29317094 * simM - 0.16789520 * simS
        val simB = 0.02980165 * simL - 0.19318073 * simM + 1.16364789 * simS

        val outR: Double
        val outG: Double
        val outB: Double
        if (intent == VisionFilterIntent.SIMULATE) {
            outR = simR
            outG = simG
            outB = simB
        } else {
            val errR = r - simR
            val errG = g - simG
            val errB = b - simB
            when (mode) {
                DaltonizationMode.PROTANOPIA, DaltonizationMode.DEUTERANOPIA -> {
                    outR = r
                    outG = g + 0.7 * errR + 0.3 * errG
                    outB = b + 0.7 * errR + 0.7 * errG
                }
                DaltonizationMode.TRITANOPIA -> {
                    outR = r + 0.7 * errB
                    outG = g + 0.7 * errB
                    outB = b
                }
                DaltonizationMode.NONE -> {
                    outR = r
                    outG = g
                    outB = b
                }
            }
        }
        return ColorScience.argb(
            ColorScience.linearToSrgbChannel(outR),
            ColorScience.linearToSrgbChannel(outG),
            ColorScience.linearToSrgbChannel(outB),
        )
    }

    private fun identityMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    private fun simulateMatrix(mode: DaltonizationMode): FloatArray = when (mode) {
        DaltonizationMode.NONE -> identityMatrix()
        DaltonizationMode.PROTANOPIA ->
            floatArrayOf(
                0.567f, 0.433f, 0f, 0f, 0f,
                0.558f, 0.442f, 0f, 0f, 0f,
                0f, 0.242f, 0.758f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        DaltonizationMode.DEUTERANOPIA ->
            floatArrayOf(
                0.625f, 0.375f, 0f, 0f, 0f,
                0.700f, 0.300f, 0f, 0f, 0f,
                0f, 0.300f, 0.700f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        DaltonizationMode.TRITANOPIA ->
            floatArrayOf(
                0.950f, 0.050f, 0f, 0f, 0f,
                0f, 0.433f, 0.567f, 0f, 0f,
                0f, 0.475f, 0.525f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
    }

    private fun assistMatrix(mode: DaltonizationMode): FloatArray = when (mode) {
        DaltonizationMode.NONE -> identityMatrix()
        DaltonizationMode.PROTANOPIA ->
            floatArrayOf(
                1.00f, 0.00f, 0.00f, 0f, 0f,
                0.30f, 0.85f, -0.15f, 0f, 0f,
                0.45f, -0.25f, 1.00f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        DaltonizationMode.DEUTERANOPIA ->
            floatArrayOf(
                1.00f, 0.00f, 0.00f, 0f, 0f,
                0.18f, 0.90f, -0.08f, 0f, 0f,
                -0.35f, 0.45f, 1.00f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        DaltonizationMode.TRITANOPIA ->
            floatArrayOf(
                1.00f, -0.20f, 0.35f, 0f, 0f,
                0.00f, 1.00f, 0.25f, 0f, 0f,
                0.00f, 0.00f, 1.00f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
    }
}
