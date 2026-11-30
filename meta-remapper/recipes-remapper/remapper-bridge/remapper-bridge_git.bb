SUMMARY = "Forward keyd's virtual keyboard to the USB HID gadget"
DESCRIPTION = "Grabs the 'keyd virtual keyboard' evdev device, converts Linux \
keycodes to HID usage IDs and writes boot-protocol reports to /dev/hidg0."
HOMEPAGE = "https://github.com/YOUR_GITHUB_USER/remapper-bridge"

# FIXME: needs a LICENSE file committed in the bridge repo. Get the checksum
# with `md5sum LICENSE`. (Or, for a private repo with no license file, use
# LICENSE = "CLOSED" and delete LIC_FILES_CHKSUM.)
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=FIXME_run_md5sum_on_your_LICENSE"

# FIXME: point at your repo/branch. The repo must contain Cargo.toml AND a
# committed Cargo.lock (the build runs cargo with --frozen, fully offline).
# Private GitHub repo: use protocol=ssh and git://git@github.com/USER/REPO.git
SRC_URI = " \
    git://github.com/YOUR_GITHUB_USER/remapper-bridge.git;protocol=https;branch=main \
    file://remapper-bridge.service \
"

# FIXME: the commit to build (`git rev-parse HEAD`). The all-zero placeholder
# just keeps parsing working until then. While iterating you can use
# "${AUTOREV}" to always build the branch tip, but then remember to rerun
# update_crates whenever Cargo.lock changes. See also EXTERNALSRC in local.conf.
SRCREV = "0000000000000000000000000000000000000000"

# "+git" makes BitBake append the git revision to the package version
PV = "0.1.0+git"

# cargo:                       builds with the Yocto Rust toolchain, offline
# cargo-update-recipe-crates:  adds `bitbake -c update_crates remapper-bridge`,
#                              which reads Cargo.lock and writes ${BPN}-crates.inc
inherit cargo cargo-update-recipe-crates systemd

# Lists every crates.io dependency as a crate:// SRC_URI with its checksum, so
# BitBake fetches them up front (cargo has no network during do_compile).
# Regenerate whenever Cargo.lock changes:
#     bitbake -c update_crates remapper-bridge
require ${BPN}-crates.inc

# If the crate isn't at the repo root, e.g. bridge/Cargo.toml:
#CARGO_SRC_DIR = "bridge"

# cargo_do_install already installs the release binaries to ${bindir}
do_install:append() {
    install -d ${D}${systemd_system_unitdir}
    sed -e 's,@BINDIR@,${bindir},g' ${UNPACKDIR}/remapper-bridge.service \
        > ${D}${systemd_system_unitdir}/remapper-bridge.service
    chmod 0644 ${D}${systemd_system_unitdir}/remapper-bridge.service
}

SYSTEMD_SERVICE:${PN} = "remapper-bridge.service"

# The service is useless without these, so pull them in automatically
RDEPENDS:${PN} = "keyd usb-gadget-keyboard"

# Until the FIXMEs above are filled in, skip this recipe with a clear message
# instead of failing to parse (so `bitbake keyd` etc. still work meanwhile).
# Delete this block once SRC_URI/SRCREV point at your repo.
python () {
    if d.getVar('EXTERNALSRC'):
        return
    if 'YOUR_GITHUB_USER' in d.getVar('SRC_URI') or d.getVar('SRCREV') == '0' * 40:
        raise bb.parse.SkipRecipe("set SRC_URI and SRCREV in remapper-bridge_git.bb (or use EXTERNALSRC)")
}
