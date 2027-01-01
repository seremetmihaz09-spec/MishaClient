package dev.astral.axtrnl;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;

public final class MaceSwap {
    private static final KeyBinding KEY = KeyBindingHelper.registerKeyBinding(
        new KeyBinding("axtrnl.maceswap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.axtrnl"));

    private MaceSwap() {}

    public static void tick(MinecraftClient mc) {
        if (!KEY.wasPressed() || mc.player == null || mc.interactionManager == null) return;

        var inv = mc.player.getInventory();
        int hotbarSlot = inv.getSelectedSlot();

        if (mc.player.getMainHandStack().isOf(Items.MACE)) return;

        int found = -1;
        for (int i = 0; i < inv.main.size(); i++) {
            if (inv.main.get(i).isOf(Items.MACE)) { found = i; break; }
        }
        if (found == -1) {
            mc.player.sendMessage(net.minecraft.text.Text.literal("Нет булавы в инвентаре"), true);
            return;
        }
        if (found == hotbarSlot) return;

        int networkHotbar = 36 + hotbarSlot;
        int networkFound = found < 9 ? 36 + found : 9 + found;
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, networkFound, 0, SlotActionType.SWAP, mc.player);
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, networkHotbar, 0, SlotActionType.SWAP, mc.player);
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, networkFound, 0, SlotActionType.SWAP, mc.player);
    }
}
