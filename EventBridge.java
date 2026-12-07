package com.blockreplace;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Tiny local HTTP server. The TikTok bridge script POSTs JSON to http://127.0.0.1:8765/event */
public final class EventBridge {
    public record Event(String type, String user, String text, int count) {}

    public static final ConcurrentLinkedQueue<Event> QUEUE = new ConcurrentLinkedQueue<>();
    public static volatile boolean accepting = false;

    public static void start(int port) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            server.createContext("/event", ex -> {
                try {
                    String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    JsonObject o = JsonParser.parseString(body).getAsJsonObject();
                    if (accepting && QUEUE.size() < 1000) {
                        QUEUE.add(new Event(
                            o.get("type").getAsString(),
                            o.has("user") ? o.get("user").getAsString() : "unknown",
                            o.has("text") ? o.get("text").getAsString() : "",
                            o.has("count") ? Math.max(1, o.get("count").getAsInt()) : 1));
                    }
                    ex.sendResponseHeaders(200, -1);
                } catch (Exception e) {
                    ex.sendResponseHeaders(400, -1);
                } finally {
                    ex.close();
                }
            });
            server.setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "BlockReplace-Bridge"); t.setDaemon(true); return t;
            }));
            server.start();
            System.out.println("[BlockReplace] Listening for TikTok events on 127.0.0.1:" + port);
        } catch (Exception e) {
            System.err.println("[BlockReplace] Could not start bridge server: " + e);
        }
    }
}
