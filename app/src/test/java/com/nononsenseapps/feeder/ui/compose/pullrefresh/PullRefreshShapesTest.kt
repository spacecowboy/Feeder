package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.graphics.shapes.MutableCubic
import org.junit.Assert.assertTrue
import org.junit.Test

class PullRefreshShapesTest {
    @Test
    fun spinMorphsProduceOutlines() {
        val cubic = MutableCubic()

        PullRefreshShapes.spinMorphs.forEach { morph ->
            var segments = 0
            morph.forEachCubic(progress = 0f, mutableCubic = cubic) { segments++ }
            assertTrue("Every spin morph must produce at least one cubic", segments > 0)
        }
    }

    @Test
    fun resultMorphsExistForEverySpinShape() {
        PullRefreshShapes.spin.indices.forEach { index ->
            PullRefreshOutcome.entries.forEach { outcome ->
                // Building the morph is the assertion: a missing or unmatchable shape throws.
                PullRefreshShapes.resultMorph(fromSpinIndex = index, outcome = outcome)
            }
        }
    }
}
