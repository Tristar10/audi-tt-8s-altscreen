# v1.0.2

For **MHI2_US_AU43x_P5180 / MU1462** (`-us` zip) and **MHI2_ER_AU43x_P5098 / MU1339** (`-eu` zip).
Install with the MIB2 Toolbox only, as in the README.

## Already on v1.0.0 or v1.0.1? Update, no restore needed

Copy the new zip to your card (keep `mod/tt/backups/`), import the GreenMenu screen again, then
**export**, the PC builder, and **update** with the iPhone unplugged. Restart the MMI.
Update replaces only the HMI jar, the cockpit supervisor and `tt.sh`, keeps a checked backup of
the old ones, and refuses to touch anything that is not from a release. **rollback** goes back;
**restore** still returns the car to stock.

## New

- **AltScreen settings in the MMI menus**: one row in the map options and the MMI settings opens a
  page with voice button (Siri/Audi), iPhone card, auto zoom and strength, bottom strip, turn panel,
  the **AltScreen map** switch and the route recorder. Choices survive an MMI restart.
- **AltScreen map switch**: turns the CarPlay map on the cockpit off (Audi map) and back on within
  about a second, no replug.
- **Exit numbers**: the panel reads the exit number the iPhone sends for a maneuver (and "Exit 12A"
  in the instruction text). Whether Google and Apple Maps send it on a real numbered exit is not yet
  confirmed.
- **Classic view**: the turn panel follows the stock window straight away when it moves.
- **update** and **rollback** buttons.

## Fixed

- **restore could not find the backup** of a v1.0.0 install on head units without a `date`
  command (the install log shows `date: cannot execute`). The v1.0.2 restore finds it.
- After switching away from **Waze**, the turn panel stayed empty (fix by Logan Donaldson).
- On head units without a `date` command, every logs save went into the same folder (fix by Logan
  Donaldson).
- The logs button also saves the route-guidance hook's own log.

## Known

- Waze: no turn panel and no wheel zoom; the zoom request reaches Waze, Waze ignores it.
- Rarely the stock straight-on arrow shows instead of our panel (open; please save logs before
  restarting the MMI).
- The EU zip has the same HMI jar (the patched classes are identical on EU firmware); v1.0.2 itself
  has not yet run on an EU car.
- Tested up to iOS 27.2.1.

## Credits

Thanks to [Logan Donaldson](https://gitlab.com/logandonaldson/audi-tt-8s-altscreen) for the Waze
and logs-folder fixes and the Waze and wireless-adapter findings.

Free software (GPL-3.0). If you paid for this, you were scammed.
