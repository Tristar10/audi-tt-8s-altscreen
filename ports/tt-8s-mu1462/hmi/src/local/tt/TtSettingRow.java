package local.tt;

import java.util.List;

import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.model.ChoiceModel;
import de.esolutions.hmi.widgets.audi.base.widgets.AbstractWidgetController;
import de.esolutions.hmi.widgets.audi.evo.widgets.ComboBoxController;
import de.esolutions.hmi.widgets.audi.evo.widgets.menu.MenuItemController;

/**
 * v63: a stock drop-down menu row with our own choice model. Only adds logging after the screen
 * is connected (which children the row created, whether its drop-down got our model) and hands
 * the model to the drop-down if the stock code did not.
 */
public class TtSettingRow extends MenuItemController {
    /** Our ChoiceModel (set by TtSettingsPage). */
    public Object ttModel;
    /** Settings row index (v65). */
    public int ttRow;
    /** Where the row was added (for the log). */
    public String where = "";
    /** v67: the page this row belongs to. */
    TtPage page;

    public TtSettingRow() {
        super();
    }

    /** v67: the Back button closes our page when the drop-down did not take it. */
    public void keyPressed(KeyEvent e) {
        super.keyPressed(e);
        TtPageRow.backKey(page, e);
    }

    /** v68: our page re-hides stock rows that came back (see TtPage.check). */
    public void setFocused(boolean f) {
        super.setFocused(f);
        if (f && page != null) {
            page.check();
        }
    }

    protected void afterConnected() {
        super.afterConnected();
        if (page != null) {
            page.check();
        }
        try {
            // v65: the map-options drawer is built once; show what tt.sh or the other menu set since.
            if (ttModel instanceof ChoiceModel) {
                ChoiceModel m = (ChoiceModel) ttModel;
                int now = Settings.get(ttRow);
                if (m.getValue() != now) {
                    m.setValue(now);
                }
            }
        } catch (Throwable t) {
            RgdBus.note(new StringBuffer("settings page: row refresh failed ").append(String.valueOf(t)).toString());
        }
        try {
            StringBuffer b = new StringBuffer("settings page: ").append(Settings.label(ttRow)).append(" connected in ").append(where).append(", model ")
                .append(getModel() == ttModel ? "ours" : String.valueOf(getModel())).append(", children");
            List kids = getChildren();
            for (int i = 0; kids != null && i < kids.size(); i++) {
                Object c = kids.get(i);
                String n = c.getClass().getName();
                b.append(' ').append(n.substring(n.lastIndexOf('.') + 1));
                if (c instanceof ComboBoxController) {
                    ComboBoxController cb = (ComboBoxController) c;
                    Object m = cb.getModel();
                    if (m == ttModel) {
                        b.append("(model ours)");
                    } else {
                        b.append("(model ").append(String.valueOf(m)).append(" -> ours)");
                        cb.setModel(ttModel);
                    }
                }
            }
            RgdBus.note(b.toString());
        } catch (Throwable t) {
            RgdBus.note(new StringBuffer("settings page: row connect log failed ").append(String.valueOf(t)).toString());
        }
    }
}
