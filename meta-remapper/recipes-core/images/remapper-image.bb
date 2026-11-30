SUMMARY = "Keyboard remapper image: keyd + Rust HID bridge + USB HID gadget"
LICENSE = "MIT"

inherit core-image

# Start from the bare minimum to boot (init system, base utils, kernel modules
# recommended by the machine) and add only what the remapper needs.
IMAGE_INSTALL = " \
    packagegroup-core-boot \
    ${CORE_IMAGE_EXTRA_INSTALL} \
    keyd \
    usb-gadget-keyboard \
    remapper-bridge \
"

# en_US only; no need to generate every locale
IMAGE_LINGUAS = ""

# --- Development conveniences: remove for a final/"production" image ---
# SSH over the Pi's Ethernet (systemd-networkd does DHCP), root with no
# password, and automatic root login on the serial console.
IMAGE_FEATURES += " \
    ssh-server-dropbear \
    allow-empty-password \
    allow-root-login \
    empty-root-password \
    serial-autologin-root \
    post-install-logging \
"
# lsusb: check what's plugged into the Pi's host ports
IMAGE_INSTALL += "usbutils"

# `bitbake -c populate_sdk remapper-image` also packages the Rust toolchain
# (cargo/rustc targeting this image) next to the C cross-compiler.
SDK_TOOLCHAIN_LANGS += "rust"

# Stretch goal: read-only root filesystem
#IMAGE_FEATURES += "read-only-rootfs"
