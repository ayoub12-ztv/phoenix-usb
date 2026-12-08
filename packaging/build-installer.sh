#!/usr/bin/env bash
# Builds native packages with jpackage (needs JDK 17+). Run it on the OS you are building for.
#   packaging/build-installer.sh linux|windows|macos [version]
# Output goes to ./dist. The Java runtime is bundled, users do not need to install Java.
set -euo pipefail
cd "$(dirname "$0")/.."

OS="${1:?usage: $0 linux|windows|macos [version]}"
V="${2:-0.1.0}"
JAR="${JAR:-target/PhoenixUSB.jar}"

[[ -f "$JAR" ]] || mvn -B -DskipTests package

rm -rf input dist
mkdir -p input dist
cp "$JAR" input/PhoenixUSB.jar

COMMON=(
  --input input --main-jar PhoenixUSB.jar --main-class com.phoenixusb.Main
  --name PhoenixUSB --app-version "$V" --vendor "Phoenix USB"
  --description "Multi-boot and single-ISO USB creator"
  --add-modules java.base,java.desktop
  --dest dist
)

case "$OS" in
  linux)
    # Portable folder: works on every distribution (extract and run bin/PhoenixUSB)
    jpackage "${COMMON[@]}" --type app-image
    tar -C dist -czf "dist/PhoenixUSB-$V-linux-portable.tar.gz" PhoenixUSB
    rm -rf dist/PhoenixUSB
    # Debian / Ubuntu / Mint
    if command -v dpkg-deb >/dev/null && command -v fakeroot >/dev/null; then
      jpackage "${COMMON[@]}" --type deb --linux-package-name phoenix-usb --linux-shortcut --linux-app-category utils
    fi
    # Fedora / openSUSE
    if command -v rpmbuild >/dev/null; then
      jpackage "${COMMON[@]}" --type rpm --linux-package-name phoenix-usb --linux-shortcut --linux-app-category utils
    fi
    ;;
  windows)
    jpackage "${COMMON[@]}" --type app-image
    (cd dist && powershell -NoProfile -Command "Compress-Archive -Path PhoenixUSB -DestinationPath PhoenixUSB-$V-windows-portable.zip")
    rm -rf dist/PhoenixUSB
    jpackage "${COMMON[@]}" --type exe --win-menu --win-menu-group "Phoenix USB" --win-shortcut \
      --win-dir-chooser --win-per-user-install
    ;;
  macos)
    MV="${V/#0./1.}"   # macOS requires a major version of at least 1
    jpackage "${COMMON[@]}" --app-version "$MV" --type dmg
    ;;
  *)
    echo "unknown OS: $OS" >&2
    exit 1
    ;;
esac

echo "Done:"
ls -lh dist
