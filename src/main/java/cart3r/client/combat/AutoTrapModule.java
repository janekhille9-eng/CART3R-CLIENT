package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Places a small enclosure using the first solid block item in the hotbar around the nearest visible player.
 * Intended only for private worlds or servers that explicitly permit automation.
 */
public final class AutoTrapModule {
    public static boolean enabled;
    public static double range = 4.5;
    /** 0 = any solid block, 1 = obsidian, 2 = crying obsidian, 3 = end stone. */
    public static int blockMode = 0;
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

        BlockPos feet = target.getBlockPos();
        int blockSlot = findPlaceableBlockSlot(client, self, feet);
        if (blockSlot < 0) return;

        // Build the two side layers first, then close the roof.
        for (int y = 0; y <= 2; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (y < 2 && Math.abs(x) != 1 && Math.abs(z) != 1) continue;
                    if (y == 2 || Math.abs(x) == 1 || Math.abs(z) == 1) {
                        BlockPos placement = feet.add(x, y, z);
                        if (!client.world.getBlockState(placement).isReplaceable()) continue;
                        if (placeAgainstSupport(client, placement, blockSlot)) {
                            // One successful placement per tick: avoids flooding interaction packets,
                            // while removing the old three-tick wait between every block.
                            tickDelay = 0;
                            return;
                        }
                    }
                }
            }
        }
        // No valid placement this tick. Retry shortly because the target or support blocks may change.
        tickDelay = 1;
    }

    /** Uses any solid placeable block item in the hotbar, not only obsidian. */
    private static int findPlaceableBlockSlot(MinecraftClient client, PlayerEntity player, BlockPos anchor) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!(stack.getItem() instanceof BlockItem blockItem) || !matchesBlockMode(stack)) continue;
            BlockState state = blockItem.getBlock().getDefaultState();
            if (state.isAir() || !state.isSolidBlock(client.world, anchor)) continue;
            return slot;
        }
        return -1;
    }

    private static boolean matchesBlockMode(ItemStack stack) {
        return switch (blockMode) {
            case 1 -> stack.isOf(Items.OBSIDIAN);
            case 2 -> stack.isOf(Items.CRYING_OBSIDIAN);
            case 3 -> stack.isOf(Items.END_STONE);
            default -> true;
        };
    }

    public static String getBlockModeName() {
        return switch (blockMode) {
            case 1 -> "OBSIDIAN";
            case 2 -> "CRYING OBSIDIAN";
            case 3 -> "END STONE";
            default -> "ANY SOLID";
        };
    }

    public static void cycleBlockMode() { blockMode = (blockMode + 1) % 4; }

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
                boolean accepted = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result).isAccepted();
                if (accepted) {
                    client.player.swingHand(Hand.MAIN_HAND);
                    return true;
                }
            } finally {
                client.player.getInventory().selectedSlot = previousSlot;
            }
        }
        return false;
    }
}
