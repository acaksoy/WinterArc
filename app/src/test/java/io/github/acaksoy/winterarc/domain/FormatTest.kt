package io.github.acaksoy.winterarc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class FormatTest {
    @Test fun formatsKgWithoutTrailingZeros() {
        assertEquals("62.5", Kg.format(62_500, Locale.US))
        assertEquals("60", Kg.format(60_000, Locale.US))
        assertEquals("1.25", Kg.format(1_250, Locale.US))
        assertEquals("62,5", Kg.format(62_500, Locale.GERMANY))
    }

    @Test fun parsesCommaAndDot() {
        assertEquals(62_500, Kg.parse("62.5"))
        assertEquals(62_500, Kg.parse("62,5"))
        assertEquals(60_000, Kg.parse(" 60 "))
        assertEquals(0, Kg.parse("0"))
        assertNull(Kg.parse(""))
        assertNull(Kg.parse("abc"))
        assertNull(Kg.parse("1.2.3"))
        assertNull(Kg.parse("-5"))
        assertNull(Kg.parse("1001"))
    }

    @Test fun volumeIsWholeKgWithGrouping() {
        assertEquals("1,520 kg", Kg.volume(1_520_000L, Locale.US))
    }

    @Test fun clockFormats() {
        assertEquals("0:00", Durations.clock(0))
        assertEquals("2:05", Durations.clock(125))
        assertEquals("24:24", Durations.clock(24 * 60 + 24))
        assertEquals("1:02:05", Durations.clock(3725))
    }

    @Test fun restStepsCycle() {
        assertEquals(120, RestSteps.next(90))
        assertEquals(30, RestSteps.next(300))
        assertEquals(300, RestSteps.previous(30))
        assertEquals(30, RestSteps.next(0))
    }
}
