package com.blockreplace;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.TimeUnit;

/** Runs the bundled TikTok bridge (Node.js) for you, so you only type your username in the menu. */
public final class BridgeProcess {
    public static volatile String status = "Not connected";
    public static volatile String lastChat = "";
    public static volatile int chatCount = 0;

    private static volatile Process proc;
    private static volatile boolean starting;
    private static volatile int gen = 0;

    static { Runtime.getRuntime().addShutdownHook(new Thread(BridgeProcess::stop)); }

    public static boolean isActive() {
        Process p = proc;
        return starting || (p != null && p.isAlive());
    }

    public static synchronized void start(String user) {
        if (isActive()) return;
        starting = true; chatCount = 0; lastChat = ""; status = "Starting...";
        final int my = ++gen;
        Thread t = new Thread(() -> run(user, my), "BlockReplace-Bridge");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        gen++;
        starting = false;
        Process p = proc; proc = null;
        if (p != null) p.destroyForcibly();
        status = "Not connected";
    }

    private static void run(String user, int my) {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("blockreplace-bridge");
            Files.createDirectories(dir);
            copy("/bridge/bridge.js", dir.resolve("bridge.js"));
            copy("/bridge/package.json", dir.resolve("package.json"));

            boolean win = System.getProperty("os.name").toLowerCase().contains("win");

            // 1. Is Node.js installed?
            int major;
            try {
                Process v = new ProcessBuilder("node", "-v").redirectErrorStream(true).start();
                String out = new String(v.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                v.waitFor(10, TimeUnit.SECONDS);
                major = Integer.parseInt(out.replace("v", "").split("\\.")[0]);
            } catch (Exception e) {
                status = "Node.js not found. Install it from nodejs.org, then fully restart the Modrinth app.";
                return;
            }
            if (major < 18) { status = "Node.js is too old (need v18+). Install the LTS version."; return; }

            // 2. First time only: download the TikTok library
            if (!Files.exists(dir.resolve("node_modules").resolve("tiktok-live-connector"))) {
                status = "First-time setup: installing TikTok library (about a minute)...";
                ProcessBuilder npm = win
                    ? new ProcessBuilder("cmd", "/c", "npm", "install", "--no-audit", "--no-fund")
                    : new ProcessBuilder("npm", "install", "--no-audit", "--no-fund");
                Process p = npm.directory(dir.toFile()).redirectErrorStream(true).start();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String l; while ((l = r.readLine()) != null) System.out.println("[BlockReplace/npm] " + l);
                }
                if (!p.waitFor(5, TimeUnit.MINUTES) || p.exitValue() != 0) {
                    status = "npm install failed. Check your internet, then press Connect again.";
                    return;
                }
            }
            if (my != gen) return;

            // 3. Run the bridge
            status = "Connecting to @" + user + "...";
            Process p = new ProcessBuilder("node", "bridge.js", user)
                .directory(dir.toFile()).redirectErrorStream(true).start();
            proc = p;
            starting = false;
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    System.out.println("[BlockReplace/bridge] " + line);
                    if (line.startsWith("[chat]")) { chatCount++; lastChat = line.substring(6).trim(); }
                    else if (line.startsWith("Connected") || line.startsWith("Connect failed")
                          || line.startsWith("Disconnected")) status = line;
                }
            }
            if (my == gen && proc == p) { status = "Bridge stopped. Press Connect to try again."; proc = null; }
        } catch (Exception e) {
            status = "Error: " + e.getMessage();
        } finally {
            starting = false;
        }
    }

    private static void copy(String res, Path to) throws Exception {
        try (InputStream in = BridgeProcess.class.getResourceAsStream(res)) {
            Files.copy(in, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
