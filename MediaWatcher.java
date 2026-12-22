package dev.aurora.lyrics;

import dev.aurora.Aurora;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.List;

/** Reads "what is playing" from the OS: media session on Windows, playerctl on Linux. */
final class MediaWatcher {
    record Song(String title, String artist, long positionMs, long durationMs, boolean playing, long readAt) {}

    private static volatile Song song;
    private static volatile boolean running;
    private static Thread thread;
    private static Process process;

    static Song song() { return song; }

    static long position() {
        Song s = song;
        if (s == null) return 0;
        return s.positionMs() + (s.playing() ? System.currentTimeMillis() - s.readAt() : 0);
    }

    static synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(MediaWatcher::run, "aurora-media");
        thread.setDaemon(true);
        thread.start();
    }

    static synchronized void stop() {
        if (!running) return;
        running = false;
        song = null;
        if (process != null) process.destroy();
        thread.interrupt();
    }

    private static void run() {
        String os = System.getProperty("os.name").toLowerCase();
        try {
            if (os.contains("win")) windows();
            else if (os.contains("linux")) linux();
        } catch (InterruptedException ignored) {
            // stopped
        } catch (IOException e) {
            Aurora.LOG.warn("Media detection unavailable, use /aurora song", e);
        }
    }

    private static void windows() throws IOException {
        Path script = Files.createTempFile("aurora-media", ".ps1");
        script.toFile().deleteOnExit();
        try (InputStream in = MediaWatcher.class.getResourceAsStream("/media.ps1")) {
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
        }
        process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                "-ExecutionPolicy", "Bypass", "-File", script.toString(),
                "-ParentPid", Long.toString(ProcessHandle.current().pid()))
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.US_ASCII))) {
            String line;
            while (running && (line = reader.readLine()) != null) {
                String[] p = line.split("\\|", -1);
                if (p.length != 5) {
                    song = null;
                    continue;
                }
                try {
                    song = new Song(decode(p[0]), decode(p[1]), Long.parseLong(p[2]), Long.parseLong(p[3]),
                            p[4].equals("1"), System.currentTimeMillis());
                } catch (IllegalArgumentException e) {
                    song = null;
                }
            }
        }
    }

    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static void linux() throws IOException, InterruptedException {
        List<String> command = List.of("playerctl", "metadata", "--format",
                "{{title}}\t{{artist}}\t{{position}}\t{{mpris:length}}\t{{status}}");
        while (running) {
            Process p = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            p.waitFor();
            String[] f = out.split("\t", -1);
            try {
                song = f.length == 5 && !f[0].isEmpty()
                        ? new Song(f[0], f[1], Long.parseLong(f[2]) / 1000,
                                f[3].isEmpty() ? 0 : Long.parseLong(f[3]) / 1000,
                                f[4].equals("Playing"), System.currentTimeMillis())
                        : null;
            } catch (NumberFormatException e) {
                song = null;
            }
            Thread.sleep(500);
        }
    }
}
