SUMMARY = "keyd - a key remapping daemon for Linux"
HOMEPAGE = "https://github.com/rvaiya/keyd"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=abf9661cc78f233eaa83222a119fbe41"

# tag= makes the fetcher check that SRCREV really is the v2.6.0 tag
SRC_URI = " \
    git://github.com/rvaiya/keyd.git;protocol=https;branch=master;tag=v${PV} \
    file://0001-Makefile-drop-usr-local-search-paths.patch \
    file://keyd.service \
    file://default.conf \
"
SRCREV = "7c0aecb8bfd34dc8642bf4eefd2e59c89e61cec3"

# (S defaults to ${UNPACKDIR}/${BP} for git sources on wrynose; no need to set it)

inherit systemd useradd

# keyd picks its output backend at compile time:
#   uinput     - keyd creates "keyd virtual keyboard"; remapper-bridge forwards
#                it to /dev/hidg0. This is the project's architecture.
#   usb-gadget - keyd writes HID reports to /dev/hidg0 itself, no bridge.
#                Handy as a baseline to compare the bridge against.
# Override from local.conf with:  KEYD_VKBD:pn-keyd = "usb-gadget"
KEYD_VKBD ??= "uinput"

# Variables given on the make command line override the Makefile's own.
# Don't pass CFLAGS here: the Makefile appends the CFLAGS/LDFLAGS that BitBake
# exports in the environment, and a command-line CFLAGS would wipe out its
# -DVERSION/-DCONFIG_DIR defines. CC also comes from the environment.
# COMMIT normally runs `git describe`; give it the pinned revision instead.
EXTRA_OEMAKE = " \
    PREFIX=${prefix} \
    CONFIG_DIR=${sysconfdir}/keyd \
    VKBD=${KEYD_VKBD} \
    COMMIT=${@d.getVar('SRCREV')[:7]} \
"

# do_configure/do_compile: the defaults (oe_runmake clean / oe_runmake) are fine.

# Upstream's `make install` decides whether to install the systemd unit by
# looking at the *build host* (/run/systemd/system) and runs `groupadd` on the
# build host, so install by hand instead.
do_install() {
    install -Dm 0755 ${B}/bin/keyd ${D}${bindir}/keyd

    # Runtime data: layouts for `include` in configs, compose table for unicode
    install -d ${D}${datadir}/keyd/layouts
    install -m 0644 ${S}/layouts/* ${D}${datadir}/keyd/layouts/
    install -m 0644 ${S}/data/keyd.compose ${D}${datadir}/keyd/

    install -Dm 0644 ${S}/data/keyd.1.gz ${D}${mandir}/man1/keyd.1.gz

    # Project remap config
    install -Dm 0644 ${UNPACKDIR}/default.conf ${D}${sysconfdir}/keyd/default.conf

    install -d ${D}${systemd_system_unitdir}
    sed -e 's,@BINDIR@,${bindir},g' ${UNPACKDIR}/keyd.service \
        > ${D}${systemd_system_unitdir}/keyd.service
    chmod 0644 ${D}${systemd_system_unitdir}/keyd.service
}

# keyd puts its control socket in the "keyd" group so non-root users in that
# group can run `keyd reload` / `keyd monitor`.
USERADD_PACKAGES = "${PN}"
GROUPADD_PARAM:${PN} = "--system keyd"

SYSTEMD_SERVICE:${PN} = "keyd.service"

# Package manager won't overwrite a config you've edited on the device
CONFFILES:${PN} = "${sysconfdir}/keyd/default.conf"
