package com.blockreplace;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockView;

import java.util.*;

/** Turns chat text like "diamond" into Block of Diamond. */
final class BlockParser {
    private static final Set<String> STOP = Set.of(
        "block", "blocks", "the", "and", "please", "pls", "plz", "make", "give", "change", "turn",
        "want", "use", "with", "some", "lol", "omg", "all", "into", "chunk", "this", "that", "for");

    /** Words that don't directly match a block id. */
    private static final Map<String, String> ALIAS = new HashMap<>();
    static {
        a("wood", "oak_planks"); a("log", "oak_log"); a("logs", "oak_log");
        a("plank", "oak_planks"); a("planks", "oak_planks");
        a("grass", "grass_block"); a("cobble", "cobblestone"); a("leaves", "oak_leaves");
        a("snow", "snow_block"); a("brick", "bricks"); a("wool", "white_wool");
        a("concrete", "white_concrete"); a("golden", "gold_block"); a("lapis", "lapis_block");
        a("glass", "glass"); a("magma", "magma_block"); a("quartz", "quartz_block");
        a("amethyst", "amethyst_block"); a("sponge", "sponge"); a("hay", "hay_block");
        a("bone", "bone_block"); a("honey", "honey_block"); a("dripstone", "dripstone_block");
        a("mushroom", "red_mushroom_block"); a("deepslate", "deepslate"); a("end", "end_stone");
        a("nether", "netherrack"); a("lantern", "sea_lantern");
    }
    private static void a(String k, String v) { ALIAS.put(k, v); }

    private static final String[] SUFFIXES = { "", "_block", "_planks" };
    private static Map<String, Block> fuzzy;

    static Optional<Block> parse(String raw) {
        if (raw == null) return Optional.empty();
        String s = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_ ]", " ").replace('_', ' ').trim();
        if (s.isEmpty()) return Optional.empty();

        // Cobweb is banned: the message does nothing.
        if (s.replace(" ", "").contains("cobweb")) return Optional.empty();

        List<String> tok = new ArrayList<>();
        for (String t : s.split("\\s+")) if (!t.isEmpty()) tok.add(t);
        for (String t : tok) if (t.equals("web") || t.equals("webs")) return Optional.empty();

        // Longest phrase first ("red wool", "end stone"), then single words.
        for (int n = Math.min(3, tok.size()); n >= 1; n--) {
            for (int i = 0; i + n <= tok.size(); i++) {
                List<String> g = tok.subList(i, i + n);
                if (n == 1 && (STOP.contains(g.get(0)) || g.get(0).length() < 3)) continue;
                Block b = lookup(String.join("_", g));
                if (b != null) return Optional.of(b);
            }
        }

        // Typo tolerance: "diamnd" -> diamond
        Map<String, Block> map = fuzzyMap();
        Block best = null; int bestD = Integer.MAX_VALUE;
        for (String t : tok) {
            if (t.length() < 6 || STOP.contains(t)) continue;
            int max = t.length() >= 9 ? 2 : 1;
            for (Map.Entry<String, Block> e : map.entrySet()) {
                if (Math.abs(e.getKey().length() - t.length()) > max) continue;
                int d = dist(t, e.getKey());
                if (d <= max && d < bestD) { bestD = d; best = e.getValue(); }
            }
        }
        return Optional.ofNullable(best);
    }

    private static Block lookup(String id) {
        String al = ALIAS.get(id);
        if (al != null) id = al;
        Block b = tryForms(id);
        if (b != null) return b;
        if (id.endsWith("s") && id.length() > 3) return tryForms(id.substring(0, id.length() - 1));
        return null;
    }

    private static Block tryForms(String id) {
        for (String suf : SUFFIXES) {
            Identifier i = Identifier.tryParse("minecraft:" + id + suf);
            if (i != null && Registries.BLOCK.containsId(i)) {
                Block b = Registries.BLOCK.get(i);
                if (allowed(b)) return b;
            }
        }
        return null;
    }

    /** Only blocks that make sense to fill a chunk with. */
    static boolean allowed(Block b) {
        if (b == Blocks.COBWEB || b == Blocks.AIR || b == Blocks.BARRIER) return false;
        if (b == Blocks.WATER || b == Blocks.LAVA) return true;   // real water, not stained glass
        if (b instanceof BlockEntityProvider) return false;        // chests, furnaces, spawners...
        if (b == Blocks.HONEY_BLOCK) return true;
        net.minecraft.block.BlockState d = b.getDefaultState();
        if (d.isFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN)) return true;
        // slime block etc.: full-looking even though collision is slightly smaller
        return Block.isShapeFullCube(d.getOutlineShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN));
    }

    private static Map<String, Block> fuzzyMap() {
        if (fuzzy != null) return fuzzy;
        Map<String, Block> m = new HashMap<>();
        for (Block b : Registries.BLOCK) {
            if (!allowed(b)) continue;
            String p = Registries.BLOCK.getId(b).getPath();
            m.putIfAbsent(p.replace("_", ""), b);
            if (p.endsWith("_block")) m.putIfAbsent(p.substring(0, p.length() - 6).replace("_", ""), b);
            if (p.endsWith("_planks")) m.putIfAbsent(p.substring(0, p.length() - 7).replace("_", ""), b);
        }
        return fuzzy = m;
    }

    private static int dist(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }
}
