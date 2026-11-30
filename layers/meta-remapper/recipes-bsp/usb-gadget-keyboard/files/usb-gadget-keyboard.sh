#!/bin/sh
# Create or remove a USB HID boot-keyboard gadget through configfs.
# Result: /dev/hidg0 accepts 8-byte keyboard reports and the host sees a
# standard USB keyboard (1d6b:0104).
#
# Usage: usb-gadget-keyboard start|stop
# Kernel docs: Documentation/usb/gadget_configfs.rst and gadget_hid.rst

set -eu

CONFIGFS=/sys/kernel/config
GADGET=$CONFIGFS/usb_gadget/remapper
FUNC=hid.usb0
CONF=c.1

log() { echo "usb-gadget-keyboard: $*" >&2; }

# Boot-protocol keyboard report descriptor (63 bytes), same as the example in
# the kernel's gadget_hid.rst. Report layout: [modifiers, reserved, key1..key6].
# Host -> device output report carries the Num/Caps/Scroll Lock LED bits.
# Each line is one descriptor item, as octal escapes for POSIX printf.
# Note: the key array's logical maximum is 0x65 (101), so usage IDs above
# Keyboard Application (e.g. F13-F24) are not representable with this descriptor.
DESC=''
DESC="$DESC\005\001"   # Usage Page (Generic Desktop)
DESC="$DESC\011\006"   # Usage (Keyboard)
DESC="$DESC\241\001"   # Collection (Application)
DESC="$DESC\005\007"   #   Usage Page (Keyboard/Keypad)
DESC="$DESC\031\340"   #   Usage Minimum (Left Control 0xE0)
DESC="$DESC\051\347"   #   Usage Maximum (Right GUI 0xE7)
DESC="$DESC\025\000"   #   Logical Minimum (0)
DESC="$DESC\045\001"   #   Logical Maximum (1)
DESC="$DESC\165\001"   #   Report Size (1)
DESC="$DESC\225\010"   #   Report Count (8)
DESC="$DESC\201\002"   #   Input (Data,Var,Abs)        byte 0: modifier bits
DESC="$DESC\225\001"   #   Report Count (1)
DESC="$DESC\165\010"   #   Report Size (8)
DESC="$DESC\201\003"   #   Input (Const,Var,Abs)       byte 1: reserved
DESC="$DESC\225\005"   #   Report Count (5)
DESC="$DESC\165\001"   #   Report Size (1)
DESC="$DESC\005\010"   #   Usage Page (LEDs)
DESC="$DESC\031\001"   #   Usage Minimum (Num Lock)
DESC="$DESC\051\005"   #   Usage Maximum (Kana)
DESC="$DESC\221\002"   #   Output (Data,Var,Abs)       LED bits
DESC="$DESC\225\001"   #   Report Count (1)
DESC="$DESC\165\003"   #   Report Size (3)
DESC="$DESC\221\003"   #   Output (Const,Var,Abs)      LED padding
DESC="$DESC\225\006"   #   Report Count (6)
DESC="$DESC\165\010"   #   Report Size (8)
DESC="$DESC\025\000"   #   Logical Minimum (0)
DESC="$DESC\045\145"   #   Logical Maximum (101)
DESC="$DESC\005\007"   #   Usage Page (Keyboard/Keypad)
DESC="$DESC\031\000"   #   Usage Minimum (0)
DESC="$DESC\051\145"   #   Usage Maximum (101)
DESC="$DESC\201\000"   #   Input (Data,Array,Abs)      bytes 2-7: key usage IDs
DESC="$DESC\300"       # End Collection

serial_number() {
    # Pi's unique serial from the device tree; fixed fallback elsewhere (QEMU)
    if [ -r /proc/device-tree/serial-number ]; then
        tr -d '\000' < /proc/device-tree/serial-number
    else
        echo "0000000000000001"
    fi
}

start() {
    # Already set up (e.g. service restarted): tear down and rebuild cleanly
    [ -d "$GADGET" ] && stop

    # No-ops when built into the kernel (as remapper.cfg does)
    modprobe libcomposite 2>/dev/null || true
    # systemd normally mounts configfs (sys-kernel-config.mount)
    [ -d "$CONFIGFS/usb_gadget" ] || mount -t configfs none "$CONFIGFS"

    mkdir "$GADGET"
    cd "$GADGET"

    # Device descriptor
    echo 0x1d6b > idVendor      # Linux Foundation
    echo 0x0104 > idProduct     # Multifunction Composite Gadget
    echo 0x0100 > bcdDevice     # device release 1.00
    echo 0x0200 > bcdUSB        # USB 2.0

    mkdir strings/0x409         # 0x409 = English (US)
    serial_number > strings/0x409/serialnumber
    echo "meta-remapper" > strings/0x409/manufacturer
    echo "Remapper Keyboard" > strings/0x409/product

    # HID function
    mkdir "functions/$FUNC"
    echo 1 > "functions/$FUNC/protocol"       # 1 = keyboard
    echo 1 > "functions/$FUNC/subclass"       # 1 = boot interface (works in BIOS/UEFI)
    echo 8 > "functions/$FUNC/report_length"
    # Must be a single write(): configfs applies each write separately.
    # DESC is deliberately the format string (it holds the escapes, no %).
    # shellcheck disable=SC2059
    printf "$DESC" > "functions/$FUNC/report_desc"

    # Configuration
    mkdir "configs/$CONF"
    mkdir "configs/$CONF/strings/0x409"
    echo "Keyboard" > "configs/$CONF/strings/0x409/configuration"
    echo 0x80 > "configs/$CONF/bmAttributes"  # bus powered
    echo 100 > "configs/$CONF/MaxPower"       # mA requested from the host
    ln -s "functions/$FUNC" "configs/$CONF/"

    # Bind to the first USB device controller:
    #   fe980000.usb on a Pi 4 (dwc2), dummy_udc.0 with dummy_hcd
    udc=""
    tries=0
    while [ -z "$udc" ] && [ "$tries" -lt 10 ]; do
        udc=$(ls /sys/class/udc 2>/dev/null | head -n 1)
        [ -n "$udc" ] && break
        tries=$((tries + 1))
        sleep 1
    done
    if [ -z "$udc" ]; then
        log "no USB device controller in /sys/class/udc (is dtoverlay=dwc2,dr_mode=peripheral set?)"
        exit 1
    fi
    echo "$udc" > UDC
    log "bound to $udc"
}

stop() {
    [ -d "$GADGET" ] || return 0
    cd "$GADGET"
    # Undo in reverse order of creation; configfs requires it
    [ -z "$(cat UDC)" ] || echo "" > UDC
    rm -f "configs/$CONF/$FUNC"
    rmdir "configs/$CONF/strings/0x409" 2>/dev/null || true
    rmdir "configs/$CONF" 2>/dev/null || true
    rmdir "functions/$FUNC" 2>/dev/null || true
    rmdir strings/0x409 2>/dev/null || true
    cd /
    rmdir "$GADGET"
    log "removed"
}

case "${1:-}" in
    start) start ;;
    stop)  stop ;;
    *)     echo "usage: $0 start|stop" >&2; exit 2 ;;
esac
