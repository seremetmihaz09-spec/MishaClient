package dev.astral.axtrnl;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class Browser implements ClientModInitializer {
    private static KeyBinding key;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "axtrnl.browser", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.axtrnl"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) {
                if (!MCEF.isInitialized()) {
                    if (mc.player != null)
                        mc.player.sendMessage(Text.literal("[Axtrnl] Браузер ещё загружается"), true);
                } else {
                    mc.setScreen(new BrowserScreen());
                }
            }
        });
    }
}

final class BrowserScreen extends Screen {
    private static final String HOME = "https://www.youtube.com";
    private static final int TOP = 24;

    private MCEFBrowser browser;
    private TextFieldWidget urlField;

    BrowserScreen() {
        super(Text.literal("Browser"));
    }

    private double scale() {
        return client.getWindow().getScaleFactor();
    }

    private int bx(double mx) { return (int) (mx * scale()); }
    private int by(double my) { return (int) ((my - TOP) * scale()); }

    private void go(String url) {
        if (browser == null) return;
        String u = url.trim();
        if (u.isEmpty()) return;
        if (!u.contains("://")) u = "https://" + u;
        browser.loadURL(u);
        urlField.setText(u);
        urlField.setFocused(false);
        browser.setFocus(true);
    }

    @Override
    protected void init() {
        if (browser == null && MCEF.isInitialized()) {
            browser = MCEF.createBrowser(HOME, false);
        }

        urlField = new TextFieldWidget(textRenderer, 4, 4, width - 140, 16, Text.literal("URL"));
        urlField.setMaxLength(2048);
        urlField.setText(HOME);
        addDrawableChild(urlField);

        addDrawableChild(ButtonWidget.builder(Text.literal("YouTube"), b -> go("https://www.youtube.com"))
            .dimensions(width - 132, 4, 62, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Google"), b -> go("https://www.google.com"))
            .dimensions(width - 66, 4, 62, 16).build());

        if (browser != null) {
            browser.resize((int) (width * scale()), (int) ((height - TOP) * scale()));
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xFF000000);
        ctx.draw();

        if (browser != null) {
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
            RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());

            BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            buf.vertex(0, height, 0).texture(0f, 1f).color(255, 255, 255, 255);
            buf.vertex(width, height, 0).texture(1f, 1f).color(255, 255, 255, 255);
            buf.vertex(width, TOP, 0).texture(1f, 0f).color(255, 255, 255, 255);
            buf.vertex(0, TOP, 0).texture(0f, 0f).color(255, 255, 255, 255);
            BufferRenderer.drawWithGlobalProgram(buf.end());
            RenderSystem.enableDepthTest();
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (my >= TOP && browser != null) {
            urlField.setFocused(false);
            setFocused(null);
            browser.setFocus(true);
            browser.sendMousePress(bx(mx), by(my), btn);
            return true;
        }
        if (browser != null) browser.setFocus(false);
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (browser != null) browser.sendMouseRelease(bx(mx), by(my), btn);
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        if (browser != null) browser.sendMouseMove(bx(mx), by(my));
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (browser != null && my >= TOP) {
            browser.sendMouseWheel(bx(mx), by(my), v, 0);
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        if (urlField.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                go(urlField.getText());
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (browser != null) browser.sendKeyPress(keyCode, scanCode, modifiers);
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!urlField.isFocused() && browser != null) browser.sendKeyRelease(keyCode, scanCode, modifiers);
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (urlField.isFocused()) return super.charTyped(chr, modifiers);
        if (browser != null) browser.sendKeyTyped(chr, modifiers);
        return true;
    }

    @Override
    public void removed() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
