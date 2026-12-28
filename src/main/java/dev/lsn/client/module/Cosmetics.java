package dev.lsn.client.module;

/** Choices for the cosmetics. Only your own screen shows them. */
public final class Cosmetics {
    public static final String[] CAPES = {"Shields", "Heroes", "Night sky", "Sunset", "Christmas", "Sweet"};
    public static final String[] HATS = {"Halo", "Crown", "Top hat"};
    public static final String[] WINGS = {"Angel", "Demon", "Purple"};
    public static final String[] PETS = {"Slime", "Cat", "Ghost", "Bee", "Bear", "Capybara"};
    public static final String[] EMOTES = {"Wave", "Dab", "T-pose", "Clap", "Dance"};

    public static int cape, hat, wings, pet, emote;
    public static boolean hatOn, wingsOn, petOn, emoteOn = true;
    private static long emoteStart;

    private Cosmetics() {}

    public static void playEmote() {
        if (emoteOn) emoteStart = System.currentTimeMillis();
    }

    /** Seconds into the current emote, or -1 when none is playing. */
    public static float emoteTime() {
        long age = System.currentTimeMillis() - emoteStart;
        return emoteOn && age < 3000 ? age / 1000f : -1;
    }
}
