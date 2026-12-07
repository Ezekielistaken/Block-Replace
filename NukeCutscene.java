package com.blockreplace;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Random;

/**
 * Galaxy gift: cinematic nuke.
 *   0-80    warning (letterbox bars, bell, camera looks up)
 *   80-200  missile falls from the sky, countdown
 *   200     impact: white flash, shockwave erases everything around you, you die
 *   270     cutscene over
 * The client (BlockReplaceClient) reads `tick` to draw the bars/text/flash and move the camera.
 */
public final class NukeCutscene {
    public static volatile int tick = -1;
    public static final int WARN_END = 80, IMPACT = 200, END = 270, RADIUS = 40, STEP = 3;
    public static volatile String sender = "";

    private static Vec3d center = Vec3d.ZERO;
    private static int shockR = 0;
    private static final Random RNG = new Random();

    public static boolean active() { return tick >= 0; }

    static void start(ServerPlayerEntity p, String user) {
        if (active()) return;
        sender = user;
        center = p.getPos();
        shockR = 0;
        tick = 0;
        p.sendMessage(Text.literal("\u00a7c\u26a0 " + user + " sent a Galaxy... \u00a74NUKE INCOMING"), false);
    }

    static void tick(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        int t = tick;

        if (!p.isAlive() && t < IMPACT) { tick = -1; return; }

        if (t == 0) {
            // freeze the player in place
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 210, 6, false, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 210, 128, false, false, false));
        }

        if (t < WARN_END) {
            if (t % 20 == 0) sound(w, center, "block.bell.use", 3f, 0.6f);
        } else if (t < IMPACT) {
            float prog = (t - WARN_END) / (float) (IMPACT - WARN_END);
            double y = center.y + 120.0 * (1.0 - prog * prog);   // accelerates as it falls
            for (double dy = 0; dy < 6; dy += 1.0) {
                p.getServerWorld().spawnParticles(p, ParticleTypes.END_ROD, true, center.x, y + dy, center.z, 2, .12, .1, .12, 0.0);
            }
            w.spawnParticles(p, ParticleTypes.FLAME, true, center.x, y - 1, center.z, 25, .3, .8, .3, 0.02);
            w.spawnParticles(p, ParticleTypes.LARGE_SMOKE, true, center.x, y + 4, center.z, 15, .3, 2, .3, 0.01);
            if (t % 6 == 0) sound(w, center, "entity.firework_rocket.launch", 2f, 0.5f + prog * 0.5f);
            if (t % 20 == 0) sound(w, center, "block.note_block.bass", 3f, 0.5f);
        } else if (t == IMPACT) {
            sound(w, center, "entity.generic.explode", 6f, 0.5f);
            sound(w, center, "entity.generic.explode", 6f, 0.3f);
            sound(w, center, "entity.lightning_bolt.thunder", 8f, 0.5f);
            sound(w, center, "entity.dragon_fireball.explode", 6f, 0.4f);
            for (int i = 0; i < 14; i++) {
                w.spawnParticles(p, ParticleTypes.EXPLOSION_EMITTER, true,
                    center.x + RNG.nextGaussian() * 6, center.y + RNG.nextDouble() * 5, center.z + RNG.nextGaussian() * 6,
                    1, 0, 0, 0, 0);
            }
            w.spawnParticles(p, ParticleTypes.FLASH, true, center.x, center.y + 1, center.z, 5, 0, 0, 0, 0);
            Box box = new Box(center, center).expand(RADIUS);
            List<Entity> victims = w.getEntitiesByClass(Entity.class, box, e -> e != p);
            for (Entity e : victims) e.kill();
        }

        if (t >= IMPACT && shockR < RADIUS) {
            int next = Math.min(RADIUS, shockR + STEP);
            destroyShell(w, shockR, next);
            for (int i = 0; i < 3; i++) {
                double a = RNG.nextDouble() * Math.PI * 2;
                w.spawnParticles(p, ParticleTypes.EXPLOSION_EMITTER, true,
                    center.x + Math.cos(a) * next, center.y + RNG.nextInt(4), center.z + Math.sin(a) * next, 1, 0, 0, 0, 0);
            }
            shockR = next;
        }

        if (t == IMPACT + 6) {
            p.damage(w.getDamageSources().genericKill(), Float.MAX_VALUE);   // bypasses totems
        }

        if (t >= END) { tick = -1; return; }
        tick = t + 1;
    }

    private static void destroyShell(ServerWorld w, int r0, int r1) {
        BlockPos c = BlockPos.ofFloored(center);
        long in = (long) r0 * r0, out = (long) r1 * r1;
        BlockPos.Mutable m = new BlockPos.Mutable();
        BlockState air = Blocks.AIR.getDefaultState();
        for (int x = -r1; x <= r1; x++) {
            for (int z = -r1; z <= r1; z++) {
                int wx = c.getX() + x, wz = c.getZ() + z;
                if (!w.getChunkManager().isChunkLoaded(wx >> 4, wz >> 4)) continue;
                for (int y = -r1; y <= r1; y++) {
                    long d2 = (long) x * x + (long) y * y + (long) z * z;
                    if (d2 <= in || d2 > out) continue;
                    int wy = c.getY() + y;
                    if (w.isOutOfHeightLimit(wy)) continue;
                    m.set(wx, wy, wz);
                    BlockState s = w.getBlockState(m);
                    if (s.isAir() || s.getHardness(w, m) < 0) continue;
                    w.setBlockState(m, air, Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    static void sound(ServerWorld w, Vec3d p, String id, float vol, float pitch) {
        SoundEvent se = Registries.SOUND_EVENT.get(Identifier.of("minecraft", id));
        if (se != null) w.playSound(null, p.x, p.y, p.z, se, SoundCategory.MASTER, vol, pitch);
    }
}
