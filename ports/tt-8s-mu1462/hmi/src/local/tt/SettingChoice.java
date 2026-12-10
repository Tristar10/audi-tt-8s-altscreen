package local.tt;

import de.audi.atip.hmi.model.ChoiceListener;
import de.audi.atip.hmi.model.ChoiceModel;

/**
 * A setting row's drop-down listener (v63 CardChoice, v65 one per row). The stock
 * ComboBoxController calls ChoiceModel.itemSelected(value, terminal), which calls us with
 * (modelId, value, 0, terminal). The stock model does not keep the choice itself: setValue()
 * stores it and redraws.
 */
final class SettingChoice implements ChoiceListener {
    private final ChoiceModel model;
    private final int row;

    SettingChoice(ChoiceModel model, int row) {
        this.model = model;
        this.row = row;
    }

    public void itemSelected(int id, int value, int zero, int terminal) {
        String name = Settings.label(row);
        RgdBus.note(new StringBuffer("settings page: ").append(name).append(" selected ").append(value)
            .append(" (model ").append(id).append(", terminal ").append(terminal).append(')').toString());
        try {
            if (value < 0 || value >= Settings.choices(row)) {
                return;
            }
            Settings.set(row, value);
            // v66: kept over a restart (the supervisor copies it to flash)
            Settings.snapshot();
            int now = Settings.get(row);
            model.setValue(now);
            RgdBus.note(new StringBuffer("setting: ").append(name).append(" = ")
                .append(Settings.TEXTS[Settings.firstText(row) + 1 + now]).toString());
        } catch (Throwable t) {
            RgdBus.note(new StringBuffer("settings page: ").append(name).append(" select failed ")
                .append(String.valueOf(t)).toString());
        }
    }

    public void itemFocused(int id, int value, int zero, int terminal) {
    }

    public void keyPressed(int a, int b, int c) {
    }

    public void keyReleased(int a, int b, int c) {
    }

    public void keyTyped(int a, int b, int c) {
    }

    public void keyLongTyped(int a, int b, int c) {
    }
}
