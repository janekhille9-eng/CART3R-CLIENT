package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Keeps a totem in the offhand when one is available in the hotbar. */
public final class AutoTotemModule {
    public static boolean enabled;
    private static int cooldown;
    private AutoTotemModule() {}

    public static void register() { ClientTickEvents.END_CLIENT_TICK.register(AutoTotemModule::tick); }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.interactionManager == null || client.currentScreen != null) return;
        if (cooldown > 0) { cooldown--; return; }
        if (client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        // Prefer hotbar slots, then search the main inventory.
        for (int slot = 0; slot < 36; slot++) {
            if (!client.player.getInventory().getStack(slot).isOf(Items.TOTEM_OF_UNDYING)) continue;
            if (slot < 9) {
                // Offhand is container slot 45; SWAP button 0-8 selects the hotbar slot.
                client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, 45,
                        slot, SlotActionType.SWAP, client.player);
            } else {
                // Main inventory container slots 9-35 use SWAP button 40 for offhand.
                client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, slot,
                        40, SlotActionType.SWAP, client.player);
            }
            cooldown = 4;
            return;
        }
    }
}
