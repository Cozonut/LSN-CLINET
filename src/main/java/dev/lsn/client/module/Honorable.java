package dev.lsn.client.module;

import net.fabricmc.loader.api.FabricLoader;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Plays a tune for big mace hits, and for totem pops and kills made with the mace. */
public final class Honorable {
    public static boolean enabled;
    public static int volume = 80;
    private static Clip clip;
    private static long stamp = -1, lastHit, lastPlayed;
    private static int target = -1;

    private Honorable() {}

    /** Put your own honorable.wav here to replace the built-in jingle. */
    private static Path custom() {
        return FabricLoader.getInstance().getConfigDir().resolve("lsnclient/honorable.wav");
    }

    // Loaded ahead of time so it starts the moment you hit
    public static void load() {
        try {
            Path file = custom();
            Files.createDirectories(file.getParent());
            long modified = Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0;
            if (modified == stamp) return;
            stamp = modified;
            try (InputStream in = modified == 0
                    ? Honorable.class.getResourceAsStream("/assets/lsnclient/honorable.wav")
                    : Files.newInputStream(file);
                 AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
                Clip loaded = AudioSystem.getClip();
                loaded.open(audio);
                if (clip != null) clip.close();
                clip = loaded;
            }
        } catch (Exception e) {
            System.err.println("LSN CLIENT could not load the Honorable sound (use a 16-bit .wav): " + e);
        }
    }

    public static void play() {
        long now = System.currentTimeMillis();
        if (!enabled || clip == null || volume == 0 || now - lastPlayed < 1000) return;
        lastPlayed = now;
        clip.stop();
        clip.setFramePosition(0);
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), (float) (20 * Math.log10(volume / 100.0))));
        }
        clip.start();
    }

    public static void maceHit(int entityId, double fallDistance) {
        target = entityId;
        lastHit = System.currentTimeMillis();
        if (fallDistance >= 25) play();
    }

    /** A totem pop or death shortly after your mace hit. */
    public static void popOrDeath(int entityId) {
        if (entityId == target && System.currentTimeMillis() - lastHit < 1500) play();
    }
}
