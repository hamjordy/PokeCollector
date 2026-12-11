package com.pokecollector.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SetCompletionTest {
    @Test
    fun calculatesCompletionPercentage() {
        assertEquals(40, SetCompletion(2, 5).percentage)
    }

    @Test
    fun emptySetHasZeroPercentCompletion() {
        assertEquals(0, SetCompletion(0, 0).percentage)
    }

    @Test
    fun completionNeverExceedsOneHundredPercent() {
        assertEquals(100, SetCompletion(12, 10).percentage)
    }
}
