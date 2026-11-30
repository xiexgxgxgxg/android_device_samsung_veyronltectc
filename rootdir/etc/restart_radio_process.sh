#!/vendor/bin/sh
#
# Keep the radio usable on the first boot after a flash.
#
# On that boot the modem can crash once about 17 s in (subsys4/crash_count goes
# from 0 to 1).  qmuxd's QMUX control connection to the restarted modem then
# stays in reset ("qmi_qmux: TX failed, connection inactive or in reset,
# status_flags=3") and the phone reports OUT_OF_SERVICE until the next reboot,
# even though the SIM itself was read fine (gsm.sim.state=LOADED).
#
# A plain reboot repairs it, so reopen the same stack as soon as the crash
# counter moves - long before the setup wizard is shown.  A slower fallback
# covers the case where registration was lost for another reason: it only acts
# when a SIM is inserted but no operator was ever registered.

SYSFS=/sys/bus/msm_subsys/devices/subsys4
GETPROP=/system/bin/getprop

log_msg() {
    /system/bin/log -t restart_radio "$@"
}

restart_stack() {
    log_msg "$1; reopening qmuxd/netmgrd/rild"
    setprop ctl.stop ril-daemon1
    setprop ctl.stop ril-daemon
    setprop ctl.stop vendor.netmgrd
    setprop ctl.stop vendor.qmuxd
    sleep 3

    # Same order init uses on boot: qmuxd opens the QMUX control port,
    # netmgrd the data link, then the two RIL instances bind to them.
    setprop ctl.start vendor.qmuxd
    sleep 3
    setprop ctl.start vendor.netmgrd
    sleep 3
    setprop ctl.start ril-daemon
    setprop ctl.start ril-daemon1
}

# A restarted modem needs a couple of seconds before its QMI services answer
# again; reopening the clients while it is still OFFLINE would just wedge them
# once more.
wait_modem_online() {
    n=0
    while [ "$n" -lt 20 ]; do
        [ "$(cat $SYSFS/state 2>/dev/null)" = "ONLINE" ] && break
        sleep 1
        n=$((n + 1))
    done
}

baseline="$(cat $SYSFS/crash_count 2>/dev/null)"
[ -n "$baseline" ] || baseline=0

fallbacks=0
tick=0

# Watch the first ten minutes of the boot; the modem SSR happens well inside
# that window.  Two seconds per tick keeps the cost negligible.
while [ "$tick" -lt 300 ]; do
    count="$(cat $SYSFS/crash_count 2>/dev/null)"
    [ -n "$count" ] || count=$baseline

    if [ "$count" != "$baseline" ]; then
        baseline=$count
        wait_modem_online
        sleep 2
        restart_stack "modem SSR detected (crash_count=$count)"
        tick=0
        continue
    fi

    # Slow fallback, every 60 s, at most twice.
    if [ $((tick % 30)) -eq 0 ] && [ "$fallbacks" -lt 2 ]; then
        sim="$($GETPROP gsm.sim.state)"
        op="$($GETPROP gsm.operator.numeric | /system/bin/tr -d ', ')"
        case "$sim" in
            *LOADED*)
                if [ -z "$op" ]; then
                    fallbacks=$((fallbacks + 1))
                    restart_stack "SIM loaded but no operator registered"
                    tick=0
                    continue
                fi
                ;;
        esac
    fi

    sleep 2
    tick=$((tick + 1))
done
