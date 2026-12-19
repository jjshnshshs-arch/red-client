package dev.redclient.gui;

import dev.redclient.Config;
import dev.redclient.module.Module;
import dev.redclient.module.ModuleManager;
import dev.redclient.module.Tab;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The Right Shift menu. Mouse and key presses are polled straight from GLFW each frame,
 * which keeps this screen independent of Minecraft's input-event method signatures.
 */
public class ClickGuiScreen extends Screen {
    private static final int PW = 440, PH = 250;
    private static final int COLS = 3, CELL_W = 136, CELL_H = 22, GAP = 6;
    private static final int RED = 0xFFB01E1E;

    private static Tab current = Tab.MOVEMENT;
    private boolean lastL, lastR, lastShift;

    public ClickGuiScreen() {
        super(Text.literal("Red Client"));
    }

    private long handle() {
        return client.getWindow().getHandle();
    }

    @Override
    protected void init() {
        long h = handle();
        lastL = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        lastR = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        lastShift = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long h = handle();
        boolean l = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean s = GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

        if (s && !lastShift) {
            close();
            return;
        }

        int px = (width - PW) / 2;
        int py = (height - PH) / 2;

        if (l && !lastL) click(mouseX, mouseY, px, py, false);
        if (r && !lastR) click(mouseX, mouseY, px, py, true);
        lastL = l;
        lastR = r;
        lastShift = s;

        // Backdrop + panel
        ctx.fill(0, 0, width, height, 0x90000000);
        ctx.fill(px, py, px + PW, py + PH, 0xF0141414);
        ctx.drawBorder(px, py, PW, PH, RED);
        ctx.fill(px, py, px + PW, py + 22, 0xFF8B1414);
        ctx.drawText(textRenderer, "RED CLIENT", px + 8, py + 7, 0xFFFFFFFF, true);

        // Tabs
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 100 + i * 84;
            int ty = py + 3;
            boolean active = tabs[i] == current;
            boolean hover = in(mouseX, mouseY, tx, ty, 80, 16);
            ctx.fill(tx, ty, tx + 80, ty + 16, active ? 0xFF1A1A1A : hover ? 0xFFA82828 : 0xFF6E1010);
            String label = tabs[i].label;
            ctx.drawText(textRenderer, label, tx + 40 - textRenderer.getWidth(label) / 2, ty + 4,
                    active ? 0xFFFF5555 : 0xFFFFFFFF, false);
        }

        // Modules
        List<Module> mods = ModuleManager.byTab(current);
        Module hovered = null;
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int x = cellX(px, i);
            int y = cellY(py, i);
            boolean hover = in(mouseX, mouseY, x, y, CELL_W, CELL_H);
            if (hover) hovered = m;

            ctx.fill(x, y, x + CELL_W, y + CELL_H, m.isEnabled() ? RED : 0xFF2B2B2B);
            if (hover) ctx.fill(x, y, x + CELL_W, y + CELL_H, 0x22FFFFFF);
            ctx.drawText(textRenderer, m.name, x + 6, y + (m.hasSetting ? 3 : 7), 0xFFFFFFFF, false);
            if (m.hasSetting) {
                ctx.drawText(textRenderer, m.valueText(), x + 6, y + 12,
                        m.isEnabled() ? 0xFFFFCCCC : 0xFF999999, false);
            }
        }

        // Footer
        int fy = py + PH - 16;
        ctx.fill(px + 1, fy - 4, px + PW - 1, py + PH - 1, 0xFF0E0E0E);
        String foot = hovered != null
                ? hovered.description
                : "Left click: toggle   |   Right click: change setting   |   Right Shift / Esc: close";
        ctx.drawText(textRenderer, foot, px + 8, fy, hovered != null ? 0xFFFFFFFF : 0xFF888888, false);
    }

    private void click(int mx, int my, int px, int py, boolean right) {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (in(mx, my, px + 100 + i * 84, py + 3, 80, 16)) {
                current = tabs[i];
                return;
            }
        }
        List<Module> mods = ModuleManager.byTab(current);
        for (int i = 0; i < mods.size(); i++) {
            if (in(mx, my, cellX(px, i), cellY(py, i), CELL_W, CELL_H)) {
                if (right) mods.get(i).cycleValue();
                else mods.get(i).toggle();
                return;
            }
        }
    }

    private static int cellX(int px, int i) {
        return px + 10 + (i % COLS) * (CELL_W + GAP);
    }

    private static int cellY(int py, int i) {
        return py + 32 + (i / COLS) * (CELL_H + GAP);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
