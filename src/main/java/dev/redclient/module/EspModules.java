package dev.redclient.module;

import dev.redclient.Esp;
import dev.redclient.CamState;
import dev.redclient.Scanner;
import dev.redclient.View;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Set;

public final class EspModules {
    private EspModules() {}

    private static void add(Module m) {
        ModuleManager.register(m);
    }

    /** ESP for block entities of the given kinds (chests, barrels...). */
    private static Module storageEsp(String name, String desc, Set<String> kinds) {
        return new Module(Tab.ESP, name, desc)
                .scan()
                .setting("Range", 128, 16, 512, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Scanner.Hit h : Scanner.hits) {
                        if (!kinds.contains(h.kind)) continue;
                        if (h.dist() > m.value) continue;
                        Esp.blockBox(ctx, h.x, h.y, h.z, Esp.colorFor(h.kind), null);
                    }
                });
    }

    private static boolean shouldDraw(MinecraftClient mc, PlayerEntity pl) {
        return pl != mc.player || CamState.freecam;
    }

    public static void register() {

        add(storageEsp("ChestESP", "Highlights chests and trapped chests through walls",
                Set.of("chest", "trapped_chest")));

        add(storageEsp("EnderChestESP", "Highlights ender chests through walls", Set.of("ender_chest")));

        add(storageEsp("ShulkerESP", "Highlights shulker boxes through walls", Set.of("shulker_box")));

        add(storageEsp("BarrelESP", "Highlights barrels through walls", Set.of("barrel")));

        add(storageEsp("StorageESP", "Highlights every kind of storage block (chests, barrels, hoppers, furnaces...)",
                Set.of("chest", "trapped_chest", "ender_chest", "shulker_box", "barrel", "hopper",
                        "dispenser", "dropper", "furnace", "blast_furnace", "smoker", "brewing_stand",
                        "crafter", "decorated_pot")));

        add(new Module(Tab.ESP, "PlayerESP", "Boxes around players with a health bar - see them through walls")
                .setting("Range", 256, 32, 1024, 32)
                .onHud((m, ctx, mc, tp) -> {
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (!shouldDraw(mc, pl)) continue;
                        if (View.dist(pl.getX(), pl.getY(), pl.getZ()) > m.value) continue;
                        int[] r = Esp.entityBox(ctx, pl, tp, pl.isSneaking() ? 0xFFFFDD33 : 0xFFFF3030, null);
                        if (r == null) continue;

                        float hp = Math.max(0f, Math.min(pl.getHealth() / pl.getMaxHealth(), 1f));
                        int bx = r[0] - 4;
                        int top = r[1];
                        int bottom = r[3];
                        ctx.fill(bx, top, bx + 2, bottom, 0xAA000000);
                        int fillTop = bottom - Math.round((bottom - top) * hp);
                        ctx.fill(bx, fillTop, bx + 2, bottom, hp > 0.5f ? 0xFF33DD33 : hp > 0.25f ? 0xFFFFCC33 : 0xFFFF3333);
                    }
                }));

        add(new Module(Tab.ESP, "MobESP", "Boxes around hostile mobs")
                .setting("Range", 64, 16, 256, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Entity e : mc.world.getEntities()) {
                        if (!(e instanceof HostileEntity)) continue;
                        if (View.dist(e.getX(), e.getY(), e.getZ()) > m.value) continue;
                        Esp.entityBox(ctx, e, tp, 0xFFFF6644, null);
                    }
                }));

        add(new Module(Tab.ESP, "ItemESP", "Boxes around dropped items")
                .setting("Range", 64, 16, 256, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Entity e : mc.world.getEntities()) {
                        if (!(e instanceof ItemEntity item)) continue;
                        if (View.dist(e.getX(), e.getY(), e.getZ()) > m.value) continue;
                        String label = item.getStack().getName().getString();
                        if (item.getStack().getCount() > 1) label += " x" + item.getStack().getCount();
                        Esp.entityBox(ctx, e, tp, 0xFFFFDD44, label);
                    }
                }));

        add(new Module(Tab.ESP, "ItemFrameESP", "Boxes around item frames - often mark storage rooms and bases")
                .setting("Range", 64, 16, 256, 16)
                .onHud((m, ctx, mc, tp) -> {
                    for (Entity e : mc.world.getEntities()) {
                        if (!(e instanceof ItemFrameEntity)) continue;
                        if (View.dist(e.getX(), e.getY(), e.getZ()) > m.value) continue;
                        Esp.entityBox(ctx, e, tp, 0xFF55DDFF, null);
                    }
                }));

        add(new Module(Tab.ESP, "Tracers", "Lines from your crosshair to every player")
                .setting("Range", 512, 32, 1024, 32)
                .onHud((m, ctx, mc, tp) -> {
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (pl == mc.player) continue;
                        if (View.dist(pl.getX(), pl.getY(), pl.getZ()) > m.value) continue;
                        Vec3d l = pl.getLerpedPos(tp);
                        Esp.tracer(ctx, l.x, l.y + pl.getHeight() / 2.0, l.z, 0xFFFF5555);
                    }
                }));

        add(new Module(Tab.ESP, "NameTags", "Name, health and distance above players")
                .setting("Range", 256, 32, 1024, 32)
                .onHud((m, ctx, mc, tp) -> {
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (!shouldDraw(mc, pl)) continue;
                        double d = View.dist(pl.getX(), pl.getY(), pl.getZ());
                        if (d > m.value) continue;
                        Vec3d l = pl.getLerpedPos(tp);
                        double[] s = View.screen(l.x, l.y + pl.getHeight() + 0.4, l.z);
                        if (s[2] <= 0.1) continue;
                        int hp = Math.round(pl.getHealth() + pl.getAbsorptionAmount());
                        String label = pl.getName().getString() + "  " + hp + "hp  " + Math.round(d) + "m";
                        Esp.text(ctx, label, (int) s[0], (int) s[1] - 10, 0xFFFFFFFF);
                    }
                }));

        add(new Module(Tab.ESP, "PlayerGlow", "Vanilla glow outline on players, visible through walls")
                .onTick((m, mc) -> {
                    for (PlayerEntity pl : mc.world.getPlayers()) {
                        if (pl != mc.player) pl.setGlowing(true);
                    }
                })
                .onDisable(() -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (mc.world == null) return;
                    for (PlayerEntity pl : mc.world.getPlayers()) pl.setGlowing(false);
                }));
    }
}
