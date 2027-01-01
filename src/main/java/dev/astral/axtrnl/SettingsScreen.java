package dev.astral.axtrnl;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

final class SettingsScreen extends Screen {
    private final Screen parent;
    private final Axtrnl.Module module;

    SettingsScreen(Screen parent, Axtrnl.Module module) {
        super(Text.literal(module.name));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = 50;
        for (Axtrnl.Setting s : module.settings()) {
            addDrawableChild(ButtonWidget.builder(Text.literal(s.label().get()), b -> {
                s.click().run();
                b.setMessage(Text.literal(s.label().get()));
            }).dimensions(x, y, 200, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> close())
            .dimensions(x, y + 12, 200, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 30, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
