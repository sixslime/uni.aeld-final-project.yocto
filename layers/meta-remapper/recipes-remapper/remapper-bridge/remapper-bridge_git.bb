# - TEMPLATE PROVIDED BY CLAUDE.AI -

SUMMARY = "Forward keyd's virtual keyboard to the USB HID gadget"
DESCRIPTION = "Grabs the 'keyd virtual keyboard' evdev device, converts Linux \
keycodes to HID usage IDs and writes boot-protocol reports to /dev/hidg0."
HOMEPAGE = "https://github.com/sixslime/uni.aeld-final-project.program"

LICENSE = "Unlicense"
# md5sum UNLICENSE.md
LIC_FILES_CHKSUM = "file://UNLICENSE.md;md5=906b3f5f542bca77cd5dd18ede693457"

SRC_URI = " \
    git://github.com/sixslime/uni.aeld-final-project.program.git;protocol=https;branch=main \
    file://remapper-bridge.service \
"

# git rev-parse HEAD
# ${AUTOREV}
SRCREV = "${AUTOREV}"

# "+git" makes BitBake append the git revision to the package version
PV = "0.1.0+git"

# cargo: builds with the Yocto Rust toolchain, offline
# cargo-update-recipe-crates: adds `bitbake -c update_crates remapper-bridge`
inherit cargo cargo-update-recipe-crates systemd

# Regenerate whenever Cargo.lock changes: bitbake -c update_crates remapper-bridge
require ${BPN}-crates.inc

# If the crate isn't at the repo root, e.g. foo/Cargo.toml:
#CARGO_SRC_DIR = "foo"

# cargo_do_install already installs the release binaries to ${bindir}
do_install:append() {
    install -d ${D}${systemd_system_unitdir}
    sed -e 's,@BINDIR@,${bindir},g' ${UNPACKDIR}/remapper-bridge.service \
        > ${D}${systemd_system_unitdir}/remapper-bridge.service
    chmod 0644 ${D}${systemd_system_unitdir}/remapper-bridge.service
}

SYSTEMD_SERVICE:${PN} = "remapper-bridge.service"

# The service is useless without these:
RDEPENDS:${PN} = "keyd usb-gadget-keyboard"