package dev.lsn.client.module;

import dev.lsn.client.Draw;
import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.util.math.Vec3d;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.*;
import java.util.concurrent.CompletionStage;

/** Pings and team positions, shared through your own relay server with people using your team code. */
public final class Team {
    public static boolean ping, tracker;
    public static int pingSeconds = 10, trackFrom = 100;
    public static String url = "", code = "";

    private record Mark(UUID id, String name, String dim, Vec3d pos, long expires) {}
    private static final Map<UUID, Mark> pings = new HashMap<>(), mates = new HashMap<>();
    private static WebSocket socket;
    private static boolean connecting;
    private static String joined = "";
    private static long retryAt;
    private static int ticks;

    private Team() {}

    public static void onTick(MinecraftClient mc) {
        boolean wanted = (ping || tracker) && mc.player != null && url.startsWith("ws") && code.length() >= 8;
        if (socket != null && (!wanted || !joined.equals(url + code) || socket.isOutputClosed())) {
            socket.abort();
            socket = null;
        }
        if (!wanted) return;
        if (socket == null) {
            connect(mc);
        } else if (tracker && ++ticks % 10 == 0) {
            send(mc, "P", mc.player.getEntityPos(), 0);
        }
    }

    private static void connect(MinecraftClient mc) {
        if (connecting || System.currentTimeMillis() < retryAt) return;
        connecting = true;
        retryAt = System.currentTimeMillis() + 5000;
        String target = url + code, room = code;
        var listener = new WebSocket.Listener() {
            private final StringBuilder buffer = new StringBuilder();

            @Override
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                buffer.append(data);
                if (last) {
                    String message = buffer.toString();
                    buffer.setLength(0);
                    mc.execute(() -> receive(message));
                }
                ws.request(1);
                return null;
            }
        };
        try {
            HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(URI.create(url), listener)
                    .whenComplete((ws, error) -> mc.execute(() -> {
                        connecting = false;
                        if (ws == null) return;
                        ws.sendText("J\t" + room, true);
                        socket = ws;
                        joined = target;
                    }));
        } catch (Exception e) {
            connecting = false;
        }
    }

    // Which server you are on, so pings from another server are ignored
    private static String server(MinecraftClient mc) {
        var entry = mc.getCurrentServerEntry();
        return entry == null ? "local" : entry.address.toLowerCase(Locale.ROOT);
    }

    private static String dimension(MinecraftClient mc) {
        return mc.world.getRegistryKey().getValue().toString();
    }

    private static java.util.concurrent.CompletableFuture<?> sending;

    private static void send(MinecraftClient mc, String type, Vec3d p, int seconds) {
        if (socket == null || sending != null && !sending.isDone()) return;   // one message at a time
        sending = socket.sendText(String.join("\t", type, mc.player.getUuid().toString(),
                mc.player.getName().getString(), server(mc), dimension(mc),
                "" + p.x, "" + p.y, "" + p.z, "" + seconds), true);
    }

    private static void receive(String message) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        try {
            String[] m = message.split("\t");
            String mine = server(mc);
            if (!m[3].equals(mine) && !m[3].equals("local") && !mine.equals("local")) return;
            boolean isPing = m[0].equals("G");
            long life = isPing ? Math.min(60, Integer.parseInt(m[8])) * 1000L : 3000;
            Vec3d p = new Vec3d(Double.parseDouble(m[5]), Double.parseDouble(m[6]), Double.parseDouble(m[7]));
            var mark = new Mark(UUID.fromString(m[1]), m[2], m[4], p, System.currentTimeMillis() + life);
            (isPing ? pings : mates).put(mark.id(), mark);
        } catch (RuntimeException e) {
            // ignore anything badly formed
        }
    }

    public static void makePing(MinecraftClient mc) {
        if (!ping || mc.player == null) return;
        Vec3d p = mc.player.raycast(256, 1, false).getPos();
        pings.put(mc.player.getUuid(), new Mark(mc.player.getUuid(), mc.player.getName().getString(),
                dimension(mc), p, System.currentTimeMillis() + pingSeconds * 1000L));
        send(mc, "G", p, pingSeconds);
    }

    public static void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        pings.values().removeIf(mark -> mark.expires() < now);
        mates.values().removeIf(mark -> mark.expires() < now);
        if (ping) pings.values().forEach(mark -> draw(context, mc, mark, true));
        if (tracker) mates.values().forEach(mark -> draw(context, mc, mark, false));
    }

    private static void draw(DrawContext context, MinecraftClient mc, Mark mark, boolean isPing) {
        if (!mark.dim().equals(dimension(mc))) return;
        double distance = mc.player.getEntityPos().distanceTo(mark.pos());
        if (!isPing && distance < trackFrom) return;
        var camera = mc.gameRenderer.getCamera();
        Vec3d target = isPing ? mark.pos() : mark.pos().add(0, 1.6, 0);
        if (target.subtract(camera.getCameraPos()).dotProduct(Vec3d.fromPolar(camera.getPitch(), camera.getYaw())) <= 0) return;
        Vec3d screen = mc.gameRenderer.project(target);
        float x = (float) ((screen.x + 1) / 2 * context.getScaledWindowWidth());
        float y = (float) ((1 - screen.y) / 2 * context.getScaledWindowHeight());

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        var entry = mc.getNetworkHandler().getPlayerListEntry(mark.id());
        if (!isPing && entry != null) {
            PlayerSkinDrawer.draw(context, entry.getSkinTextures(), -8, -16, 16);
        } else {
            Draw.round(context, -5, -10, 10, 10, 5, Theme.get(Theme.WIDGET));
        }
        String label = mark.name() + "  " + (int) distance + "m";
        int w = Draw.width(label) + 10;
        Draw.round(context, -w / 2, 2, w, 13, 6, Theme.get(Theme.PANEL));
        Draw.text(context, label, -w / 2 + 5, 5, Theme.get(Theme.TEXT));
        matrices.popMatrix();
    }
}
