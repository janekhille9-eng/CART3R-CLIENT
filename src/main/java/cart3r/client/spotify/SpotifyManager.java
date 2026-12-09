package cart3r.client.spotify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.awt.Desktop;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Spotify Connect integration using OAuth 2.0 Authorization Code + PKCE.
 * No client secret is stored by the mod. A Spotify Developer app and the
 * loopback redirect URI documented in the README are required.
 */
public final class SpotifyManager {
    public static final String REDIRECT_URI = "http://127.0.0.1:8888/callback";
    private static final String API = "https://api.spotify.com/v1";
    private static final String TOKEN_URL = "https://accounts.spotify.com/api/token";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "CART3R-Spotify");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile String clientId = "";
    private static volatile String accessToken = "";
    private static volatile String refreshToken = "";
    private static volatile long expiresAt;
    private static volatile String status = "Not connected";
    private static volatile String track = "Nothing playing";
    private static volatile String artist = "";
    private static volatile String album = "";
    private static volatile boolean playing;
    private static volatile ServerSocket callbackServer;
    private static volatile long nextAutomaticRefresh;

    private SpotifyManager() {}

    private static Path configPath() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
                .resolve("cart3r-spotify.properties");
    }

    public static void load() {
        Properties p = new Properties();
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;
        try (var in = Files.newInputStream(path)) {
            p.load(in);
            clientId = p.getProperty("clientId", "");
            refreshToken = p.getProperty("refreshToken", "");
            status = refreshToken.isBlank() ? "Not connected — enter your Client ID" : "Session saved; refreshing token…";
            if (!refreshToken.isBlank()) refreshAccessToken();
        } catch (IOException e) {
            status = "Could not read Spotify settings";
        }
    }

    private static synchronized void save() {
        Properties p = new Properties();
        p.setProperty("clientId", clientId);
        if (!refreshToken.isBlank()) p.setProperty("refreshToken", refreshToken);
        try {
            Files.createDirectories(configPath().getParent());
            try (var out = Files.newOutputStream(configPath())) {
                p.store(out, "CART3R Spotify connection — do not share this file");
            }
        } catch (IOException e) {
            status = "Could not save Spotify settings";
        }
    }

    public static String getClientId() { return clientId; }
    public static String getStatus() { return status; }
    public static String getTrack() { return track; }
    public static String getArtist() { return artist; }
    public static String getAlbum() { return album; }
    public static boolean isPlaying() { return playing; }
    public static boolean isConnected() { return !refreshToken.isBlank() || !accessToken.isBlank(); }

    /** Opens Spotify's official web player without requiring a developer Client ID. */
    public static void openWebPlayer() {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create("https://open.spotify.com/"));
                status = "Spotify Web Player opened in your browser";
            } else {
                status = "Open https://open.spotify.com/ in your browser";
            }
        } catch (Exception e) {
            status = "Could not open Spotify: " + safeMessage(e);
        }
    }

    public static void connect(String id) {
        String clean = id == null ? "" : id.trim();
        if (!clean.matches("[A-Za-z0-9]{20,64}")) {
            status = "Enter a valid Spotify Client ID";
            return;
        }
        clientId = clean;
        save();
        EXECUTOR.execute(SpotifyManager::beginAuthorization);
    }

    private static void beginAuthorization() {
        try {
            closeCallbackServer();
            byte[] random = new byte[64];
            new SecureRandom().nextBytes(random);
            String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            String state = randomToken(24);
            ServerSocket server = new ServerSocket();
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 8888));
            callbackServer = server;
            Thread callbackThread = new Thread(() -> awaitCallback(server, state, verifier), "CART3R-Spotify-OAuth");
            callbackThread.setDaemon(true);
            callbackThread.start();

            String scope = "user-read-playback-state user-read-currently-playing user-modify-playback-state";
            String auth = "https://accounts.spotify.com/authorize?response_type=code"
                    + "&client_id=" + enc(clientId)
                    + "&scope=" + enc(scope)
                    + "&redirect_uri=" + enc(REDIRECT_URI)
                    + "&state=" + enc(state)
                    + "&code_challenge_method=S256&code_challenge=" + enc(challenge);
            status = "Waiting for Spotify authorization in your browser…";
            if (!Desktop.isDesktopSupported()) {
                status = "Open this authorization URL manually: " + auth;
                return;
            }
            Desktop.getDesktop().browse(URI.create(auth));
        } catch (Exception e) {
            status = "Spotify login could not start: " + safeMessage(e);
            closeCallbackServer();
        }
    }

    private static void awaitCallback(ServerSocket server, String expectedState, String verifier) {
        try (Socket socket = server.accept()) {
            socket.setSoTimeout(10_000);
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String requestLine = reader.readLine();
            String header;
            while ((header = reader.readLine()) != null && !header.isEmpty()) { /* consume HTTP headers */ }
            String target = requestLine == null ? "/" : requestLine.split(" ", 3)[1];
            String query = URI.create("http://127.0.0.1" + target).getRawQuery();
            var values = parseQuery(query == null ? "" : query);
            String returnedState = values.getOrDefault("state", "");
            String code = values.getOrDefault("code", "");
            String error = values.getOrDefault("error", "");
            String page;
            boolean authorized = expectedState.equals(returnedState) && error.isBlank() && !code.isBlank();
            if (!expectedState.equals(returnedState)) {
                page = "Spotify login state mismatch. Return to Minecraft and try again.";
                status = "Spotify authorization rejected (state mismatch)";
            } else if (!error.isBlank() || code.isBlank()) {
                page = "Spotify authorization was cancelled. Return to Minecraft.";
                status = "Spotify authorization cancelled";
            } else {
                page = "Spotify connected. You can return to Minecraft!";
                status = "Finishing Spotify connection…";
            }
            byte[] body = ("<!doctype html><meta charset=utf-8><title>CART3R Spotify</title>"
                    + "<body style='background:#090711;color:#eee;font:20px sans-serif;text-align:center;padding:12vh'>"
                    + "CART3R: " + page + "</body>").getBytes(StandardCharsets.UTF_8);
            OutputStream output = socket.getOutputStream();
            String headers = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\n"
                    + "Content-Length: " + body.length + "\r\nConnection: close\r\n\r\n";
            output.write(headers.getBytes(StandardCharsets.US_ASCII));
            output.write(body);
            output.flush();
            if (authorized) EXECUTOR.execute(() -> exchangeCode(code, verifier));
        } catch (Exception e) {
            status = "Spotify callback failed: " + safeMessage(e);
        } finally {
            closeCallbackServer();
        }
    }

    private static void exchangeCode(String code, String verifier) {
        try {
            String body = "client_id=" + enc(clientId) + "&grant_type=authorization_code"
                    + "&code=" + enc(code) + "&redirect_uri=" + enc(REDIRECT_URI)
                    + "&code_verifier=" + enc(verifier);
            HttpResponse<String> response = sendForm(TOKEN_URL, body);
            if (response.statusCode() != 200) throw new IOException("token endpoint returned " + response.statusCode());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            accessToken = json.get("access_token").getAsString();
            if (json.has("refresh_token")) refreshToken = json.get("refresh_token").getAsString();
            expiresAt = System.currentTimeMillis() + json.get("expires_in").getAsLong() * 1000L;
            save();
            status = "Spotify connected";
            refreshPlayback();
        } catch (Exception e) {
            status = "Spotify token exchange failed: " + safeMessage(e);
        }
    }

    private static void refreshAccessToken() {
        EXECUTOR.execute(() -> {
            try {
                String body = "client_id=" + enc(clientId) + "&grant_type=refresh_token"
                        + "&refresh_token=" + enc(refreshToken);
                HttpResponse<String> response = sendForm(TOKEN_URL, body);
                if (response.statusCode() != 200) throw new IOException("refresh endpoint returned " + response.statusCode());
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                accessToken = json.get("access_token").getAsString();
                if (json.has("refresh_token")) refreshToken = json.get("refresh_token").getAsString();
                expiresAt = System.currentTimeMillis() + json.get("expires_in").getAsLong() * 1000L;
                save();
                status = "Spotify connected";
                refreshPlayback();
            } catch (Exception e) {
                status = "Spotify session expired — reconnect in CART3R";
                accessToken = "";
            }
        });
    }

    private static boolean ensureToken() {
        if (!accessToken.isBlank() && System.currentTimeMillis() < expiresAt - 60_000) return true;
        if (!refreshToken.isBlank()) refreshAccessToken();
        return false;
    }

    /** Refresh playback periodically while the client is running; Spotify is polled only every 8 seconds. */
    public static void tick() {
        long now = System.currentTimeMillis();
        if (isConnected() && now >= nextAutomaticRefresh) {
            nextAutomaticRefresh = now + 8_000L;
            refreshPlayback();
        }
    }

    public static void refreshPlayback() {
        nextAutomaticRefresh = System.currentTimeMillis() + 8_000L;
        EXECUTOR.execute(() -> {
            if (!ensureToken()) { if (!isConnected()) status = "Connect a Spotify account first"; return; }
            try {
                HttpResponse<String> response = sendApi("GET", API + "/me/player", null);
                if (response.statusCode() == 204) {
                    track = "No active Spotify device";
                    artist = "";
                    album = "";
                    playing = false;
                    status = "Open Spotify on a device to start playback";
                } else if (response.statusCode() == 200) {
                    JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                    playing = json.has("is_playing") && json.get("is_playing").getAsBoolean();
                    JsonObject item = json.has("item") && json.get("item").isJsonObject()
                            ? json.getAsJsonObject("item") : null;
                    if (item != null) {
                        track = item.has("name") ? item.get("name").getAsString() : "Unknown track";
                        artist = item.has("artists") && item.getAsJsonArray("artists").size() > 0
                                ? item.getAsJsonArray("artists").get(0).getAsJsonObject().get("name").getAsString() : "";
                        album = item.has("album") ? item.getAsJsonObject("album").get("name").getAsString() : "";
                    } else { track = "Nothing playing"; artist = ""; album = ""; }
                    status = "Spotify connected";
                } else if (response.statusCode() == 401) {
                    accessToken = "";
                    refreshAccessToken();
                } else {
                    status = "Spotify playback unavailable (HTTP " + response.statusCode() + ")";
                }
            } catch (Exception e) { status = "Spotify connection error: " + safeMessage(e); }
        });
    }

    public static void togglePlayback() { control("PUT", playing ? "/pause" : "/play"); }
    public static void next() { control("POST", "/next"); }
    public static void previous() { control("POST", "/previous"); }

    private static void control(String method, String endpoint) {
        EXECUTOR.execute(() -> {
            if (!ensureToken()) { status = "Spotify is reconnecting — try again in a moment"; return; }
            try {
                HttpResponse<String> response = sendApi(method, API + "/me/player" + endpoint, null);
                if (response.statusCode() == 204 || response.statusCode() == 202) {
                    status = "Spotify command sent";
                    refreshPlayback();
                } else if (response.statusCode() == 401) {
                    accessToken = "";
                    status = "Spotify session expired — reconnect";
                } else if (response.statusCode() == 404) {
                    status = "No active Spotify device — open Spotify first";
                } else {
                    status = "Spotify command failed (HTTP " + response.statusCode() + ")";
                }
            } catch (Exception e) { status = "Spotify command error: " + safeMessage(e); }
        });
    }

    public static void disconnect() {
        accessToken = "";
        refreshToken = "";
        expiresAt = 0;
        playing = false;
        track = "Nothing playing";
        artist = "";
        album = "";
        status = "Disconnected";
        save();
    }

    private static HttpResponse<String> sendForm(String url, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> sendApi(String method, String url, String body) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + accessToken);
        if ("GET".equals(method)) builder.GET();
        else if ("POST".equals(method)) builder.POST(HttpRequest.BodyPublishers.noBody());
        else if ("PUT".equals(method)) builder.PUT(body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String randomToken(int bytes) {
        byte[] data = new byte[bytes]; new SecureRandom().nextBytes(data);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }
    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static java.util.Map<String, String> parseQuery(String query) {
        java.util.Map<String, String> values = new java.util.HashMap<>();
        for (String part : query.split("&")) {
            int split = part.indexOf('=');
            if (split > 0) values.put(URLDecoder.decode(part.substring(0, split), StandardCharsets.UTF_8),
                    URLDecoder.decode(part.substring(split + 1), StandardCharsets.UTF_8));
        }
        return values;
    }
    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message.replaceAll("[\r\n]", " ");
    }
    private static synchronized void closeCallbackServer() {
        if (callbackServer != null) {
            try { callbackServer.close(); } catch (IOException ignored) { }
            callbackServer = null;
        }
    }
}
