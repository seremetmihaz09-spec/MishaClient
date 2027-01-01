package dev.astral.axtrnl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.net.URI;

public final class Menu implements ClientModInitializer {
    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "axtrnl.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.axtrnl"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) mc.setScreen(new MenuScreen());
        });
    }
}

final class MenuScreen extends Screen {
    private static final String TELEGRAM = "https://t.me/";

    private static final int PANEL_W = 420;
    private static final int PANEL_H = 240;
    private static final int SIDE_W = 110;
    private static final int FOOT_H = 26;
    private static final int ROW_H = 20;

    private static final int BORDER = 0xFF3A3A44;
    private static final int PANEL = 0xF0121216;
    private static final int SIDE = 0xF00B0B0F;
    private static final int ACCENT = 0xFF8BE36B;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xFF9A9AA6;
    private static final int ROW = 0x40FFFFFF;
    private static final int ROW_HOVER = 0x60FFFFFF;

    private int px, py;

    MenuScreen() {
        super(Text.literal("Axtrnl"));
    }

    @Override
    protected void init() {
        px = (width - PANEL_W) / 2;
        py = (height - PANEL_H) / 2;
    }

    private static void rounded(DrawContext c, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < h; i++) {
            int inset = 0;
            if (i < r) {
                double d = r - i - 0.5;
                inset = r - (int) Math.floor(Math.sqrt(r * r - d * d));
            } else if (i >= h - r) {
                int j = h - 1 - i;
                double d = r - j - 0.5;
                inset = r - (int) Math.floor(Math.sqrt(r * r - d * d));
            }
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    private int rowX() { return px + SIDE_W + 14; }
    private int rowW() { return PANEL_W - SIDE_W - 28; }
    private int rowY(int i) { return py + 56 + i * (ROW_H + 4); }

    private boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        TextRenderer tr = textRenderer;

        rounded(ctx, px, py, PANEL_W, PANEL_H, 8, BORDER);
        rounded(ctx, px + 1, py + 1, PANEL_W - 2, PANEL_H - 2, 7, PANEL);

        ctx.fill(px + 1, py + 8, px + SIDE_W, py + PANEL_H - FOOT_H, SIDE);
        ctx.fill(px + SIDE_W, py + 8, px + SIDE_W + 1, py + PANEL_H - FOOT_H, BORDER);
        ctx.fill(px + 1, py + PANEL_H - FOOT_H, px + PANEL_W - 1, py + PANEL_H - FOOT_H + 1, BORDER);

        int lx = px + SIDE_W / 2 - 18;
        rounded(ctx, lx, py + 22, 36, 36, 8, 0xFF2A2A34);
        ctx.drawCenteredTextWithShadow(tr, Text.literal("AX").formatted(Formatting.BOLD),
            px + SIDE_W / 2, py + 36, ACCENT);
        ctx.drawCenteredTextWithShadow(tr, Text.literal("AXTRNL").formatted(Formatting.BOLD),
            px + SIDE_W / 2, py + 68, TEXT);
        ctx.drawCenteredTextWithShadow(tr, "v0.2.0", px + SIDE_W / 2, py + 80, DIM);

        int cx = px + SIDE_W + 14;
        ctx.drawTextWithShadow(tr, Text.literal("Axtrnl Client").formatted(Formatting.BOLD), cx, py + 14, TEXT);
        ctx.drawTextWithShadow(tr, "Добро пожаловать в Axtrnl Client!", cx, py + 28, DIM);
        ctx.drawTextWithShadow(tr, "Модули", cx, py + 44, DIM);

        int i = 0;
        for (Axtrnl.Module m : Axtrnl.MODULES) {
            int y = rowY(i++);
            if (y + ROW_H > py + PANEL_H - FOOT_H - 4) break;
            boolean hover = over(mouseX, mouseY, rowX(), y, rowW(), ROW_H);
            rounded(ctx, rowX(), y, rowW(), ROW_H, 4, hover ? ROW_HOVER : ROW);

            ctx.drawTextWithShadow(tr, m.name, rowX() + 8, y + 6, TEXT);
            String key = m.bind.getBoundKeyLocalizedText().getString();
            ctx.drawTextWithShadow(tr, key, rowX() + rowW() - 100 - tr.getWidth(key), y + 6, DIM);
            if (!m.settings().isEmpty())
                ctx.drawTextWithShadow(tr, "[...]", rowX() + rowW() - 80, y + 6, ACCENT);

            int pw = 44;
            int pxx = rowX() + rowW() - pw - 6;
            rounded(ctx, pxx, y + 4, pw, 12, 6, m.enabled() ? 0xFF2E7D32 : 0xFF3A3A44);
            ctx.drawCenteredTextWithShadow(tr, m.enabled() ? "ON" : "OFF", pxx + pw / 2, y + 6,
                m.enabled() ? ACCENT : DIM);
        }

        int fy = py + PANEL_H - FOOT_H;
        boolean tgHover = over(mouseX, mouseY, px + 14, fy, 120, FOOT_H);
        ctx.drawTextWithShadow(tr, "> Наш Telegram", px + 14, fy + 9, tgHover ? ACCENT : TEXT);

        String ready = "Client Ready";
        int rx = px + PANEL_W - 14 - tr.getWidth(ready);
        ctx.drawTextWithShadow(tr, ready, rx, fy + 9, TEXT);
        rounded(ctx, rx - 16, fy + 8, 10, 10, 5, ACCENT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = 0;
        for (Axtrnl.Module m : Axtrnl.MODULES) {
            int y = rowY(row++);
            boolean dots = button == 0 && over(mouseX, mouseY, rowX() + rowW() - 90, y, 36, ROW_H);
            boolean right = button == 1 && over(mouseX, mouseY, rowX(), y, rowW(), ROW_H);
            if ((dots || right) && !m.settings().isEmpty()) {
                client.setScreen(new SettingsScreen(this, m));
                return true;
            }
        }
        if (button == 0) {
            int i = 0;
            for (Axtrnl.Module m : Axtrnl.MODULES) {
                int y = rowY(i++);
                if (over(mouseX, mouseY, rowX(), y, rowW(), ROW_H)) {
                    m.toggle(client);
                    return true;
                }
            }
            int fy = py + PANEL_H - FOOT_H;
            if (over(mouseX, mouseY, px + 14, fy, 120, FOOT_H)) {
                try {
                    Util.getOperatingSystem().open(URI.create(TELEGRAM));
                } catch (Exception ignored) {
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
