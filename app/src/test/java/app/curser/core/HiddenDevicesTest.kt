package app.curser.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenDevicesTest {
    private val mac = HostDevice("A", "MacBook", HostOs.MAC)
    private val pc = HostDevice("B", "Office PC", HostOs.WINDOWS)

    @Test
    fun hiddenHostIsLeftOutOfTheList() {
        val (visible, kept) = visibleHosts(listOf(mac, pc), setOf("A"))
        assertEquals(listOf(pc), visible)
        assertEquals(setOf("A"), kept)
    }

    @Test
    fun hiddenAddressIsDroppedOnceTheHostIsUnpaired() {
        val (visible, kept) = visibleHosts(listOf(pc), setOf("A"))
        assertEquals(listOf(pc), visible)
        assertEquals(emptySet<String>(), kept)
    }
}
