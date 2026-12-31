## Screenshots

| Ready | Connecting | Car brand |
|---|---|---|
| ![Home, ready to connect](https://raw.githubusercontent.com/hungnq131193-ux/CarLink/{{TAG}}/docs/screenshots/home/home_ready-phone_tablet_dark.webp) | ![Connecting by cable](https://raw.githubusercontent.com/hungnq131193-ux/CarLink/{{TAG}}/docs/screenshots/home/home_connecting-carplay-usb_tablet_dark.webp) | ![Setup: what the screen is in](https://raw.githubusercontent.com/hungnq131193-ux/CarLink/{{TAG}}/docs/screenshots/setup/setup_device-car_tablet_dark.webp) |

More in the [screenshot gallery](https://github.com/hungnq131193-ux/CarLink/tree/{{TAG}}/docs/screenshots).

## Download and install

**Which APK?** Most car stereos and tablets: the **arm64-v8a** one. Older 32-bit stereos:
**armeabi-v7a** (take it if the arm64-v8a one says "App not installed"). Intel stereos: **x86**.
Not sure: **{{APK}}** works on all of them; it is only larger. You need only one file. The small
`.sha256` file is for older CarLink versions updating themselves; you can ignore it.

1. On the car stereo or tablet, download the APK from the assets below.
2. Open it and allow installing apps from your browser or file manager when Android asks.
3. Open CarLink and follow the first-time setup. Then plug in your phone, or pair it once over
   Bluetooth for wireless.

After that, CarLink finds new releases itself, downloads the APK that matches the stereo and asks
before installing it (Settings › About › Check for updates).

**Needs:** Android 7.1 or newer (ARM or x86) on the stereo or tablet. An iPhone gets CarPlay, an
Android phone gets Android Auto. Wireless needs Bluetooth and Wi-Fi on both sides; USB needs only
the cable.

## Verify the download

- SHA-256 of each APK: GitHub shows it next to the file, in the assets below
- Signing certificate SHA-256: `13:5C:66:D7:AB:E9:80:DD:D2:15:1F:B8:77:E2:FC:3D:78:99:D7:56:F0:BE:A1:CD:55:6E:6C:CC:E6:89:85:FF`

Every CarLink release is signed with this certificate, and the in-app updater installs only APKs
signed with it. Check with `sha256sum <file>` and `apksigner verify --print-certs <file>`.

## CarPlay notice

This build carries **no CarPlay accessory identity**. CarPlay therefore works only on a stereo with an MFi
chip that CarLink can use. Android Auto needs nothing of the kind. CarLink is not an Apple-certified product.

## Source and license

Source for this release: [{{TAG}}](https://github.com/hungnq131193-ux/CarLink/tree/{{TAG}}).
CarLink is AGPL-3.0. It is built on [DiPlay](https://github.com/shihabal3amri/DiPlay) (CarPlay,
GPL-3.0) and [DiAuto](https://github.com/shihabal3amri/DiAuto) (Android Auto, AGPL-3.0).
CarLink is not affiliated with Apple or Google; CarPlay is a trademark of Apple Inc. and Android
Auto a trademark of Google LLC.

Found a problem? See [troubleshooting](https://github.com/hungnq131193-ux/CarLink/blob/main/docs/TROUBLESHOOTING.md),
or tap **Report on GitHub** in CarLink (Home or Diagnostics) to open an issue with the log and the error filled in.
