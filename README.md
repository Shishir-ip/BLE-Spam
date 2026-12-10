# BLE Spam

Bluetooth Low Energy (BLE) advertisement spammer for Android. BLE Spam turns a phone into a BLE peripheral and broadcasts the pairing advertisements that nearby devices react to: Apple Continuity pop-ups on iPhone, Google Fast Pair notifications on Android, Microsoft Swift Pair prompts on Windows, Samsung Easy Setup, Xiaomi Quick Connect and vivo pairing dialogs.

Seven vendor families, more than 750 payloads, per-device targeting and an adjustable broadcast interval, in a minimal black and white interface built with Kotlin and Jetpack Compose.

## Supported protocols

| Family | Protocol | What nearby devices show | Payloads |
| --- | --- | --- | --- |
| iOS | Apple Continuity | AirPods, Beats and AirTag pairing pop-ups, "not your device" prompts, nearby action modals, iCloud service prompts, Handoff and nearby info | 65 |
| Android | Google Fast Pair | Fast Pair notifications for 470 headphone, earbud and speaker models | 470 |
| Windows | Microsoft Swift Pair | Swift Pair notifications for 85 device and headset names | 85 |
| Samsung | Samsung Easy Setup | Galaxy Buds and Galaxy Watch setup prompts | 78 |
| Xiaomi | Xiaomi Quick Connect | MIUI quick connect prompts | generated per packet |
| vivo | vivo / iQOO | TWS earbud and gamepad pairing prompts | 58 |
| Phantom | Adapter name rotation | Rotates the phone's visible Bluetooth name through ten decoys | 10 |

## Features

- **Seven vendor families** — iOS, Samsung, Android, Windows, Xiaomi, vivo and a generic name rotator
- **Per-vendor modes** — pairing prompts, action modals, cloud service spoofs, Fast Pair, Swift Pair, Quick Connect and more
- **Single device targeting** — pick one specific product instead of a random pool, with search
- **Everything mode** — cycles through every payload the app knows
- **Adjustable interval** — 10 ms to 1000 ms, set with a stepper or a slider
- **Live status** — animated signal meter, packet counter and an ongoing notification with a stop action
- **Themes** — light, dark or follow the system
- **Haptics** — tactile feedback on every press, toggle and navigation step
- **In-app updates** — checks the releases, downloads with a progress bar and hands off to the system installer

## How it works

The app puts the phone's Bluetooth radio into peripheral mode and broadcasts advertisement packets that carry the same identifiers real accessories use. Nearby devices that speak these protocols react the way they would to a real product. The app never pairs with anything and never exchanges data, it only sends advertisements.

Extended advertising is used when the radio supports it and falls back to legacy advertising when it does not. How many advertisements can run at the same time depends on the device.

## Requirements

- Android 8.0 (API 26) or newer
- A device with Bluetooth Low Energy advertising support

## Download

Grab the latest signed APK from the [releases page](https://github.com/Shishir-ip/BLE-Spam/releases/latest). Android asks for permission to install from this source the first time.

## Building

```bash
git clone https://github.com/Shishir-ip/BLE-Spam.git
cd BLE-Spam
./gradlew :app:assembleRelease
```

Release signing is read from `keystore.properties` in the project root. When the file is absent the release variant is built unsigned, so a fresh clone always compiles.

```properties
storeFile=../keystore/blespam-release.jks
storePassword=your-store-password
keyAlias=blespam
keyPassword=your-key-password
```

## Permissions

| Permission | Why |
| --- | --- |
| `BLUETOOTH_ADVERTISE` | Broadcast advertisements |
| `BLUETOOTH_CONNECT` | Read and set the adapter name |
| `POST_NOTIFICATIONS` | Show the broadcast status notification |
| `INTERNET` | Check for updates |
| `REQUEST_INSTALL_PACKAGES` | Install a downloaded update |
| `VIBRATE` | Haptic feedback |

## Disclaimer

This project is intended for testing, research and educational use on devices and networks you own or have permission to test. Use it responsibly.

## Credit

Built by [Shishir-ip](https://github.com/Shishir-ip).
