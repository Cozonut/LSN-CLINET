package dev.lsn.client.module;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Plays a tune for big mace hits, and for totem pops and kills made with the mace. */
public final class Honorable {
    public static boolean enabled;
    public static int volume = 80;
    private static Clip clip;
    private static long stamp = -1, lastHit, lastPlayed;
    private static int target = -1;
    private static double peak;

    private Honorable() {}

    private static Path custom() {
        return FabricLoader.getInstance().getConfigDir().resolve("lsnclient/honorable.wav");
    }

    // The default jingle is made here in code, so it can't go missing
    private static AudioInputStream jingle() {
        int rate = 44100;
        double[] mix = new double[rate * 8 / 5];
        double[][] notes = {{0, 523.25, .25}, {.12, 659.25, .25}, {.24, 783.99, .3}, {.38, 1046.5, 1.1}};
        for (double[] n : notes) {
            for (int i = 0; i < rate * n[2]; i++) {
                double t = i / (double) rate;
                double tone = Math.sin(2 * Math.PI * n[1] * t) + 0.3 * Math.sin(4 * Math.PI * n[1] * t);
                mix[(int) (n[0] * rate) + i] += tone * Math.min(1, t / 0.004) * Math.exp(-2.6 * t / n[2]);
            }
        }
        byte[] data = new byte[mix.length * 2];
        for (int i = 0; i < mix.length; i++) {
            int v = (int) (Math.max(-1, Math.min(1, mix[i] * 0.4)) * 32767);
            data[i * 2] = (byte) v;
            data[i * 2 + 1] = (byte) (v >> 8);
        }
        return new AudioInputStream(new ByteArrayInputStream(data), new AudioFormat(rate, 16, 1, true, false), mix.length);
    }

    /** Loaded ahead of time so it starts the moment you hit. */
    public static void load() {
        try {
            Path file = custom();
            Files.createDirectories(file.getParent());
            long modified = Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0;
            if (modified == stamp && clip != null) return;
            stamp = modified;
            AudioInputStream audio = modified == 0 ? jingle()
                    : AudioSystem.getAudioInputStream(new BufferedInputStream(Files.newInputStream(file)));
            try (audio) {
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
        if (!enabled || volume == 0 || now - lastPlayed < 1000) return;
        lastPlayed = now;
        if (clip == null) load();
        if (clip == null) {   // no audio device for Java: use a game sound instead
            Sounds.chime(1.2f);
            return;
        }
        clip.stop();
        clip.setFramePosition(0);
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), (float) (20 * Math.log10(volume / 100.0))));
        }
        clip.start();
    }

    /** Remembers your highest point since you last touched the ground. */
    public static void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        var p = mc.player;
        if (p.isOnGround() || p.isTouchingWater() || p.isClimbing() || p.isGliding() || p.getAbilities().flying) {
            peak = p.getY();
        } else {
            peak = Math.max(peak, p.getY());
        }
    }

    public static void maceHit(int entityId, double height) {
        target = entityId;
        lastHit = System.currentTimeMillis();
        if (Math.max(height, peak - currentY()) >= 25) play();
    }

    private static double currentY() {
        var player = MinecraftClient.getInstance().player;
        return player == null ? 0 : player.getY();
    }

    /** A totem pop or death shortly after your mace hit. */
    public static void popOrDeath(int entityId) {
        if (entityId == target && System.currentTimeMillis() - lastHit < 2500) play();
    }
}
