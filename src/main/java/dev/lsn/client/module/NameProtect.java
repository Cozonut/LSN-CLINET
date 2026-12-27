package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;

/** Changes names on your screen only: yours and up to six friends. */
public final class NameProtect {
    public static boolean enabled, editing;
    public static String ownName = "Me";
    public static final String[] real = {"", "", "", "", "", ""}, fake = {"", "", "", "", "", ""};

    private NameProtect() {}

    public static String apply(String text) {
        if (!enabled || editing || text.isEmpty()) return text;
        var session = MinecraftClient.getInstance().getSession();
        text = swap(text, session.getUsername(), ownName);
        for (int i = 0; i < real.length; i++) text = swap(text, real[i], fake[i]);
        return text;
    }

    private static String swap(String text, String from, String to) {
        return from.isEmpty() || to.isEmpty() || !text.contains(from) ? text : text.replace(from, to);
    }
}
