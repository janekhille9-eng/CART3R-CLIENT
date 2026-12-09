package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Client-only cosmetic trails, movement, damage, circle and jump effects. */
public final class VisualEffectsRenderer {
    public static boolean trailsEnabled = true;
    public static boolean speedEnabled = true;
    public static boolean damageEnabled = true;
    public static boolean circleEnabled = true;
    public static boolean jumpEnabled = true;
    public static boolean landingEnabled = true;
    public static boolean ambientEnabled = true;
    /** 0 stardust, 1 orbit sparks, 2 bubbles, 3 pixel shards. */
    public static int particleStyle = 0;
    private static int ambientTick;
    public static int particleAmount = 55;
    public static int trailLength = 65;
    public static int circleSize = 50;
    public static int animationSpeed = 55;
    public static int effectIntensity = 70;
    public static int jumpBrightness = 85;
    /** 0 = smooth ribbon, 1 = animated pulse, 2 = segmented dash. */
    public static int trailStyle = 0;
    /** 0 triple halo, 1 orbit, 2 shockwave, 3 starburst. */
    public static int jumpStyle = 1; // Soup-style mint portal ring by default

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static Object trackedWorld;
    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final int SEGMENTS = 40;
    private static final int MAX_PARTICLES = 900;

    private VisualEffectsRenderer() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
        WorldRenderEvents.AFTER_ENTITIES.register(VisualEffectsRenderer::render);
    }

    private static void tick(MinecraftClient client) {
        if (trackedWorld != client.world) {
            TRACKS.clear();
            PARTICLES.clear();
            trackedWorld = client.world;
        }
        if (client.world == null) {
            TRACKS.clear();
            PARTICLES.clear();
            return;
        }
        if (ambientEnabled && client.player != null && !client.player.isOnGround() && !client.player.isSpectator()
                && ++ambientTick % 3 == 0 && PARTICLES.size() < MAX_PARTICLES - 4) {
            spawnAmbient(client.player.getPos());
        }
        Set<UUID> activePlayers = new HashSet<>();
        for (PlayerEntity player : client.world.getPlayers()) {
            UUID playerId = player.getUuid();
            activePlayers.add(playerId);
            Track track = TRACKS.computeIfAbsent(playerId, id -> new Track(player));
            Vec3d pos = player.getPos().add(0, 0.04, 0);
            boolean nearby = client.player == null || player.squaredDistanceTo(client.player) <= 48.0 * 48.0;
            if (trailsEnabled && nearby) {
                if (player.getVelocity().horizontalLengthSquared() > 0.00015) {
                    track.positions.addFirst(pos);
                    int max = 4 + trailLength * 2;
                    while (track.positions.size() > max) track.positions.removeLast();
                } else if (!track.positions.isEmpty()) {
                    // Retire the oldest segment each tick so a stopped player leaves
                    // a short, smoothly fading tail instead of a permanent ribbon.
                    track.positions.removeLast();
                }
            } else {
                // Do not retain trail points for distant entities or disabled trails.
                track.positions.clear();
            }

            float health = player.getHealth();
            if (damageEnabled && nearby && health < track.health - 0.01f) {
                spawnBurst(pos.add(0, player.getHeight() * 0.58, 0), 5 + particleAmount / 5, 0.075);
                track.damageTicks = 9;
            }
            track.health = health;

            boolean grounded = player.isOnGround();
            if (nearby && jumpEnabled && track.wasGrounded && !grounded && player.getVelocity().y > 0.08) {
                track.jumpTicks = 22;
                track.jumpOrigin = player.getPos();
                spawnBurst(pos, 3 + particleAmount / 12, 0.035);
            }
            if (nearby && landingEnabled && !track.wasGrounded && grounded) {
                track.landTicks = 12;
                spawnBurst(pos, 5 + particleAmount / 6, 0.055);
            }
            track.wasGrounded = grounded;
            if (track.jumpTicks > 0) track.jumpTicks--;
            if (track.landTicks > 0) track.landTicks--;
            if (track.damageTicks > 0) track.damageTicks--;
        }
        // Drop departed players immediately; otherwise UUID tracks accumulate
        // across dimension changes and long sessions.
        TRACKS.keySet().removeIf(id -> !activePlayers.contains(id));

        Iterator<Particle> iterator = PARTICLES.iterator();
        while (iterator.hasNext()) {
            Particle p = iterator.next();
            p.position = p.position.add(p.velocity);
            p.velocity = p.velocity.multiply(0.91).add(0, -0.0012, 0);
            p.age++;
            if (p.age >= p.life) iterator.remove();
        }
        if (PARTICLES.size() > MAX_PARTICLES) PARTICLES.subList(0, PARTICLES.size() - MAX_PARTICLES).clear();
    }

    private static void spawnAmbient(Vec3d origin) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = 2 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble(Math.PI * 2.0);
            double radius = random.nextDouble(0.35, 1.65);
            Vec3d position = origin.add(Math.cos(angle) * radius,
                    random.nextDouble(0.25, 2.15), Math.sin(angle) * radius);
            Vec3d velocity = new Vec3d(Math.cos(angle) * 0.002, random.nextDouble(0.004, 0.012),
                    Math.sin(angle) * 0.002);
            PARTICLES.add(new Particle(position, velocity, 48 + random.nextInt(32), particleStyle));
        }
    }

    private static void spawnBurst(Vec3d origin, int count, double speed) {
        if (particleAmount <= 0 || effectIntensity <= 0) return;
        int remaining = Math.max(0, MAX_PARTICLES - PARTICLES.size());
        int bounded = Math.max(0, Math.min(16, Math.min(count, remaining)));
        if (bounded == 0) return;
        for (int i = 0; i < bounded; i++) {
            double a = Math.PI * 2.0 * i / bounded;
            double lift = Math.sin(a * 2.0) * 0.22 + ((i % 2 == 0) ? 0.08 : -0.04);
            double radial = speed * (0.78 + 0.16 * Math.cos(a * 3.0));
            Vec3d velocity = new Vec3d(Math.cos(a) * radial, lift * speed, Math.sin(a) * radial);
            PARTICLES.add(new Particle(origin, velocity, 22 + (i % 5), particleStyle));
        }
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || context.matrixStack() == null
                || context.consumers() == null || context.camera() == null || effectIntensity <= 0) return;
        if (!trailsEnabled && !speedEnabled && !damageEnabled && !circleEnabled
                && !jumpEnabled && !landingEnabled && !ambientEnabled && PARTICLES.isEmpty()) return;
        Vec3d camera = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        MatrixStack matrices = context.matrixStack();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        // Drive cosmetic rotations from frame time rather than the 20 TPS world clock.
        double renderSeconds = System.nanoTime() / 1_000_000_000.0;
        // TextRenderer switches the provider's active render layer. Defer text until
        // every vertex for the debug-quad layer has been submitted.
        List<Matrix4f> deferredBrandMatrices = new ArrayList<>();

        for (PlayerEntity player : client.world.getPlayers()) {
            // In first person, keep the local jump ring but suppress effects that
            // would clutter the camera. Third-person and other players keep the full suite.
            boolean firstPersonLocal = player == client.player && client.options.getPerspective().isFirstPerson();
            if (player.isInvisible() || player.isSpectator() || player.squaredDistanceTo(camera) > 48 * 48) continue;
            Track track = TRACKS.get(player.getUuid());
            if (track == null) continue;
            Vec3d renderPos = player.getLerpedPos(tickDelta);
            matrices.push();
            matrices.translate(renderPos.x - camera.x, renderPos.y - camera.y, renderPos.z - camera.z);
            Matrix4f matrix = matrices.peek().getPositionMatrix();
            double phase = renderSeconds * (animationSpeed / 55.0) + player.getId() * 0.53;
            double intensity = effectIntensity / 100.0;

            if (trailsEnabled && !firstPersonLocal) drawTrail(out, matrix, track.positions, renderPos, intensity, trailStyle, phase);
            if (circleEnabled) {
                double radius = 0.42 + circleSize / 100.0 * 0.55;
                // Layered halos give the ground marker depth without filling it as a disc.
                drawRing(out, matrix, radius * 1.18, 0.035 + Math.sin(phase * 1.4) * 0.025, -phase * 0.72,
                        111, 73, 176, (int)(145 * intensity), 2.4);
                drawRing(out, matrix, radius, 0.045 + Math.sin(phase * 1.8) * 0.025, phase,
                        198, 151, 255, (int)(255 * intensity), 2.7);
                drawRing(out, matrix, radius * 0.72, 0.052 + Math.cos(phase * 1.2) * 0.02, -phase * 0.92,
                        235, 211, 255, (int)(190 * intensity), 1.8);
                if (firstPersonLocal) {
                    drawRing(out, matrix, radius * 1.12, 0.085, phase * 1.25,
                            191, 255, 222, (int)(255 * intensity), 3.2);
                    drawRing(out, matrix, radius * 0.86, 0.095, -phase * 1.65,
                            225, 255, 239, (int)(220 * intensity), 1.6);
                }
            }
            double speed = player.getVelocity().horizontalLength();
            if (speedEnabled && !firstPersonLocal && speed > 0.035) {
                double pulse = 0.85 + Math.sin(phase * 2.2) * 0.12;
                int speedAlpha = (int)(155 * Math.min(1.0, speed * 5.0) * intensity);
                drawRing(out, matrix, 0.48 * pulse, 0.20, -phase, 190, 125, 255,
                        speedAlpha, 0.75);
                drawRing(out, matrix, 0.61 * pulse, 0.13, phase * 0.7,
                        130, 91, 220, speedAlpha / 2, 0.55);
                drawSpeedStreaks(out, matrix, phase, speed, intensity);
            }
            if (jumpEnabled && track.jumpTicks > 0) {
                double progress = 1.0 - track.jumpTicks / 22.0;
                // Keep the circle planted at the take-off point while the player rises.
                Vec3d origin = track.jumpOrigin == null ? renderPos : track.jumpOrigin;
                matrices.push();
                matrices.translate(origin.x - renderPos.x, origin.y - renderPos.y + 0.035, origin.z - renderPos.z);
                Matrix4f jumpMatrix = matrices.peek().getPositionMatrix();
                double radius = 0.48 + progress * 0.42;
                double fade = Math.pow(1.0 - progress, 1.35) * intensity * (jumpBrightness / 100.0);
                int alpha = (int)(245 * fade);
                if (jumpStyle == 5) {
                    // HEXAGON: a six-sided energy seal with layered glow and rotating inner geometry.
                    double rotation = phase * 0.22;
                    drawHexRing(out, jumpMatrix, radius * 1.04, 0.008, rotation, 133, 87, 255, (int)(alpha * 0.13), 8.5);
                    drawHexRing(out, jumpMatrix, radius * 1.04, 0.010, rotation, 166, 119, 255, (int)(alpha * 0.34), 4.2);
                    drawHexRing(out, jumpMatrix, radius * 1.04, 0.012, rotation, 218, 194, 255, alpha, 1.8);
                    drawHexRing(out, jumpMatrix, radius * 0.72, 0.016, -rotation * 1.7, 151, 221, 255, (int)(alpha * 0.78), 1.35);
                    for (int corner = 0; corner < 6; corner++) {
                        double angle = rotation + corner * Math.PI / 3.0;
                        double cr = radius * 1.04;
                        float cx = (float)(Math.cos(angle) * cr);
                        float cz = (float)(Math.sin(angle) * cr);
                        double spark = 0.035 + 0.018 * Math.sin(phase * 3.0 + corner);
                        quad(out, jumpMatrix, cx - (float)spark, 0.018f, cz,
                                cx, 0.018f, cz - (float)spark,
                                cx + (float)spark, 0.018f, cz,
                                cx, 0.018f, cz + (float)spark,
                                231, 218, 255, (int)(alpha * 0.9));
                    }
                } else if (jumpStyle == 1) {
                    // SOUP: bright mint-green portal ring, soft multi-pass glow and a crisp core.
                    double pulse = 1.0 + Math.sin(phase * 2.8) * 0.035;
                    drawRing(out, jumpMatrix, radius * pulse, 0.006, phase * 1.15,
                            105, 255, 164, (int)(alpha * 0.12), 9.0);
                    drawRing(out, jumpMatrix, radius * pulse, 0.008, phase * 1.15,
                            125, 255, 177, (int)(alpha * 0.25), 5.2);
                    drawRing(out, jumpMatrix, radius * pulse, 0.010, phase * 1.15,
                            155, 255, 194, (int)(alpha * 0.72), 2.2);
                    drawRing(out, jumpMatrix, radius * 0.91, 0.012, -phase * 0.22,
                            211, 255, 222, (int)(alpha * 0.55), 1.0);
                    drawRing(out, jumpMatrix, radius * 0.78, 0.014, phase * 0.34,
                            112, 244, 157, (int)(alpha * 0.26), 1.1);
                } else if (jumpStyle == 0) {
                    // PORTAL: clean cyan-white luminous ring with a broad atmospheric halo.
                    drawRing(out, jumpMatrix, radius, 0.008, 0,
                            120, 255, 211, (int)(alpha * 0.14), 9.0);
                    drawRing(out, jumpMatrix, radius, 0.010, 0,
                            160, 255, 225, (int)(alpha * 0.42), 4.0);
                    drawRing(out, jumpMatrix, radius, 0.012, 0,
                            222, 255, 246, alpha, 1.8);
                    drawRing(out, jumpMatrix, radius * 0.91, 0.014, phase * 0.16,
                            139, 255, 218, (int)(alpha * 0.55), 1.0);
                } else if (jumpStyle == 2) {
                    drawRing(out, jumpMatrix, radius, 0.01, phase * 1.15, 205, 158, 255, alpha, 3.2);
                    drawRing(out, jumpMatrix, radius * 0.72, 0.02, -phase * 0.6, 130, 88, 225, alpha * 2 / 3, 1.4);
                } else if (jumpStyle == 3) {
                    drawRing(out, jumpMatrix, radius, 0.01, phase * 1.15, 225, 190, 255, alpha, 1.8);
                    for (int ray = 0; ray < 12; ray++) {
                        double angle = phase * 0.45 + ray * Math.PI / 6.0;
                        double r0 = radius * 1.02, r1 = radius * 1.24;
                        float x0 = (float)(Math.cos(angle) * r0), z0 = (float)(Math.sin(angle) * r0);
                        float x1 = (float)(Math.cos(angle) * r1), z1 = (float)(Math.sin(angle) * r1);
                        quad(out, jumpMatrix, x0, 0.015f, z0, x0, 0.045f, z0,
                                x1, 0.045f, z1, x1, 0.015f, z1, 225, 190, 255, alpha * 2 / 3);
                    }
                } else {
                    drawRing(out, jumpMatrix, radius, 0.01, phase * 1.15, 225, 190, 255, alpha, 2.0);
                }
                // Brand text sits in the hollow centre; it counter-rotates against the ring.
                if (alpha > 8) {
                    matrices.push();
                    matrices.translate(-0.31, 0.028, -0.035);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float)(-phase * 1.15)));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
                    matrices.scale(0.0072F, 0.0072F, 0.0072F);
                    deferredBrandMatrices.add(new Matrix4f(matrices.peek().getPositionMatrix()));
                    matrices.pop();
                }
                matrices.pop();
            }
            if (landingEnabled && !firstPersonLocal && track.landTicks > 0) {
                double progress = 1.0 - track.landTicks / 12.0;
                drawRing(out, matrix, 0.35 + progress * 0.95, 0.025, 0,
                        164, 103, 235, (int)(210 * (1.0 - progress) * intensity), 1.0);
            }
            if (damageEnabled && !firstPersonLocal && track.damageTicks > 0) {
                drawRing(out, matrix, 0.43, player.getHeight() * 0.58, phase,
                        255, 105, 190, (int)(120 * track.damageTicks / 9.0 * intensity), 0.55);
            }
            matrices.pop();
        }

        for (Particle p : PARTICLES) {
            if (p.position.squaredDistanceTo(camera) > 48 * 48) continue;
            double fade = 1.0 - p.age / (double) p.life;
            int alpha = (int)(205 * fade * effectIntensity / 100.0);
            float size = 0.014f + 0.018f * (float)fade;
            // Billboard each mote toward the camera so the particles remain round and
            // visually consistent instead of turning into flat world-aligned slashes.
            matrices.push();
            matrices.translate(p.position.x - camera.x, p.position.y - camera.y, p.position.z - camera.z);
            matrices.multiply(context.camera().getRotation());
            Matrix4f particleMatrix = matrices.peek().getPositionMatrix();
            int[][] palette = {{221,193,255},{104,245,190},{115,220,255},{255,177,116}};
            int[] tint = palette[Math.floorMod(p.style, palette.length)];
            if (p.style == 1) {
                quad(out, particleMatrix, -size * 1.7f, 0, 0, 0, size * 1.7f, 0,
                        size * 1.7f, 0, 0, 0, -size * 1.7f, 0, tint[0], tint[1], tint[2], alpha);
            } else if (p.style == 2) {
                quad(out, particleMatrix, -size, -size, 0, size, -size, 0,
                        size, -size * 0.7f, 0, -size, -size * 0.7f, 0, tint[0], tint[1], tint[2], alpha);
                quad(out, particleMatrix, -size, size * 0.7f, 0, size, size * 0.7f, 0,
                        size, size, 0, -size, size, 0, tint[0], tint[1], tint[2], alpha);
                quad(out, particleMatrix, -size, -size * 0.7f, 0, -size * 0.7f, -size * 0.7f, 0,
                        -size * 0.7f, size * 0.7f, 0, -size, size * 0.7f, 0, tint[0], tint[1], tint[2], alpha);
                quad(out, particleMatrix, size * 0.7f, -size * 0.7f, 0, size, -size * 0.7f, 0,
                        size, size * 0.7f, 0, size * 0.7f, size * 0.7f, 0, tint[0], tint[1], tint[2], alpha);
            } else if (p.style == 3) {
                quad(out, particleMatrix, -size, -size, 0, size, -size, 0,
                        size * 0.55f, size, 0, -size * 0.55f, size, 0, tint[0], tint[1], tint[2], alpha);
            } else {
                quad(out, particleMatrix, -size * 1.45f, -size * 0.35f, 0,
                        0, -size * 1.45f, 0, size * 1.45f, size * 0.35f, 0,
                        0, size * 1.45f, 0, 198, 155, 255, alpha / 3);
                quad(out, particleMatrix, -size, -size, 0, size, -size, 0,
                        size, size, 0, -size, size, 0, tint[0], tint[1], tint[2], alpha);
            }
            matrices.pop();
        }

        // Draw text last: TextRenderer may flush/switch the provider's render layer,
        // which would invalidate the previously acquired debug-quad VertexConsumer.
        for (Matrix4f brandMatrix : deferredBrandMatrices) {
            client.textRenderer.draw(Text.literal("CART3R VISUALS"), 0.0F, 0.0F,
                    0xFFFFD6E8, false, brandMatrix, context.consumers(),
                    net.minecraft.client.font.TextRenderer.TextLayerType.NORMAL,
                    0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        }
    }

    private static void drawTrail(VertexConsumer out, Matrix4f m, Deque<Vec3d> points, Vec3d origin,
                                  double intensity, int style, double phase) {
        if (points.size() < 2) return;
        Vec3d previous = null;
        int index = 0;
        int count = points.size();
        for (Vec3d worldPoint : points) {
            Vec3d point = worldPoint.subtract(origin);
            if (previous != null) {
                if (style == 2 && index % 3 == 2) { previous = point; index++; continue; }
                if (style == 3 && index % 5 == 4) { previous = point; index++; continue; }
                Vec3d delta = point.subtract(previous);
                double len = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (len > 0.0001) {
                    double fade = 1.0 - index / (double)count;
                    double pulse = 0.58 + 0.42 * (0.5 + 0.5 * Math.sin(phase * 2.0 - index * 0.42));
                    double width = (0.052 + trailLength / 100.0 * 0.095) * fade;
                    if (style == 1 || style == 3) width *= pulse;
                    if (style == 2) width *= 0.62;
                    if (style == 3) width *= 1.45;
                    double sx = -delta.z / len * width;
                    double sz = delta.x / len * width;
                    int alpha = (int)(190 * fade * intensity * (style == 1 || style == 3 ? pulse : 1.0));
                    int red = style == 2 ? 145 : style == 1 ? 207 : style == 3 ? (int)(125 + 80 * fade) : 180;
                    int green = style == 2 ? 92 : style == 1 ? 157 : style == 3 ? (int)(95 + 130 * (1.0 - fade)) : 115;
                    int blue = 255;
                    // Broad low-alpha underglow plus a sharper colored core:
                    // this gives the ribbon a glass/neon edge without changing its path.
                    double glow = width * 3.6;
                    quad(out,m,(float)(previous.x+(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z+(delta.x/len)*glow),
                            (float)(previous.x-(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z-(delta.x/len)*glow),
                            (float)(point.x-(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z-(delta.x/len)*glow),
                            (float)(point.x+(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z+(delta.x/len)*glow),red,green,blue,Math.max(1, alpha / 3));
                    quad(out,m,(float)(previous.x+sx),(float)previous.y,(float)(previous.z+sz),
                            (float)(previous.x-sx),(float)previous.y,(float)(previous.z-sz),
                            (float)(point.x-sx),(float)point.y,(float)(point.z-sz),
                            (float)(point.x+sx),(float)point.y,(float)(point.z+sz),
                            Math.min(255, red + 22),Math.min(255, green + 22),blue,alpha);
                }
            }
            previous = point;
            index++;
        }
    }

    private static void drawRing(VertexConsumer out, Matrix4f m, double radius, double y, double rotation,
                                 int r, int g, int b, int alpha, double width) {
        if (alpha <= 0) return;
        for (int i=0;i<SEGMENTS;i++) {
            double a0 = Math.PI*2*i/SEGMENTS+rotation;
            double a1 = Math.PI*2*(i+1)/SEGMENTS+rotation;
            double x0=Math.cos(a0)*radius, z0=Math.sin(a0)*radius;
            double x1=Math.cos(a1)*radius, z1=Math.sin(a1)*radius;
            double w=0.026*width;
            quad(out,m,(float)(x0-Math.sin(a0)*w),(float)y,(float)(z0+Math.cos(a0)*w),
                    (float)(x0+Math.sin(a0)*w),(float)y,(float)(z0-Math.cos(a0)*w),
                    (float)(x1+Math.sin(a1)*w),(float)y,(float)(z1-Math.cos(a1)*w),
                    (float)(x1-Math.sin(a1)*w),(float)y,(float)(z1+Math.cos(a1)*w),r,g,b,alpha);
        }
    }

    private static void drawHexRing(VertexConsumer out, Matrix4f m, double radius, double y, double rotation,
                                    int r, int g, int b, int alpha, double width) {
        if (alpha <= 0) return;
        double halfWidth = 0.026 * width;
        for (int side = 0; side < 6; side++) {
            double a0 = rotation + side * Math.PI / 3.0;
            double a1 = rotation + (side + 1) * Math.PI / 3.0;
            double x0 = Math.cos(a0) * radius, z0 = Math.sin(a0) * radius;
            double x1 = Math.cos(a1) * radius, z1 = Math.sin(a1) * radius;
            double dx = x1 - x0, dz = z1 - z0;
            double len = Math.sqrt(dx * dx + dz * dz);
            double ox = -dz / len * halfWidth, oz = dx / len * halfWidth;
            quad(out, m,
                    (float)(x0 + ox), (float)y, (float)(z0 + oz),
                    (float)(x0 - ox), (float)y, (float)(z0 - oz),
                    (float)(x1 - ox), (float)y, (float)(z1 - oz),
                    (float)(x1 + ox), (float)y, (float)(z1 + oz),
                    r, g, b, alpha);
        }
    }

    private static void drawSpeedStreaks(VertexConsumer out, Matrix4f m, double phase, double speed, double intensity) {
        for (int i=0;i<8;i++) {
            double a=phase+i*Math.PI/4;
            double inner=0.55, outer=inner+Math.min(0.55,speed*3.0);
            float x0=(float)(Math.cos(a)*inner), z0=(float)(Math.sin(a)*inner);
            float x1=(float)(Math.cos(a)*outer), z1=(float)(Math.sin(a)*outer);
            quad(out,m,x0,0.12f,z0,x0,0.145f,z0,x1,0.145f,z1,x1,0.12f,z1,
                    195,145,255,(int)(130*intensity));
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m,
                             float x0,float y0,float z0,float x1,float y1,float z1,
                             float x2,float y2,float z2,float x3,float y3,float z3,
                             int r,int g,int b,int a) {
        if (a <= 0) return;
        vertex(out,m,x0,y0,z0,r,g,b,a); vertex(out,m,x1,y1,z1,r,g,b,a);
        vertex(out,m,x2,y2,z2,r,g,b,a); vertex(out,m,x3,y3,z3,r,g,b,a);
    }
    private static void vertex(VertexConsumer out, Matrix4f m,float x,float y,float z,int r,int g,int b,int a) {
        out.vertex(m,x,y,z).color(r,g,b,a).normal(0,1,0);
    }

    public static String getTrailStyleName() {
        return switch (trailStyle) { case 1 -> "PULSE"; case 2 -> "DASH"; case 3 -> "AURORA"; default -> "RIBBON"; };
    }

    public static void nextTrailStyle() { trailStyle = (trailStyle + 1) % 4; }
    public static void nextParticleStyle() { particleStyle = (particleStyle + 1) % 4; }
    public static String getParticleStyleName() { return switch (particleStyle) { case 1 -> "ORBIT"; case 2 -> "BUBBLES"; case 3 -> "PIXEL"; default -> "STARDUST"; }; }
    public static void nextJumpStyle() { jumpStyle = (jumpStyle + 1) % 6; }
    public static void nextJumpBrightness() { jumpBrightness = jumpBrightness >= 100 ? 10 : jumpBrightness + 15; }
    public static String getJumpStyleName() { return switch (jumpStyle) {
        case 0 -> "PORTAL"; case 1 -> "SOUP"; case 2 -> "TRIPLE HALO";
        case 3 -> "SHOCKWAVE"; case 4 -> "STARBURST"; default -> "HEXAGON";
    }; }

    private static final class Track {
        final Deque<Vec3d> positions = new ArrayDeque<>();
        float health;
        boolean wasGrounded;
        int jumpTicks, landTicks, damageTicks;
        Vec3d jumpOrigin;
        Track(PlayerEntity player) { health=player.getHealth(); wasGrounded=player.isOnGround(); }
    }
    private static final class Particle {
        Vec3d position, velocity;
        final int life;
        int age;
        final int style;
        Particle(Vec3d position, Vec3d velocity, int life, int style) {
            this.position=position; this.velocity=velocity; this.life=life; this.style=style;
        }
    }
}
