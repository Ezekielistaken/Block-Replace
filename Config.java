package com.blockreplace;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Saves your TikTok username so you only type it once. */
public final class Config {
    public static volatile String username = "";
    public static volatile boolean autoConnect = false;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("blockreplace.properties"); }

    public static void load() {
        try (InputStream in = Files.newInputStream(file())) {
            Properties p = new Properties(); p.load(in);
            username = p.getProperty("username", "");
            autoConnect = Boolean.parseBoolean(p.getProperty("autoConnect", "false"));
        } catch (Exception ignored) { }
    }

    public static void save() {
        try (OutputStream out = Files.newOutputStream(file())) {
            Properties p = new Properties();
            p.setProperty("username", username);
            p.setProperty("autoConnect", String.valueOf(autoConnect));
            p.store(out, "Block Replace");
        } catch (Exception ignored) { }
    }
}
