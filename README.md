# BLE Spam

A minimal Android utility that broadcasts Bluetooth Low Energy pairing advertisements to nearby devices. Built with Jetpack Compose in a strict black and white palette.

## Features

- **Seven vendor families** — iOS, Samsung, Android, Windows, Xiaomi, vivo and a generic name rotator
- **Per-vendor modes** — pairing prompts, action modals, cloud service spoofs, Fast Pair, Swift Pair, Quick Connect and more
- **Single device targeting** — pick one specific product instead of a random pool
- **Everything mode** — cycles through every payload the app knows
- **Adjustable interval** — 10 ms to 1000 ms, set with a stepper or a slider
- **Live status** — animated signal meter, packet counter and an ongoing notification with a stop action
- **Themes** — light, dark or follow the system
- **Haptics** — tactile feedback on every press, toggle and navigation step
- **In-app updates** — checks the releases, downloads with a progress bar and hands off to the system installer

## Requirements

- Android 8.0 (API 26) or newer
- A device with Bluetooth Low Energy advertising support

## Download

Grab the latest signed build from the [releases page](https://github.com/Shishir-ip/BLE-Spam/releases).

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
