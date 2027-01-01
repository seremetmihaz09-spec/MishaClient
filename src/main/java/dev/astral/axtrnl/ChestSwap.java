package dev.astral.axtrnl;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;

public final class ChestSwap {
    private static final KeyBinding KEY = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("axtrnl.chestswap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.axtrnl"));

    private ChestSwap() {}

    public static void tick(MinecraftClient mc) {
        if (!KEY.wasPressed() || mc.player == null || mc.interactionManager == null) return;

        var inv = mc.player.getInventory();
        int chestSlot = 6;
        int armorItemId = 38;

        boolean hasElytra = inv.getArmorStack(2).isOf(Items.ELYTRA);
        boolean hasChest = inv.getArmorStack(2).isOf(Items.CHESTPLATE) ||  inv.getArmorStack(2).isOf(Items.DIAMOND_CHESTPLATE)
            || inv.getArmorStack(2).isOf(Items.NETHERITE_CHESTPLATE) || inv.getArmorStack(2).isOf(Items.IRON_CHESTPLATE);
        String want = hasElytra ? "chestplate" : "elytra";

        int found = -1;
        for (int i = 0; i < inv.main.size(); i++) {
            var stack = inv.main.get(i);
            boolean match = want.equals("elytra") ? stack.isOf(Items.ELYTRA)
                : (stack.isOf(Items.DIAMOND_CHESTPLATE) || stack.isOf(Items.NETHERITE_CHESTPLATE)
                   || stack.isOf(Items.IRON_CHESTPLATE) || stack.isOf(Items.CHESTPLATE)
                   || stack.isOf(Items.GOLDEN_CHESTPLATE) || stack.isOf(Items.LEATHER_CHESTPLATE));
            if (match) { found = i; break; }
        }
        if (found == -1) {
            if (mc.player != null) mc.player.sendMessage(
                net.minecraft.text.Text.literal("Нет " + (want.equals("elytra") ? "элитр" : "нагрудника") + " в инвентаре"), true);
            return;
        }

        int networkSlot = found < 9 ? 36 + found : 9 + found;
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, chestSlot, 0, SlotActionType.SWAP, mc.player);
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, networkSlot, 0, SlotActionType.SWAP, mc.player);
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, chestSlot, 0, SlotActionType.SWAP, mc.player);
    }
}
