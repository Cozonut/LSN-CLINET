package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

/** Short interface sounds. */
public final class Sounds {
    public static boolean enabled = true;

    private Sounds() {}

    public static void click(float pitch) {
        if (enabled) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    public static void chime(float pitch) {
        if (enabled) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_CHIME, pitch));
        }
    }
}
