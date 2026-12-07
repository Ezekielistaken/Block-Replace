package com.blockreplace;

import net.minecraft.block.Block;

/** Shared between server + client (single player runs both in one JVM). */
public final class HudState {
    public static volatile String user = null;
    public static volatile Block block = null;
    public static volatile float progress = 1f;

    static void show(String u, Block b) { user = u; block = b; }
    static void clear() { user = null; block = null; progress = 1f; }
}
