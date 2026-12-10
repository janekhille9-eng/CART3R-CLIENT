package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Automatically equips better armor from the player's inventory.
 * Uses ordinary inventory clicks and only runs while no screen is open.
 */
public final class AutoArmorModule {
    public static boolean enabled;
    private static int cooldown;

    private AutoArmorModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoArmorModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        var player = client.player;
        var handler = player.currentScreenHandler;
        if (handler.syncId != 0 || !handler.getCursorStack().isEmpty()) return;

        EquipmentSlot[] armorSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        // PlayerScreenHandler slot ids for helmet, chestplate, leggings and boots.
        int[] handlerSlots = {5, 6, 7, 8};

        for (int i = 0; i < armorSlots.length; i++) {
            EquipmentSlot equipmentSlot = armorSlots[i];
            int armorHandlerSlot = handlerSlots[i];
            ItemStack equipped = handler.getSlot(armorHandlerSlot).getStack();
            int equippedProtection = protectionFor(equipped, equipmentSlot);

            int bestInventorySlot = -1;
            int bestHandlerSlot = -1;
            int bestProtection = equippedProtection;

            for (int inventoryIndex = 0; inventoryIndex < player.getInventory().size(); inventoryIndex++) {
                // Do not consider the armor slots or offhand as inventory candidates.
                if (inventoryIndex >= 36) continue;
                ItemStack candidate = player.getInventory().getStack(inventoryIndex);
                int protection = protectionFor(candidate, equipmentSlot);
                if (protection > bestProtection) {
                    bestProtection = protection;
                    bestInventorySlot = inventoryIndex;
                    bestHandlerSlot = inventoryIndex < 9 ? 36 + inventoryIndex : inventoryIndex;
                }
            }

            if (bestInventorySlot >= 0) {
                // Pick up the candidate, place it in the armor slot, then return
                // the previously equipped item to the candidate's inventory slot.
                client.interactionManager.clickSlot(handler.syncId, bestHandlerSlot, 0,
                        SlotActionType.PICKUP, player);
                client.interactionManager.clickSlot(handler.syncId, armorHandlerSlot, 0,
                        SlotActionType.PICKUP, player);
                client.interactionManager.clickSlot(handler.syncId, bestHandlerSlot, 0,
                        SlotActionType.PICKUP, player);
                cooldown = 3;
                return;
            }
        }
        cooldown = 8;
    }

    private static int protectionFor(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armor)
                || armor.getSlotType() != slot) return -1;
        return armor.getProtection() * 100 + Math.round(armor.getToughness() * 10.0F);
    }
}
