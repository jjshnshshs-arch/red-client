package dev.redclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** "Red Client" label above the Singleplayer / Multiplayer buttons on the title screen. */
public final class Branding {
    private Branding() {}

    public static void draw(DrawContext ctx, Screen screen) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int cx = screen.width / 2;
        int y = screen.height / 4 + 34;

        Text title = Text.literal("RED CLIENT").formatted(Formatting.RED, Formatting.BOLD);
        int w = tr.getWidth(title);
        ctx.drawText(tr, title, cx - w / 2, y, 0xFFFF3030, true);

        ctx.fill(cx - w / 2 - 46, y + 4, cx - w / 2 - 6, y + 5, 0xFFB01E1E);
        ctx.fill(cx + w / 2 + 6, y + 4, cx + w / 2 + 46, y + 5, 0xFFB01E1E);

        ctx.drawText(tr, "Red Client 1.0  |  Right Shift in-game opens the menu", 4, screen.height - 22, 0xFFAA4444, true);
    }
}
