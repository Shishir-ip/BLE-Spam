package com.shishirip.blespam.ble

import java.util.Random

/** Small helpers for turning hex literals into byte arrays and back. */
object Hex {

    private val random = Random()

    fun bytes(hex: String): ByteArray {
        val clean = hex.removePrefix("0x").removePrefix("0X").replace(" ", "").uppercase()
        require(clean.length % 2 == 0) { "Odd length hex: $hex" }
        return ByteArray(clean.length / 2) { index ->
            val offset = index * 2
            val high = Character.digit(clean[offset], 16)
            val low = Character.digit(clean[offset + 1], 16)
            require(high >= 0 && low >= 0) { "Invalid hex: $hex" }
            ((high shl 4) or low).toByte()
        }
    }

    fun randomBytes(length: Int): ByteArray = ByteArray(length).also { random.nextBytes(it) }

    fun randomHex(byteCount: Int): String = randomBytes(byteCount).toHex()

    fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    fun byte(value: Int): String = "%02X".format(value and 0xFF)

    fun word(value: Int): String = "%04X".format(value and 0xFFFF)

    fun nextInt(bound: Int): Int = random.nextInt(bound)
}
