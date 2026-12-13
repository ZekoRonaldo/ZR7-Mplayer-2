package com.example.audioplayer

import com.example.audioplayer.domain.OutputRoute
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Which output the audio is going to.
 *
 * The device reports everything it can output to, not just what is playing, so the resolver has to
 * prefer the thing he is actually listening on: headphones plugged into a phone still report the
 * speaker as available.
 */
class OutputRouteTest {

    @Test
    fun `headphones beat the speaker they are plugged into`() {
        val route = OutputRoute.resolve(
            setOf(OutputRoute.TYPE_BUILTIN_SPEAKER, OutputRoute.TYPE_WIRED_HEADPHONES)
        )
        assertEquals(OutputRoute.Route.WIRED, route)
    }

    @Test
    fun `bluetooth beats wired`() {
        val route = OutputRoute.resolve(
            setOf(OutputRoute.TYPE_WIRED_HEADSET, OutputRoute.TYPE_BLUETOOTH_A2DP)
        )
        assertEquals(OutputRoute.Route.BLUETOOTH, route)
    }

    @Test
    fun `usb beats everything`() {
        val route = OutputRoute.resolve(
            setOf(
                OutputRoute.TYPE_BUILTIN_SPEAKER,
                OutputRoute.TYPE_BLUETOOTH_A2DP,
                OutputRoute.TYPE_USB_HEADSET
            )
        )
        assertEquals(OutputRoute.Route.USB, route)
    }

    @Test
    fun `a phone on its own is the speaker`() {
        assertEquals(
            OutputRoute.Route.SPEAKER,
            OutputRoute.resolve(setOf(OutputRoute.TYPE_BUILTIN_SPEAKER))
        )
    }

    @Test
    fun `an empty set is another output rather than a guess`() {
        assertEquals(OutputRoute.Route.OTHER, OutputRoute.resolve(emptySet()))
    }

    @Test
    fun `a bluetooth low energy headset counts as bluetooth`() {
        assertEquals(
            OutputRoute.Route.BLUETOOTH,
            OutputRoute.resolve(setOf(OutputRoute.TYPE_BLE_HEADSET))
        )
    }

    @Test
    fun `each route has its own storage key`() {
        val keys = OutputRoute.Route.values().map { OutputRoute.storageKey(it) }
        assertEquals(keys.size, keys.toSet().size)
    }
}
