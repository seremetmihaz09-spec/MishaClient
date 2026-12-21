package dev.astral.axtrnl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class Hud implements ClientModInitializer {
    private static final int ACCENT = 0xFFB46CFF;
    private static final int BG = 0x90101018;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xFFAAAAAA;

    private record Cd(Item item, String name) {}

    private static final List<Cd> COOLDOWNS = List.of(
        new Cd(Items.ENDER_PEARL, "Эндер-жемчуг"),
        new Cd(Items.GOLDEN_APPLE, "Золотое яблоко"),
        new Cd(Items.ENCHANTED_GOLDEN_APPLE, "Зачар. яблоко"),
        new Cd(Items.CHORUS_FRUIT, "Хорус"),
        new Cd(Items.SHIELD, "Щит"));

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            TextRenderer tr = mc.textRenderer;
            info(ctx, mc, tr);
            cooldowns(ctx, mc, tr);
            potions(ctx, mc, tr);
            hotkeys(ctx, mc, tr);
            target(ctx, mc, tr);
        });
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, BG);
        ctx.fill(x, y, x + w, y + 1, ACCENT);
    }

    private static int ping(MinecraftClient mc) {
        var net = mc.getNetworkHandler();
        if (net == null) return 0;
        PlayerListEntry e = net.getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    private static String time(int ticks) {
        int s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private static void info(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        var p = mc.player;
        String s = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
            + "   " + ping(mc) + " Ping   " + mc.getCurrentFps() + " FPS";
        panel(ctx, 4, 4, tr.getWidth(s) + 10, 16);
        ctx.drawTextWithShadow(tr, s, 9, 8, TEXT);
    }

    private static void cooldowns(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        List<String> names = new ArrayList<>();
        List<Float> left = new ArrayList<>();
        for (Cd c : COOLDOWNS) {
            float pr = mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(c.item()), 0f);
            if (pr > 0f) {
                names.add(c.name());
                left.add(pr);
            }
        }
        if (names.isEmpty()) return;

        int w = 130;
        int y = 26;
        panel(ctx, 4, y, w, 16 + names.size() * 14);
        ctx.drawTextWithShadow(tr, "Cooldowns", 9, y + 5, TEXT);
        int ry = y + 16;
        for (int i = 0; i < names.size(); i++) {
            ctx.drawTextWithShadow(tr, names.get(i), 9, ry + 1, DIM);
            int bw = w - 10;
            ctx.fill(9, ry + 10, 9 + bw, ry + 12, 0xFF303040);
            ctx.fill(9, ry + 10, 9 + (int) (bw * left.get(i)), ry + 12, ACCENT);
            ry += 14;
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty()) return;

        int w = 140;
        int x = mc.getWindow().getScaledWidth() - w - 4;
        int y = 4;
        panel(ctx, x, y, w, 16 + list.size() * 11);
        ctx.drawTextWithShadow(tr, "Active potions", x + 5, y + 5, TEXT);

        int ry = y + 16;
        for (StatusEffectInstance e : list) {
            int color = 0xFF000000 | e.getEffectType().value().getColor();
            ctx.fill(x + 5, ry + 1, x + 8, ry + 8, color);
            String name = e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1);
            String t = e.isInfinite() ? "inf" : time(e.getDuration());
            ctx.drawTextWithShadow(tr, name, x + 12, ry, TEXT);
            ctx.drawTextWithShadow(tr, t, x + w - 5 - tr.getWidth(t), ry, DIM);
            ry += 11;
        }
    }

    private static void hotkeys(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        List<Axtrnl.Module> active = Axtrnl.MODULES.stream().filter(Axtrnl.Module::enabled).toList();
        if (active.isEmpty()) return;

        int w = 110;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int x = sw - w - 4;
        int y = sh / 2 - 20;
        panel(ctx, x, y, w, 16 + active.size() * 11);
        ctx.drawTextWithShadow(tr, "Hotkeys", x + 5, y + 5, TEXT);

        int ry = y + 16;
        for (Axtrnl.Module m : active) {
            String k = m.bind.getBoundKeyLocalizedText().getString();
            ctx.drawTextWithShadow(tr, m.name, x + 5, ry, TEXT);
            ctx.drawTextWithShadow(tr, k, x + w - 5 - tr.getWidth(k), ry, DIM);
            ry += 11;
        }
    }

    private static void target(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        if (!(mc.targetedEntity instanceof LivingEntity t) || !t.isAlive()) return;

        float hp = t.getHealth();
        float ratio = Math.min(hp / Math.max(t.getMaxHealth(), 1f), 1f);
        String name = t.getName().getString();
        String hs = String.format("HP: %.1f", hp);

        int w = Math.max(120, tr.getWidth(name) + 40);
        int x = mc.getWindow().getScaledWidth() / 2 - w / 2;
        int y = mc.getWindow().getScaledHeight() - 80;
        panel(ctx, x, y, w, 34);

        int face = 0xFF000000 | (name.hashCode() & 0xFFFFFF) | 0x404040;
        ctx.fill(x + 5, y + 6, x + 27, y + 28, face);
        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        ctx.drawTextWithShadow(tr, initial, x + 16 - tr.getWidth(initial) / 2, y + 13, TEXT);

        ctx.drawTextWithShadow(tr, name, x + 33, y + 6, TEXT);
        ctx.drawTextWithShadow(tr, hs, x + 33, y + 16, DIM);

        int bw = w - 38;
        int r = (int) (255 * (1f - ratio));
        int g = (int) (255 * ratio);
        int bar = 0xFF000000 | (r << 16) | (g << 8) | 0x28;
        ctx.fill(x + 33, y + 27, x + 33 + bw, y + 29, 0xFF303040);
        ctx.fill(x + 33, y + 27, x + 33 + (int) (bw * ratio), y + 29, bar);
    }
}
