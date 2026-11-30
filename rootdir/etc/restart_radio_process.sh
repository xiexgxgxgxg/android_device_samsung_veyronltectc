#!/vendor/bin/sh
#
# Recover the radio stack after a modem subsystem restart (SSR).
#
# The first boot after flashing is slow enough for the modem watchdog to fire
# an SSR shortly after qmuxd/netmgrd/rild have opened their QMI clients.  When
# that happens qmuxd's QMUX control connection stays in reset
# ("qmi_qmux: TX failed, connection inactive or in reset, status_flags=3") and
# the phone reports OUT_OF_SERVICE until the next reboot, even though the SIM
# itself was read fine (gsm.sim.state=LOADED).  A plain reboot fixes it, so
# re-open exactly the same stack here instead of asking the user to reboot.
#
# Started by init from the `recover_radio` service on sys.boot_completed and on
# a netd restart.  It only acts when a SIM is present but no operator has been
# registered, so a healthy boot pays nothing but the initial wait.

sleep 45

sim="$(/system/bin/getprop gsm.sim.state)"
op="$(/system/bin/getprop gsm.operator.numeric | /system/bin/tr -d ', ')"

# No operator means the stack never registered.  With a healthy boot the
# operator numeric is already populated by now, so skip the restart.
[ -z "$op" ] || exit 0

# Only recover when a SIM is actually inserted.
case "$sim" in
    *LOADED*) ;;
    *) exit 0 ;;
esac

/system/bin/log -t restart_radio \
    "radio out of service after boot (sim=$sim op=$op), restarting QMI stack"

# Same order init uses on boot: qmuxd opens the QMUX control port, netmgrd the
# data link, then the two RIL instances bind to them.
setprop ctl.stop ril-daemon1
setprop ctl.stop ril-daemon
setprop ctl.stop vendor.netmgrd
setprop ctl.stop vendor.qmuxd
sleep 3

setprop ctl.start vendor.qmuxd
sleep 3
setprop ctl.start vendor.netmgrd
sleep 3
setprop ctl.start ril-daemon
setprop ctl.start ril-daemon1
