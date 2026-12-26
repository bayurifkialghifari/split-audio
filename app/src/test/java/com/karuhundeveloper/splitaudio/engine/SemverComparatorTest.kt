package com.karuhundeveloper.splitaudio.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SemverComparatorTest {
    @Test
    fun comparesSemanticVersionsProperly() {
        assertTrue(SemverComparator.isNewer("v0.2.0", "0.1.0"))
        assertTrue(SemverComparator.isNewer("0.10.0", "0.2.9"))
        assertTrue(SemverComparator.isNewer("1.0.0", "v0.9.9"))
        assertFalse(SemverComparator.isNewer("v0.1.0", "0.1.0"))
        assertFalse(SemverComparator.isNewer("v0.1.0-beta.1", "0.1.0"))
        assertEquals(0, SemverComparator.compare("V0.1.0+build1", "0.1.0"))
    }
}
