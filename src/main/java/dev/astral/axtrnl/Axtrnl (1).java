package dev.astral.axtrnl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Supplier;

public final class Axtrnl implements ClientModInitializer {

    public record Setting(Supplier<String> label, Runnable click) {}

    public abstract static class Module {
        public final String name;
        public final KeyBinding bind;
        private boolean enabled;

        protected Module(String name, int key) {
            this.name = name;
            this.bind = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("axtrnl." + name.toLowerCase(), InputUtil.Type.KEYSYM, key, "category.axtrnl"));
        }

        public final void toggle(MinecraftClient mc) {
            enabled = !enabled;
            if (enabled) onEnable(mc); else onDisable(mc);
            if (mc.player != null)
                mc.player.sendMessage(Text.literal("[Axtrnl] " + name + (enabled ? " §aON" : " §cOFF")), true);
        }

        public final boolean enabled() { return enabled; }
        protected void onEnable(MinecraftClient mc) {}
        protected void onDisable(MinecraftClient mc) {}
        public void tick(MinecraftClient mc) {}
        public List<Setting> settings() { return List.of(); }
    }

    static final class AutoSprint extends Module {
        AutoSprint() { super("AutoSprint", GLFW.GLFW_KEY_R); }

        @Override public void tick(MinecraftClient mc) {
            var p = mc.player;
            if (p != null && mc.options.forwardKey.isPressed()
                    && !p.horizontalCollision && !p.isUsingItem())
                p.setSprinting(true);
        }
    }

    static final class Fullbright extends Module {
        Fullbright() { super("Fullbright", GLFW.GLFW_KEY_G); }

        @Override public void tick(MinecraftClient mc) {
            if (mc.player != null)
                mc.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }

        @Override protected void onDisable(MinecraftClient mc) {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    static final class KillAura extends Module {
        private static final double RANGE = 3.5;
        private boolean players = true, mobs = true;

        @Override public List<Setting> settings() {
            return List.of(
                new Setting(() -> "Игроки: " + (players ? "ON" : "OFF"), () -> players = !players),
                new Setting(() -> "Мобы: " + (mobs ? "ON" : "OFF"), () -> mobs = !mobs));
        }

        KillAura() { super("KillAura", GLFW.GLFW_KEY_K); }

        @Override public void tick(MinecraftClient mc) {
            var p = mc.player;
            var w = mc.world;
            var im = mc.interactionManager;
            if (p == null || w == null || im == null || !p.isAlive() || mc.currentScreen != null) return;
            if (p.getAttackCooldownProgress(0.5f) < 1.0f) return;

            LivingEntity target = null;
            double best = RANGE * RANGE;
            for (Entity e : w.getEntities()) {
                if (!(e instanceof LivingEntity le) || le == p || !le.isAlive() || le.isInvulnerable()) continue;
                if (!((players && le instanceof PlayerEntity) || (mobs && le instanceof HostileEntity))) continue;
                double d = p.squaredDistanceTo(le);
                if (d >= best || !p.canSee(le)) continue;
                best = d;
                target = le;
            }
            if (target == null) return;

            Vec3d to = target.getBoundingBox().getCenter().subtract(p.getEyePos());
            p.setYaw((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90f);
            p.setPitch((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));

            im.attackEntity(p, target);
            p.swingHand(Hand.MAIN_HAND);
        }
    }

        static final List<Module> MODULES =
        List.of(new AutoSprint(), new Fullbright(), new KillAura(), new FpsBoost(), new Music(), new MaceHelper());

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ChestSwap.tick(mc);
            MaceSwap.tick(mc);
            for (Module m : MODULES) {
                while (m.bind.wasPressed()) m.toggle(mc);
                if (m.enabled()) m.tick(mc);
            }
        });
    }
}
