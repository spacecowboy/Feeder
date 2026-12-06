package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicatorDefaults.IndeterminateIndicatorPolygons
import androidx.compose.material3.MaterialShapes
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.rectangle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.graphics.shapes.TransformResult

/**
 * The gear family used by [PullRefreshIndicator].
 *
 * Every shape lives in a unit circle around (0, 0), so the indicator can scale it to any size.
 * The hub hole is not part of these polygons; it is punched into the same [androidx.compose.ui.graphics.Path]
 * with [androidx.compose.ui.graphics.PathFillType.EvenOdd] and shrinks away when a result appears.
 */
internal object PullRefreshShapes {
    /** The shapes the indicator morphs through while refreshing, in order. */
//    val spin: List<RoundedPolygon> =
//        listOf(
//            cog(teeth = 6),
//            cog(teeth = 8),
//            cog(teeth = 10),
//            pill(),
//        )
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val spin: List<RoundedPolygon> =
//        listOf(
//            MaterialShapes.Heart.transformed { x, y ->
//                TransformResult((x - 0.5f) * 2f, (y - 0.5f) * 2f)
//            }
//        )
        IndeterminateIndicatorPolygons

    /** Cached morphs between consecutive spin shapes (the last one loops back to the first). */
    val spinMorphs: List<Morph> =
        spin.indices.map { index ->
            Morph(spin[index], spin[(index + 1) % spin.size])
        }

    /** A rounded hexagon, read as a hex nut once the check mark appears. */
    val success: RoundedPolygon =
        RoundedPolygon.circle()

    val failure: RoundedPolygon =
        RoundedPolygon.rectangle(rounding = CornerRounding(radius = 0.2f))

    private val resultMorphs: Map<Pair<Int, PullRefreshOutcome>, Morph> =
        buildMap {
            spin.indices.forEach { index ->
                put(index to PullRefreshOutcome.Success, Morph(spin[index], success))
                put(index to PullRefreshOutcome.Failure, Morph(spin[index], failure))
            }
        }

    fun resultMorph(
        fromSpinIndex: Int,
        outcome: PullRefreshOutcome,
    ): Morph = resultMorphs.getValue(fromSpinIndex.coerceIn(spin.indices) to outcome)

    /**
     * A gear is a polygon with four vertices per tooth: root, tip, tip, root.
     */
    private fun cog(
        teeth: Int,
        outer: Float = 1f,
        root: Float = 0.78f,
        tip: Float = 0.18f,
        flank: Float = 0.32f,
    ): RoundedPolygon {
        val pitch = 360.0 / teeth
        val offsets = floatArrayOf(-flank, -tip, tip, flank)
        val vertices = FloatArray(teeth * 4 * 2)

        for (tooth in 0 until teeth) {
            val center = -90.0 + tooth * pitch
            offsets.forEachIndexed { corner, offset ->
                val radius = if (corner == 0 || corner == 3) root else outer
                val angle = (center + offset * pitch) * PI / 180.0
                val vertex = tooth * 4 + corner

                vertices[vertex * 2] = (radius * cos(angle)).toFloat()
                vertices[vertex * 2 + 1] = (radius * sin(angle)).toFloat()
            }
        }

        return RoundedPolygon(
            vertices = vertices,
            rounding = CornerRounding(radius = 0.015f),
        )
    }

    /**
     * A vertical capsule. Four vertices with heavy corner rounding produce the pill; this replaces
     * Material's `MaterialShapes.Pill` without depending on `material3`.
     */
    private fun pill(): RoundedPolygon =
        RoundedPolygon(
            vertices =
                floatArrayOf(
                    -0.5f,
                    -1f,
                    0.5f,
                    -1f,
                    0.5f,
                    1f,
                    -0.5f,
                    1f,
                ),
            rounding = CornerRounding(radius = 0.5f),
        )
}
