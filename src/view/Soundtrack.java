package view;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.swing.SwingWorker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class Soundtrack {

    private static final Logger LOGGER = LoggerFactory.getLogger(Soundtrack.class);
    private static final Path TRACK = Path.of("assets", "soundtrack", "Gelato Beach.wav");

    private SwingWorker<Clip, Void> loader;
    private Clip clip;

    boolean isAvailable() {
        return Files.isRegularFile(TRACK);
    }

    void start() {
        if (loader != null || clip != null || !isAvailable()) {
            return;
        }

        SwingWorker<Clip, Void> worker = new SwingWorker<>() {
            @Override
            protected Clip doInBackground() throws Exception {
                Clip loaded = AudioSystem.getClip();
                try (AudioInputStream audio = AudioSystem.getAudioInputStream(TRACK.toFile())) {
                    loaded.open(audio);
                } catch (Exception exception) {
                    loaded.close();
                    throw exception;
                }
                return loaded;
            }

            @Override
            protected void done() {
                boolean stillAttached = loader == this;
                if (stillAttached) {
                    loader = null;
                }
                try {
                    Clip loaded = get();
                    if (!stillAttached) {
                        loaded.close();
                        return;
                    }
                    clip = loaded;
                    if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        gain.setValue(Math.max(gain.getMinimum(), Math.min(-12f, gain.getMaximum())));
                    }
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException exception) {
                    LOGGER.warn("Unable to load demo soundtrack: {}", exception.getCause().getMessage());
                }
            }
        };
        loader = worker;
        worker.execute();
    }

    void stop() {
        loader = null;
        if (clip != null) {
            clip.close();
            clip = null;
        }
    }
}
