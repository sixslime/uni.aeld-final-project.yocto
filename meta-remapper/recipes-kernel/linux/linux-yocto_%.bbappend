# QEMU kernel (linux-yocto) for testing before the Pi hardware is available.
# Same remapper options, plus dummy_hcd so the gadget has a controller to bind to.

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI:append:qemuall = " \
    file://remapper.cfg \
    file://dummy-hcd.cfg \
"
