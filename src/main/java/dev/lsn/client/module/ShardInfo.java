package dev.lsn.client.module;

import dev.lsn.client.Draw;
import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Sliding boxes when players join or leave your area, or the server list. */
public final class ShardInfo {
    public static boolean enabled;
    public static int area = 1, serverList = 0;   // 1 = on
    private static final Map<UUID, String> near = new HashMap<>(), listed = new HashMap<>();
    private record Note(String text, long time) {}
    private static final List<Note> notes = new ArrayList<>();
    private static Object world;
    private static int settle;

    private ShardInfo() {}

    public static void onTick(MinecraftClient mc) {
        if (!enabled || mc.world == null || mc.player == null || mc.getNetworkHandler() == null) {
            world = null;
            return;
        }
        if (world != mc.world) {   // don't announce everyone after joining or changing world
            world = mc.world;
            near.clear();
            listed.clear();
            settle = 60;
        }
        Map<UUID, String> nowNear = new HashMap<>(), nowListed = new HashMap<>();
        for (var player : mc.world.getPlayers()) {
            // A 1000 x 1000 box around you. The server only sends players fairly close by.
            if (player != mc.player && Math.abs(player.getX() - mc.player.getX()) <= 500
                    && Math.abs(player.getZ() - mc.player.getZ()) <= 500) {
                nowNear.put(player.getUuid(), player.getName().getString());
            }
        }
        for (var entry : mc.getNetworkHandler().getListedPlayerListEntries()) {
            nowListed.put(entry.getProfile().id(), entry.getProfile().name());
        }
        if (settle > 0) settle--;
        else {
            if (area == 1) compare(near, nowNear, " entered your area", " left your area");
            if (serverList == 1) compare(listed, nowListed, " joined", " left");
        }
        near.clear();
        near.putAll(nowNear);
        listed.clear();
        listed.putAll(nowListed);
    }

    private static void compare(Map<UUID, String> before, Map<UUID, String> after, String joined, String left) {
        after.forEach((id, name) -> { if (!before.containsKey(id)) add(name + joined); });
        before.forEach((id, name) -> { if (!after.containsKey(id)) add(name + left); });
    }

    private static void add(String text) {
        notes.add(new Note(text, System.currentTimeMillis()));
        if (notes.size() > 5) notes.remove(0);
    }

    public static void render(DrawContext context) {
        long now = System.currentTimeMillis();
        notes.removeIf(note -> now - note.time() > 4000);
        int y = context.getScaledWindowHeight() - 60;
        for (int i = notes.size() - 1; i >= 0; i--, y -= 26) {
            Note note = notes.get(i);
            long age = now - note.time();
            // 0 to 1 while arriving, back to 0 while leaving, with a smooth curve
            float t = Math.max(0, Math.min(1, Math.min(age, 4000 - age) / 350f));
            float shown = t * t * (3 - 2 * t);
            int w = Draw.width(note.text()) + 24;
            var matrices = context.getMatrices();
            matrices.pushMatrix();
            matrices.translate(context.getScaledWindowWidth() - (w + 6) * shown, y);
            Draw.round(context, 0, 0, w, 22, 6, Theme.get(Theme.PANEL));
            Draw.round(context, 3, 3, 4, 16, 2, Theme.get(Theme.SHARD));
            Draw.text(context, note.text(), 14, 7, Theme.get(Theme.TEXT));
            matrices.popMatrix();
        }
    }
}
