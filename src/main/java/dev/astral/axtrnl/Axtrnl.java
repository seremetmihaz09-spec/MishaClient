package dev.astral.axtrnl;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FireworkRocketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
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

    static final class MaceElytra extends Module {
        private double triggerRange = 8.5;
        private double strikeRange = 4.2;
        private double minFallHeight = 4.5;
        private int fireworkCooldownTicks = 14;
        private int attackCooldownTicks = 10;

        private int fireworkTimer = 0;
        private int attackTimer = 0;
        private double launchY = Double.NaN;

        MaceElytra() { super("MaceElytra", GLFW.GLFW_KEY_M); }

        @Override
        public List<Setting> settings() {
            return List.of(
                new Setting(() -> "Дистанция: " + String.format("%.1f", triggerRange),
                    () -> triggerRange = triggerRange >= 14.0 ? 6.0 : triggerRange + 1.5),
                new Setting(() -> "Удар: " + String.format("%.1f", strikeRange),
                    () -> strikeRange = strikeRange >= 6.0 ? 3.2 : strikeRange + 0.5),
                new Setting(() -> "КД ракет: " + fireworkCooldownTicks + "t",
                    () -> fireworkCooldownTicks = fireworkCooldownTicks >= 24 ? 8 : fireworkCooldownTicks + 3)
            );
        }

        @Override
        protected void onDisable(MinecraftClient mc) {
            fireworkTimer = 0;
            attackTimer = 0;
            launchY = Double.NaN;
        }

        @Override
        public void tick(MinecraftClient mc) {
            var p = mc.player;
            var w = mc.world;
            var im = mc.interactionManager;
            if (p == null || w == null || im == null || !p.isAlive() || mc.currentScreen != null) return;

            if (fireworkTimer > 0) fireworkTimer--;
            if (attackTimer > 0) attackTimer--;

            if (!hasElytraEquipped(p) || !hasFireworks(p) || findMaceSlot(p) == -1) {
                launchY = Double.NaN;
                return;
            }

            PlayerEntity target = findNearestPlayer(mc, triggerRange);
            if (target == null) return;

            int maceSlot = findMaceSlot(p);
            double dist = p.distanceTo(target);
            double fallDistance = getEffectiveFallDistance(p);

            if (!p.isGliding()) {
                if (p.isOnGround()) {
                    launchY = p.getY();
                    p.jump();
                } else if (p.getVelocity().y < -0.15) {
                    p.startGliding();
                }
            }

            if (p.isGliding()) {
                faceEntity(mc, p, target);
                double heightGain = Double.isNaN(launchY) ? 0.0 : (p.getY() - launchY);
                if (dist > strikeRange * 0.85 || heightGain < minFallHeight) {
                    if (fireworkTimer == 0 && tryUseFirework(mc, p)) {
                        fireworkTimer = fireworkCooldownTicks;
                    }
                }
            }

            if (dist <= strikeRange && (p.isGliding() || fallDistance >= 1.5)) {
                if (attackTimer == 0) {
                    switchToHotbarSlot(mc, p, maceSlot);
                    faceEntity(mc, p, target);
                    im.attackEntity(p, target);
                    p.swingHand(Hand.MAIN_HAND);
                    attackTimer = attackCooldownTicks;
                }
            }
        }

        private boolean hasElytraEquipped(PlayerEntity p) {
            ItemStack chest = p.getEquippedStack(EquipmentSlot.CHEST);
            return chest.isOf(Items.ELYTRA);
        }

        private boolean hasFireworks(PlayerEntity p) {
            return findFireworkSlot(p) != -1;
        }

        private int findFireworkSlot(PlayerEntity p) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = p.getInventory().getStack(i);
                if (stack.getItem() instanceof FireworkRocketItem) return i;
            }
            return -1;
        }

        private int findMaceSlot(PlayerEntity p) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = p.getInventory().getStack(i);
                if (stack.isOf(Items.MACE)) return i;
            }
            return -1;
        }

        private boolean tryUseFirework(MinecraftClient mc, PlayerEntity p) {
            int slot = findFireworkSlot(p);
            if (slot == -1 || mc.interactionManager == null) return false;

            int prevSelected = p.getInventory().getSelectedSlot();
            if (slot < 9) {
                switchToHotbarSlot(mc, p, slot);
                mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                switchToHotbarSlot(mc, p, prevSelected);
                return true;
            }

            int syncId = p.playerScreenHandler.syncId;
            mc.interactionManager.clickSlot(syncId, slot, prevSelected, SlotActionType.SWAP, p);
            mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
            mc.interactionManager.clickSlot(syncId, slot, prevSelected, SlotActionType.SWAP, p);
            return true;
        }

        private void switchToHotbarSlot(MinecraftClient mc, PlayerEntity p, int slot) {
            if (slot >= 0 && slot < 9 && p.getInventory().getSelectedSlot() != slot) {
                p.getInventory().setSelectedSlot(slot);
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
                }
            }
        }

        private double getEffectiveFallDistance(PlayerEntity p) {
            if (Double.isNaN(launchY)) return p.fallDistance;
            return Math.max(p.fallDistance, launchY - p.getY());
        }

        private PlayerEntity findNearestPlayer(MinecraftClient mc, double maxRange) {
            if (mc.world == null || mc.player == null) return null;
            PlayerEntity best = null;
            double bestDist = maxRange;

            for (PlayerEntity player : mc.world.getPlayers()) {
                if (player == mc.player || !player.isAlive() || player.isSpectator()) continue;
                double dist = mc.player.distanceTo(player);
                if (dist <= bestDist) {
                    bestDist = dist;
                    best = player;
                }
            }
            return best;
        }

        private void faceEntity(MinecraftClient mc, PlayerEntity p, LivingEntity target) {
            Vec3d eye = p.getEyePos();
            Vec3d aim = target.getBoundingBox().getCenter();
            double dx = aim.x - eye.x;
            double dy = aim.y - eye.y;
            double dz = aim.z - eye.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);

            float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            float pitch = (float) (-(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)));

            p.setYaw(yaw);
            p.setPitch(pitch);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, p.isOnGround(), p.horizontalCollision)
                );
            }
        }
    }

    static final List<Module> MODULES =
        List.of(new AutoSprint(), new Fullbright(), new KillAura(), new MaceElytra(), new FpsBoost(), new Music());

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            for (Module m : MODULES) {
                while (m.bind.wasPressed()) m.toggle(mc);
                if (m.enabled()) m.tick(mc);
            }
        });
    }
}
