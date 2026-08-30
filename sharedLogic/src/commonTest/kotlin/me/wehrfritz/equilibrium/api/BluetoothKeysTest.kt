package me.wehrfritz.equilibrium.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BluetoothKeysTest {

    @Test
    fun everyKeyHasWireValueAndName() {
        BluetoothActionType.entries.forEach { assertTrue(it.displayName.isNotBlank()) }
        CommonBluetoothKey.entries.forEach {
            assertTrue(it.wireValue.isNotBlank() && it.displayName.isNotBlank(), "$it")
        }
        BluetoothMediaKey.entries.forEach {
            assertTrue(it.wireValue.isNotBlank() && it.displayName.isNotBlank(), "$it")
        }
    }

    @Test
    fun countsMatchSwift() {
        assertEquals(7, CommonBluetoothKey.entries.size)
        assertEquals(16, BluetoothMediaKey.entries.size)
    }

    @Test
    fun fromWireValueRoundTripsAndFallsBackToNull() {
        assertEquals(CommonBluetoothKey.UP, CommonBluetoothKey.fromWireValue("KEY_UP"))
        assertEquals(CommonBluetoothKey.OTHER, CommonBluetoothKey.fromWireValue("other"))
        assertEquals(BluetoothMediaKey.MENU_PICK, BluetoothMediaKey.fromWireValue("KEY_MENU_PICK"))
        assertEquals(BluetoothMediaKey.HOME, BluetoothMediaKey.fromWireValue("KEY_AC_HOME"))
        assertNull(CommonBluetoothKey.fromWireValue("KEY_UNKNOWN"))
        assertNull(CommonBluetoothKey.fromWireValue(null))
        assertNull(BluetoothMediaKey.fromWireValue(null))
    }

    @Test
    fun otherKeyIsLowercase() {
        assertEquals("other", CommonBluetoothKey.OTHER.wireValue)
    }
}
