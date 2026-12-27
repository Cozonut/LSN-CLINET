package dev.lsn.client.module;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/** Your friends list, used to block hits and aim slowing. */
public final class Friends {
    public static boolean noDamage = true;
    public static final String[] names = {"", "", "", "", "", "", "", ""};

    private Friends() {}

    public static boolean is(Entity entity) {
        if (!(entity instanceof PlayerEntity player)) return false;
        String name = player.getName().getString();
        for (String friend : names) {
            if (friend.equalsIgnoreCase(name)) return true;
        }
        return false;
    }
}
