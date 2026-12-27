package dev.aurora.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aurora.Aurora;
import dev.aurora.Config;
import dev.aurora.Module;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Current song and its synced lyrics from lrclib.net. */
public final class Lyrics {
    public record Line(long time, String text) {}

    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]\\s*(.*)");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private static volatile List<Line> lines = List.of();
    private static volatile String title = "";
    private static volatile int request;
    private static String track = "";
    private static boolean manual;
    private static long manualStart;

    public static List<Line> lines() { return lines; }
    public static long duration() {
        var s = MediaWatcher.song();
        return s == null ? 0 : s.durationMs();
    }
    public static boolean playing() {
        var s = MediaWatcher.song();
        return s != null && s.playing();
    }
    public static String title() { return title; }

    public static long position() {
        long base = manual ? System.currentTimeMillis() - manualStart : MediaWatcher.position();
        return base + Config.get().lyricsOffsetMs;
    }

    /** Manual mode: the song clock starts when the command is run. */
    public static void manual(String query) {
        manual = true;
        manualStart = System.currentTimeMillis();
        load(query, "q=" + encode(query), 0);
    }

    public static void auto() {
        manual = false;
        track = "";
        title = "";
        lines = List.of();
    }

    public static void tick() {
        if (!Module.LYRICS.on()) {
            MediaWatcher.stop();
            return;
        }
        if (manual) return;
        MediaWatcher.start();
        MediaWatcher.Song song = MediaWatcher.song();
        if (song == null) {
            if (!track.isEmpty()) auto();
            return;
        }
        String key = song.artist() + " - " + song.title();
        if (key.equals(track)) return;
        track = key;

        String name = clean(song.title());
        String artist = song.artist().replaceAll("(?i)\\s*(- topic|vevo|official)$", "");
        int dash = name.indexOf(" - "); // Browser titles are often "Artist - Song".
        if (dash > 0) {
            artist = name.substring(0, dash);
            name = name.substring(dash + 3);
        }
        load(artist + " - " + name, "track_name=" + encode(name) + "&artist_name=" + encode(artist),
                song.durationMs() / 1000);
    }

    private static String clean(String s) {
        return s.replaceAll("(?i)\\s*[(\\[][^)\\]]*(official|video|audio|lyric|remaster)[^)\\]]*[)\\]]", "").trim();
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static void load(String label, String query, long duration) {
        int id = ++request;
        title = label;
        lines = List.of();
        HttpRequest http = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/search?" + query))
                .header("User-Agent", "AuroraVisuals/1.0")
                .timeout(Duration.ofSeconds(15))
                .build();
        HTTP.sendAsync(http, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
            if (id != request || response.statusCode() != 200) return;
            JsonArray results = JsonParser.parseString(response.body()).getAsJsonArray();
            String best = null;
            double bestDiff = Double.MAX_VALUE;
            for (JsonElement element : results) {
                JsonObject o = element.getAsJsonObject();
                if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) continue;
                double diff = duration > 0 && o.has("duration") && !o.get("duration").isJsonNull()
                        ? Math.abs(o.get("duration").getAsDouble() - duration) : 0;
                if (diff < bestDiff) {
                    bestDiff = diff;
                    best = o.get("syncedLyrics").getAsString();
                }
            }
            if (best != null) lines = parse(best);
        }).exceptionally(e -> {
            Aurora.LOG.warn("Lyrics request failed", e);
            return null;
        });
    }

    private static List<Line> parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\n")) {
            Matcher m = LRC.matcher(raw.trim());
            if (!m.matches()) continue;
            long ms = Long.parseLong(m.group(1)) * 60_000 + Math.round(Double.parseDouble(m.group(2)) * 1000);
            out.add(new Line(ms, m.group(3).isBlank() ? "♪" : m.group(3)));
        }
        return out;
    }
}
