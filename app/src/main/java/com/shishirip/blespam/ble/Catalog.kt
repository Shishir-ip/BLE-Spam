package com.shishirip.blespam.ble

import android.bluetooth.le.AdvertiseData
import android.content.Context

/** Vendor families the app can imitate. */
enum class Platform(val title: String, val tagline: String) {
    IOS("iOS", "Continuity prompts"),
    SAMSUNG("Samsung", "Easy Setup prompts"),
    ANDROID("Android", "Fast Pair prompts"),
    WINDOWS("Windows", "Swift Pair prompts"),
    XIAOMI("Xiaomi", "Quick Connect prompts"),
    VIVO("Vivo", "Earbuds and gamepads"),
    PHANTOM("Phantom", "Adapter name rotation")
}

/** A single switch the user can flip on the main screen. */
data class SpamMode(
    val id: String,
    val title: String,
    val detail: String,
    val factory: (Context) -> BleSpammer
)

/** A mode restricted to one specific device or prompt. */
data class DeviceOption(
    val id: String,
    val title: String,
    val detail: String,
    val factory: (Context) -> BleSpammer
)

data class DeviceGroup(
    val title: String,
    val options: List<DeviceOption>
)

data class ModeGroup(
    val platform: Platform,
    val modes: List<SpamMode>
)

/** Everything the UI needs to know about the available modes. */
object Catalog {

    private val phantomNames = listOf(
        "iPhone 16 Pro Max",
        "Galaxy S25 Ultra",
        "Pixel 9 Pro",
        "MacBook Pro",
        "iPad Air",
        "AirPods Pro",
        "Sony WH-1000XM5",
        "Bose QuietComfort Ultra",
        "Tesla Model 3",
        "Surface Laptop"
    )

    val groups: List<ModeGroup> = listOf(
        ModeGroup(
            Platform.IOS,
            listOf(
                SpamMode("ios.pairing", "Pairing", "Headphone and tracker pop-ups") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleProximityPair(AppleData.hardware.random()) },
                        Payloads.appleScanResponse(),
                        jitter = true
                    )
                },
                SpamMode("ios.notyourdevice", "Not your device", "Spoofed ownership prompts") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleNotYourDevice(AppleData.hardware.random()) },
                        Payloads.appleScanResponse(),
                        jitter = true
                    )
                },
                SpamMode("ios.action", "Action modal", "Nearby action dialogs") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleNearbyAction(AppleData.actions.random(), crash = false) },
                        jitter = true
                    )
                },
                SpamMode("ios.crash", "Crash", "Oversized action payloads") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleNearbyAction(AppleData.actions.random(), crash = true) },
                        jitter = true
                    )
                },
                SpamMode("ios.icloud", "iCloud spoof", "Fake iCloud service prompts") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleCloudService(AppleData.cloudServices.random()) },
                        jitter = true
                    )
                },
                SpamMode("ios.nearbyinfo", "Nearby info", "Handoff and continuity prompts") { context ->
                    GeneratedSpammer(
                        context,
                        { Payloads.appleNearbyInfo(AppleData.nearbyInfoServices.random()) },
                        jitter = true
                    )
                }
            )
        ),
        ModeGroup(
            Platform.SAMSUNG,
            listOf(
                SpamMode("samsung.watch", "Watch", "Galaxy Watch setup prompts") { context ->
                    PoolSpammer(context, SamsungData.watches.map { Payloads.samsungWatch(it) })
                },
                SpamMode("samsung.earbuds", "Earbuds", "Galaxy Buds setup prompts") { context ->
                    PoolSpammer(
                        context,
                        SamsungData.earbuds.map { Payloads.samsungEarbuds(it) },
                        Payloads.samsungScanResponse()
                    )
                }
            )
        ),
        ModeGroup(
            Platform.ANDROID,
            listOf(
                SpamMode("android.fastpair", "Fast Pair", "Google Fast Pair notifications") { context ->
                    // Fast Pair seekers only read legacy advertisements, so this
                    // pool must never be sent as an extended advertising set.
                    PoolSpammer(context, FastPairData.models.map { Payloads.fastPair(it) }, legacyOnly = true)
                }
            )
        ),
        ModeGroup(
            Platform.WINDOWS,
            listOf(
                SpamMode("windows.swiftpair", "Swift Pair", "Windows pairing notifications") { context ->
                    val extended = BleAdvertiser.extendedAvailable(context)
                    val pool = SwiftPairData.deviceNames.map { Payloads.swiftPairDevice(it, extended) } +
                        SwiftPairData.headsetNames.map { Payloads.swiftPairHeadset(it, extended) }
                    PoolSpammer(context, pool)
                }
            )
        ),
        ModeGroup(
            Platform.XIAOMI,
            listOf(
                SpamMode("xiaomi.quickconnect", "Quick Connect", "MIUI quick connect prompts") { context ->
                    GeneratedSpammer(context, { Payloads.xiaomiQuickConnect() })
                }
            )
        ),
        ModeGroup(
            Platform.VIVO,
            listOf(
                SpamMode("vivo.earbuds", "Earbuds", "vivo and iQOO TWS prompts") { context ->
                    VivoEarbudSpammer(context, VivoData.earbuds)
                },
                SpamMode("vivo.gamepad", "Gamepad", "HID gamepad prompts") { context ->
                    VivoGamepadSpammer(context, VivoData.gamepadNames)
                }
            )
        ),
        ModeGroup(
            Platform.PHANTOM,
            listOf(
                SpamMode("phantom.names", "Name rotation", "Cycles the adapter name") { context ->
                    NameRotationSpammer(context, phantomNames)
                }
            )
        )
    )

    val everything: SpamMode = SpamMode(
        id = "mix.everything",
        title = "Everything",
        detail = "Cycles through every payload the app knows"
    ) { context ->
        val extended = BleAdvertiser.extendedAvailable(context)
        val prepared: List<AdvertiseData> = buildList {
            addAll(SamsungData.watches.map { Payloads.samsungWatch(it) })
            addAll(SamsungData.earbuds.map { Payloads.samsungEarbuds(it) })
            addAll(SwiftPairData.deviceNames.map { Payloads.swiftPairDevice(it, extended) })
            addAll(SwiftPairData.headsetNames.map { Payloads.swiftPairHeadset(it, extended) })
        }
        val legacy: List<AdvertiseData> = FastPairData.models.map { Payloads.fastPair(it) }
        val generated: MutableList<() -> AdvertiseData> = mutableListOf()
        AppleData.hardware.forEach { hardware ->
            generated.add({ Payloads.appleProximityPair(hardware) })
            generated.add({ Payloads.appleNotYourDevice(hardware) })
        }
        AppleData.actions.forEach { action ->
            generated.add({ Payloads.appleNearbyAction(action, crash = false) })
            generated.add({ Payloads.appleNearbyAction(action, crash = true) })
        }
        AppleData.cloudServices.forEach { service ->
            generated.add({ Payloads.appleCloudService(service) })
        }
        AppleData.nearbyInfoServices.forEach { service ->
            generated.add({ Payloads.appleNearbyInfo(service) })
        }
        generated.add({ Payloads.xiaomiQuickConnect() })
        EverythingSpammer(context, prepared, generated, legacy)
    }

    fun modesFor(platform: Platform): List<SpamMode> =
        groups.firstOrNull { it.platform == platform }?.modes.orEmpty()

    fun allModes(): List<SpamMode> = groups.flatMap { it.modes }

    fun deviceGroups(platform: Platform): List<DeviceGroup> = when (platform) {
        Platform.IOS -> listOf(
            DeviceGroup(
                "Headphones and trackers",
                AppleData.hardware.map { hardware ->
                    DeviceOption("ios.pairing.${hardware.id}", hardware.name, hardware.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleProximityPair(hardware) },
                            Payloads.appleScanResponse(),
                            jitter = true
                        )
                    }
                }
            ),
            DeviceGroup(
                "Not your device",
                AppleData.hardware.map { hardware ->
                    DeviceOption("ios.notyourdevice.${hardware.id}", hardware.name, hardware.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleNotYourDevice(hardware) },
                            Payloads.appleScanResponse(),
                            jitter = true
                        )
                    }
                }
            ),
            DeviceGroup(
                "Action modals",
                AppleData.actions.map { action ->
                    DeviceOption("ios.action.${action.id}", action.name, action.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleNearbyAction(action, crash = false) },
                            jitter = true
                        )
                    }
                }
            ),
            DeviceGroup(
                "Crash",
                AppleData.actions.map { action ->
                    DeviceOption("ios.crash.${action.id}", action.name, action.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleNearbyAction(action, crash = true) },
                            jitter = true
                        )
                    }
                }
            ),
            DeviceGroup(
                "iCloud services",
                AppleData.cloudServices.map { service ->
                    DeviceOption("ios.icloud.${service.id}", service.name, service.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleCloudService(service) },
                            jitter = true
                        )
                    }
                }
            ),
            DeviceGroup(
                "Nearby info",
                AppleData.nearbyInfoServices.map { service ->
                    DeviceOption("ios.nearbyinfo.${service.id}", service.name, service.id) { context ->
                        GeneratedSpammer(
                            context,
                            { Payloads.appleNearbyInfo(service) },
                            jitter = true
                        )
                    }
                }
            )
        )

        Platform.SAMSUNG -> listOf(
            DeviceGroup(
                "Earbuds",
                SamsungData.earbuds.map { unit ->
                    DeviceOption("samsung.earbuds.${unit.id}", unit.name, unit.id) { context ->
                        PoolSpammer(
                            context,
                            listOf(Payloads.samsungEarbuds(unit)),
                            Payloads.samsungScanResponse()
                        )
                    }
                }
            ),
            DeviceGroup(
                "Watches",
                SamsungData.watches.map { unit ->
                    DeviceOption("samsung.watch.${unit.id}", unit.name, unit.id) { context ->
                        PoolSpammer(context, listOf(Payloads.samsungWatch(unit)))
                    }
                }
            )
        )

        Platform.ANDROID -> listOf(
            DeviceGroup(
                "Fast Pair models",
                FastPairData.models.map { model ->
                    DeviceOption("android.fastpair.${model.id}", model.name, model.id) { context ->
                        PoolSpammer(context, listOf(Payloads.fastPair(model)), legacyOnly = true)
                    }
                }
            )
        )

        Platform.WINDOWS -> listOf(
            DeviceGroup(
                "Devices",
                SwiftPairData.deviceNames.map { name ->
                    DeviceOption("windows.device.$name", name, "Device") { context ->
                        PoolSpammer(
                            context,
                            listOf(Payloads.swiftPairDevice(name, BleAdvertiser.extendedAvailable(context)))
                        )
                    }
                }
            ),
            DeviceGroup(
                "Headsets",
                SwiftPairData.headsetNames.map { name ->
                    DeviceOption("windows.headset.$name", name, "Headset") { context ->
                        PoolSpammer(
                            context,
                            listOf(Payloads.swiftPairHeadset(name, BleAdvertiser.extendedAvailable(context)))
                        )
                    }
                }
            )
        )

        Platform.XIAOMI -> listOf(
            DeviceGroup(
                "Quick Connect",
                listOf(
                    DeviceOption("xiaomi.quickconnect", "Quick Connect", "Randomised") { context ->
                        GeneratedSpammer(context, { Payloads.xiaomiQuickConnect() })
                    }
                )
            )
        )

        Platform.VIVO -> listOf(
            DeviceGroup(
                "Earbuds",
                VivoData.earbuds.map { earbud ->
                    DeviceOption("vivo.earbuds.${earbud.modelId}", earbud.name, "Model ${earbud.modelId}") { context ->
                        VivoEarbudSpammer(context, listOf(earbud))
                    }
                }
            ),
            DeviceGroup(
                "Gamepads",
                VivoData.gamepadNames.map { name ->
                    DeviceOption("vivo.gamepad.$name", name, "Gamepad") { context ->
                        VivoGamepadSpammer(context, listOf(name))
                    }
                }
            )
        )

        Platform.PHANTOM -> listOf(
            DeviceGroup(
                "Names",
                phantomNames.map { name ->
                    DeviceOption("phantom.name.$name", name, "Name") { context ->
                        NameRotationSpammer(context, listOf(name))
                    }
                }
            )
        )
    }
}
