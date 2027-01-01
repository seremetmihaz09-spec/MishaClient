package dev.astral.axtrnl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FireworkRocketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class MaceElytraModule {
    private static final MinecraftClient MC = MinecraftClient.getInstance();

    private boolean enabled = true;
    private double triggerRange = 8.5;
    private double strikeRange = 4.2;
    private double minFallHeight = 4.5;
    private int fireworkCooldownTicks = 14;
    private int attackCooldownTicks = 10;

    private int fireworkTimer = 0;
    private int attackTimer = 0;
    private double launchY = Double.NaN;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void toggle() {
        this.enabled = !this.enabled;
    }

    public void onTick() {
        if (!enabled || MC.player == null || MC.world == null || MC.interactionManager == null) {
            return;
        }

        if (fireworkTimer > 0) fireworkTimer--;
        if (attackTimer > 0) attackTimer--;

        if (!hasElytraEquipped() || !hasFireworks() || !hasMace()) {
            launchY = Double.NaN;
            return;
        }

        PlayerEntity target = findNearestPlayer(triggerRange);
        if (target == null) {
            return;
        }

        int maceSlot = findMaceSlot();
        if (maceSlot == -1) {
            return;
        }

        double dist = MC.player.distanceTo(target);
        double fallDistance = getEffectiveFallDistance();

        if (!isGliding(MC.player)) {
            if (MC.player.isOnGround()) {
                launchY = MC.player.getY();
                MC.player.jump();
            } else if (MC.player.getVelocity().y < -0.15) {
                MC.player.startGliding();
            }
        }

        if (isGliding(MC.player)) {
            faceEntity(target);

            double heightGain = Double.isNaN(launchY) ? 0.0 : (MC.player.getY() - launchY);
            if (dist > strikeRange * 0.85 || heightGain < minFallHeight) {
                if (fireworkTimer == 0 && tryUseFirework()) {
                    fireworkTimer = fireworkCooldownTicks;
                }
            }
        }

        if (dist <= strikeRange && (isGliding(MC.player) || fallDistance >= 1.5)) {
            if (attackTimer == 0) {
                switchToHotbarSlot(maceSlot);
                faceEntity(target);
                MC.interactionManager.attackEntity(MC.player, target);
                MC.player.swingHand(Hand.MAIN_HAND);
                attackTimer = attackCooldownTicks;
            }
        }
    }

    private boolean isGliding(PlayerEntity player) {
        return player.isGliding();
    }

    private boolean hasElytraEquipped() {
        ItemStack chest = MC.player.getEquippedStack(EquipmentSlot.CHEST);
        return chest.isOf(Items.ELYTRA);
    }

    private boolean hasFireworks() {
        return findFireworkSlot() != -1;
    }

    private boolean hasMace() {
        return findMaceSlot() != -1;
    }

    private int findFireworkSlot() {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = MC.player.getInventory().getStack(i);
            if (stack.getItem() instanceof FireworkRocketItem) {
                return i;
            }
        }
        return -1;
    }

    private int findMaceSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = MC.player.getInventory().getStack(i);
            if (stack.isOf(Items.MACE)) {
                return i;
            }
        }
        return -1;
    }

    private boolean tryUseFirework() {
        int slot = findFireworkSlot();
        if (slot == -1) return false;

        int prevSelected = MC.player.getInventory().getSelectedSlot();
        if (slot < 9) {
            switchToHotbarSlot(slot);
            MC.interactionManager.interactItem(MC.player, Hand.MAIN_HAND);
            switchToHotbarSlot(prevSelected);
            return true;
        }

        int syncId = MC.player.playerScreenHandler.syncId;
        int containerSlot = slot < 9 ? slot + 36 : slot;
        MC.interactionManager.clickSlot(syncId, containerSlot, prevSelected, SlotActionType.SWAP, MC.player);
        MC.interactionManager.interactItem(MC.player, Hand.MAIN_HAND);
        MC.interactionManager.clickSlot(syncId, containerSlot, prevSelected, SlotActionType.SWAP, MC.player);
        return true;
    }

    private void switchToHotbarSlot(int slot) {
        if (slot >= 0 && slot < 9 && MC.player.getInventory().getSelectedSlot() != slot) {
            MC.player.getInventory().setSelectedSlot(slot);
            if (MC.getNetworkHandler() != null) {
                MC.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            }
        }
    }

    private double getEffectiveFallDistance() {
        if (Double.isNaN(launchY)) return MC.player.fallDistance;
        return Math.max(MC.player.fallDistance, launchY - MC.player.getY());
    }

    private PlayerEntity findNearestPlayer(double maxRange) {
        PlayerEntity best = null;
        double bestDist = maxRange;

        for (PlayerEntity player : MC.world.getPlayers()) {
            if (player == MC.player || !player.isAlive() || player.isSpectator()) {
                continue;
            }
            double dist = MC.player.distanceTo(player);
            if (dist <= bestDist) {
                bestDist = dist;
                best = player;
            }
        }
        return best;
    }

    private void faceEntity(LivingEntity target) {
        Vec3d eye = MC.player.getEyePos();
        Vec3d aim = target.getBoundingBox().getCenter();
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float pitch = (float) (-(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)));

        MC.player.setYaw(yaw);
        MC.player.setPitch(pitch);
        if (MC.getNetworkHandler() != null) {
            MC.getNetworkHandler().sendPacket(
                new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, MC.player.isOnGround(), MC.player.horizontalCollision)
            );
        }
    }
}
