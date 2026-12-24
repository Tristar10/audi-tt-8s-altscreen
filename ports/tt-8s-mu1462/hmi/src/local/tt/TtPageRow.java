package local.tt;

import de.audi.atip.hmi.event.JoystickEvent;
import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.event.WheelButtonEvent;
import de.esolutions.hmi.widgets.audi.base.widgets.AbstractWidgetController;
import de.esolutions.hmi.widgets.audi.evo.IWidgetKeyHandler;
import de.esolutions.hmi.widgets.audi.evo.widgets.menu.MenuItemController;

/**
 * v67: the "AltScreen settings" row (opens our page) and the page's "Back" row (closes it).
 * Built like the stock submenu/action rows (NaviScreenBag1.dESTOPT): no model and no event; the
 * row is its own key handler, so the stock state-machine handler (which fires the row's event on
 * the select key, code 17) is never installed. The Back button (code 15) closes the page when it
 * reaches a row of ours and nothing else took it.
 */
public class TtPageRow extends MenuItemController implements IWidgetKeyHandler {
    static final int ENTRY = 0;
    static final int BACK = 1;
    static final int KEY_SELECT = 17;
    static final int KEY_BACK = 15;

    TtPage page;
    int kind;

    public TtPageRow() {
        super();
    }

    protected void afterConnected() {
        super.afterConnected();
        // v68: shown again (for example after the voice screen): keep our page as it was.
        if (page != null) {
            page.check();
        }
    }

    public void setFocused(boolean f) {
        super.setFocused(f);
        if (f && page != null) {
            page.check();
        }
    }

    /** Back button on our back row. */
    public void keyPressed(KeyEvent e) {
        super.keyPressed(e);
        backKey(page, e);
    }

    /** IWidgetKeyHandler: select opens (entry) or closes (back) the page. */
    public void keyPressed(AbstractWidgetController c, KeyEvent e) {
        try {
            if (e == null || e.getKeyCode() != KEY_SELECT || page == null) {
                return;
            }
            e.consume(false);
            if (kind == ENTRY) {
                page.open();
            } else {
                page.close();
            }
        } catch (Throwable t) {
            TtPage.note(new StringBuffer("row key failed ").append(String.valueOf(t)).toString());
        }
    }

    public void keyReleased(AbstractWidgetController c, KeyEvent e) {
    }

    public void keyTurned(AbstractWidgetController c, WheelButtonEvent e) {
    }

    public void keyMoved(AbstractWidgetController c, JoystickEvent e) {
    }

    /** Shared with TtSettingRow: Back closes our page if no one consumed it. */
    static void backKey(TtPage page, KeyEvent e) {
        try {
            if (page != null && page.open && e != null && !e.isConsumed() && e.getKeyCode() == KEY_BACK) {
                e.consume(false);
                TtPage.note("back button");
                page.close();
            }
        } catch (Throwable t) {
            TtPage.note(new StringBuffer("back key failed ").append(String.valueOf(t)).toString());
        }
    }
}
