#!/vendor/bin/sh
#
# Guard the board sales code stored in the param partition.
#
# libsec-ril reads it through /dev/block/param (offset from
# androidboot.sales.param.offset) and forwards it to the modem during
# PRE_CONFIG.  The field was once corrupted to "\0TC" instead of "CTC", which
# made the modem fatal with "UNKOWN SALE CODE" and left the phone out of
# service.  Restore the value the bootloader advertises before rild starts, so
# even a damaged field cannot break the first boot.

PARAM=/dev/block/bootdevice/by-name/param
OFF="$(/system/bin/getprop ro.boot.sales.param.offset)"
CODE="$(/system/bin/getprop ro.boot.sales_code)"

[ -n "$OFF" ] || exit 0
[ -n "$CODE" ] || exit 0
case "$OFF" in
    ''|*[!0-9]*) exit 0 ;;
esac

CUR="$(/system/bin/dd if="$PARAM" bs=1 skip="$OFF" count=${#CODE} 2>/dev/null)"
[ "$CUR" = "$CODE" ] && exit 0

/system/bin/log -t fix_sale_code "param sale code at ${OFF} is '${CUR}', restoring '${CODE}'"
printf '%s' "$CODE" > /tmp/sale_code.bin
/system/bin/dd if=/tmp/sale_code.bin of="$PARAM" bs=1 seek="$OFF" conv=notrunc 2>/dev/null
sync
