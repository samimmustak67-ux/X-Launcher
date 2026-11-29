package com.example.ui.components

import android.view.KeyEvent
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Compose modifier for handling hardware gamepads, controllers, and Android TV remotes.
 */
fun Modifier.handleGamepadInput(
    onDpadLeft: () -> Unit = {},
    onDpadRight: () -> Unit = {},
    onDpadUp: () -> Unit = {},
    onDpadDown: () -> Unit = {},
    onButtonA: () -> Unit = {},
    onButtonB: () -> Unit = {},
    onButtonX: () -> Unit = {},
    onButtonY: () -> Unit = {},
    onShoulderL1: () -> Unit = {},
    onShoulderR1: () -> Unit = {},
    onSwitchMode: () -> Unit = {}
): Modifier = this.onKeyEvent { keyEvent ->
    if (keyEvent.type != KeyEventType.KeyDown) {
        return@onKeyEvent false
    }

    when (keyEvent.nativeKeyEvent.keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> {
            onDpadLeft()
            true
        }
        KeyEvent.KEYCODE_DPAD_RIGHT -> {
            onDpadRight()
            true
        }
        KeyEvent.KEYCODE_DPAD_UP -> {
            onDpadUp()
            true
        }
        KeyEvent.KEYCODE_DPAD_DOWN -> {
            onDpadDown()
            true
        }
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
            onButtonA()
            true
        }
        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
            onButtonB()
            true
        }
        KeyEvent.KEYCODE_BUTTON_X -> {
            onButtonX()
            true
        }
        KeyEvent.KEYCODE_BUTTON_Y -> {
            onButtonY()
            true
        }
        KeyEvent.KEYCODE_BUTTON_L1 -> {
            onShoulderL1()
            true
        }
        KeyEvent.KEYCODE_BUTTON_R1 -> {
            onShoulderR1()
            true
        }
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_MODE,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R2 -> {
            onSwitchMode()
            true
        }
        else -> false
    }
}
