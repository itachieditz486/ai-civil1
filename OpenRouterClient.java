package uk.aicompanion.ai;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Asynchronous OpenRouter chat-completions client. Never blocks the server thread, never logs or
 * echoes the API key, caps response size, rate-limits, and fails closed (completes exceptionally).
 */
public final class OpenRouterClient {
    private static final URI ENDPOINT = URI.create("https://openrouter.ai/api/v1/chat/completions");
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;
    private static final Gson GSON = new Gson();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Semaphore inFlight = new Semaphore(2);
    private final AtomicLong lastCall = new AtomicLong();

    private volatile String apiKey = "";
    private volatile String model = "openai/gpt-4o-mini";
    private volatile long minIntervalMs = 1500;
    private volatile int timeoutSeconds = 15;

    public void configure(String apiKey, String model, long minIntervalMs, int timeoutSeconds) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        if (model != null && !model.isBlank()) this.model = model.trim();
        this.minIntervalMs = Math.max(250, minIntervalMs);
        this.timeoutSeconds = Math.max(3, Math.min(60, timeoutSeconds));
    }

    public boolean hasKey() { return !apiKey.isEmpty(); }
    public String model() { return model; }

    /** Completes with the assistant text, or exceptionally with a key-free message. */
    public CompletableFuture<String> complete(String system, String user) {
        if (apiKey.isEmpty()) return CompletableFuture.failedFuture(new IllegalStateException("no API key configured"));
        long now = System.currentTimeMillis();
        long prev = lastCall.get();
        if (now - prev < minIntervalMs || !lastCall.compareAndSet(prev, now))
            return CompletableFuture.failedFuture(new IllegalStateException("rate limited"));
        if (!inFlight.tryAcquire())
            return CompletableFuture.failedFuture(new IllegalStateException("too many requests in flight"));

        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", 200);
        body.addProperty("temperature", 0.6);
        JsonArray msgs = new JsonArray();
        msgs.add(msg("system", system));
        msgs.add(msg("user", user));
        body.add("messages", msgs);

        HttpRequest req = HttpRequest.newBuilder(ENDPOINT)
            .timeout(Duration.ofSeconds(timeoutSeconds))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
            .build();

        return http.sendAsync(req, HttpResponse.BodyHandlers.ofInputStream())
            .thenApply(resp -> {
                try (InputStream in = resp.body()) {
                    byte[] data = in.readNBytes(MAX_RESPONSE_BYTES + 1);
                    if (data.length > MAX_RESPONSE_BYTES) throw new IllegalStateException("response too large");
                    if (resp.statusCode() / 100 != 2) throw new IllegalStateException("HTTP " + resp.statusCode());
                    JsonObject o = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
                    return o.getAsJsonArray("choices").get(0).getAsJsonObject()
                        .getAsJsonObject("message").get("content").getAsString();
                } catch (IllegalStateException e) {
                    throw e;
                } catch (Exception e) {
                    throw new IllegalStateException("bad response");
                }
            })
            .whenComplete((r, t) -> inFlight.release());
    }

    private static JsonObject msg(String role, String content) {
        JsonObject m = new JsonObject();
        m.addProperty("role", role);
        m.addProperty("content", content);
        return m;
    }
}
