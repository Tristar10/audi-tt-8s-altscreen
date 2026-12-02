package local.tt;

import java.io.File;
import java.io.FileOutputStream;

/**
 * v65: every setting on our MMI rows, as one table (user, 2026-11-22 and 2026-12-01). Each row
 * reads and writes the same switch files as the matching sh tt.sh command, so the menu and the
 * kit always agree. Order = order on screen.
 *
 * Saving: the HMI cannot write flash (mounted read-only), so a choice made here lasts until the
 * MMI restarts. Voice button and route recorder also have a flash marker set by tt.sh; the RAM
 * override written here wins over it until the restart.
 *
 * Fixed, no row (user, 2026-11-22): zoom memory on, banner transparency 95 %, app ETA bar off,
 * map look-ahead, card position top.
 */
final class Settings {
    static final int VOICE = 0;
    static final int CARD = 1;
    static final int AUTOZOOM = 2;
    static final int STRENGTH = 3;
    static final int STRIP = 4;
    static final int PANEL = 5;
    static final int COCKPIT = 6;
    static final int RECORDER = 7;
    static final int COUNT = 8;

    /** Per row: label, then its choices (choice index = value). */
    private static final String[][] ROWS = {
        {"Voice button", "Siri", "Audi voice control"},
        {"iPhone turn card", "Off", "Near turns", "Always"},
        {"Auto zoom", "On", "Off"},
        {"Auto zoom strength", "1 (light)", "2", "3", "4", "5", "6 (strong)"},
        {"Bottom strip", "Next turn", "Street name"},
        {"Turn panel", "Always", "Near turns", "Off"},
        {"CarPlay on the cockpit", "On", "Off"},
        {"Route recorder", "On", "Off"},
    };

    /** All texts in one list (ScreenHook.text): ROWS flattened; FIRST[i] = index of row i's label. */
    static final String[] TEXTS;
    private static final int[] FIRST = new int[COUNT];

    static {
        int n = 0;
        for (int i = 0; i < COUNT; i++) {
            n += ROWS[i].length;
        }
        TEXTS = new String[n];
        int k = 0;
        for (int i = 0; i < COUNT; i++) {
            FIRST[i] = k;
            for (int j = 0; j < ROWS[i].length; j++) {
                TEXTS[k++] = ROWS[i][j];
            }
        }
    }

    private static final File VOICE_RAM = new File("/tmp/tt-voice");
    private static final File VOICE_FLASH = new File("/mnt/app/root/tt-voice-audi");
    private static final File AZ_OFF = new File("/tmp/tt-autozoom-off");
    private static final File AZ_STEPS = new File("/tmp/tt-autozoom-steps");
    private static final File STRIP_MODE = new File("/tmp/tt-strip");
    private static final File PANEL_AUTO = new File("/tmp/tt-panel-auto");
    private static final File PANEL_OFF = new File("/tmp/tt-panel-off");
    private static final File COCKPIT_OFF = new File("/tmp/mu1438-cluster-disable");
    private static final File REC_OFF = new File("/tmp/tt-rec-off");
    private static final File REC_ON = new File("/tmp/tt-rec-on");
    private static final File REC_FLASH = new File("/mnt/app/root/tt-rec-off");

    private Settings() {
    }

    static int choices(int row) {
        return ROWS[row].length - 1;
    }

    static String label(int row) {
        return ROWS[row][0];
    }

    /** Index in TEXTS of row's label; its choices follow. */
    static int firstText(int row) {
        return FIRST[row];
    }

    /** Current value of a row, read from the switch files. Never throws. */
    static int get(int row) {
        try {
            switch (row) {
                case VOICE:
                    return voiceAudi() ? 1 : 0;
                case CARD:
                    return Card.mode();
                case AUTOZOOM:
                    return AZ_OFF.exists() ? 1 : 0;
                case STRENGTH:
                    return AutoZoom.steps() - 1;
                case STRIP:
                    return StripText.mode() == 2 ? 1 : 0;
                case PANEL:
                    return PANEL_OFF.exists() ? 2 : (PANEL_AUTO.exists() ? 1 : 0);
                case COCKPIT:
                    return COCKPIT_OFF.exists() ? 1 : 0;
                case RECORDER:
                    return recorderOff() ? 1 : 0;
                default:
                    return 0;
            }
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Applies a choice (same files as the tt.sh commands). */
    static void set(int row, int v) throws java.io.IOException {
        switch (row) {
            case VOICE:
                write(VOICE_RAM, v == 1 ? "audi\n" : "siri\n");
                break;
            case CARD:
                Card.setMode(v);
                break;
            case AUTOZOOM:
                onOff(AZ_OFF, v == 1);
                break;
            case STRENGTH:
                write(AZ_STEPS, new StringBuffer().append(v + 1).append('\n').toString());
                break;
            case STRIP:
                if (v == 1) {
                    write(STRIP_MODE, "plain\n");
                } else {
                    STRIP_MODE.delete();
                }
                break;
            case PANEL:
                onOff(PANEL_AUTO, v == 1);
                onOff(PANEL_OFF, v == 2);
                break;
            case COCKPIT:
                onOff(COCKPIT_OFF, v == 1);
                break;
            case RECORDER:
                onOff(REC_OFF, v == 1);
                onOff(REC_ON, v == 0 && REC_FLASH.exists());
                break;
            default:
                break;
        }
    }

    /** SiriKey: true = the voice button stays Audi voice control. RAM choice (menu) wins over the flash marker (tt.sh). */
    static boolean voiceAudi() {
        if (VOICE_RAM.exists()) {
            return "audi".equals(read(VOICE_RAM));
        }
        return VOICE_FLASH.exists();
    }

    /** RouteRec: RAM off, or the flash marker unless the menu switched it on until restart. */
    static boolean recorderOff() {
        return REC_OFF.exists() || (REC_FLASH.exists() && !REC_ON.exists());
    }

    private static void onOff(File f, boolean present) throws java.io.IOException {
        if (present) {
            if (!f.exists()) {
                write(f, "");
            }
        } else {
            f.delete();
        }
    }

    private static void write(File f, String s) throws java.io.IOException {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(s.getBytes());
        } finally {
            out.close();
        }
    }

    private static String read(File f) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            byte[] b = new byte[16];
            int n = in.read(b);
            return n > 0 ? new String(b, 0, n).trim() : "";
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }
}
