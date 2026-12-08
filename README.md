# Phoenix USB

One window for creating bootable USB drives on **Windows, Linux and macOS**, written in Java (Swing).

- **Multiple ISOs** – installs [Ventoy](https://github.com/ventoy/Ventoy) and copies your ISO files onto the drive.
- **Single ISO** – opens [Rufus](https://rufus.ie) on Windows, writes directly (`dd`) on Linux and macOS.
- **Boot menu background** – pick any image and Phoenix USB turns it into a Ventoy theme (`ventoy.json` + `theme.txt`), keeping your other Ventoy settings.
- English and Arabic interface (RTL).

> **Status: early prototype.** The code compiles and the non-hardware parts were tested, but it has **not** been tried on real
> drives yet. Test on an empty USB stick first. Writing a drive erases it.

## Download

[![Download for Windows](https://img.shields.io/badge/Download-Windows-0078D4?style=for-the-badge)](https://github.com/ayoub12-ztv/phoenix-usb/releases)
[![Download for Linux](https://img.shields.io/badge/Download-Linux-1F2937?style=for-the-badge)](https://github.com/ayoub12-ztv/phoenix-usb/releases)
[![Download for macOS](https://img.shields.io/badge/Download-macOS-6B7280?style=for-the-badge)](https://github.com/ayoub12-ztv/phoenix-usb/releases)

Click a button, open the newest release, scroll to **Assets** and click the file for your system. Java is bundled, you do
not need to install it. Versions below 1.0 are marked *pre-release*.

| System | File in Assets |
|---|---|
| Windows | `PhoenixUSB-x.y.z.exe` (installer) or `PhoenixUSB-x.y.z-windows-portable.zip` |
| Debian, Ubuntu, Mint, Pop!_OS | `phoenix-usb_x.y.z-1_amd64.deb` |
| Fedora, RHEL, openSUSE | `phoenix-usb-x.y.z-1.x86_64.rpm` |
| Arch, Manjaro, EndeavourOS, any other Linux | `PhoenixUSB-x.y.z-linux-portable.tar.gz` |
| macOS (Apple Silicon) | `PhoenixUSB-x.y.z.dmg` |

## Install

### Windows

1. Download `PhoenixUSB-x.y.z.exe` and double-click it.
2. If *"Windows protected your PC"* appears (the app is not code-signed yet): **More info**, then **Run anyway**.
3. Finish the installer and open **Phoenix USB** from the Start menu.
4. Add Ventoy and Rufus once, see [Ventoy and Rufus](#ventoy-and-rufus-needed-once).

No installer wanted? Extract the `-windows-portable.zip` and run `PhoenixUSB.exe`.

### Linux

**Debian, Ubuntu, Linux Mint, Pop!_OS** (`.deb`)

```bash
sudo apt install ./phoenix-usb_*.deb
```

**Fedora, RHEL** (`.rpm`)

```bash
sudo dnf install ./phoenix-usb-*.rpm
```

**openSUSE** (`.rpm`)

```bash
sudo zypper install ./phoenix-usb-*.rpm
```

**Arch, Manjaro, EndeavourOS** (builds a package from the release, so it appears in your app menu)

```bash
sudo pacman -S --needed base-devel polkit udisks2
mkdir phoenix-usb-pkg && cd phoenix-usb-pkg
curl -LO https://raw.githubusercontent.com/ayoub12-ztv/phoenix-usb/main/packaging/arch/PKGBUILD
makepkg -si
```

**Any other distribution** (Gentoo, Void, NixOS, ...): download the `-linux-portable.tar.gz`, then

```bash
tar -xzf PhoenixUSB-*-linux-portable.tar.gz
./PhoenixUSB/bin/PhoenixUSB
```

Linux needs `polkit` and `udisks2` (already installed on most desktops) so the app can ask for permission and mount the
drive, and exFAT support (kernel 5.7+ or `exfatprogs`).

### macOS

1. Download the `.dmg`, open it and drag **PhoenixUSB** to Applications.
2. First launch: right-click the app, choose **Open**, then **Open** again (the app is not notarized yet).
3. Ventoy cannot be installed from macOS, see the note below.

### Ventoy and Rufus (needed once)

Phoenix USB does **not** bundle Ventoy or Rufus (they are separate GPL programs). Download them from their official pages:
[Ventoy](https://github.com/ventoy/Ventoy/releases) (the Windows or Linux archive, extract it) and, on Windows,
[Rufus](https://rufus.ie) (`rufus.exe`). Put them in a folder named `.phoenixusb` inside your home folder
(`C:\Users\you\.phoenixusb` on Windows, `~/.phoenixusb` on Linux/macOS) and the app finds them automatically. You can also
point to them in the app under **Tools**. On Arch, the AUR package `ventoy-bin` (installs to `/opt/ventoy`) is found too.

The installers are built by GitHub Actions (`.github/workflows/release.yml`) whenever a tag such as `v0.1.0` is pushed.

## Requirements (when building from source)

| | Windows | Linux | macOS |
|---|---|---|---|
| Java | 17+ | 17+ | 17+ |
| Ventoy | `Ventoy2Disk.exe` | `Ventoy2Disk.sh` | not available (see below) |
| Single ISO | `rufus.exe` | `dd` (built in) | `dd` (built in) |
| Admin rights | UAC prompt | `polkit` (`pkexec`), `udisks2` | password prompt |

Get Ventoy and Rufus as described in [Ventoy and Rufus](#ventoy-and-rufus-needed-once). When running the jar directly you can
also put their folders next to `PhoenixUSB.jar` or in a `tools/` folder.

**macOS:** Ventoy has no installer for macOS. Install Ventoy from Windows/Linux first, then tick
*"Ventoy is already installed"* to copy ISOs from the Mac.

## Build and run

```bash
mvn package
java -jar target/PhoenixUSB.jar
```

Arch Linux: `sudo pacman -S jdk17-openjdk maven polkit udisks2`.

## How the background feature works

Ventoy reads `/ventoy/ventoy.json` on the drive. Phoenix USB writes

```
/ventoy/theme/phoenix/background.png   (your image, scaled to the chosen resolution)
/ventoy/theme/phoenix/theme.txt        (GRUB2 theme: background + boot menu style)
```

and sets `theme.file`, `theme.gfxmode` and `theme.display_mode` in `ventoy.json`. Your original file is saved once as
`ventoy.json.phoenix.bak`. *Restore default* removes the theme again. Check the result by booting the drive (or in a VM);
fonts and menu positions in `theme.txt` may need tweaking for your Ventoy version.

## Project layout

```
src/main/java/com/phoenixusb/
  Main.java           entry point
  MainWindow.java     Swing UI
  DriveDetector.java  finds USB drives (never the system disk)
  VentoyService.java  installs Ventoy, finds/mounts the partition, copies ISOs
  IsoWriter.java      Rufus (Windows) / dd (Linux, macOS)
  VentoyTheme.java    background image + ventoy.json
  ToolLocator.java    finds Ventoy / Rufus
  Exec.java, Json.java, I18n.java, Os.java, Drive.java, Progress.java
packaging/build-installer.sh   builds the installers with jpackage (run on the target OS)
.github/workflows/             build.yml (every push) and release.yml (installers on tags)
```

## License

Add a `LICENSE` file of your choice. Ventoy and Rufus are GPL v3 and are only *run* as separate programs, not included.

---

## بالعربية

**Phoenix USB** (فينيك يو إس بي) تطبيق Java لإنشاء فلاشات الإقلاع على ويندوز ولينكس وماك:
عدة ISO عبر Ventoy، أو ISO واحد عبر Rufus (ويندوز) / `dd` (لينكس وماك)، مع إمكانية تغيير خلفية قائمة الإقلاع.
التطبيق **لا يضمّ** Ventoy ولا Rufus، حمّلهما من مواقعهما الرسمية وحدد مساريهما من قسم "الأدوات".
النسخة تجريبية ولم تُجرَّب على فلاشات حقيقية بعد، فجرّبها على فلاشة فارغة.

التشغيل: `mvn package` ثم `java -jar target/PhoenixUSB.jar`
