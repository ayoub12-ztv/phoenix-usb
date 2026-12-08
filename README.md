# Phoenix USB

One window for creating bootable USB drives on **Windows, Linux and macOS**, written in Java (Swing).

- **Multiple ISOs** – installs [Ventoy](https://github.com/ventoy/Ventoy) and copies your ISO files onto the drive.
- **Single ISO** – opens [Rufus](https://rufus.ie) on Windows, writes directly (`dd`) on Linux and macOS.
- **Boot menu background** – pick any image and Phoenix USB turns it into a Ventoy theme (`ventoy.json` + `theme.txt`), keeping your other Ventoy settings.
- English and Arabic interface (RTL).

> **Status: early prototype.** The code compiles and the non-hardware parts were tested, but it has **not** been tried on real
> drives yet. Test on an empty USB stick first. Writing a drive erases it.

## Download and install

Get the latest file for your system from the **Releases** page (no Java needed, it is bundled):

| System | File | How to run |
|---|---|---|
| Windows | `PhoenixUSB-x.y.z.exe` | double-click, install, open from the Start menu |
| Windows (no install) | `PhoenixUSB-x.y.z-windows-portable.zip` | extract, run `PhoenixUSB.exe` |
| Debian / Ubuntu / Mint | `phoenix-usb_x.y.z-1_amd64.deb` | `sudo apt install ./phoenix-usb_*.deb` |
| Fedora / openSUSE | `phoenix-usb-x.y.z-1.x86_64.rpm` | `sudo dnf install ./phoenix-usb-*.rpm` |
| Any Linux (Arch, ...) | `PhoenixUSB-x.y.z-linux-portable.tar.gz` | extract, run `PhoenixUSB/bin/PhoenixUSB` |
| macOS | `PhoenixUSB-x.y.z.dmg` | open, drag to Applications (first launch: right-click, Open) |

The installers are built automatically by GitHub Actions (`.github/workflows/release.yml`) when a tag such as `v0.1.0`
is pushed. Versions below 1.0 are marked as pre-releases. You still need Ventoy (and Rufus on Windows), see below.

## Requirements (when building from source)

| | Windows | Linux | macOS |
|---|---|---|---|
| Java | 17+ | 17+ | 17+ |
| Ventoy | `Ventoy2Disk.exe` | `Ventoy2Disk.sh` | not available (see below) |
| Single ISO | `rufus.exe` | `dd` (built in) | `dd` (built in) |
| Admin rights | UAC prompt | `polkit` (`pkexec`), `udisks2` | password prompt |

Phoenix USB does **not** bundle Ventoy or Rufus. Download them from their official pages
([Ventoy releases](https://github.com/ventoy/Ventoy/releases), [Rufus](https://rufus.ie)), extract Ventoy, and either put
the folders next to `PhoenixUSB.jar` (or in a `tools/` folder) or set their paths in the **Tools** section.
On Arch Linux the AUR package `ventoy-bin` installs to `/opt/ventoy`, which is found automatically.

Linux also needs `exfat` support to read the Ventoy partition (kernel 5.7+ or `exfatprogs`).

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
