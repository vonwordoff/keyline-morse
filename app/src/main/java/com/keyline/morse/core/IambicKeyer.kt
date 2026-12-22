package com.keyline.morse.core

enum class KeyerMode(val label: String, val description: String) {
    STRAIGHT("Straight", "Classic press-and-hold telegraph key"),
    IAMBIC_B("Iambic B", "Dual paddle with squeeze & release memory"),
    IAMBIC_A("Iambic A", "Dual paddle alternating on squeeze"),
    TAP("Tap Pads", "Quick · and — buttons for beginners")
}

/**
 * Deterministic state machine for an Iambic dual-paddle Morse keyer (Mode A & B).
 * Keeps zero Android dependencies so it can be thoroughly unit tested.
 */
class IambicKeyer(
    var mode: KeyerMode = KeyerMode.IAMBIC_B
) {
    private var ditPressed = false
    private var dahPressed = false
    private var ditMemory = false
    private var dahMemory = false
    private var lastElement: String? = null

    fun setDitPressed(pressed: Boolean) {
        ditPressed = pressed
        if (pressed) ditMemory = true
    }

    fun setDahPressed(pressed: Boolean) {
        dahPressed = pressed
        if (pressed) dahMemory = true
    }

    fun reset() {
        ditPressed = false
        dahPressed = false
        ditMemory = false
        dahMemory = false
        lastElement = null
    }

    /**
     * Returns the next element to send (".", "-", or null if idle).
     * Call at the end of each element+intra-gap cycle.
     */
    fun nextElement(): String? {
        val choice: String? = when (lastElement) {
            "." -> when {
                dahPressed -> "-"
                mode == KeyerMode.IAMBIC_B && dahMemory -> "-"
                ditPressed -> "."
                else -> null
            }
            "-" -> when {
                ditPressed -> "."
                mode == KeyerMode.IAMBIC_B && ditMemory -> "."
                dahPressed -> "-"
                else -> null
            }
            else -> when {
                ditPressed || ditMemory -> "."
                dahPressed || dahMemory -> "-"
                else -> null
            }
        }

        // Consume memory for the chosen element; latch opposite paddle if currently held during squeeze
        if (choice == ".") {
            ditMemory = false
            if (mode == KeyerMode.IAMBIC_B && dahPressed) {
                dahMemory = true
            } else if (!dahPressed && mode != KeyerMode.IAMBIC_B) {
                dahMemory = false
            }
        } else if (choice == "-") {
            dahMemory = false
            if (mode == KeyerMode.IAMBIC_B && ditPressed) {
                ditMemory = true
            } else if (!ditPressed && mode != KeyerMode.IAMBIC_B) {
                ditMemory = false
            }
        } else {
            ditMemory = false
            dahMemory = false
        }

        lastElement = choice
        return choice
    }
}
