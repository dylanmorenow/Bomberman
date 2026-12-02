package nangorblast.ui;

import java.util.Locale;

import nangorblast.core.GameSnapshot.BossStatus;

public final class DracoPracticeHint {
    private DracoPracticeHint() { }

    public static String text(BossStatus boss) {
        if (boss == null) {
            return "Draco kalah. Capai pintu keluar.";
        }
        if (boss.vulnerable()) {
            return String.format(Locale.ROOT, "RENTAN %.1fs   Ledakkan bom!", boss.vulnerableTenths() / 10.0);
        }
        return switch (boss.stage()) {
            case WARNING -> boss.attack() + "   Hindari tile peringatan.";
            case ATTACKING -> boss.attack() + "   Tunggu serangan selesai.";
            default -> "Pancing Draco dari garis lurus.";
        };
    }
}
