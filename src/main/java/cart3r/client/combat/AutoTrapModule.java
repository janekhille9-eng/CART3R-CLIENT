package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Places a small obsidian enclosure around the nearest visible player.
 * Intended only for private worlds or servers that explicitly permit automation.
 */
public final class AutoTrapModule {
    public static boolean enabled;
    public static double range = 4.5;
    private static int tickDelay;

    private AutoTrapModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoTrapModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (tickDelay > 0) {
            tickDelay--;
            return;
        }

        PlayerEntity self = client.player;
        PlayerEntity target = client.world.getPlayers().stream()
                .filter(player -> player != self && player.isAlive() && !player.isSpectator()
                        && !player.isCreative() && !player.isTeammate(self) && self.canSee(player))
                .filter(player -> self.squaredDistanceTo(player) <= range * range)
                .min(java.util.Comparator.comparingDouble(self::squaredDistanceTo))
                .orElse(null);
        if (target == null) return;

        int obsidianSlot = findObsidianSlot(self);
        if (obsidianSlot < 0) return;

        BlockPos feet = target.getBlockPos();
        java.util.List<BlockPos> placements = new java.util.ArrayList<>();
        // Two full side layers and a 3x3 roof, leaving the target's occupied space clear.
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) == 1 || Math.abs(z) == 1) {
                        placements.add(feet.add(x, y, z));
                    }
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) placements.add(feet.add(x, 2, z));
        }

        for (BlockPos placement : placements) {
            if (!client.world.getBlockState(placement).isReplaceable()) continue;
            if (placeAgainstSupport(client, placement, obsidianSlot)) {
                tickDelay = 3;
                return;
            }
        }
        tickDelay = 2;
    }

    private static int findObsidianSlot(PlayerEntity player) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(Items.OBSIDIAN)) return slot;
        }
        return -1;
    }

    private static boolean placeAgainstSupport(MinecraftClient client, BlockPos placement, int slot) {
        World world = client.world;
        for (Direction direction : Direction.values()) {
            BlockPos support = placement.offset(direction);
            if (world.getBlockState(support).isReplaceable()
                    || world.getBlockState(support).getCollisionShape(world, support).isEmpty()) continue;

            Direction face = direction.getOpposite();
            Vec3d hit = Vec3d.ofCenter(support).add(
                    face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            BlockHitResult result = new BlockHitResult(hit, face, support, false);

            int previousSlot = client.player.getInventory().selectedSlot;
            client.player.getInventory().selectedSlot = slot;
            try {
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result);
                client.player.swingHand(Hand.MAIN_HAND);
            } finally {
                client.player.getInventory().selectedSlot = previousSlot;
            }
            return true;
        }
        return false;
    }
}
