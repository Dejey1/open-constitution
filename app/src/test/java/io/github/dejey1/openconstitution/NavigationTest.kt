package io.github.dejey1.openconstitution

import org.junit.Assert.*
import org.junit.Test

class NavigationTest {
    @Test fun twoBacksRestoreTheOriginalPassageAndSearchStateSlots() {
        val search = Navigation(Destination.Search)
        val from = search.open("amend-18-s1")
        val to = from.open("amend-21-s1")
        assertEquals(3, setOf(search.slot, from.slot, to.slot).size)
        assertEquals(from, to.back())
        assertEquals(search, to.back().back())
        assertNotEquals(from.slot, to.open("amend-18-s1").slot)
        assertEquals(to, to.open(Navigation.ABOUT).back())
    }

    @Test fun savedReturnsToItsOwnListAndRootBackCanExit() {
        val saved = Navigation(Destination.Saved)
        assertEquals(saved, saved.open("art-1-s3-c1").back())
        assertTrue(saved.canGoBack)
        assertFalse(saved.back().canGoBack)
    }
}
