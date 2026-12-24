package local.tt;

import java.util.List;

import de.audi.atip.hmi.model.ChoiceModel;
import de.esolutions.hmi.widgets.audi.base.widgets.AbstractWidgetController;
import de.esolutions.hmi.widgets.audi.evo.high.widgets.CompositeRendererHigh;
import de.esolutions.hmi.widgets.audi.evo.widgets.menu.MenuController;

/**
 * v63: appends our setting rows to a stock menu (ScreenHook decides where: the navigation app's
 * map options drawer, and MENU -> Settings -> MMI settings).
 *
 * v65: one row per entry in Settings (all the agreed settings), in Settings order.
 * v67: the rows live on their own page (TtPage), opened from one "AltScreen settings" row.
 * Each row is built like the stock WLAN page's drop-down (ConnectivityScreenBag4.cMOPTWLANMAIN):
 * MenuItemController + CompositeRendererHigh, bitmaps, insets 6, type 64 (TYPE_COMBO_BOX) - with
 * our own texts (ScreenHook.text) and our own ChoiceModel instead of a stock model ID. Like the
 * settings and map-options rows around it, it sets no fonts (theme defaults).
 */
final class TtSettingsPage {
    private static final int[] BITMAPS = {
        127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127,
        127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127,
        127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127, 127,
        129, 332,
    };

    private TtSettingsPage() {
    }

    /**
     * Adds our entry row and our page (hidden) to the first menu found under root.
     * where: for the log; app: the host app number.
     */
    static void addRows(Object root, String where, int app) {
        int base = app * 100000;
        MenuController menu = findMenu(root, 0);
        if (menu == null) {
            RgdBus.note(new StringBuffer("settings page: no menu in ").append(where).append(", left as stock").toString());
            return;
        }
        List kids = menu.getChildren();
        RgdBus.note(new StringBuffer("settings page: ").append(where).append(" menu has ")
            .append(kids == null ? 0 : kids.size()).append(" children").toString());

        // v67: one entry row; the back row and the setting rows stay hidden until it is selected.
        TtPage page = new TtPage(menu, where);
        TtPageRow entry = pageRow(page, TtPageRow.ENTRY, base, Settings.ENTRY_TEXT, 4, 8);
        TtPageRow back = pageRow(page, TtPageRow.BACK, base, Settings.BACK_TEXT, 2, 9);
        back.setVisible(false);
        menu.add(entry);
        menu.add(back);
        page.entry = entry;
        page.back = back;
        int added = 0;
        for (int i = 0; i < Settings.COUNT; i++) {
            try {
                TtSettingRow r = row(i, base, where);
                r.page = page;
                r.setVisible(false);
                menu.add(r);
                page.rows[i] = r;
                added++;
            } catch (Throwable e) {
                RgdBus.note(new StringBuffer("settings page: ").append(Settings.label(i)).append(" row failed in ")
                    .append(where).append(": ").append(String.valueOf(e)).toString());
            }
        }
        RgdBus.note(new StringBuffer("settings page: entry + ").append(added).append(" rows added to ")
            .append(where).toString());
    }

    /** Entry (type 4, submenu) or back (type 2, action) row, stock dESTOPT recipe, own key handling. */
    private static TtPageRow pageRow(TtPage page, int kind, int base, int text, int type, int id) {
        TtPageRow row = new TtPageRow();
        row.setRenderer(new CompositeRendererHigh(row));
        row.setLabelId(base + ScreenHook.TEXT_SUFFIX + text);
        row.setGlassplateInsetsBottom(6);
        row.setGlassplateInsetsTop(6);
        row.setInternalID(base + ScreenHook.ROW_BASE + id);
        row.setType(type);
        row.page = page;
        row.kind = kind;
        row.setKeyHandler(row);
        return row;
    }

    /** One drop-down row (stock WLAN-page recipe) for setting i. */
    private static TtSettingRow row(int i, int base, String where) {
        int t = base + ScreenHook.TEXT_SUFFIX + Settings.firstText(i);
        int n = Settings.choices(i);
        int[] ids = new int[n];
        for (int c = 0; c < n; c++) {
            ids[c] = t + 1 + c;
        }
        TtSettingRow row = new TtSettingRow();
        CompositeRendererHigh r = new CompositeRendererHigh(row);
        row.setRenderer(r);
        row.setBitmaps(BITMAPS);
        row.setTextIds(ids);
        row.setLabelId(t);
        row.setGlassplateInsetsBottom(6);
        row.setGlassplateInsetsTop(6);
        row.setInternalID(base + ScreenHook.ROW_BASE + i);
        row.setType(64);
        ChoiceModel model = new ChoiceModel(base + ScreenHook.MODEL_BASE + i);
        model.setValue(Settings.get(i));
        model.setChoiceListener(new SettingChoice(model, i));
        row.setModel(model);
        row.ttModel = model;
        row.ttRow = i;
        row.where = where;
        return row;
    }

    private static MenuController findMenu(Object w, int depth) {
        if (w instanceof MenuController) {
            return (MenuController) w;
        }
        if (!(w instanceof AbstractWidgetController) || depth > 8) {
            return null;
        }
        List kids = ((AbstractWidgetController) w).getChildren();
        for (int i = 0; kids != null && i < kids.size(); i++) {
            MenuController m = findMenu(kids.get(i), depth + 1);
            if (m != null) {
                return m;
            }
        }
        return null;
    }
}
