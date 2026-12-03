package nangorblast.ui.garden;

import java.io.IOException;
import java.util.EnumMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import nangorblast.core.GameSnapshot;
import nangorblast.model.GameState;
import nangorblast.ui.garden.GardenSoundEvents.Cue;

/** Musik dan efek suara GUI. Setiap klip dibuka sekali agar aksi tidak menunggu I/O. */
final class GardenMusic implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(GardenMusic.class.getName());
    private static final String AUDIO = "/assets/green-garden/audio/";

    enum State { ON, OFF, UNAVAILABLE }

    private final Clip lobby;
    private final Clip arena;
    private final EnumMap<Cue, Clip> effects = new EnumMap<>(Cue.class);
    private Clip activeMusic;
    private GameSnapshot previous;
    private boolean enabled = true;
    private boolean alternateStep;
    private boolean effectsSilent = true;

    GardenMusic() {
        lobby = openClip("jungle-lobby");
        arena = openClip("jungle-arena");
        if (lobby != null || arena != null) {
            for (Cue cue : Cue.values()) {
                Clip clip = openClip(cue.file);
                if (clip != null) {
                    effects.put(cue, clip);
                }
            }
        }
    }

    State state() {
        if (lobby == null && arena == null) {
            return State.UNAVAILABLE;
        }
        return enabled ? State.ON : State.OFF;
    }

    void toggle() {
        enabled = !enabled;
    }

    void update(GameSnapshot frame) {
        Clip nextMusic = enabled ? switch (frame.state()) {
            case MENU -> lobby;
            case PLAYING -> arena;
            default -> null;
        } : null;
        if (activeMusic != nextMusic) {
            if (activeMusic != null) {
                activeMusic.stop();
                if (frame.state() != GameState.PAUSED && enabled) {
                    activeMusic.setFramePosition(0);
                }
            }
            activeMusic = nextMusic;
            if (activeMusic != null) {
                activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
        boolean silent = !enabled || frame.state() == GameState.PAUSED || frame.state() == GameState.MENU;
        if (silent && !effectsSilent) {
            effects.values().forEach(Clip::stop);
        } else if (!silent && !effects.isEmpty()) {
            GardenSoundEvents.between(previous, frame).forEach(this::play);
        }
        effectsSilent = silent;
        previous = frame;
    }

    private void play(Cue cue) {
        if (cue == Cue.STEP) {
            alternateStep = !alternateStep;
            cue = alternateStep ? Cue.STEP : Cue.STEP_ALT;
        }
        Clip clip = effects.get(cue);
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    @Override
    public void close() {
        effects.values().forEach(Clip::close);
        if (lobby != null) {
            lobby.close();
        }
        if (arena != null) {
            arena.close();
        }
    }

    private static Clip openClip(String file) {
        Clip candidate = null;
        try {
            var theme = GardenMusic.class.getResource(AUDIO + file + ".wav");
            if (theme == null) {
                throw new IOException("Resource audio hilang: " + file);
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
            LOG.log(Level.INFO, "Audio Green Garden tidak dapat dibuka: " + file, failure);
            return null;
        }
    }
}
