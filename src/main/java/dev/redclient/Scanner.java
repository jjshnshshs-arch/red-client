package dev.redclient;

import dev.redclient.module.ModuleManager;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;

import java.util.*;

/**
 * Looks through every loaded chunk for block entities (chests, beds, furnaces...) and scores each
 * chunk by how "base-like" it is. Neighbouring scored chunks get merged into one cluster = one base.
 */
public final class Scanner {
    private Scanner() {}

    public static final class Hit {
        public final int x, y, z;
        public final String kind;

        Hit(int x, int y, int z, String kind) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.kind = kind;
        }

        public double dist() {
            return View.dist(x + 0.5, y + 0.5, z + 0.5);
        }
    }

    /** Score of a single chunk. */
    public static final class ChunkScore {
        public final String dim;
        public final int cx, cz;
        public int score;
        public int minX, minY, minZ, maxX, maxY, maxZ;
        public double avgX, avgY, avgZ;

        ChunkScore(String dim, int cx, int cz) {
            this.dim = dim;
            this.cx = cx;
            this.cz = cz;
        }
    }

    /** A group of neighbouring scored chunks. */
    public static final class Cluster {
        public String dim;
        public int score;
        public int chunks;
        public int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        public int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        public double centerX() { return (minX + maxX + 1) / 2.0; }
        public double centerY() { return (minY + maxY + 1) / 2.0; }
        public double centerZ() { return (minZ + maxZ + 1) / 2.0; }
        public double dist() { return View.dist(centerX(), centerY(), centerZ()); }
    }

    /** Block entities in the chunks around you, refreshed every half second. */
    public static List<Hit> hits = new ArrayList<>();
    /** Every scored chunk seen this session (remembered after you walk away). */
    public static final Map<String, ChunkScore> known = new HashMap<>();
    public static List<Cluster> clusters = new ArrayList<>();
    public static String currentDim = "";

    private static int timer;

    public static int weight(String kind) {
        switch (kind) {
            case "chest":
            case "trapped_chest":
            case "barrel":
                return 3;
            case "shulker_box":
                return 5;
            case "ender_chest":
                return 1;
            case "furnace":
            case "blast_furnace":
            case "smoker":
            case "hopper":
            case "crafter":
                return 2;
            case "dispenser":
            case "dropper":
            case "sign":
            case "hanging_sign":
            case "decorated_pot":
            case "lectern":
                return 1;
            case "bed":
            case "enchanting_table":
            case "brewing_stand":
                return 4;
            case "beacon":
                return 25;
            default:
                return 0;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            hits = new ArrayList<>();
            clusters = new ArrayList<>();
            return;
        }
        if (!ModuleManager.scannerNeeded()) return;
        if (--timer > 0) return;
        timer = 10;

        String dim = mc.world.getRegistryKey().getValue().toString();
        currentDim = dim;
        int r = Math.min(mc.options.getViewDistance().getValue(), 16);
        ChunkPos pc = mc.player.getChunkPos();
        List<Hit> out = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = pc.x + dx;
                int cz = pc.z + dz;
                Chunk chunk = mc.world.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;

                ChunkScore cs = new ChunkScore(dim, cx, cz);
                int n = 0;
                double sx = 0, sy = 0, sz = 0;
                cs.minX = cs.minY = cs.minZ = Integer.MAX_VALUE;
                cs.maxX = cs.maxY = cs.maxZ = Integer.MIN_VALUE;

                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    String kind = Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).getPath();
                    BlockPos bp = be.getPos();
                    out.add(new Hit(bp.getX(), bp.getY(), bp.getZ(), kind));

                    int w = weight(kind);
                    if (w <= 0) continue;
                    cs.score += w;
                    n++;
                    sx += bp.getX();
                    sy += bp.getY();
                    sz += bp.getZ();
                    cs.minX = Math.min(cs.minX, bp.getX());
                    cs.minY = Math.min(cs.minY, bp.getY());
                    cs.minZ = Math.min(cs.minZ, bp.getZ());
                    cs.maxX = Math.max(cs.maxX, bp.getX());
                    cs.maxY = Math.max(cs.maxY, bp.getY());
                    cs.maxZ = Math.max(cs.maxZ, bp.getZ());
                }

                String key = dim + ":" + cx + ":" + cz;
                if (n > 0) {
                    cs.avgX = sx / n;
                    cs.avgY = sy / n;
                    cs.avgZ = sz / n;
                    known.put(key, cs);
                } else {
                    known.remove(key);
                }
            }
        }

        hits = out;
        rebuildClusters(dim);
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    private static void rebuildClusters(String dim) {
        Map<Long, ChunkScore> grid = new HashMap<>();
        for (ChunkScore cs : known.values()) {
            if (cs.dim.equals(dim)) grid.put(key(cs.cx, cs.cz), cs);
        }

        List<Cluster> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Map.Entry<Long, ChunkScore> e : grid.entrySet()) {
            if (seen.contains(e.getKey())) continue;

            Cluster c = new Cluster();
            c.dim = dim;
            ArrayDeque<ChunkScore> queue = new ArrayDeque<>();
            queue.add(e.getValue());
            seen.add(e.getKey());

            while (!queue.isEmpty()) {
                ChunkScore cs = queue.poll();
                c.score += cs.score;
                c.chunks++;
                c.minX = Math.min(c.minX, cs.minX);
                c.minY = Math.min(c.minY, cs.minY);
                c.minZ = Math.min(c.minZ, cs.minZ);
                c.maxX = Math.max(c.maxX, cs.maxX);
                c.maxY = Math.max(c.maxY, cs.maxY);
                c.maxZ = Math.max(c.maxZ, cs.maxZ);

                for (int ox = -1; ox <= 1; ox++) {
                    for (int oz = -1; oz <= 1; oz++) {
                        if (ox == 0 && oz == 0) continue;
                        long k = key(cs.cx + ox, cs.cz + oz);
                        ChunkScore nb = grid.get(k);
                        if (nb != null && seen.add(k)) queue.add(nb);
                    }
                }
            }
            result.add(c);
        }
        clusters = result;
    }

    /** Clusters in the current dimension scoring at least the given amount, nearest first. */
    public static List<Cluster> bases(int minScore) {
        List<Cluster> out = new ArrayList<>();
        for (Cluster c : clusters) if (c.score >= minScore) out.add(c);
        out.sort(Comparator.comparingDouble(Cluster::dist));
        return out;
    }
}
