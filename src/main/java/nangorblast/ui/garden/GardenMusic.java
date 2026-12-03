package nangorblast.ui.garden;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Memutar satu loop dari resource GUI dan melepas perangkat audio saat jendela ditutup. */
final class GardenMusic implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(GardenMusic.class.getName());
    private static final String THEME = "/assets/green-garden/audio/garden-loop.wav";

    enum State { ON, OFF, UNAVAILABLE }

    private final Clip clip;
    private boolean enabled = true;
    private boolean playing;

    GardenMusic() {
        clip = openTheme();
    }

    State state() {
        if (clip == null) {
            return State.UNAVAILABLE;
        }
        return enabled ? State.ON : State.OFF;
    }

    void toggle() {
        enabled = !enabled;
    }

    void update(boolean active) {
        boolean shouldPlay = active && enabled;
        if (clip == null || shouldPlay == playing) {
            return;
        }
        if (shouldPlay) {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } else {
            clip.stop();
        }
        playing = shouldPlay;
    }

    @Override
    public void close() {
        if (clip != null) {
            clip.close();
        }
    }

    private static Clip openTheme() {
        Clip candidate = null;
        try {
            var theme = GardenMusic.class.getResource(THEME);
            if (theme == null) {
                throw new IOException("Resource musik Green Garden hilang");
            }
            try (var audio = AudioSystem.getAudioInputStream(theme)) {
                candidate = AudioSystem.getClip();
                candidate.open(audio);
                return candidate;
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                 | IllegalArgumentException | SecurityException failure) {
            if (candidate != null) {
                candidate.close();
            }
            LOG.log(Level.INFO, "Musik Green Garden tidak dapat diputar", failure);
            return null;
        }
    }
}
