package com.example.audioplayer.domain

/**
 * Which output the audio is going to, in the terms a person uses: speaker, wired, Bluetooth, USB.
 *
 * The device reports a set of output types rather than one active route, so this decides from that
 * set, most specific first. The type numbers are mirrors of `AudioDeviceInfo`'s constants, kept here
 * so the decision can be tested without an Android device.
 */
object OutputRoute {

    enum class Route(val label: String) {
        SPEAKER("Phone speaker"),
        WIRED("Wired"),
        BLUETOOTH("Bluetooth"),
        USB("USB"),
        OTHER("Other output")
    }

    // Mirrors of AudioDeviceInfo.TYPE_*.
    const val TYPE_BUILTIN_SPEAKER = 2
    const val TYPE_WIRED_HEADSET = 3
    const val TYPE_WIRED_HEADPHONES = 4
    const val TYPE_BLUETOOTH_SCO = 7
    const val TYPE_BLUETOOTH_A2DP = 8
    const val TYPE_USB_DEVICE = 11
    const val TYPE_USB_HEADSET = 22
    const val TYPE_BLE_HEADSET = 26
    const val TYPE_BLE_SPEAKER = 27

    /** The key a curve is stored under. */
    fun storageKey(route: Route): String = route.name.lowercase()

    /**
     * The most specific route in the set.
     *
     * A phone with headphones plugged in reports both the speaker and the headphones; the
     * headphones are what he is listening on, so they win. USB and Bluetooth are checked before
     * wired for the same reason: a USB headset also reports a wired headset.
     */
    fun resolve(types: Set<Int>): Route = when {
        types.any { it == TYPE_USB_DEVICE || it == TYPE_USB_HEADSET } -> Route.USB
        types.any { it == TYPE_BLUETOOTH_A2DP || it == TYPE_BLUETOOTH_SCO || it == TYPE_BLE_HEADSET || it == TYPE_BLE_SPEAKER } ->
            Route.BLUETOOTH
        types.any { it == TYPE_WIRED_HEADPHONES || it == TYPE_WIRED_HEADSET } -> Route.WIRED
        types.any { it == TYPE_BUILTIN_SPEAKER } -> Route.SPEAKER
        else -> Route.OTHER
    }
}
