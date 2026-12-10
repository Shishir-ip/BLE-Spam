package com.shishirip.blespam.ble

/** Static tables describing Apple Continuity advertisement identifiers. */
object AppleData {

    data class Hardware(val id: String, val name: String, val colors: List<String>)

    val hardware = listOf(
        Hardware("0E20", "AirPods Pro", listOf("00")),
        Hardware("1420", "AirPods Pro 2nd Gen", listOf("00")),
        Hardware("2420", "AirPods Pro 2nd Gen USB-C", listOf("00")),
        Hardware("2820", "AirPods 4 ANC", listOf("00")),
        Hardware("2920", "AirPods 4", listOf("00")),
        Hardware("2B20", "AirPods Max USB-C", listOf("00")),
        Hardware("2C20", "Beats Powerbeats Pro 2", listOf("00")),
        Hardware("0620", "Beats Solo 3", listOf("00", "01", "06", "07", "08", "09", "0E", "0F", "12", "13", "14", "15", "1D", "20", "21", "22", "23", "25", "2A", "2E", "3D", "3E", "3F", "40", "5B", "5C")),
        Hardware("0A20", "AirPods Max", listOf("00", "02", "03", "0F", "11")),
        Hardware("1020", "Beats Flex", listOf("00", "01")),
        Hardware("0055", "AirTag", listOf("00")),
        Hardware("0030", "Hermes AirTag", listOf("00")),
        Hardware("0220", "AirPods", listOf("00")),
        Hardware("0F20", "AirPods 2nd Gen", listOf("00")),
        Hardware("1320", "AirPods 3rd Gen", listOf("00")),
        Hardware("0320", "Powerbeats 3", listOf("00", "01", "0B", "0C", "0D", "12", "13", "14", "15", "17")),
        Hardware("0B20", "Powerbeats Pro", listOf("00", "02", "03", "04", "05", "06", "0B", "0D")),
        Hardware("0C20", "Beats Solo Pro", listOf("00", "01")),
        Hardware("1120", "Beats Studio Buds", listOf("00", "01", "02", "03", "04", "06")),
        Hardware("0520", "Beats X", listOf("00", "01", "02", "05", "1D", "25")),
        Hardware("0920", "Beats Studio 3", listOf("00", "01", "02", "03", "18", "19", "25", "26", "27", "28", "29", "42", "43")),
        Hardware("1720", "Beats Studio Pro", listOf("00", "01")),
        Hardware("1220", "Beats Fit Pro", listOf("00", "01", "02", "03", "04", "05", "06", "07", "08", "09")),
        Hardware("1620", "Beats Studio Buds+", listOf("00", "01", "02", "03", "04")),
        Hardware("2520", "Beats Solo 4", listOf("00", "01", "02", "03")),
        Hardware("2620", "Beats Solo Buds", listOf("00", "01", "02", "03", "04")),
        Hardware("2F20", "Powerbeats Fit", listOf("00", "01", "02", "03")),
    )

    val airTags = setOf("AirTag", "Hermes AirTag")

    data class Action(val id: String, val name: String)

    val actions = listOf(
        Action("13", "AppleTV AutoFill"),
        Action("27", "AppleTV Connecting..."),
        Action("20", "Join This AppleTV?"),
        Action("19", "AppleTV Audio Sync"),
        Action("1E", "AppleTV Color Balance"),
        Action("09", "Setup New iPhone"),
        Action("02", "Transfer Phone Number"),
        Action("0B", "HomePod Setup"),
        Action("01", "Setup New AppleTV"),
        Action("06", "Pair AppleTV"),
        Action("0D", "HomeKit AppleTV Setup"),
        Action("2B", "AppleID for AppleTV?"),
        Action("05", "Apple Watch"),
        Action("24", "Apple Vision Pro"),
        Action("2F", "Connect to other Device"),
        Action("21", "Software Update"),
        Action("2E", "Unlock with Apple Watch"),
        Action("25", "AirDrop Sidecar"),
        Action("2C", "Vision Pro Setup"),
    )

    data class Service(val id: String, val name: String)

    val cloudServices = listOf(
        Service("01", "iCloud Keychain"),
        Service("02", "iCloud Photos"),
        Service("03", "iCloud Drive"),
        Service("04", "Find My"),
        Service("05", "iCloud Backup"),
        Service("06", "iCloud Mail"),
        Service("07", "iCloud Contacts"),
        Service("08", "iCloud Calendar"),
        Service("09", "iCloud Notes"),
        Service("0A", "iCloud Reminders"),
        Service("0B", "Sign in with Apple"),
        Service("0C", "Apple ID Verification"),
        Service("0D", "iCloud Settings"),
        Service("0E", "Two-Factor Auth"),
    )

    val nearbyInfoServices = listOf(
        Service("01", "Nearby Info - General"),
        Service("02", "Nearby Info - iCloud"),
        Service("03", "Nearby Info - Handoff"),
        Service("04", "Nearby Info - Continuity Camera"),
        Service("05", "Nearby Info - Sidecar"),
    )
}
