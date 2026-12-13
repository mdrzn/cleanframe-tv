package io.github.mdrzn.cleanframetv

/** One state machine per key. A plain assignment still fires on the first down event. */
class Gestures(private val single: String, private val twice: String?, private val hold: String?) {
    private var down = false
    private var waiting = false
    private var fired = false
    var delay = 0L
        private set

    fun press(): String? {
        if (down) return null
        down = true
        fired = false
        delay = 0
        if (waiting) {
            waiting = false
            fired = true
            return twice
        }
        if (hold != null) delay = 650
        else if (twice == null) { fired = true; return single }
        return null
    }

    fun release(): String? {
        if (!down) return null
        down = false
        delay = 0
        if (fired) return null
        if (twice == null) return single
        waiting = true
        delay = 300
        return null
    }

    fun timeout(): String? {
        delay = 0
        if (waiting) { waiting = false; return single }
        if (down && !fired) { fired = true; return hold }
        return null
    }
}
