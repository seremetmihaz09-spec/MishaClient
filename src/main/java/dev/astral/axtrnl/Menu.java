package dev.astral.axtrnl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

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
    MenuScreen() {
        super(Text.literal("Axtrnl"));
    }

    private static Text label(Axtrnl.Module m) {
        return Text.literal(m.name + ": " + (m.enabled() ? "§aON" : "§cOFF"));
    }

    @Override
    protected void init() {
        int w = 160, h = 20, gap = 24;
        int x = width / 2 - w / 2;
        int y = height / 2 - (Axtrnl.MODULES.size() * gap) / 2;

        for (Axtrnl.Module m : Axtrnl.MODULES) {
            addDrawableChild(ButtonWidget.builder(label(m), btn -> {
                m.toggle(client);
                btn.setMessage(label(m));
            }).dimensions(x, y, w, h).build());
            y += gap;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
    }
}
