package local.tt;

import java.util.List;
import java.util.Vector;

import de.esolutions.hmi.widgets.audi.base.AbstractWidget;
import de.esolutions.hmi.widgets.audi.evo.widgets.menu.MenuController;
import de.esolutions.hmi.widgets.audi.evo.widgets.menu.MenuItemIndex;

/**
 * v67: our settings as their own page inside a stock menu (user, 2026-12-24: one "AltScreen
 * settings" entry instead of 8 rows mixed into the stock menu).
 *
 * The stock menu only lays out visible menu items (MenuController.isActiveMenuItem), so the page
 * is a visibility swap in the same menu: open() hides the stock rows and our entry row and shows
 * our back row and setting rows; close() undoes it. No new screen and no state-machine event, so
 * the stock menu keeps working if anything here fails (every step is caught; a failed open closes
 * again).
 *
 * v68 (car test of v67): after leaving for another screen (voice button) and coming back, the
 * stock menu showed its own rows again while our page was open, so both were mixed. check() now
 * re-hides any stock row that became visible while the page is open; our rows call it when they
 * are connected again and whenever one of them gets the focus. The page stays open until Back.
 */
final class TtPage {
    final MenuController menu;
    final String where;
    AbstractWidget entry;
    AbstractWidget back;
    final AbstractWidget[] rows = new AbstractWidget[Settings.COUNT];
    boolean open;
    /** Stock rows we hid on open (only those that were visible), shown again on close. */
    private Vector hidden = new Vector();
    private boolean checking;

    TtPage(MenuController menu, String where) {
        this.menu = menu;
        this.where = where;
    }

    private boolean ours(Object w) {
        if (w == entry || w == back) {
            return true;
        }
        for (int i = 0; i < rows.length; i++) {
            if (w == rows[i]) {
                return true;
            }
        }
        return false;
    }

    void open() {
        if (open) {
            return;
        }
        try {
            hidden = new Vector();
            List kids = menu.getChildren();
            for (int i = 0; kids != null && i < kids.size(); i++) {
                Object k = kids.get(i);
                if (!(k instanceof AbstractWidget) || ours(k)) {
                    continue;
                }
                AbstractWidget w = (AbstractWidget) k;
                if (menu.isMenuItem(w) && w.isVisible()) {
                    w.setVisible(false);
                    hidden.addElement(w);
                }
            }
            open = true;
            show(entry, false);
            show(back, true);
            for (int i = 0; i < rows.length; i++) {
                show(rows[i], true);
            }
            relayout();
            focus(rows[0] != null ? rows[0] : back);
            note(new StringBuffer("opened in ").append(where).append(" (").append(hidden.size()).append(" stock rows hidden)").toString());
        } catch (Throwable t) {
            note(new StringBuffer("open failed in ").append(where).append(": ").append(String.valueOf(t)).toString());
            close();
        }
    }

    /** While open: hide stock rows the stock code made visible again (see class comment). */
    void check() {
        if (!open || checking) {
            return;
        }
        checking = true;
        try {
            int n = 0;
            List kids = menu.getChildren();
            for (int i = 0; kids != null && i < kids.size(); i++) {
                Object k = kids.get(i);
                if (!(k instanceof AbstractWidget) || ours(k)) {
                    continue;
                }
                AbstractWidget w = (AbstractWidget) k;
                if (menu.isMenuItem(w) && w.isVisible()) {
                    w.setVisible(false);
                    if (!wasHidden(w)) {
                        hidden.addElement(w);
                    }
                    n++;
                }
            }
            boolean fix = n > 0 || (entry != null && entry.isVisible()) || (back != null && !back.isVisible());
            if (fix) {
                show(entry, false);
                show(back, true);
                for (int i = 0; i < rows.length; i++) {
                    show(rows[i], true);
                }
                relayout();
                note(new StringBuffer("page restored in ").append(where).append(" (").append(n).append(" stock rows were back)").toString());
            }
        } catch (Throwable t) {
            note(new StringBuffer("check failed in ").append(where).append(": ").append(String.valueOf(t)).toString());
        } finally {
            checking = false;
        }
    }

    void close() {
        boolean was = open;
        open = false;
        try {
            show(back, false);
            for (int i = 0; i < rows.length; i++) {
                show(rows[i], false);
            }
            for (int i = 0; i < hidden.size(); i++) {
                ((AbstractWidget) hidden.elementAt(i)).setVisible(true);
            }
            hidden = new Vector();
            show(entry, true);
            relayout();
            if (was) {
                focus(entry);
                note(new StringBuffer("closed in ").append(where).toString());
            }
        } catch (Throwable t) {
            note(new StringBuffer("close failed in ").append(where).append(": ").append(String.valueOf(t)).toString());
        }
    }

    /** (Vector.contains avoided: only calls the car's class library is known to have.) */
    private boolean wasHidden(Object w) {
        for (int i = 0; i < hidden.size(); i++) {
            if (hidden.elementAt(i) == w) {
                return true;
            }
        }
        return false;
    }

    private static void show(AbstractWidget w, boolean on) {
        if (w != null && w.isVisible() != on) {
            w.setVisible(on);
        }
    }

    private void relayout() {
        try {
            menu.relayout();
        } catch (Throwable t) {
            note(new StringBuffer("relayout failed: ").append(String.valueOf(t)).toString());
        }
    }

    private void focus(AbstractWidget w) {
        try {
            MenuItemIndex i = w == null ? null : menu.getMenuItemIndex(w);
            if (i != null) {
                menu.focusItemImmediately(i);
            }
        } catch (Throwable t) {
            note(new StringBuffer("focus failed: ").append(String.valueOf(t)).toString());
        }
    }

    static void note(String s) {
        RgdBus.note(new StringBuffer("settings page: ").append(s).toString());
    }
}
