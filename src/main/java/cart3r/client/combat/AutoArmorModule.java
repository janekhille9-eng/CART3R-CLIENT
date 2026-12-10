package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Automatically equips the strongest available equipment for each armor slot.
 * Uses the 1.21.4 data-component API and ordinary player-inventory clicks.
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
            double bestScore = equipmentScore(equipped, equipmentSlot);

            int bestInventorySlot = -1;
            int bestHandlerSlot = -1;

            for (int inventoryIndex = 0; inventoryIndex < 36; inventoryIndex++) {
                ItemStack candidate = player.getInventory().getStack(inventoryIndex);
                double score = equipmentScore(candidate, equipmentSlot);
                if (score > bestScore) {
                    bestScore = score;
                    bestInventorySlot = inventoryIndex;
                    bestHandlerSlot = inventoryIndex < 9 ? 36 + inventoryIndex : inventoryIndex;
                }
            }

            if (bestInventorySlot >= 0) {
                // Pick up the candidate, equip it, then return the old piece to its source slot.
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

    private static double equipmentScore(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) return -1.0;
        var equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) return -1.0;

        double[] score = {0.0};
        stack.applyAttributeModifiers(slot, (attribute, modifier) -> {
            if (attribute.equals(EntityAttributes.ARMOR)) {
                score[0] += modifier.value() * 100.0;
            } else if (attribute.equals(EntityAttributes.ARMOR_TOUGHNESS)) {
                score[0] += modifier.value() * 10.0;
            } else if (attribute.equals(EntityAttributes.KNOCKBACK_RESISTANCE)) {
                score[0] += modifier.value() * 25.0;
            }
        });

        // Prefer a less damaged piece when its defensive stats are otherwise equal.
        if (stack.isDamageable() && stack.getMaxDamage() > 0) {
            score[0] += 1.0 - (double) stack.getDamage() / stack.getMaxDamage();
        }
        return score[0];
    }
}
