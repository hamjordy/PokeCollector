package com.pokecollector.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun appVersionStartsAtInitialDevelopmentVersion() {
        assertEquals("0.1.0", BuildConfig.VERSION_NAME)
    }
}
