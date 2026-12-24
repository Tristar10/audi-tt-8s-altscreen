# Settings menu (v1.0.2)

From v1.0.2 the settings live in the stock MMI menus, not only in `tt.sh`.

## Where

One extra row, **AltScreen settings**, at the end of:
- the navigation map options (the drawer on the map screen), and
- the MMI settings.

Selecting it hides the Audi rows and shows our page: a **Back** row and eight settings. **Back**
(the row or the hardware button) returns to the Audi rows.

| Row | Choices | What it does |
|---|---|---|
| Voice button | Siri / Audi | Short press of the wheel's voice button while CarPlay is connected |
| iPhone card | Off / Near turns / Always | The app's own turn card on the cockpit map |
| Auto zoom | On / Off | Zoom the CarPlay map in near turns |
| Zoom strength | 1 light ... 6 strong | How many zoom steps auto zoom uses |
| Bottom strip | Next turn / Street | What the stock bottom strip shows during a route |
| Turn panel | Always / Near turns / Off | Our guidance panel |
| AltScreen map | On / Off | The CarPlay map on the cockpit; Off shows the Audi map. Both directions act within about a second, no replug (supervisor v11) |
| Route recorder | On / Off | Keeps what the phone sends per route in RAM, for bug reports |

## How it is built

- `ScreenHook` adds the rows when the map-options drawer (app 4) or the MMI settings screen
  (1100040) is built. All rows live in the stock `MenuController`; the page is a visibility swap
  (`TtPage`): opening hides the stock rows and shows ours, Back does the reverse.
- The stock code turns its own rows back on when the menu reconnects, for example after the voice
  button opened another screen (v67 car test: Audi rows mixed into our page). Since v68 every one of
  our rows calls `TtPage.check()` when it reconnects or gets the focus, which hides them again
  (log line `settings page: page restored ...`).
- Labels must stay short: a long label is cut off next to its value.
- Choices: the jar writes one line to `/tmp/tt-choices`; supervisor v10+ copies it to
  `/mnt/app/root/tt-choices` while CarPlay runs, and the jar reads it at the next MMI start.
  `sh tt.sh settings reset` clears it; restore and rollback remove it.
- AltScreen map Off writes `/tmp/mu1438-cluster-disable`. Supervisor v11 stops the renderer and
  keeps running; when the file goes it starts the renderer again (v10 exited, so On needed a replug).

## History

- v65: rows mixed into the Audi menus, long labels cut off (car test 2026-12-24).
- v67: own page, shorter labels.
- v68 + supervisor v11: page stays together after other screens, "AltScreen map" name, live On.
  Confirmed in run10.
