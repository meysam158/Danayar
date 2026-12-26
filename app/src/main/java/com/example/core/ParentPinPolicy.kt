package com.example.core

/**
 * Validation helpers for the local parent-dashboard PIN.
 *
 * This PIN is a convenience gate on the device, not a substitute for
 * operating-system authentication or server-side authorization.
 */
object ParentPinPolicy {
    const val PIN_LENGTH = 4

    fun isValid(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    fun matches(savedPin: String, enteredPin: String): Boolean =
        isValid(savedPin) && isValid(enteredPin) && savedPin == enteredPin
}
