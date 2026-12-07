package com.blockreplace;

import com.blockreplace.EventBridge.Event;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.*;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class BlockReplaceMod implements ModInitializer {
    /** 200 ticks = 10 seconds */
    public static final int INTERVAL = 200;

    private static int timer = INTERVAL;
    private static boolean paused = false;
    private static final List<Event> window = new ArrayList<>();
    private static final ArrayDeque<Event> gifts = new ArrayDeque<>();

    @Override
    public void onInitialize() {
        Config.load();
        EventBridge.start(8765);

        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            EventBridge.accepting = true;
            if (Config.autoConnect && !Config.username.isEmpty() && !BridgeProcess.isActive())
                BridgeProcess.start(Config.username);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            EventBridge.accepting = false;
            EventBridge.QUEUE.clear();
            window.clear();
            gifts.clear();
            timer = INTERVAL;
            ChunkReplacer.clear();
            HudState.clear();
            NukeCutscene.tick = -1;
        });
        ServerTickEvents.END_SERVER_TICK.register(BlockReplaceMod::tick);

        // Test commands so you can try everything without being live
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(
            literal("blockreplace")
                .then(literal("chat").then(argument("user", StringArgumentType.word())
                    .then(argument("text", StringArgumentType.greedyString()).executes(c -> {
                        enqueue(new Event("chat", StringArgumentType.getString(c, "user"),
                                StringArgumentType.getString(c, "text"), 1));
                        c.getSource().sendFeedback(() -> Text.literal("Queued chat message."), false);
                        return 1;
                    }))))
                .then(literal("gift").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                    enqueue(new Event("gift", "TestUser", StringArgumentType.getString(c, "name"), 1));
                    c.getSource().sendFeedback(() -> Text.literal("Queued gift."), false);
                    return 1;
                })))
                .then(literal("now").executes(c -> { timer = 1; return 1; }))
                .then(literal("pause").executes(c -> { paused = true;
                    c.getSource().sendFeedback(() -> Text.literal("Block Replace paused."), false); return 1; }))
                .then(literal("resume").executes(c -> { paused = false;
                    c.getSource().sendFeedback(() -> Text.literal("Block Replace resumed."), false); return 1; }))
        ));
    }

    private static void enqueue(Event e) {
        if (e.type().equals("chat")) {
            if (window.size() < 300) window.add(e);
        } else if (e.type().equals("gift")) {
            if (gifts.size() < 100) gifts.add(e);
        }
    }

    private static void tick(MinecraftServer server) {
        Event e;
        while ((e = EventBridge.QUEUE.poll()) != null) enqueue(e);

        List<ServerPlayerEntity> list = server.getPlayerManager().getPlayerList();
        if (list.isEmpty()) { window.clear(); return; }
        ServerPlayerEntity p = list.get(0);

        ChunkReplacer.tick();

        if (NukeCutscene.active()) { NukeCutscene.tick(p); return; }
        if (!p.isAlive()) return;

        if (!gifts.isEmpty()) GiftHandlers.handle(p, gifts.poll());

        if (paused) return;
        HudState.progress = timer / (float) INTERVAL;
        if (--timer <= 0) {
            timer = INTERVAL;
            pick(p);
        }
    }

    /** Every 10s: choose a random chatter whose comment contains a usable block. */
    private static void pick(ServerPlayerEntity p) {
        Collections.shuffle(window);
        for (Event e : window) {
            Optional<Block> b = BlockParser.parse(e.text());
            if (b.isPresent()) {
                HudState.show(e.user(), b.get());
                ChunkReplacer.start(p.getServerWorld(), p.getChunkPos(), b.get().getDefaultState());
                break;
            }
        }
        window.clear();
    }
}
