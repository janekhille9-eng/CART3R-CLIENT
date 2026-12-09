package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.item.ArmorItem;
import net.minecraft.util.math.Direction;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Soup-inspired target card and ender-pearl cosmetics, implemented for CART3R. */
public final class CombatVisuals {
    public static boolean targetRenderEnabled = true;
    public static boolean pearlTrailEnabled = true;
    public static boolean blockHighlightEnabled = true;
    public static boolean targetHighlightEnabled = true;
    public static boolean killEffectEnabled = true;
    public static boolean betterGlowEnabled = true;
    /** Automatically attacks nearby hostile mobs when enabled. */
    public static boolean hostileMobAuraEnabled = false;
    public static boolean aimAssistEnabled = false;
    public static boolean triggerBotEnabled = false;
    public static boolean autoTotemEnabled = false;
    public static boolean autoCrystalEnabled = false;
    public static boolean autoArmorEnabled = false;
    public static int aimAssistStrength = 35;
    public static int triggerReach = 3;
    public static int crystalDelay = 4;
    private static int automationCooldown = 0;
    private static int hostileMobAttackCooldown = 0;
    private static LivingEntity watchedTarget;
    private static LivingEntity lockedTarget;
    public static boolean lowGlideDashEnabled = false;
    private static boolean jumpWasDown = false;
    private static long lastJumpTap = 0L;
    private static int dashTicks = 0;
    private static int watchedTargetTicks;
    private static boolean watchedTargetEffectPlayed;
    /** 0 orbit aura, 1 Crystalis crystal cage. */
    public static int targetStyle = 0;
    public static void nextTargetStyle() { targetStyle = (targetStyle + 1) % 2; }
    public static String getTargetStyleName() { return targetStyle == 1 ? "CRYSTALIS" : "ORBIT"; }
    private static final Identifier HUD_LAYER = Identifier.of("cart3r", "combat_visuals");
    private static final int PURPLE = 0xFFFF72B6;
    private static final int PANEL = 0xE90A0712;
    private static final Map<Integer, Deque<Vec3d>> PEARL_PATHS = new HashMap<>();
    private static final Map<Integer, Integer> PEARL_FADE_TICKS = new HashMap<>();
    private static final int MAX_TRACKED_PEARLS = 64;
    private static Object pearlWorld;

    private CombatVisuals() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(drawer ->
                drawer.attachLayerBefore(IdentifiedLayer.CHAT, HUD_LAYER, CombatVisuals::renderHud));
        WorldRenderEvents.AFTER_ENTITIES.register(CombatVisuals::renderPearls);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickPearls);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickKillEffect);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickHostileMobAura);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickAimAssist);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickLowGlideDash);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickTriggerBot);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickAutoTotem);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickAutoCrystal);
        ClientTickEvents.END_CLIENT_TICK.register(CombatVisuals::tickAutoArmor);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderBlockHighlight);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderTargetHighlight);
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(CombatVisuals::renderBetterGlow);
    }

    private static void renderHud(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!targetRenderEnabled || client.player == null || client.world == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity entity = hit.getEntity();
        if (!(entity instanceof LivingEntity living) || entity == client.player || !entity.isAlive()) return;

        int width = 154;
        int x = (client.getWindow().getScaledWidth() - width) / 2;
        int y = client.getWindow().getScaledHeight() - 76;
        context.fill(x + 3, y, x + width - 3, y + 48, PANEL);
        context.fill(x, y + 3, x + 3, y + 45, PANEL);
        context.fill(x + width - 3, y + 3, x + width, y + 45, PANEL);
        context.fill(x + 3, y, x + width - 3, y + 2, PURPLE);
        context.fill(x + 3, y + 46, x + width - 3, y + 48, 0xFF49305F);

        boolean friendTarget = living instanceof PlayerEntity playerTarget && FriendsManager.isFriend(playerTarget);
        String name = (friendTarget ? "✦ " : "") + living.getDisplayName().getString();
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(client.textRenderer.trimToWidth(name, width - 18)).styled(style -> style.withBold(true).withItalic(true).withColor(0xFFFF72B6)), x + 9, y + 7, 0xFFFF72B6);
        float max = Math.max(1.0f, living.getMaxHealth());
        float health = Math.max(0.0f, Math.min(max, living.getHealth()));
        float displayedHealth = Math.min(max, health + Math.max(0.0f, living.getAbsorptionAmount()));
        int barX = x + 9, barY = y + 24, barW = width - 18;
        context.fill(barX, barY, barX + barW, barY + 6, 0xFF302638);
        context.fill(barX, barY, barX + Math.round(barW * displayedHealth / max), barY + 6, 0xFFFFFFFF);
        String hp = String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", displayedHealth, max);
        context.drawTextWithShadow(client.textRenderer, Text.literal(hp).styled(style -> style.withBold(true).withItalic(true).withColor(0xFFFF72B6)), x + 9, y + 34, 0xFFFF72B6);
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1fm", Math.sqrt(entity.squaredDistanceTo(client.player)))),
                x + width - 45, y + 34, 0xFFB9AFC5);
    }

    /** Attacks only hostile mob classes; it never targets players, pets or passive entities. */
    private static void tickHostileMobAura(MinecraftClient client) {
        if (hostileMobAttackCooldown > 0) hostileMobAttackCooldown--;
        if (!hostileMobAuraEnabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null
                || client.player.isSpectator() || client.player.isUsingItem()) return;
        if (hostileMobAttackCooldown > 0 || client.player.getAttackCooldownProgress(0.5F) < 0.92F) return;

        double range = 4.25;
        HostileEntity target = client.world.getEntitiesByClass(HostileEntity.class,
                        client.player.getBoundingBox().expand(range),
                        mob -> mob.isAlive() && !mob.isInvisible() && !mob.isTeammate(client.player)
                                && client.player.canSee(mob))
                .stream()
                .filter(mob -> mob.squaredDistanceTo(client.player) <= range * range)
                .min(java.util.Comparator.comparingDouble(mob -> mob.squaredDistanceTo(client.player)))
                .orElse(null);
        if (target == null) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        hostileMobAttackCooldown = 2;
    }


    /** Sticky hitbox lock: keeps the selected living entity tracked even when the crosshair briefly slips off it. */
    private static void tickAimAssist(MinecraftClient client) {
        if (!aimAssistEnabled || client.player == null || client.world == null || client.currentScreen != null
                || client.player.isSpectator()) {
            lockedTarget = null;
            return;
        }
        Vec3d eye = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0F).normalize();
        if (lockedTarget != null && (!lockedTarget.isAlive() || lockedTarget.isInvisible()
                || lockedTarget == client.player || lockedTarget.squaredDistanceTo(client.player) > 14.0 * 14.0)) {
            lockedTarget = null;
        }
        if (lockedTarget == null) {
            lockedTarget = client.world.getEntitiesByClass(LivingEntity.class,
                    client.player.getBoundingBox().expand(14.0),
                    entity -> entity != client.player && entity.isAlive() && !entity.isInvisible()
                            && !entity.isSpectator() && client.player.canSee(entity))
                    .stream()
                    .filter(entity -> {
                        Vec3d point = entity.getBoundingBox().getCenter();
                        Vec3d direction = point.subtract(eye).normalize();
                        return look.dotProduct(direction) >= Math.cos(Math.toRadians(52.0));
                    })
                    .min(java.util.Comparator.comparingDouble(entity -> {
                        Vec3d direction = entity.getBoundingBox().getCenter().subtract(eye).normalize();
                        return 1.0 - look.dotProduct(direction) + entity.squaredDistanceTo(client.player) * 0.0007;
                    }))
                    .orElse(null);
        }
        if (lockedTarget == null) return;

        Vec3d hitPoint = new Vec3d(
                (lockedTarget.getBoundingBox().minX + lockedTarget.getBoundingBox().maxX) * 0.5,
                lockedTarget.getBoundingBox().minY + lockedTarget.getHeight() * 0.56,
                (lockedTarget.getBoundingBox().minZ + lockedTarget.getBoundingBox().maxZ) * 0.5);
        Vec3d delta = hitPoint.subtract(eye);
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float wantedYaw = (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float wantedPitch = (float)-Math.toDegrees(Math.atan2(delta.y, horizontal));
        float strength = Math.max(0.10f, Math.min(1.0f, aimAssistStrength / 100.0f));
        float yawDelta = wantedYaw - client.player.getYaw();
        yawDelta = ((yawDelta + 180.0f) % 360.0f + 360.0f) % 360.0f - 180.0f;
        float turnRate = 3.0f + strength * 25.0f;
        client.player.setYaw(client.player.getYaw() + Math.max(-turnRate, Math.min(turnRate, yawDelta)));
        float pitchDelta = wantedPitch - client.player.getPitch();
        client.player.setPitch(Math.max(-90.0f, Math.min(90.0f,
                client.player.getPitch() + Math.max(-turnRate * 0.72f, Math.min(turnRate * 0.72f, pitchDelta)))));
    }

    /** Two quick SPACE presses trigger a short, ground-hugging horizontal burst. */
    private static void tickLowGlideDash(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) {
            jumpWasDown = false;
            dashTicks = 0;
            return;
        }
        boolean down = client.options.jumpKey.isPressed();
        long now = System.currentTimeMillis();
        if (down && !jumpWasDown && lowGlideDashEnabled) {
            if (now - lastJumpTap <= 320L && client.player.isOnGround()
                    && !client.player.isSpectator() && !client.player.isFallFlying()
                    && !client.player.isTouchingWater() && !client.player.isClimbing()) {
                dashTicks = 5;
                lastJumpTap = 0L;
            } else {
                lastJumpTap = now;
            }
        }
        jumpWasDown = down;
        if (dashTicks <= 0) return;
        if (client.player.horizontalCollision || client.player.isTouchingWater()
                || client.player.isFallFlying() || client.player.isClimbing()) {
            dashTicks = 0;
            return;
        }
        double yaw = Math.toRadians(client.player.getYaw());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        Vec3d velocity = client.player.getVelocity();
        client.player.setVelocity(forwardX * 1.82, Math.min(0.02, velocity.y), forwardZ * 1.82);
        dashTicks--;
    }

    private static void tickTriggerBot(MinecraftClient client) {
        if (!triggerBotEnabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null
                || client.player.isUsingItem() || client.player.isSpectator()
                || client.player.getAttackCooldownProgress(0.5f) < 0.95f
                || !(client.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target) || target == client.player
                || !target.isAlive() || target.squaredDistanceTo(client.player) > triggerReach * triggerReach
                || !client.player.canSee(target)) return;
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private static void tickAutoTotem(MinecraftClient client) {
        if (!autoTotemEnabled || client.player == null || client.interactionManager == null
                || client.currentScreen != null) return;
        if (automationCooldown > 0) { automationCooldown--; return; }
        if (client.player.getOffHandStack().isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) return;
        for (int slot = 9; slot < 36; slot++) {
            if (client.player.getInventory().getStack(slot).isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
                client.interactionManager.clickSlot(0, slot, 40,
                        net.minecraft.screen.slot.SlotActionType.SWAP, client.player);
                automationCooldown = 8;
                return;
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            if (client.player.getInventory().getStack(slot).isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) {
                client.interactionManager.clickSlot(0, 36 + slot, 40,
                        net.minecraft.screen.slot.SlotActionType.SWAP, client.player);
                automationCooldown = 8;
                return;
            }
        }
    }


    private static void tickAutoCrystal(MinecraftClient client) {
        if (automationCooldown > 0) { automationCooldown--; return; }
        if (!autoCrystalEnabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null
                || !client.player.getMainHandStack().isOf(Items.END_CRYSTAL)
                || !(client.crosshairTarget instanceof BlockHitResult hit)) return;
        var state = client.world.getBlockState(hit.getBlockPos());
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return;
        var result = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            client.player.swingHand(Hand.MAIN_HAND);
            automationCooldown = Math.max(1, crystalDelay);
        }
    }

    private static void tickAutoArmor(MinecraftClient client) {
        if (automationCooldown > 0) { automationCooldown--; return; }
        if (!autoArmorEnabled || client.player == null || client.interactionManager == null
                || client.currentScreen != null) return;
        for (int slot = 9; slot < 36; slot++) {
            var stack = client.player.getInventory().getStack(slot);
            if (!(stack.getItem() instanceof ArmorItem)) continue;
            client.interactionManager.clickSlot(0, slot, 0,
                    net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, client.player);
            automationCooldown = 6;
            return;
        }
    }

    private static void tickKillEffect(MinecraftClient client) {
        if (client.world == null || client.player == null || !killEffectEnabled) {
            watchedTarget = null;
            watchedTargetTicks = 0;
            watchedTargetEffectPlayed = false;
            return;
        }
        if (watchedTarget != null) {
            watchedTargetTicks++;
            if (!watchedTarget.isAlive() && !watchedTargetEffectPlayed) {
                Vec3d p = watchedTarget.getPos().add(0.0, watchedTarget.getHeight() * 0.55, 0.0);
                for (int i = 0; i < 28; i++) {
                    double a = Math.PI * 2.0 * i / 28.0;
                    double radius = 0.22 + (i % 4) * 0.035;
                    client.world.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                            p.x + Math.cos(a) * radius, p.y + (i % 7) * 0.10, p.z + Math.sin(a) * radius,
                            Math.cos(a) * 0.025, 0.035 + (i % 3) * 0.012, Math.sin(a) * 0.025);
                }
                client.world.addParticle(ParticleTypes.FIREWORK, p.x, p.y, p.z, 0.0, 0.04, 0.0);
                watchedTargetEffectPlayed = true;
            }
            if (watchedTargetTicks > 100 || !watchedTarget.isAlive()) {
                watchedTarget = null;
                watchedTargetTicks = 0;
                watchedTargetEffectPlayed = false;
            }
        }
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living
                && living != client.player && living.isAlive()) {
            watchedTarget = living;
            watchedTargetTicks = 0;
            watchedTargetEffectPlayed = false;
        }
    }

    private static void tickPearls(MinecraftClient client) {
        if (pearlWorld != client.world) {
            PEARL_PATHS.clear();
            PEARL_FADE_TICKS.clear();
            pearlWorld = client.world;
        }
        if (client.world == null || client.player == null || !pearlTrailEnabled) {
            PEARL_PATHS.clear();
            PEARL_FADE_TICKS.clear();
            return;
        }
        Set<Integer> active = new HashSet<>();
        for (EnderPearlEntity pearl : client.world.getEntitiesByClass(EnderPearlEntity.class,
                client.player.getBoundingBox().expand(96.0), Entity::isAlive)) {
            int pearlId = pearl.getId();
            Deque<Vec3d> path = PEARL_PATHS.get(pearlId);
            if (path == null) {
                if (PEARL_PATHS.size() >= MAX_TRACKED_PEARLS) continue;
                path = new ArrayDeque<>();
                PEARL_PATHS.put(pearlId, path);
            }
            active.add(pearlId);
            path.addFirst(pearl.getPos().add(0.0, 0.02, 0.0));
            while (path.size() > 18) path.removeLast();
            PEARL_FADE_TICKS.remove(pearl.getId());
        }
        Iterator<Integer> iterator = PEARL_PATHS.keySet().iterator();
        while (iterator.hasNext()) {
            int id = iterator.next();
            if (!active.contains(id)) {
                int age = PEARL_FADE_TICKS.getOrDefault(id, 0) + 1;
                if (age >= 8) {
                    iterator.remove();
                    PEARL_FADE_TICKS.remove(id);
                } else {
                    PEARL_FADE_TICKS.put(id, age);
                }
            }
        }
    }

    private static void renderBetterGlow(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!betterGlowEnabled || client.world == null || client.player == null
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
        for (Entity entity : client.world.getEntities()) {
            if (!entity.isGlowing() || !entity.isAlive() || entity.isInvisible()
                    || entity.squaredDistanceTo(camera) > 64.0 * 64.0) continue;
            boolean friend = entity instanceof PlayerEntity playerTarget && FriendsManager.isFriend(playerTarget);
            float red = friend ? 0.32f : 0.70f;
            float green = friend ? 1.0f : 0.58f;
            float blue = friend ? 0.62f : 1.0f;
            Box box = entity.getBoundingBox().expand(0.035).offset(-camera.x, -camera.y, -camera.z);
            VertexRendering.drawBox(context.matrixStack(), lines, box, red, green, blue, 0.95f);
            Box outer = entity.getBoundingBox().expand(0.085).offset(-camera.x, -camera.y, -camera.z);
            VertexRendering.drawBox(context.matrixStack(), lines, outer, red, green, blue, 0.28f);
        }
    }

    private static void renderTargetHighlight(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if ((!targetHighlightEnabled && !targetRenderEnabled && !aimAssistEnabled) || client.world == null || client.player == null
                || client.options.hudHidden || context.matrixStack() == null
                || context.consumers() == null || context.camera() == null) return;
        Entity entity = lockedTarget != null && lockedTarget.isAlive() ? lockedTarget
                : client.crosshairTarget instanceof EntityHitResult hit ? hit.getEntity() : null;
        if (!(entity instanceof LivingEntity) || entity == client.player || !entity.isAlive() || entity.isInvisible()) return;

        Vec3d camera = context.camera().getPos();
        Box worldBox = entity.getBoundingBox();
        Box box = worldBox.expand(0.055).offset(-camera.x, -camera.y, -camera.z);
        if (targetHighlightEnabled || (aimAssistEnabled && entity == lockedTarget)) {
            VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
            boolean friend = entity instanceof PlayerEntity playerTarget && FriendsManager.isFriend(playerTarget);
            VertexRendering.drawBox(context.matrixStack(), lines, box,
                    friend ? 0.35f : 1.0f, friend ? 1.0f : 0.38f, friend ? 0.68f : 0.78f, 0.95f);
            // Pulsing, hollow square corners emphasize the actual entity hitbox.
            double pulse = 0.06 + 0.025 * Math.sin(System.nanoTime() / 170_000_000.0);
            VertexRendering.drawBox(context.matrixStack(), context.consumers().getBuffer(RenderLayer.getLines()),
                    worldBox.expand(pulse).offset(-camera.x, -camera.y, -camera.z), 1.0f, 0.48f, 0.82f, 0.95f);
        }
        if (targetRenderEnabled) drawTargetAura(context, worldBox, camera);
    }

    /** Close-range rotating squares and twin helices track the entity under the crosshair. */
    private static void drawTargetAura(WorldRenderContext context, Box worldBox, Vec3d camera) {
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer glow = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        double minX = worldBox.minX - camera.x, maxX = worldBox.maxX - camera.x;
        double minY = worldBox.minY - camera.y, maxY = worldBox.maxY - camera.y;
        double minZ = worldBox.minZ - camera.z, maxZ = worldBox.maxZ - camera.z;
        double cx = (minX + maxX) * 0.5, cz = (minZ + maxZ) * 0.5;
        double radius = Math.max(maxX - minX, maxZ - minZ) * 0.5 + 0.10;
        double height = Math.max(0.8, maxY - minY);
        double phase = System.nanoTime() / 1_000_000_000.0 * 1.8;
        for (int layer = 0; layer < 4; layer++) {
            double y = minY + height * (0.16 + layer * 0.22);
            double angle = phase * (layer % 2 == 0 ? 1.0 : -0.82) + layer * 0.72;
            drawTargetSquare(glow, matrix, cx, y, cz, radius * (1.0 + layer * 0.16), angle,
                    layer == 1 ? 226 : 183, layer == 1 ? 191 : 132, 255, layer == 1 ? 230 : 175);
        }
        // A bright scan plane sweeps bottom-to-top through the complete target hitbox.
        double scan = 0.5 + 0.5 * Math.sin(phase * 1.25);
        double scanY = minY + height * scan;
        drawTargetSquare(glow, matrix, cx, scanY, cz, radius * 1.20, -phase * 0.35,
                226, 198, 255, 190);
        if (targetStyle == 1) drawCrystalis(glow, matrix, cx, minY, maxY, cz, radius, phase);
        // Three thick, full-height helices create a denser hitbox wrap.
        for (int strand = 0; strand < 3; strand++) {
            double previousX = 0, previousY = 0, previousZ = 0;
            for (int i = 0; i <= 96; i++) {
                double t = i / 96.0;
                double angle = phase * (strand == 0 ? 1.0 : -0.78) + t * Math.PI * 5.0 + strand * Math.PI;
                double r = radius * (1.02 + 0.12 * Math.sin(t * Math.PI * 8.0 + phase));
                double x = cx + Math.cos(angle) * r;
                double z = cz + Math.sin(angle) * r;
                double y = minY + height * (0.12 + t * 0.78);
                if (i > 0) {
                    double dx = x - previousX, dz = z - previousZ;
                    double len = Math.max(0.0001, Math.sqrt(dx * dx + dz * dz));
                    double half = strand == 0 ? 0.085 : 0.065;
                    double sx = -dz / len * half, sz = dx / len * half;
                    int alpha = strand == 0 ? 245 : strand == 1 ? 205 : 145;
                    quad(glow, matrix,
                            previousX + sx, previousY, previousZ + sz,
                            previousX - sx, previousY, previousZ - sz,
                            x - sx, y, z - sz,
                            x + sx, y, z + sz,
                            strand == 0 ? 218 : strand == 1 ? 174 : 133, strand == 0 ? 174 : 132, 255, alpha);
                }
                previousX = x; previousY = y; previousZ = z;
            }
        }
    }

    private static void drawCrystalis(VertexConsumer out, Matrix4f matrix, double cx, double minY,
                                       double maxY, double cz, double radius, double phase) {
        // Four translucent crystal prisms orbit the target, with bright inner edges.
        double height = Math.max(0.8, maxY - minY);
        for (int i = 0; i < 4; i++) {
            double a = phase * 0.32 + i * Math.PI * 0.5;
            double px = cx + Math.cos(a) * radius * 1.18;
            double pz = cz + Math.sin(a) * radius * 1.18;
            double half = 0.12;
            double tipY = minY + height * (0.28 + 0.12 * (i % 2));
            double topY = Math.min(maxY + 0.18, tipY + height * 0.34);
            double bottomY = Math.max(minY - 0.08, tipY - height * 0.34);
            int tint = i % 2 == 0 ? 190 : 125;
            quad(out, matrix, px, topY, pz, px + half, tipY, pz,
                    px, bottomY, pz, px - half, tipY, pz, 177, 220, 255, tint);
            quad(out, matrix, px, topY, pz, px, tipY, pz + half,
                    px, bottomY, pz, px, tipY, pz - half, 215, 187, 255, tint);
            drawTargetSquare(out, matrix, px, tipY, pz, half * 1.25, a, 218, 237, 255, 225);
        }
    }

    private static void drawTargetSquare(VertexConsumer out, Matrix4f matrix,
                                         double cx, double y, double cz, double radius, double angle,
                                         int red, int green, int blue, int alpha) {
        double[][] corners = new double[4][2];
        for (int i = 0; i < 4; i++) {
            double a = angle + Math.PI / 4.0 + i * Math.PI / 2.0;
            corners[i][0] = cx + Math.cos(a) * radius;
            corners[i][1] = cz + Math.sin(a) * radius;
        }
        double half = 0.032;
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i], b = corners[(i + 1) % 4];
            double dx = b[0] - a[0], dz = b[1] - a[1];
            double len = Math.max(0.0001, Math.sqrt(dx * dx + dz * dz));
            double sx = -dz / len * half, sz = dx / len * half;
            quad(out, matrix, a[0] + sx, y, a[1] + sz, a[0] - sx, y, a[1] - sz,
                    b[0] - sx, y, b[1] - sz, b[0] + sx, y, b[1] + sz,
                    red, green, blue, alpha);
        }
    }

    private static void renderBlockHighlight(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!blockHighlightEnabled || client.world == null || client.player == null
                || client.options.hudHidden || !(client.crosshairTarget instanceof BlockHitResult hit)
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;

        var pos = hit.getBlockPos();
        var state = client.world.getBlockState(pos);
        var shape = state.getOutlineShape(client.world, pos);
        if (shape.isEmpty()) return;

        Vec3d camera = context.camera().getPos();
        Box box = shape.getBoundingBox().offset(pos).offset(-camera.x, -camera.y, -camera.z).expand(0.002);
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer glow = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        // A very light violet glass fill makes the selected block readable without
        // hiding its texture; the bright outline remains crisp at every distance.
        quad(glow, matrix, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ,
                box.maxX, box.maxY, box.minZ, box.minX, box.maxY, box.minZ, 164, 112, 255, 34);
        quad(glow, matrix, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ,
                box.minX, box.maxY, box.maxZ, box.maxX, box.maxY, box.maxZ, 164, 112, 255, 34);
        quad(glow, matrix, box.minX, box.minY, box.maxZ, box.minX, box.minY, box.minZ,
                box.minX, box.maxY, box.minZ, box.minX, box.maxY, box.maxZ, 194, 151, 255, 28);
        quad(glow, matrix, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ,
                box.maxX, box.maxY, box.maxZ, box.maxX, box.maxY, box.minZ, 194, 151, 255, 28);
        quad(glow, matrix, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ,
                box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, 211, 177, 255, 38);
        quad(glow, matrix, box.minX, box.minY, box.maxZ, box.maxX, box.minY, box.maxZ,
                box.maxX, box.minY, box.minZ, box.minX, box.minY, box.minZ, 133, 87, 231, 25);
        VertexConsumer lines = context.consumers().getBuffer(RenderLayer.getLines());
        VertexRendering.drawBox(context.matrixStack(), lines, box, 0.82f, 0.58f, 1.0f, 1.0f);
    }

    private static void renderPearls(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!pearlTrailEnabled || PEARL_PATHS.isEmpty() || client.world == null || client.player == null
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();

        for (Map.Entry<Integer, Deque<Vec3d>> trail : PEARL_PATHS.entrySet()) {
            Deque<Vec3d> path = trail.getValue();
            if (path.size() < 2) continue;
            double fade = 1.0 - PEARL_FADE_TICKS.getOrDefault(trail.getKey(), 0) / 8.0;
            Vec3d previous = null;
            int index = 0;
            for (Vec3d worldPoint : path) {
                Vec3d point = worldPoint.subtract(camera);
                if (previous != null) {
                    Vec3d delta = point.subtract(previous);
                    double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                    if (horizontal > 0.0001) {
                        double width = 0.045 * (1.0 - index / 18.0);
                        double sideX = -delta.z / horizontal * width;
                        double sideZ = delta.x / horizontal * width;
                        int alpha = Math.max(0, (int)(210 * (1.0 - index / 18.0) * fade));
                        quad(out, matrix,
                                previous.x + sideX, previous.y, previous.z + sideZ,
                                previous.x - sideX, previous.y, previous.z - sideZ,
                                point.x - sideX, point.y, point.z - sideZ,
                                point.x + sideX, point.y, point.z + sideZ,
                                184, 112, 255, alpha);
                    }
                }
                previous = point;
                index++;
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f matrix,
                             double x0, double y0, double z0, double x1, double y1, double z1,
                             double x2, double y2, double z2, double x3, double y3, double z3,
                             int r, int g, int b, int a) {
        vertex(out, matrix, x0, y0, z0, r, g, b, a);
        vertex(out, matrix, x1, y1, z1, r, g, b, a);
        vertex(out, matrix, x2, y2, z2, r, g, b, a);
        vertex(out, matrix, x3, y3, z3, r, g, b, a);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, double x, double y, double z,
                               int r, int g, int b, int a) {
        out.vertex(matrix, (float) x, (float) y, (float) z).color(r, g, b, a).normal(0, 1, 0);
    }
}
