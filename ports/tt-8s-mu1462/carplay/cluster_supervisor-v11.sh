#!/bin/sh
# TT MU1462 cockpit renderer supervisor v11 (v10 + "AltScreen map" off/on without a replug).
# Spawned by the AltScreen hook with the hook's process id.
#
# v11 (car test of v67, user 2026-12-24): the menu row "AltScreen map" writes or deletes
# /tmp/mu1438-cluster-disable. v10 and older ended for good when the file appeared, so switching
# the map back on needed an iPhone replug. v11 keeps running while it is off: it stops the
# renderer (the stock Audi map shows), starts nothing, and when the file is gone again starts the
# renderer on the map view as at session start. Everything else is v10 unchanged.
#
# v10 (v1.0.2): the HMI cannot write flash, so it writes the menu choices (our rows in map options
# and MMI settings) to /tmp/tt-choices; this script copies that one-line file to
# /mnt/app/root/tt-choices when it differs: at start, every 2 s while CarPlay runs and on exit.
# That is its only flash write, and only after a menu change. The HMI reads the flash copy at the
# next MMI start. Everything else is v9 unchanged.
#
# Car runs 50/51: the head unit's own CarPlay video and our renderer cannot hold a display window
# at the same time (nvdisp "Window is in use" -> the head unit's decoder times out -> the iPhone
# ends the session). v6 killed the renderer for the CarPlay tab and restarted it on the map: slow
# map return, a kill that came too late (crash at 321 s in run51), and "dmdt gs" calls that hung
# forever when the display manager stopped answering (runs 41, 49, 50, 51), after which nothing
# was managed at all.
#
# v8: the renderer (TT build, cluster_runtime -DMU1462_TT) is started once and kept running.
#  - CarPlay tab or any non-map screen: SIGUSR1, it closes its video output (frees the window).
#  - Map view: SIGUSR2, it opens the output again and takes the next full frame.
#  - Restarted only if it exits (at most 3 times in a row).
# No dmdt calls (the jar's layer lists show layer 60 in the map contexts, as with v7).
# Test switch /tmp/mu1462-manual-pause: send no pause/resume (sh tt.sh pause|resume by hand).
# v9 (run53-55: map return 0.5-2 s; light-speed flipping crashed only with the renderer on):
#  - polls every 0.1 s (was 0.2 s);
#  - /tmp/mu1462-resume-any: resume on any car screen, without waiting for the jar's map flag;
#  - /tmp/mu1462-resume-ms N: resume only after the map has been up N ms (light-speed guard).
export LD_LIBRARY_PATH=/eso/lib:/mnt/app/root/lib-target:/mnt/app/usr/lib:/mnt/app/armle/lib:/mnt/app/armle/lib/dll:/mnt/app/armle/usr/lib
export IPL_CONFIG_DIR=/etc/eso/production
RUNTIME=/mnt/app/root/mu1438-cluster/cluster_runtime
STATUS=/tmp/mibr-alt111-gen2.status
ACTIVE=/tmp/mu1438-cluster-active
DISABLE=/tmp/mu1438-cluster-disable
MAPVIEW=/tmp/tt-map-view
MANUAL=/tmp/mu1462-manual-pause
RESUME_ANY=/tmp/mu1462-resume-any
RESUME_MS=/tmp/mu1462-resume-ms
LOG=/tmp/mu1462-supervisor.log
CHOICES=/tmp/tt-choices
CHOICES_FLASH=/mnt/app/root/tt-choices
parent_pid=$1
case "$parent_pid" in ''|*[!0-9]*) exit 2;; esac
test "$parent_pid" -gt 1 || exit 2

child_pid=
fails=0
car_polls=0
map_polls=0
logged=0
want=
sent=
tried=
polls=0

# Bounded trace in RAM, written only when something changes.
log() {
    test "$logged" -lt 400 || return 0
    logged=$((logged + 1))
    echo "${SECONDS}s $1" >> "$LOG"
}

stop_child() {
    if test -n "$child_pid"; then
        kill -TERM "$child_pid" 2>/dev/null
        # never wait forever: give it 3 s, then SIGKILL
        n=0
        while kill -0 "$child_pid" 2>/dev/null && test "$n" -lt 15; do sleep "$NAP"; n=$((n + 1)); done
        kill -0 "$child_pid" 2>/dev/null && kill -KILL "$child_pid" 2>/dev/null
        log "runtime $child_pid stopped"
        child_pid=
    fi
}

current_screen() {
    test -r "$STATUS" || return 0
    while IFS= read -r line || test -n "$line"; do
        case $line in mode_screen=*) echo "${line#mode_screen=}"; return 0;; esac
    done < "$STATUS"
    return 0
}

# No file (tt-zoom.jar not running): count every car screen as a map view.
map_view() {
    test -r "$MAPVIEW" || return 0
    mv=
    read -r mv < "$MAPVIEW"
    test "$mv" != 0
}

# v10: copy the menu choices to flash when they changed. One line, compared as text (no cmp on
# the head unit). A failed copy is not retried until the choices change again. If /mnt/app was
# already writable (sh tt.sh at work), it is left writable.
save_choices() {
    test -r "$CHOICES" || return 0
    new=
    read -r new < "$CHOICES" || test -n "$new" || return 0
    test -n "$new" || return 0
    test "$new" != "$tried" || return 0
    tried=$new
    old=
    test -r "$CHOICES_FLASH" && read -r old < "$CHOICES_FLASH"
    test "$new" != "$old" || return 0
    was_rw=0
    test -w /mnt/app/root && was_rw=1
    if test "$was_rw" = 1 || mount -uw /mnt/app 2>/dev/null; then
        if echo "$new" > "$CHOICES_FLASH.new" && mv -f "$CHOICES_FLASH.new" "$CHOICES_FLASH"; then
            log "menu choices saved: $new"
        else
            rm -f "$CHOICES_FLASH.new"
            log "menu choices NOT saved (write failed): $new"
        fi
        sync
        test "$was_rw" = 1 || mount -ur /mnt/app 2>/dev/null
    else
        log "menu choices NOT saved (/mnt/app not writable): $new"
    fi
    return 0
}

trap 'stop_child; save_choices' 0
trap 'exit 0' 1 2 15

# "sleep 0.2" must really sleep; otherwise poll once a second.
s0=$SECONDS
sleep 0.5 2>/dev/null; sleep 0.5 2>/dev/null; sleep 0.5 2>/dev/null; sleep 0.5 2>/dev/null
if test $((SECONDS - s0)) -ge 1; then NAP=0.1; PER_SEC=10; else NAP=1; PER_SEC=1; fi
START_SECS=1
if test -r /tmp/mu1462-start-delay; then
    read -r d < /tmp/mu1462-start-delay
    case "$d" in ''|*[!0-9]*) ;; *) START_SECS=$d;; esac
fi
START_POLLS=$((START_SECS * PER_SEC))

screen=
last_screen=x
last_drawing=x
log "supervisor v11 $$ started for parent $parent_pid (nap $NAP, first start ${START_SECS}s on the map view, pause/resume, no dmdt, menu choices kept, map off/on live)"
save_choices

off=0
while kill -0 "$parent_pid" 2>/dev/null; do
    # v11: AltScreen map switched off in the menu (or sh tt.sh cockpit off): no renderer until
    # the switch file is gone. The renderer also ends by itself when it sees the file; that is
    # not counted as a failure.
    if test -e "$DISABLE"; then
        if test "$off" = 0; then
            off=1
            log "AltScreen map off: renderer stopped"
            stop_child
            sent=
        fi
        polls=$((polls + 1))
        if test "$polls" -ge $((2 * PER_SEC)); then polls=0; save_choices; fi
        sleep "$NAP"
        continue
    fi
    if test "$off" = 1; then
        off=0
        fails=0
        car_polls=0
        map_polls=0
        want=
        log "AltScreen map on again"
    fi
    screen=$(current_screen)
    if test "$screen" != "$last_screen"; then
        log "screen=[$screen]"
        last_screen=$screen
    fi
    # An empty read means the status file was being rewritten: keep state.
    if test "$screen" = 2; then
        car_polls=$((car_polls + 1))
        if test -e "$RESUME_ANY" || map_view; then
            map_polls=$((map_polls + 1))
            # light-speed guard (test switch): the map must have been up RESUME_MS
            hold=0
            if test -r "$RESUME_MS"; then
                read -r hold < "$RESUME_MS"
                case "$hold" in ''|*[!0-9]*) hold=0;; esac
            fi
            if test $((map_polls * 1000 / PER_SEC)) -ge "$hold"; then want=run; fi
        else
            map_polls=0
            want=pause
        fi
    elif test -n "$screen"; then
        car_polls=0
        map_polls=0
        want=pause
    fi
    if test -n "$child_pid" && ! kill -0 "$child_pid" 2>/dev/null; then
        wait "$child_pid"
        rc=$?
        fails=$((fails + 1))
        log "runtime $child_pid exited by itself rc=$rc fails=$fails"
        child_pid=
        sent=
        # A failed decoder must not create an unbounded restart loop.
        test "$fails" -lt 3 || exit 1
    fi
    # First start (and restarts) only after the map has been up START_SECS: never while a
    # CarPlay tab is starting its video.
    if test -z "$child_pid" && test "$want" = run && test "$car_polls" -ge "$START_POLLS"; then
        "$RUNTIME" "$parent_pid" 7<&- &
        child_pid=$!
        sent=run
        log "runtime $child_pid started"
    fi
    if test -n "$child_pid" && test -n "$want" && test "$want" != "$sent" && test ! -e "$MANUAL"; then
        if test "$want" = pause; then
            kill -USR1 "$child_pid" 2>/dev/null
        else
            kill -USR2 "$child_pid" 2>/dev/null
        fi
        sent=$want
        log "$want sent to $child_pid"
    fi
    if test -e "$ACTIVE"; then drawing=1; else drawing=0; fi
    if test "$drawing" != "$last_drawing"; then
        log "drawing=$drawing runtime=[$child_pid]"
        last_drawing=$drawing
    fi
    # fails counts failures in a row only
    test "$drawing" = 1 && fails=0
    polls=$((polls + 1))
    if test "$polls" -ge $((2 * PER_SEC)); then polls=0; save_choices; fi
    sleep "$NAP"
done
