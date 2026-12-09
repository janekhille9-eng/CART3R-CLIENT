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
        for (int hotbar = 0; hotbar < 9; hotbar++) {
            if (!client.player.getInventory().getStack(hotbar).isOf(Items.TOTEM_OF_UNDYING)) continue;
            // Player inventory slot 45 is the offhand; SWAP uses the hotbar index as button.
            client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, 45,
                    hotbar, SlotActionType.SWAP, client.player);
            cooldown = 4;
            return;
        }
    }
}
