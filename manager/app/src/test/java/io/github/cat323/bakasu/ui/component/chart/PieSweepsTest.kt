package io.github.cat323.bakasu.ui.component.chart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PieSweepsTest {
    @Test
    fun nothingCountedGivesNoSlices() {
        assertTrue(pieSweeps(emptyList()).isEmpty())
        assertTrue(pieSweeps(listOf(0, 0)).isEmpty())
    }

    @Test
    fun aSingleSliceFillsTheWholeCircleWithoutAGap() {
        assertEquals(listOf(360f), pieSweeps(listOf(5)))
        // zero counts are dropped, so this is still a single slice
        assertEquals(listOf(360f), pieSweeps(listOf(0, 3)))
    }

    @Test
    fun slicesAreProportionalAndTogetherWithTheGapsFillTheCircle() {
        val sweeps = pieSweeps(listOf(1, 3), gapDegrees = 2f)
        assertEquals(2, sweeps.size)
        assertEquals(sweeps[0] * 3f, sweeps[1], 0.001f)
        assertEquals(360f, sweeps.sum() + 2f * sweeps.size, 0.001f)
    }
}
