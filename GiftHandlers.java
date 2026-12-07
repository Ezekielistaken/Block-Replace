package com.blockreplace;

import com.blockreplace.EventBridge.Event;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * ADD NEW GIFTS HERE. One line each:  reg("gift name", (player, count, user) -> ...);
 * The gift name is the TikTok gift name in lowercase.
 */
final class GiftHandlers {
    interface Handler { void run(ServerPlayerEntity p, int count, String user); }

    private static final Map<String, Handler> MAP = new HashMap<>();
    private static final Random RNG = new Random();

    static {
        reg("rose", (p, count, user) -> {
            announce(p, user, "Rose", "Creeper incoming!");
            for (int i = 0; i < Math.min(count, 10); i++) spawnCreeper(p, user);
        });
        reg("hand heart", (p, count, user) -> {
            announce(p, user, "Hand Heart", "GOD KIT!");
            GodKit.give(p);
        });
        reg("galaxy", (p, count, user) -> NukeCutscene.start(p, user));
    }

    private static void reg(String name, Handler h) { MAP.put(name, h); }

    static void handle(ServerPlayerEntity p, Event e) {
        Handler h = MAP.get(e.text().toLowerCase(Locale.ROOT).trim());
        if (h != null) h.run(p, e.count(), e.user());
    }

    static void announce(ServerPlayerEntity p, String user, String gift, String msg) {
        p.sendMessage(Text.literal("\u00a7d" + user + " \u00a7fsent a \u00a7e" + gift + "\u00a7f - " + msg), false);
    }

    private static void spawnCreeper(ServerPlayerEntity p, String user) {
        ServerWorld w = p.getServerWorld();
        BlockPos spot = p.getBlockPos();
        for (int tries = 0; tries < 12; tries++) {
            double a = RNG.nextDouble() * Math.PI * 2;
            int d = 3 + RNG.nextInt(3);
            BlockPos c = p.getBlockPos().add((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
            if (w.getBlockState(c).isAir() && w.getBlockState(c.up()).isAir()) { spot = c; break; }
        }
        CreeperEntity cr = EntityType.CREEPER.create(w);
        if (cr == null) return;
        cr.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, RNG.nextFloat() * 360f, 0f);
        cr.setCustomName(Text.literal(user));
        cr.setCustomNameVisible(true);
        w.spawnEntity(cr);
    }
}
