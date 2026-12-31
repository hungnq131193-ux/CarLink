<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/carlink-mark-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/carlink-mark-light.svg">
  <img alt="CarLink logo" src="docs/assets/carlink-mark-light.svg" width="72">
</picture>

# CarLink VN

**CarPlay and Android Auto in one free app, for Android car stereos and tablets.**

Connect your phone by cable or wirelessly. No dongle to buy, no account, no ads.

*Bản riêng của [CarLink](https://github.com/F-e-n-y-x/CarLink), có tiếng Việt, cài song song với bản gốc.*

<a href="https://github.com/hungnq131193-ux/CarLink/releases/latest"><img src="docs/assets/readme/download.webp" width="300" alt="Download CarLink for your stereo"></a>

Needs Android 7.1 or newer on the stereo.<br>
[Does it fit my stereo?](#does-it-fit-your-stereo) · [How to install](#install) · [Get help](#faq) ·
[CarPlay notice](#carplay-notice)

<picture>
  <source media="(max-width: 600px)" srcset="docs/assets/readme/hero-phone.webp">
  <img src="docs/assets/readme/hero.webp" width="838" alt="A car's dashboard at dusk. The stereo shows CarLink: Connect Sara's iPhone? with a Connect button, and a list with an iPhone and an Android phone.">
</picture>

[![Latest release](https://img.shields.io/github/v/release/hungnq131193-ux/CarLink?label=release)](https://github.com/hungnq131193-ux/CarLink/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/hungnq131193-ux/CarLink/total)](https://github.com/hungnq131193-ux/CarLink/releases)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)

</div>

## Khác gì bản gốc / What is different here

- **Cài song song:** gói `vn.carlink.app`, khóa ký riêng, tự cập nhật từ kho này. Không cần gỡ CarLink gốc
  (`com.carlink.app`); chỉ nên mở một app chiếu tại một thời điểm.
- **Car Link 2.0 của đầu xe FYT:** không cần ADB: ghép nối điện thoại với Bluetooth của chính màn hình, CarLink tự ngắt điện thoại khỏi mô-đun của đầu xe khi kết nối, tự ghép nối lại nếu điện thoại đã quên màn hình, và luôn trả lời kết nối âm thanh cuộc gọi của điện thoại khi đang mở (chưa xác nhận trên xe). Chỉ cài CarLink trên đầu xe, không cần cài trên điện thoại. Có ADB hoặc root, CarLink còn có thể *tạm dừng* Car Link 2.0 khi đang kết nối rồi bật lại.
- **Hình mặc định nhỏ hơn** để thấy nhiều nội dung hơn. Đổi ở Cài đặt › Hiển thị hoặc nút nổi.
- **Tiếng Việt**, theo ngôn ngữ của đầu Android. Màn hình CarPlay / Android Auto theo ngôn ngữ của điện thoại.
- **Âm lượng và độ sáng** ngay trong bảng của nút nổi.

Bản phát hành do GitHub Actions kiểm tra, build và ký ([cách làm](docs/RELEASING.md)).

## <a name="features"></a>What it does

- **Knows your phone.** An iPhone gets CarPlay. An Android phone gets Android Auto.
- **Works without a router.** Wireless uses a direct Wi-Fi link between the phone and the stereo.
  A cable works too.
- **Connects again by itself.** Plug the phone in, or open CarLink, and the last phone connects.
- **Shares the car.** Change to another phone from a small button on top of CarPlay or
  Android Auto.
- **Learns your steering-wheel buttons** for calls, music and the voice assistant.
- **Helps when something fails.** It says what is wrong, and one button tries the most likely fix.
- **Runs on cheap stereos.** Weak hardware gets a lighter look, from 1024×600 screens to very wide ones.

<p align="center">
  <a href="docs/screenshots/home/home_connected-carplay_car-landscape_dark.webp"><img src="docs/screenshots/home/home_connected-carplay_car-landscape_dark.webp" width="410" alt="CarPlay is running with Sara's iPhone over Wi-Fi Direct. The Android phone is one tap away: Switch"></a>
  <a href="docs/screenshots/switcher/switcher_panel_car-landscape_dark.webp"><img src="docs/screenshots/switcher/switcher_panel_car-landscape_dark.webp" width="410" alt="The small CarLink button over a map, with its panel open: switch phone, dimmer, picture size, stereo apps, disconnect"></a>
</p>

The screens are the app's own, rendered with sample data. The car around the first one is drawn.
Version 1.0.18 and older look different. [See every screen](docs/screenshots/README.md).

## <a name="requirements"></a><a name="what-works-and-whats-tested"></a>Does it fit your stereo?

You need two things:

1. **A screen with Android 7.1 or newer:** a car stereo, a tablet, or an old phone used as the car's
   screen. Look in its Android settings, under "About". Some stereos show a newer number than they
   really have.
2. **An iPhone or an Android phone,** with a USB cable that carries data. For wireless, turn on
   Bluetooth and Wi-Fi on both.

**The cable is the safest start.** Wireless depends more on the stereo. Many cheap stereos (FYT and
ZLink types) use a separate Bluetooth chip. CarLink can use some of these chips, but not all.

Drivers told us these work:

| Stereo | iPhone | Android phone |
|:---|:---|:---|
| FYT UIS7862, Android 10 | Wireless | No report |
| MediaTek MT8768 with ZLink, Android 14 | Cable, wireless | No report |
| Rockchip PX5, Android 8.1 | Cable | No report |
| AutoChips AC8227L, Android 8.1 | No report | Cable |
| Changan Oshan X7 screen, Android 9 | Cable | Cable, wireless* |
| Topway UMS512 with ZLink 5, Android 10 | Wireless* | Cable, wireless* |
| Topway Allwinner T3, Android 8.1, rooted | Wireless* | Wireless* |

\* With version 1.1.0 or newer. Most rows are one driver's report, so yours may behave
differently.

We also tested a Redmi Pad Pro tablet: CarPlay and Android Auto, by cable and over Wi-Fi Direct
([times](docs/USER_GUIDE.md#connection-times)). Your stereo is not here? Try it, and
[tell us how it went](https://github.com/hungnq131193-ux/CarLink/issues/new/choose).

## CarPlay notice

> [!WARNING]
> CarLink is **not an Apple-certified product**. The APKs released here carry **no CarPlay accessory
> identity**, so CarPlay works only on a stereo with an MFi chip that CarLink can use
> ([building](docs/BUILDING.md#carplay-authentication-files-not-in-git)). Android Auto does not depend on it.

## Install

Install CarLink on the **stereo**, not on your phone.

1. **Download.** On the stereo, open the
   [latest release](https://github.com/hungnq131193-ux/CarLink/releases/latest) and download the `.apk`
   file. No internet there? Use a computer and a USB stick.
2. **Open the file.** Android asks if this browser or file manager may install apps. Allow it, go
   back, and tap **Install**.
3. **Open CarLink** and answer its questions. It takes about two minutes.
4. **Connect your phone.** Plug it in. For wireless, open Bluetooth on the phone and tap the name
   that CarLink shows. Keep the phone unlocked and accept the question on its screen.

**Which file?** If the release has only one APK, take that one. If there are several:

| File name ends with | For |
|:---|:---|
| `arm64-v8a.apk` | Most stereos and tablets |
| `armeabi-v7a.apk` | Older 32-bit stereos. Try it if you see "App not installed" |
| `x86.apk` | Stereos with an Intel chip |
| only the version number | All of them. Larger, always right |

<details>
<summary><b>Google Play Protect shows a warning</b></summary>

<br>

CarLink is not in the Play Store, so Play Protect may call it unknown or "harmful". Check the file
as described below if you want to be sure, then tap **More details › Install anyway**.

</details>

<details>
<summary><b>Check that the file is genuine</b></summary>

<br>

GitHub shows the SHA-256 of every file next to it in the release. This must print the same one:

```sh
sha256sum CarLink-X.Y.Z.apk
```

The package is `vn.carlink.app`, signed with this repository's own release key. The certificate's SHA-256:

```
13:5C:66:D7:AB:E9:80:DD:D2:15:1F:B8:77:E2:FC:3D:78:99:D7:56:F0:BE:A1:CD:55:6E:6C:CC:E6:89:85:FF
```

The [user guide](docs/USER_GUIDE.md#install) shows how to check it with `apksigner`. An APK signed
with another key is not an official build and cannot update CarLink.

</details>

<details>
<summary><b>Install with Obtainium</b></summary>

<br>

[Obtainium](https://github.com/ImranR98/Obtainium) follows CarLink's releases on GitHub and installs
new ones. Tap **Add app** and paste `https://github.com/hungnq131193-ux/CarLink`, or open
`obtainium://add/https://github.com/hungnq131193-ux/CarLink` on a device that has Obtainium
([deep links](https://wiki.obtainium.imranr.dev/deep_links/)). If it asks which APK, choose as above.

</details>

<a name="first-time-setup"></a><a name="updates"></a>**After that:** the user guide explains [setup step by step](docs/USER_GUIDE.md#first-time-setup) and
[updates](docs/USER_GUIDE.md#updates). CarLink looks for new versions itself, checks them, and asks
before it installs one.

## FAQ

**Something doesn't work.** See [troubleshooting](docs/TROUBLESHOOTING.md) for every message
Home shows. Still stuck? Tap **Report on GitHub** in CarLink's Diagnostics. It fills in the details
for you. You need a GitHub account to send it. You can also use **Share log** and
[open an issue](https://github.com/hungnq131193-ux/CarLink/issues/new/choose) yourself.

**Wireless doesn't connect.** Tap the blue button on the screen first. If CarLink says "Wireless isn't
available on this stereo yet", use a cable and
[read why](docs/TROUBLESHOOTING.md#while-connecting).

**My stereo already has ZLink or Car Link 2.0.** You can keep both, but that app may take the phone
first. CarLink warns you and shows where to turn it off, if the stereo allows it.

**How is CarLink different from ZLink, Car Link 2.0, Autokit or Headunit Reloaded?** CarLink is
free, open source, and does both CarPlay and Android Auto without extra hardware or an activation
code. ZLink and Car Link 2.0 are closed apps that come with many stereos. Autokit belongs to
Carlinkit dongles, which you buy. Headunit Reloaded is for Android Auto only.

**Does it start by itself when the car starts?** Turn on **Settings › Connection › Start when the
car turns on**. Some stereos also need CarLink allowed in their own auto-start list.

**Android 4.4 to 7.0?** Not supported: CarLink needs Android 7.1 or newer.

**Other languages?** English, Vietnamese, Spanish, French, Brazilian Portuguese and Slovenian (some texts
still in English). CarLink follows the stereo's language; Settings › General › Language changes it.
[docs/TRANSLATING.md](docs/TRANSLATING.md) explains how to add one.

**More questions?** The user guide answers them: [connecting](docs/USER_GUIDE.md#how-connections-work),
[car brands](docs/USER_GUIDE.md#car-brand),
[steering-wheel buttons](docs/USER_GUIDE.md#steering-wheel-buttons),
[slow stereos](docs/USER_GUIDE.md#slower-head-units), [known limits](docs/USER_GUIDE.md#known-limits).

## Support CarLink

CarLink is made by [F-e-n-y-x](https://github.com/F-e-n-y-x); to support its development, see the
[original project](https://github.com/F-e-n-y-x/CarLink#support-carlink).

## For developers

CarLink joins two open-source engines, DiPlay for CarPlay and DiAuto for Android Auto, in one app. You
can also use its connection code in a launcher or another app, as the `:carlink-core` library.

[Build it](docs/BUILDING.md) · [Architecture](docs/ARCHITECTURE.md) ·
[Use the library](docs/INTEGRATION.md) · [Contribute](CONTRIBUTING.md) ·
[Release](docs/RELEASING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md) ·
[All documentation](docs/README.md)

## Credits

This is a fork of [F-e-n-y-x/CarLink](https://github.com/F-e-n-y-x/CarLink). CarLink is built on two engines, both by [shihabal3amri](https://github.com/shihabal3amri), kept
with their full history:

- **[DiPlay](https://github.com/shihabal3amri/DiPlay)** (CarPlay), based on
  [xcertplay](https://github.com/shilapi/xcertplay) by shilapi: `vendor/diplay`.
- **[DiAuto](https://github.com/shihabal3amri/DiAuto)** (Android Auto), a fork of
  [Open Headunit](https://github.com/andreknieriem/open-headunit), based on Headunit Revived and
  [Michael Reid's headunit](https://github.com/mikereidis/headunit): `vendor/diauto`.

Thank you to the authors of both engines and of the projects they build on. CarLink's About
screen lists the other components and shows the full license texts.

## License

CarLink as a whole is distributed under the **GNU Affero General Public License v3.0**
([LICENSE](LICENSE)). If you distribute CarLink, or let people use it over a network, you must
offer its complete source code; every release is tagged in this repository (`vX.Y.Z`).

The engines keep their own licenses: DiPlay is GNU GPL v3.0 (`vendor/diplay/LICENSE`, as is
xcertplay) and DiAuto is GNU AGPL v3.0 (`vendor/diauto/LICENSE`). GPL v3 §13 allows combining
GPL-3.0 and AGPL-3.0 code; the combination is distributed under the AGPL-3.0.

## Trademarks

CarLink is not affiliated with or endorsed by Apple, Google or BYD. CarPlay is a trademark of
Apple Inc.; Android Auto is a trademark of Google LLC. BYD and DiLink belong to their owner. Other
car makes are named only to identify the car.
