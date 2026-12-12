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

/** Places cobwebs around a nearby player using ordinary client block interactions. */
public final class AutoWebModule {
    public static boolean enabled;
    public static double range = 4.5;
    private static int tickDelay;

    private AutoWebModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoWebModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (tickDelay > 0) { tickDelay--; return; }

        PlayerEntity self = client.player;
        PlayerEntity target = client.world.getPlayers().stream()
                .filter(player -> player != self && player.isAlive() && !player.isSpectator()
                        && !player.isCreative() && !player.isTeammate(self) && self.canSee(player))
                .filter(player -> self.squaredDistanceTo(player) <= range * range)
                .min(java.util.Comparator.comparingDouble(self::squaredDistanceTo)).orElse(null);
        if (target == null) return;

        int webSlot = findWebSlot(self);
        if (webSlot < 0) return;
        BlockPos feet = target.getBlockPos();
        BlockPos[] placements = {
                feet, feet.up(), feet.north(), feet.south(), feet.east(), feet.west(),
                feet.north().up(), feet.south().up(), feet.east().up(), feet.west().up()
        };
        for (BlockPos placement : placements) {
            if (!client.world.getBlockState(placement).isReplaceable()) continue;
            if (placeAgainstSupport(client, placement, webSlot)) {
                tickDelay = 3;
                return;
            }
        }
        tickDelay = 2;
    }

    private static int findWebSlot(PlayerEntity player) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(Items.COBWEB)) return slot;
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
                if (client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result).isAccepted()) {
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
