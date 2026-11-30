SUMMARY = "Configure the USB-C port as a USB HID keyboard gadget"
DESCRIPTION = "Shell script + systemd unit that builds a boot-protocol HID \
keyboard gadget through configfs and binds it to the device controller, \
creating /dev/hidg0."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

# file:// paths are looked up in files/ next to this recipe
SRC_URI = " \
    file://usb-gadget-keyboard.sh \
    file://usb-gadget-keyboard.service \
"

# No upstream tarball: the "source tree" is just the unpacked files
S = "${UNPACKDIR}"

# allarch: nothing is compiled, so one package works on every machine
inherit allarch systemd

do_install() {
    install -Dm 0755 ${S}/usb-gadget-keyboard.sh ${D}${sbindir}/usb-gadget-keyboard

    install -d ${D}${systemd_system_unitdir}
    sed -e 's,@SBINDIR@,${sbindir},g' ${S}/usb-gadget-keyboard.service \
        > ${D}${systemd_system_unitdir}/usb-gadget-keyboard.service
    chmod 0644 ${D}${systemd_system_unitdir}/usb-gadget-keyboard.service
}

SYSTEMD_SERVICE:${PN} = "usb-gadget-keyboard.service"
