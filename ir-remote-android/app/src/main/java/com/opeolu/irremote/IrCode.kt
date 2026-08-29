package com.opeolu.irremote

import org.json.JSONArray
import org.json.JSONObject

enum class Protocol { NEC, RAW }

data class IrCode(
    val name: String,
    val section: String,       // "tv" | "ac" | "other"
    val protocol: Protocol,
    val address: Int = 0,      // used when protocol == NEC (0-255)
    val command: Int = 0,      // used when protocol == NEC (0-255)
    val rawPattern: IntArray = IntArray(0) // used when protocol == RAW, us durations, all positive
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("section", section)
        put("protocol", protocol.name)
        put("address", address)
        put("command", command)
        put("raw", JSONArray(rawPattern.toList()))
    }

    companion object {
        fun fromJson(o: JSONObject): IrCode {
            val rawArr = o.optJSONArray("raw")
            val raw = IntArray(rawArr?.length() ?: 0) { i -> rawArr!!.getInt(i) }
            return IrCode(
                name = o.getString("name"),
                section = o.getString("section"),
                protocol = Protocol.valueOf(o.getString("protocol")),
                address = o.optInt("address", 0),
                command = o.optInt("command", 0),
                rawPattern = raw
            )
        }
    }
}

/**
 * NEC IR protocol: 9ms lead mark, 4.5ms lead space, 32 bits
 * (address, ~address, command, ~command) LSB first, each bit a 562us
 * mark + 562us (0) or 1687us (1) space, trailing 562us mark.
 * Open, widely published consumer-IR timing spec.
 *
 * ConsumerIrManager.transmit() takes an int[] pattern where entries
 * alternate on/off durations (all positive, us), starting with "on".
 */
object NecProtocol {
    const val CARRIER_HZ = 38000

    private const val UNIT = 562
    private const val LEAD_MARK = 16 * UNIT
    private const val LEAD_SPACE = 8 * UNIT
    private const val BIT_MARK = UNIT
    private const val ZERO_SPACE = UNIT
    private const val ONE_SPACE = 3 * UNIT

    fun encode(address: Int, command: Int): IntArray {
        val out = ArrayList<Int>()
        out.add(LEAD_MARK)
        out.add(LEAD_SPACE)

        val addr = address and 0xFF
        val addrInv = addr.inv() and 0xFF
        val cmd = command and 0xFF
        val cmdInv = cmd.inv() and 0xFF

        val frame = addr or (addrInv shl 8) or (cmd shl 16) or (cmdInv shl 24)

        for (b in 0 until 32) {
            val bit = (frame shr b) and 1
            out.add(BIT_MARK)
            out.add(if (bit == 1) ONE_SPACE else ZERO_SPACE)
        }
        out.add(BIT_MARK)

        return out.toIntArray()
    }
}
