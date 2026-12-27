package dev.lsn.client.module;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Windows only: reads the Spotify desktop app's window title, which is "Artist - Song". */
public final class Spotify {
    private static volatile String song = "Spotify not playing";
    private static Process process;
    private static long retryAt;

    private Spotify() {}

    public static String song() {
        return song.length() > 40 ? song.substring(0, 39) + "…" : song;
    }

    public static void keepRunning(boolean wanted) {
        if (!wanted) {
            if (process != null) process.destroy();
            process = null;
            return;
        }
        if (process != null && process.isAlive() || System.currentTimeMillis() < retryAt) return;
        retryAt = System.currentTimeMillis() + 10_000;
        if (!System.getProperty("os.name").startsWith("Windows")) return;
        // The loop ends by itself if Minecraft closes
        String script = "[Console]::OutputEncoding=[Text.Encoding]::UTF8;"
                + "while(Get-Process -Id " + ProcessHandle.current().pid() + " -ErrorAction SilentlyContinue){"
                + "$t=(Get-Process Spotify -ErrorAction SilentlyContinue|Where-Object{$_.MainWindowTitle}"
                + "|Select-Object -First 1).MainWindowTitle;Write-Output ([string]$t);Start-Sleep -Seconds 2}";
        try {
            process = new ProcessBuilder("powershell", "-NoProfile", "-Command", script).redirectErrorStream(true).start();
            Process started = process;
            Thread reader = new Thread(() -> {
                try (var in = new BufferedReader(new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8))) {
                    for (String line; (line = in.readLine()) != null; ) {
                        song = line.isBlank() || line.startsWith("Spotify") ? "Spotify not playing" : line;
                    }
                } catch (Exception e) {
                    song = "Spotify unavailable";
                }
            }, "lsn-spotify");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            song = "Spotify unavailable";
        }
    }
}
