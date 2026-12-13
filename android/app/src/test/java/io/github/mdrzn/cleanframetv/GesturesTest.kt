package io.github.mdrzn.cleanframetv
import org.junit.Assert.*
import org.junit.Test

class GesturesTest {
    @Test fun ordinaryKeyIsImmediate() {
        val key = Gestures("app", null, null)
        assertEquals("app", key.press())
        assertNull(key.press())
        assertNull(key.release())
    }
    @Test fun singleDoubleAndHoldAreExclusive() {
        val key = Gestures("app", "@last", "@quick")
        assertNull(key.press())
        assertNull(key.release())
        assertEquals(300L, key.delay)
        assertEquals("app", key.timeout())
        key.press()
        key.release()
        assertEquals("@last", key.press())
        assertNull(key.release())
        key.press()
        assertEquals(650L, key.delay)
        assertEquals("@quick", key.timeout())
        assertNull(key.release())
        assertEquals(0L, key.delay)
    }
    @Test fun shortPressWithHoldDoesNotWaitForDouble() {
        val key = Gestures("app", null, "@quick")
        key.press()
        assertEquals("app", key.release())
    }
}
