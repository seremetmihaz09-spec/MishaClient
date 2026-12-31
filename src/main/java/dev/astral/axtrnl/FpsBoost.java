package dev.astral.axtrnl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;
import org.lwjgl.glfw.GLFW;

public final class FpsBoost extends Axtrnl.Module {
    private int view, sim, fps, blend;
    private boolean vsync, shadows;
    private double entityScale;
    private boolean ao;
    private ParticlesMode particles;
    private GraphicsMode gfx;
    private CloudRenderMode clouds;

    public FpsBoost() {
        super("FpsBoost", GLFW.GLFW_KEY_B);
    }

    @Override
    protected void onEnable(MinecraftClient mc) {
        GameOptions o = mc.options;

        view = o.getViewDistance().getValue();
        sim = o.getSimulationDistance().getValue();
        fps = o.getMaxFps().getValue();
        blend = o.getBiomeBlendRadius().getValue();
        vsync = o.getEnableVsync().getValue();
        shadows = o.getEntityShadows().getValue();
        entityScale = o.getEntityDistanceScaling().getValue();
        gfx = o.getGraphicsMode().getValue();
        clouds = o.getCloudRenderMode().getValue();
        ao = o.getAo().getValue();
        particles = o.getParticles().getValue();

        o.getViewDistance().setValue(2);
        o.getSimulationDistance().setValue(5);
        o.getMaxFps().setValue(260);
        o.getBiomeBlendRadius().setValue(0);
        o.getEnableVsync().setValue(false);
        o.getEntityShadows().setValue(false);
        o.getEntityDistanceScaling().setValue(0.5);
        o.getGraphicsMode().setValue(GraphicsMode.FAST);
        o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        o.getAo().setValue(false);
        o.getParticles().setValue(ParticlesMode.MINIMAL);
    }

    @Override
    protected void onDisable(MinecraftClient mc) {
        GameOptions o = mc.options;

        o.getViewDistance().setValue(view);
        o.getSimulationDistance().setValue(sim);
        o.getMaxFps().setValue(fps);
        o.getBiomeBlendRadius().setValue(blend);
        o.getEnableVsync().setValue(vsync);
        o.getEntityShadows().setValue(shadows);
        o.getEntityDistanceScaling().setValue(entityScale);
        o.getGraphicsMode().setValue(gfx);
        o.getCloudRenderMode().setValue(clouds);
        o.getAo().setValue(ao);
        o.getParticles().setValue(particles);
    }
}
