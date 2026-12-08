# Geply

<p align="center">
  <img src="assets/banner.png" alt="Geply Banner" width="80%">
</p>

<p align="center">
  An Android application for location sharing and device utilities through SMS commands.
</p>


[![Latest Release](https://img.shields.io/github/v/release/adammg-tech/Geply)]([https://github.com/adammg-tech/Geply/releases](https://github.com/adammg-tech/Geply/releases/tag/v1.0))
[![Downloads](https://img.shields.io/github/downloads/adammg-tech/Geply/v1.0/total)](https://github.com/adammg-tech/Geply/releases/tag/v1.0)
[![License](https://img.shields.io/github/license/adammg-tech/Geply)](LICENSE)
[![Stars](https://img.shields.io/github/stars/adammg-tech/Geply)](https://github.com/adammg-tech/Geply/stargazers)

[![Obtainium](https://img.shields.io/badge/Obtainium-Get%20updates-blue?logo=android)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.adammg.geply%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fadammg-tech%2FGeply%22%2C%22author%22%3A%22adammg-tech%22%2C%22name%22%3A%22Geply%22%7D)

Geply is an Android application that allows users to request information and perform supported device actions through SMS commands. It provides a password-protected command system, trusted-contact management, location sharing, and device status utilities.

Geply is designed to work through standard SMS messaging, without requiring the other person to have Geply installed or an active mobile data connection for the command exchange.

## Features

### SMS Command System

- Password-protected SMS commands.
- Sender verification through trusted-contact management.
- Case-insensitive command names.
- Automated SMS responses.
- Support for multiple device information and utility commands.

### Location Services

- Request the device's current location.
- Retrieve the last available location.
- Share geographic coordinates.
- Open shared locations through Google Maps.

### Device Information

- Battery information.
- Device and application version.
- Network connectivity status.
- Wi-Fi and Bluetooth status.
- Device availability checks.

### Trusted Contacts

- Manage trusted contacts independently of the Android address book.
- View trusted and untrusted contacts.
- Search contacts.
- Review trusted-contact counts.
- Refresh contact information.

### Activity & Messages

- View command activity.
- Review received requests and sent responses.
- Keep track of supported SMS interactions.

### Additional Utilities

- Remote ringing functionality.
- Device status checks.
- Built-in command help.

## Supported Commands

All commands follow this format:

`GEPLY <password> <command>`

| Command | Description |
|---|---|
| `LOCATE` | Request the current location. |
| `LASTLOC` | Request the last available location. |
| `STATUS` | Check device status. |
| `PING` | Check whether the device responds. |
| `HELP` | Display available commands. |
| `BATTERY` | Retrieve battery information. |
| `COORDS` | Retrieve geographic coordinates. |
| `VERSION` | Retrieve the Geply version. |
| `WIFI` | Check Wi-Fi status. |
| `BLUETOOTH` | Check Bluetooth status. |
| `RING` | Trigger the supported ringing function. |

Commands require the configured password and an authorized sender. Actual availability may depend on Android permissions, device settings, and system restrictions.

## Screenshots

<p align="center">
  <!-- Add screenshots from your repository's screenshot directory. -->
</p>

## Download & Installation

### Download

Download the latest available APK from the official GitHub Releases page.

**[Download Geply](https://github.com/adammg-tech/Geply/releases)**

### Installation

1. Download the APK from the releases page.
2. Open the downloaded APK on your Android device.
3. Allow installation from the selected source if Android requests permission.
4. Complete the installation.
5. Open Geply and complete the initial setup.
6. Grant the permissions required for the features you intend to use.
7. Configure your password and trusted contacts.

Only install APKs from sources you trust.

## Requirements

- Android 8.0 (API 26) or later.
- A device with SMS capability for SMS-based functionality.
- A SIM card and carrier support for sending and receiving SMS.
- Location permissions for location-related commands.
- Contacts permission for address-book integration.
- Additional permissions may be required for individual device utilities.

## How It Works

Geply uses SMS messages as its command and response channel.

1. **Configure** — Set up the application password and trusted contacts.
2. **Send a Command** — An authorized contact sends an SMS using the required command format.
3. **Verify** — Geply checks the sender and command credentials.
4. **Process** — The application performs the requested supported operation.
5. **Respond** — Geply sends an SMS response containing the result.

The application does not require the requesting contact to install Geply.

## Security & Privacy

Geply uses sender authorization and password verification to restrict command processing.

Users should:

- Choose a strong, unique password.
- Share the password only with people they trust.
- Keep their trusted-contact list up to date.
- Review Android permissions granted to the application.
- Avoid sharing location information with untrusted recipients.

Geply requires sensitive Android permissions to provide its functionality. The handling of SMS, contact, and location information is described in the [Privacy Policy](privacy.md).

## Permissions

Depending on enabled features, Geply may request access to:

- **Location** — Retrieve location information.
- **SMS** — Receive, process, and send command messages and responses.
- **Contacts** — Read address-book entries for contact management.
- **Phone State** — Access supported telephony information.
- **Network State** — Check network connectivity.
- **Wi-Fi State** — Check Wi-Fi status.
- **Bluetooth** — Check Bluetooth status.
- **Background Location** — Support location functionality when required outside the foreground.
- **Boot Completed** — Support configured functionality after device restart.
- **Battery Optimization Settings** — Request an exemption where necessary for supported background functionality.

Android may restrict certain operations depending on the operating-system version, manufacturer, and permission settings.

## Compatibility & Limitations

- SMS delivery depends on the mobile carrier and network availability.
- Location accuracy depends on device hardware, location settings, and environmental conditions.
- Background execution is subject to Android restrictions.
- Some device utilities may behave differently across Android versions and manufacturers.
- Geply cannot guarantee that every SMS command will be delivered or processed successfully.

## Built With

- Kotlin
- Android SDK
- Jetpack Compose
- Material 3
- Android location and telephony APIs

Refer to the source code and dependency configuration for the complete list of libraries and implementation details.

## Contributing

Bug reports, suggestions, and contributions are welcome.

### Reporting Issues

When reporting a problem, include:

- Your Android device model.
- Your Android version.
- The Geply version.
- Steps to reproduce the issue.
- Relevant error messages or logs, with personal information removed.

### Submitting Changes

1. Fork the repository.
2. Create a branch for your changes.
3. Implement and test your changes.
4. Submit a pull request describing the changes.

Please avoid including passwords, phone numbers, precise location information, or private SMS content in issues and pull requests.

## License

Geply is licensed under the Apache License 2.0.

See the [LICENSE](LICENSE) file for the complete license text.

Copyright © 2026 adammg-tech.

## Privacy Policy

Read the [Geply Privacy Policy](privacy.md) for information about application permissions and data handling.

## Disclaimer

Geply is provided as-is, without warranties of any kind.

The application depends on Android system capabilities, device permissions, and mobile carrier services. The developer is not responsible for SMS delivery failures, inaccurate location results, or limitations imposed by device manufacturers or network operators.

Geply should only be configured and used with the knowledge and authorization of the device owner and the people whose information is shared.

---

**Geply — Your location, one message away.**
