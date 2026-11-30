package nangorblast.core;

/** Timer F00/F09. Pemanggil hanya melakukan tick ketika state PLAYING. */
public final class GameTimer {
    public static final int START_SECONDS = 300;
    private double remaining = START_SECONDS;

    public void tick(double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0) {
            throw new IllegalArgumentException("Delta-time harus berhingga dan tidak negatif");
        }
        remaining = Math.max(0, remaining - dtSeconds);
    }

    /** Pembulatan ke atas menjaga tampilan 300 sampai satu detik pertama selesai. */
    public int getRemaining() {
        return (int) Math.ceil(remaining);
    }

    public boolean isExpired() {
        return remaining == 0;
    }

    public void reset() {
        remaining = START_SECONDS;
    }
}
