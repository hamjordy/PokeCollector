package com.pokecollector.app.domain.model

import org.junit.Test

class CollectionCopyTest {
    @Test(expected = IllegalArgumentException::class)
    fun quantityMustBePositive() {
        CollectionCopy(copyId = "copy-1", printingId = "printing-1", quantity = 0)
    }
}
