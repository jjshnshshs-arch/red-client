package dev.redclient.module;

import dev.redclient.Esp;
import dev.redclient.HudLayout;
import dev.redclient.RedClient;
import dev.redclient.Scanner;
import dev.redclient.View;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BaseModules {
    private BaseModules() {}

    private static void add(Module m) {
        ModuleManager.register(m);
    }

    private static int minScore() {
        Module finder = ModuleManager.get("BaseFinder");
        return finder == null ? 12 : (int) finder.value;
    }

    /** Marks one kind of block entity (beds, spawners...) that tends to give a base away. */
    private static Module finder(String name, String desc, Set<String> kinds) {
        return new Module(Tab.BASE_FIND, name, desc)
                .scan()
                .setting("Range", 256, 16, 512, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Scanner.Hit h : Scanner.hits) {
                        if (!kinds.contains(h.kind)) continue;
                        double d = h.dist();
                        if (d > m.value) continue;
                        Esp.blockBox(ctx, h.x, h.y, h.z, Esp.colorFor(h.kind),
                                Esp.pretty(h.kind) + " " + Math.round(d) + "m");
                    }
                });
    }

    // ---- PlayerTracker data ----

    private static final class Seen {
        double x, y, z;
        long time;
        String dim;
    }

    private static final Map<String, Seen> SEEN = new LinkedHashMap<>();

    // ---- BaseLogger data ----

    private static final List<double[]> LOGGED = new ArrayList<>();
    private static int logTimer;

    public static void register() {

        add(new Module(Tab.BASE_FIND, "BaseFinder",
                "Scores every loaded chunk by chests, beds, furnaces etc and boxes likely bases")
                .scan()
                .setting("MinScore", 12, 4, 60, 2)
                .onHud((m, ctx, mc, tp) -> {
                    List<Scanner.Cluster> bases = Scanner.bases((int) m.value);

                    for (Scanner.Cluster c : bases) {
                        Esp.box(ctx, c.minX, c.minY, c.minZ, c.maxX + 1, c.maxY + 1, c.maxZ + 1, 0xFFFF2222,
                                "BASE  score " + c.score + "  " + Math.round(c.dist()) + "m");
                    }

                    int shown = Math.min(bases.size(), 5);
                    int y = HudLayout.take(shown + 1);
                    ctx.drawText(mc.textRenderer, "Bases found: " + bases.size(), 4, y, 0xFFFF5555, true);
                    for (int i = 0; i < shown; i++) {
                        Scanner.Cluster c = bases.get(i);
                        String line = Math.round(c.centerX()) + ", " + Math.round(c.centerY()) + ", "
                                + Math.round(c.centerZ()) + "  (score " + c.score + ", " + Math.round(c.dist()) + "m)";
                        ctx.drawText(mc.textRenderer, line, 4, y + 10 * (i + 1), 0xFFFFFFFF, true);
                    }
                }));

        add(new Module(Tab.BASE_FIND, "BaseTracers", "Lines from your crosshair to every base BaseFinder has found")
                .scan()
                .onHud((m, ctx, mc, tp) -> {
                    for (Scanner.Cluster c : Scanner.bases(minScore())) {
                        Esp.tracer(ctx, c.centerX(), c.centerY(), c.centerZ(), 0xFFFF4444);
                    }
                }));

        add(new Module(Tab.BASE_FIND, "ChunkScore", "Shows the base score of every chunk that has storage or beds in it")
                .scan()
                .setting("Range", 160, 32, 400, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Scanner.ChunkScore cs : Scanner.known.values()) {
                        if (!cs.dim.equals(Scanner.currentDim)) continue;
                        double[] s = View.screen(cs.avgX + 0.5, cs.avgY + 1.5, cs.avgZ + 0.5);
                        if (s[2] <= 0.1) continue;
                        if (View.dist(cs.avgX, cs.avgY, cs.avgZ) > m.value) continue;
                        Esp.text(ctx, String.valueOf(cs.score), (int) s[0], (int) s[1],
                                cs.score >= minScore() ? 0xFFFF5555 : 0xFFAAAAAA);
                    }
                }));

        add(new Module(Tab.BASE_FIND, "BaseLogger",
                "Saves the coordinates of every base found to .minecraft/redclient/bases.txt")
                .scan()
                .onTick((m, mc) -> {
                    if (--logTimer > 0) return;
                    logTimer = 40;
                    for (Scanner.Cluster c : Scanner.bases(minScore())) {
                        boolean already = false;
                        for (double[] l : LOGGED) {
                            if (Math.hypot(l[0] - c.centerX(), l[1] - c.centerZ()) < 64) {
                                already = true;
                                break;
                            }
                        }
                        if (already) continue;
                        LOGGED.add(new double[]{c.centerX(), c.centerZ()});

                        String line = c.dim + "  x=" + Math.round(c.centerX()) + " y=" + Math.round(c.centerY())
                                + " z=" + Math.round(c.centerZ()) + "  score=" + c.score + System.lineSeparator();
                        try {
                            Path dir = FabricLoader.getInstance().getGameDir().resolve("redclient");
                            Files.createDirectories(dir);
                            Files.writeString(dir.resolve("bases.txt"), line,
                                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                        } catch (Exception e) {
                            RedClient.LOGGER.warn("Could not write bases.txt", e);
                        }
                        mc.player.sendMessage(Text.literal("[Red Client] Possible base at "
                                + Math.round(c.centerX()) + ", " + Math.round(c.centerY()) + ", "
                                + Math.round(c.centerZ()) + " (score " + c.score + ")"), false);
                    }
                }));

        add(finder("SpawnerFinder", "Marks mob spawners", Set.of("mob_spawner", "spawner")));
        add(finder("BedFinder", "Marks beds - people sleep where they live", Set.of("bed")));
        add(finder("BeaconFinder", "Marks beacons - almost always a serious base", Set.of("beacon")));
        add(finder("SignFinder", "Marks signs, which players use to label bases and storage",
                Set.of("sign", "hanging_sign")));
        add(finder("FurnaceFinder", "Marks furnaces, blast furnaces and smokers",
                Set.of("furnace", "blast_furnace", "smoker")));
        add(finder("HopperFinder", "Marks hoppers - sorting systems and farms", Set.of("hopper")));

        add(new Module(Tab.BASE_FIND, "PlayerTracker",
                "Lists players with coordinates, and remembers where you last saw them")
                .onTick((m, mc) -> {
                    String dim = mc.world.getRegistryKey().getValue().toString();
                    long now = System.currentTimeMillis();
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (pl == mc.player) continue;
                        Seen s = SEEN.computeIfAbsent(pl.getName().getString(), k -> new Seen());
                        s.x = pl.getX();
                        s.y = pl.getY();
                        s.z = pl.getZ();
                        s.time = now;
                        s.dim = dim;
                    }
                    SEEN.values().removeIf(s -> now - s.time > 600_000L);
                })
                .onHud((m, ctx, mc, tp) -> {
                    long now = System.currentTimeMillis();
                    String dim = mc.world.getRegistryKey().getValue().toString();
                    Set<String> visible = new HashSet<>();
                    for (PlayerEntity pl : mc.world.getPlayers()) visible.add(pl.getName().getString());

                    List<Map.Entry<String, Seen>> list = new ArrayList<>(SEEN.entrySet());
                    list.sort((a, b) -> Long.compare(b.getValue().time, a.getValue().time));
                    int shown = Math.min(list.size(), 8);

                    int y = HudLayout.take(shown + 1);
                    ctx.drawText(mc.textRenderer, "Players", 4, y, 0xFFFF5555, true);
                    for (int i = 0; i < shown; i++) {
                        Map.Entry<String, Seen> e = list.get(i);
                        Seen s = e.getValue();
                        boolean live = visible.contains(e.getKey());
                        String coords = Math.round(s.x) + ", " + Math.round(s.y) + ", " + Math.round(s.z);
                        String line = live
                                ? e.getKey() + "  " + coords
                                : e.getKey() + "  " + coords + "  (" + ((now - s.time) / 1000) + "s ago"
                                  + (s.dim.equals(dim) ? "" : ", " + s.dim) + ")";
                        ctx.drawText(mc.textRenderer, line, 4, y + 10 * (i + 1),
                                live ? 0xFFFFFFFF : 0xFF999999, true);
                    }
                }));
    }
}
