# Adds config fragments to meta-raspberrypi's kernel (any version: the "%").
# linux-raspberrypi uses kernel-yocto, which merges every *.cfg in SRC_URI on
# top of the defconfig (bcm2711_defconfig for raspberrypi4-64).

# Look in our files/ directory before the original recipe's
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI += " \
    file://remapper.cfg \
    file://rpi-dwc2.cfg \
"
