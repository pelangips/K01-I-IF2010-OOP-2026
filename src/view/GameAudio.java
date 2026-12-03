package view;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.SwingWorker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import core.WorldSnapshot.SoundEvents;

final class GameAudio {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameAudio.class);
    private static final Path TRACK = Path.of("assets", "soundtrack", "Gelato Beach.wav");
    private static final String EFFECTS_PATH = "/assets/soundtrack/sfx/";

    private enum Effect {
        STEP("walkorjump.wav"), DEATH("deathsfx.wav"), EXPLOSION("explosionsfx.wav"),
        PLACE_BOMB("placebomb.wav"), POWER_UP("powerup.wav");

        final String file;

        Effect(String file) {
            this.file = file;
        }
    }

    private record Tracks(Clip music, Map<Effect, Clip> effects) {
        void close() {
            if (music != null) {
                music.close();
            }
            effects.values().forEach(Clip::close);
        }
    }

    private SwingWorker<Tracks, Void> loader;
    private Tracks tracks;
    private SoundEvents previous;

    boolean hasDemoMusic() {
        return Files.isRegularFile(TRACK);
    }

    void start() {
        if (loader != null || tracks != null) {
            return;
        }

        // Baca dan siapkan audio di worker supaya menu tetap bisa merespons input.
        SwingWorker<Tracks, Void> worker = new SwingWorker<>() {
            @Override
            protected Tracks doInBackground() throws IOException {
                URL musicSource = hasDemoMusic() ? TRACK.toUri().toURL() : null;
                Map<Effect, Clip> effects = new EnumMap<>(Effect.class);
                for (Effect effect : Effect.values()) {
                    Clip clip = loadClip(GameAudio.class.getResource(EFFECTS_PATH + effect.file), effect.file);
                    if (clip != null) {
                        effects.put(effect, clip);
                    }
                }
                return new Tracks(loadClip(musicSource, TRACK.getFileName().toString()), effects);
            }

            @Override
            protected void done() {
                boolean stillAttached = loader == this;
                if (stillAttached) {
                    loader = null;
                }
                try {
                    Tracks loaded = get();
                    if (!stillAttached) {
                        loaded.close();
                        return;
                    }
                    tracks = loaded;
                    if (loaded.music() != null) {
                        startMusic(loaded.music());
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    LOGGER.warn("Unable to initialize game audio", exception.getCause());
                }
            }
        };
        loader = worker;
        worker.execute();
    }

    void resetEvents(SoundEvents events) {
        previous = events;
    }

    void playEffects(SoundEvents events) {
        if (tracks != null && previous != null) {
            // Beberapa bom bisa meledak pada frame yang sama. Cukup bunyikan sekali agar suara tidak menumpuk.
            if (events.detonations() > previous.detonations()) {
                play(Effect.EXPLOSION);
            }
            if (events.bombsPlaced() > previous.bombsPlaced()) {
                play(Effect.PLACE_BOMB);
            }
            if (events.powerUpsCollected() > previous.powerUpsCollected()) {
                play(Effect.POWER_UP);
            }
            if (events.livesLost() > previous.livesLost()) {
                play(Effect.DEATH);
            } else if (events.steps() > previous.steps()) {
                play(Effect.STEP);
            }
        }
        previous = events;
    }

    private void play(Effect effect) {
        Clip clip = tracks.effects().get(effect);
        if (clip != null) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    private static Clip loadClip(URL source, String label) {
        if (source == null) {
            return null;
        }
        Clip clip = null;
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(source)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException exception) {
            if (clip != null) {
                clip.close();
            }
            LOGGER.warn("Unable to load {}: {}", label, exception.getMessage());
            return null;
        }
    }

    private static void startMusic(Clip clip) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), Math.min(-12f, gain.getMaximum())));
        }
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    void stop() {
        loader = null;
        previous = null;
        if (tracks != null) {
            tracks.close();
            tracks = null;
        }
    }
}
