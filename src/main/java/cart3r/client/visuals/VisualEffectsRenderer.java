package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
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

/** Client-only cosmetic trails, movement, damage, circle and jump effects. */
public final class VisualEffectsRenderer {
    public static boolean trailsEnabled = true;
    public static boolean speedEnabled = true;
    public static boolean damageEnabled = true;
    public static boolean circleEnabled = true;
    /** Soft rose mist around nearby players, inspired by premium PvP visual packs. */
    public static boolean pinkMistEnabled = true;
    public static boolean jumpEnabled = true;
    public static boolean landingEnabled = true;
    public static int particleAmount = 55;
    public static int trailLength = 65;
    public static int circleSize = 50;
    public static int animationSpeed = 55;
    public static int effectIntensity = 70;
    /** 0 = smooth ribbon, 1 = animated pulse, 2 = segmented dash. */
    public static int trailStyle = 0;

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
                track.jumpTicks = 12;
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
            p.velocity = p.velocity.multiply(0.94).add(0, -0.002, 0);
            p.age++;
            if (p.age >= p.life) iterator.remove();
        }
        if (PARTICLES.size() > MAX_PARTICLES) PARTICLES.subList(0, PARTICLES.size() - MAX_PARTICLES).clear();
    }

    private static void spawnBurst(Vec3d origin, int count, double speed) {
        if (particleAmount <= 0 || effectIntensity <= 0) return;
        int remaining = Math.max(0, MAX_PARTICLES - PARTICLES.size());
        int bounded = Math.max(0, Math.min(24, Math.min(count, remaining)));
        if (bounded == 0) return;
        for (int i = 0; i < bounded; i++) {
            double a = Math.PI * 2 * i / bounded;
            double y = ((i % 5) - 2) * 0.45;
            Vec3d velocity = new Vec3d(Math.cos(a) * speed, y * speed, Math.sin(a) * speed);
            PARTICLES.add(new Particle(origin, velocity, 18 + (i % 9)));
        }
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || context.matrixStack() == null
                || context.consumers() == null || context.camera() == null || effectIntensity <= 0) return;
        if (!trailsEnabled && !speedEnabled && !damageEnabled && !circleEnabled
                && !jumpEnabled && !landingEnabled && !pinkMistEnabled && PARTICLES.isEmpty()) return;
        Vec3d camera = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        MatrixStack matrices = context.matrixStack();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        // Drive cosmetic rotations from frame time rather than the 20 TPS world clock.
        double renderSeconds = System.nanoTime() / 1_000_000_000.0;

        if (pinkMistEnabled) {
            matrices.push();
            // The rose cloud is anchored to the camera, not an entity, so it fills
            // the visible play area even when no players are nearby.
            drawPinkMist(out, matrices.peek().getPositionMatrix(), renderSeconds * (animationSpeed / 55.0), effectIntensity / 100.0);
            // Face the camera: XZ-oriented paper was almost edge-on and looked like
            // random particles. These are clear, readable little banknotes.
            drawFloatingBills(out, matrices.peek().getPositionMatrix(), renderSeconds, effectIntensity / 100.0);
            matrices.push();
            Vec3d gardenAnchor = client.player.getLerpedPos(tickDelta);
            matrices.translate(gardenAnchor.x - camera.x, gardenAnchor.y - camera.y, gardenAnchor.z - camera.z);
            drawSakuraGarden(out, matrices.peek().getPositionMatrix(), renderSeconds, effectIntensity / 100.0);
            matrices.pop();
            matrices.pop();
        }

        for (PlayerEntity player : client.world.getPlayers()) {
            if (player.isInvisible() || player.isSpectator() || player.squaredDistanceTo(camera) > 48 * 48) continue;
            Track track = TRACKS.get(player.getUuid());
            if (track == null) continue;
            Vec3d renderPos = player.getLerpedPos(tickDelta);
            matrices.push();
            matrices.translate(renderPos.x - camera.x, renderPos.y - camera.y, renderPos.z - camera.z);
            Matrix4f matrix = matrices.peek().getPositionMatrix();
            double phase = renderSeconds * (animationSpeed / 55.0) + player.getId() * 0.53;
            double intensity = effectIntensity / 100.0;

            if (trailsEnabled) drawTrail(out, matrix, track.positions, renderPos, intensity, trailStyle, phase);
            if (circleEnabled) {
                double radius = 0.42 + circleSize / 100.0 * 0.55;
                // Layered halos give the ground marker depth without filling it as a disc.
                double ringHeight = player == client.player ? (client.options.getPerspective().isFirstPerson() ? 1.12 : 0.15) : 0.042;
                drawRing(out, matrix, radius * 1.10, ringHeight, -phase * 0.55,
                        174, 91, 126, (int)(78 * intensity), 1.35);
                drawRing(out, matrix, radius, ringHeight + 0.008, phase,
                        255, 139, 184, (int)(225 * intensity), 1.25);
                drawRing(out, matrix, radius * 0.72, ringHeight + 0.014, -phase * 0.72,
                        255, 218, 232, (int)(112 * intensity), 0.85);
                drawOrbitingGlints(out, matrix, phase, radius * 0.88, intensity);
                if (player == client.player) drawCircleLogo(out, matrix, phase, ringHeight + 0.018, intensity);
            }
            double speed = player.getVelocity().horizontalLength();
            if (speedEnabled && speed > 0.035) {
                double pulse = 0.85 + Math.sin(phase * 2.2) * 0.12;
                int speedAlpha = (int)(155 * Math.min(1.0, speed * 5.0) * intensity);
                drawRing(out, matrix, 0.48 * pulse, 0.20, -phase, 255, 142, 190,
                        speedAlpha, 0.75);
                drawRing(out, matrix, 0.61 * pulse, 0.13, phase * 0.7,
                        213, 105, 157, speedAlpha / 2, 0.55);
                drawSpeedStreaks(out, matrix, phase, speed, intensity);
            }
            if (jumpEnabled && track.jumpTicks > 0) {
                double progress = 1.0 - track.jumpTicks / 12.0;
                double expansion = 0.28 + progress * 1.15;
                int alpha = (int)(235 * (1.0 - progress) * intensity);
                double jumpRingHeight = player == client.player ? (client.options.getPerspective().isFirstPerson() ? 1.18 : 0.17) : 0.12;
                drawRing(out, matrix, expansion, jumpRingHeight, phase * 0.7,
                        255, 164, 202, alpha, 1.7);
                drawRing(out, matrix, expansion * 0.72, jumpRingHeight + 0.025, -phase * 0.9,
                        224, 112, 165, alpha * 3 / 4, 1.0);
                drawRing(out, matrix, expansion * 0.48, jumpRingHeight + 0.05, phase * 1.25,
                        255, 231, 241, alpha / 2, 0.7);
                for (int ray = 0; ray < 8; ray++) {
                    double angle = phase + ray * Math.PI / 4.0;
                    double radius = 0.35 + progress * 0.65;
                    float x0 = (float)(Math.cos(angle) * radius);
                    float z0 = (float)(Math.sin(angle) * radius);
                    float x1 = (float)(Math.cos(angle) * (radius + 0.22));
                    float z1 = (float)(Math.sin(angle) * (radius + 0.22));
                    quad(out, matrix, x0, 0.04f, z0, x0, 0.075f, z0, x1, 0.075f, z1, x1, 0.04f, z1,
                            255, 207, 226, alpha * 2 / 3);
                }
            }
            if (landingEnabled && track.landTicks > 0) {
                double progress = 1.0 - track.landTicks / 12.0;
                drawRing(out, matrix, 0.35 + progress * 0.95, 0.025, 0,
                        255, 164, 202, (int)(210 * (1.0 - progress) * intensity), 1.0);
            }
            if (damageEnabled && track.damageTicks > 0) {
                drawRing(out, matrix, 0.43, player.getHeight() * 0.58, phase,
                        255, 116, 164, (int)(120 * track.damageTicks / 9.0 * intensity), 0.55);
            }
            matrices.pop();
        }

        for (Particle p : PARTICLES) {
            if (p.position.squaredDistanceTo(camera) > 48 * 48) continue;
            float x = (float)(p.position.x - camera.x);
            float y = (float)(p.position.y - camera.y);
            float z = (float)(p.position.z - camera.z);
            int alpha = (int)(230 * (1.0 - p.age / (double)p.life) * effectIntensity / 100.0);
            float size = 0.018f + 0.018f * (1.0f - p.age / (float)p.life);
            quad(out, context.matrixStack().peek().getPositionMatrix(), x-size,y-size,z, x+size,y-size,z,
                    x+size,y+size,z, x-size,y+size,z, 255,190,218,alpha);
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
                    double width = (0.052 + trailLength / 100.0 * 0.060) * fade;
                    if (style == 1 || style == 3) width *= pulse;
                    if (style == 2) width *= 0.62;
                    if (style == 3) width *= 1.45;
                    double sx = -delta.z / len * width;
                    double sz = delta.x / len * width;
                    int alpha = (int)(215 * fade * intensity * (style == 1 || style == 3 ? pulse : 1.0));
                    int red = style == 2 ? 185 : style == 1 ? 235 : style == 3 ? (int)(205 + 45 * fade) : 255;
                    int green = style == 2 ? 105 : style == 1 ? 125 : style == 3 ? (int)(105 + 85 * (1.0 - fade)) : 145;
                    int blue = style == 2 ? 205 : style == 3 ? 220 : 190;
                    // Broad low-alpha underglow plus a sharper colored core:
                    // this gives the ribbon a glass/neon edge without changing its path.
                    double glow = width * 3.4;
                    quad(out,m,(float)(previous.x+(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z+(delta.x/len)*glow),
                            (float)(previous.x-(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z-(delta.x/len)*glow),
                            (float)(point.x-(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z-(delta.x/len)*glow),
                            (float)(point.x+(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z+(delta.x/len)*glow),red,green,blue,Math.max(1, alpha / 4));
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
            double w=0.012*width;
            quad(out,m,(float)(x0-Math.sin(a0)*w),(float)y,(float)(z0+Math.cos(a0)*w),
                    (float)(x0+Math.sin(a0)*w),(float)y,(float)(z0-Math.cos(a0)*w),
                    (float)(x1+Math.sin(a1)*w),(float)y,(float)(z1-Math.cos(a1)*w),
                    (float)(x1-Math.sin(a1)*w),(float)y,(float)(z1+Math.cos(a1)*w),r,g,b,alpha);
        }
    }

    /** A compact pixel logo rotates inside the player's circular halo. */
    private static void drawCircleLogo(VertexConsumer out, Matrix4f m, double phase, double y, double intensity) {
        String label = "CART3R CLIENT";
        double scale = 0.0155;
        double total = label.length() * 4.0 * scale;
        double rotation = -phase * 0.48;
        double c = Math.cos(rotation), sn = Math.sin(rotation);
        for (int i=0;i<label.length();i++) {
            String[] glyph = logoGlyph(label.charAt(i));
            for (int row=0;row<5;row++) for (int col=0;col<3;col++) {
                if (glyph[row].charAt(col) != '1') continue;
                double lx = (i*4.0+col)*scale-total/2.0+scale/2.0;
                double lz = (row-2.0)*scale;
                double x = lx*c-lz*sn, z = lx*sn+lz*c;
                drawLogoPixel(out,m,x,z,y,scale*0.39,c,sn,
                        (i+row)%4==0?255:255,(i+row)%4==0?239:177,(i+row)%4==0?248:211,
                        (int)(235*intensity));
            }
        }
    }

    private static String[] logoGlyph(char ch) {
        return switch(ch) {
            case 'C' -> new String[]{"111","100","100","100","111"};
            case 'A' -> new String[]{"010","101","111","101","101"};
            case 'R' -> new String[]{"110","101","110","101","101"};
            case 'T' -> new String[]{"111","010","010","010","010"};
            case '3' -> new String[]{"110","001","011","001","110"};
            case 'L' -> new String[]{"100","100","100","100","111"};
            case 'I' -> new String[]{"111","010","010","010","111"};
            case 'E' -> new String[]{"111","100","110","100","111"};
            case 'N' -> new String[]{"101","111","111","111","101"};
            default -> new String[]{"000","000","000","000","000"};
        };
    }

    private static void drawLogoPixel(VertexConsumer out, Matrix4f m,double x,double z,double y,
                                      double half,double c,double sn,int red,int green,int blue,int alpha) {
        double[][] corners={{-half,-half},{half,-half},{half,half},{-half,half}};
        float[] px=new float[4], pz=new float[4];
        for(int i=0;i<4;i++){
            px[i]=(float)(x+corners[i][0]*c-corners[i][1]*sn);
            pz[i]=(float)(z+corners[i][0]*sn+corners[i][1]*c);
        }
        quad(out,m,px[0],(float)y,pz[0],px[1],(float)y,pz[1],
                px[2],(float)y,pz[2],px[3],(float)y,pz[3],red,green,blue,alpha);
    }

    /** Small rose-white orbiting glints make the ground aura feel crystalline. */
    private static void drawOrbitingGlints(VertexConsumer out, Matrix4f m, double phase, double radius, double intensity) {
        for (int i = 0; i < 4; i++) {
            double angle = phase * 0.72 + i * Math.PI * 0.5;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            double y = 0.075 + Math.sin(phase * 1.4 + i * 1.7) * 0.025;
            int alpha = (int)((105 + 65 * (0.5 + 0.5 * Math.sin(phase * 2.0 + i))) * intensity);
            float cx = (float)x, cy = (float)y, cz = (float)z;
            float size = 0.025f;
            quad(out, m, cx-size,cy,cz, cx+size,cy,cz, cx+size*0.25f,cy+size*1.7f,cz, cx-size*0.25f,cy+size*1.7f,cz,
                    255,235,244,alpha);
            quad(out, m, cx,cy,cz-size, cx,cy,cz+size, cx,cy+size*1.7f,cz+size*0.25f, cx,cy+size*1.7f,cz-size*0.25f,
                    255,166,202,alpha);
        }
    }

    /**
     * Low-opacity cylindrical wisps form a soft, drifting rose fog.
     * The uneven radius and layered alpha keep it cloud-like rather than a hard ring.
     */
    private static void drawPinkMist(VertexConsumer out, Matrix4f m, double phase, double intensity) {
        final int segments = 48;
        for (int layer = 0; layer < 3; layer++) {
            double baseRadius = 5.2 + layer * 2.15;
            double centerY = -0.5 + layer * 2.05;
            double drift = phase * (layer % 2 == 0 ? 0.22 : -0.17) + layer * 1.9;
            for (int i = 0; i < segments; i++) {
                double a0 = Math.PI * 2.0 * i / segments;
                double a1 = Math.PI * 2.0 * (i + 1) / segments;
                double wave0 = Math.sin(a0 * 3.0 + drift) * 0.62
                        + Math.sin(a0 * 7.0 - drift * 0.7) * 0.24;
                double wave1 = Math.sin(a1 * 3.0 + drift) * 0.62
                        + Math.sin(a1 * 7.0 - drift * 0.7) * 0.24;
                double r0 = baseRadius + wave0;
                double r1 = baseRadius + wave1;
                double inner = 0.72 + 0.18 * Math.sin(drift + i * 0.31);
                float x00 = (float)(Math.cos(a0) * (r0 - inner));
                float z00 = (float)(Math.sin(a0) * (r0 - inner));
                float x01 = (float)(Math.cos(a0) * (r0 + inner));
                float z01 = (float)(Math.sin(a0) * (r0 + inner));
                float x10 = (float)(Math.cos(a1) * (r1 + inner));
                float z10 = (float)(Math.sin(a1) * (r1 + inner));
                float x11 = (float)(Math.cos(a1) * (r1 - inner));
                float z11 = (float)(Math.sin(a1) * (r1 - inner));
                double bob = Math.sin(phase * 0.65 + layer * 1.6) * 0.34;
                float low = (float)(centerY - 0.95 + bob);
                float high = (float)(centerY + 0.95 + bob
                        + Math.sin(a0 * 2.0 + drift) * 0.28);
                int alpha = (int)((layer == 1 ? 30 : 23)
                        * intensity * (0.72 + 0.28 * (0.5 + 0.5 * Math.sin(a0 * 4.0 + drift))));
                int red = layer == 1 ? 255 : 247;
                int green = layer == 1 ? 151 : 181;
                int blue = layer == 1 ? 198 : 218;
                quad(out, m, x00,low,z00, x01,low,z01, x10,high,z10, x11,high,z11,
                        red,green,blue,alpha);
            }
        }
    }

    /** Camera-facing rose banknotes, with a clear paper border and central seal. */
    private static void drawFloatingBills(VertexConsumer out, Matrix4f m, double time, double intensity) {
        for (int i = 0; i < 22; i++) {
            double seed = i * 2.399963229728653;
            double phase = time * (0.20 + (i % 5) * 0.045) + seed;
            double x = Math.sin(seed + time * 0.075) * (1.1 + (i % 5) * 0.56);
            double y = Math.cos(seed * 0.7 + time * 0.11) * (1.0 + (i % 4) * 0.52);
            double z = -3.2 - (i % 7) * 0.92;
            double w = 0.20 + (i % 3) * 0.045;
            double h = w * 0.56;
            double angle = Math.sin(phase) * 0.32;
            double c = Math.cos(angle), sn = Math.sin(angle);
            float ax=(float)(c*w), ay=(float)(sn*w);
            float bx=(float)(-sn*h), by=(float)(c*h);
            int alpha=(int)(220*intensity);
            // Main note face (billboard plane parallel to the screen).
            quad(out,m,(float)x-ax-bx,(float)y-ay-by,(float)z,
                    (float)x+ax-bx,(float)y+ay-by,(float)z,
                    (float)x+ax+bx,(float)y+ay+by,(float)z,
                    (float)x-ax+bx,(float)y-ay+by,(float)z,255,190,218,alpha);
            // Bright inset border and a small medallion make the paper read as money.
            double inset=0.78;
            quad(out,m,(float)(x-ax*inset-bx*inset),(float)(y-ay*inset-by*inset),(float)(z-0.006),
                    (float)(x+ax*inset-bx*inset),(float)(y+ay*inset-by*inset),(float)(z-0.006),
                    (float)(x+ax*inset+bx*inset),(float)(y+ay*inset+by*inset),(float)(z-0.006),
                    (float)(x-ax*inset+bx*inset),(float)(y-ay*inset+by*inset),(float)(z-0.006),
                    255,239,247,(int)(190*intensity));
            float seal=(float)(w*0.22);
            quad(out,m,(float)x-seal,(float)y-seal,(float)(z-0.012),
                    (float)x+seal,(float)y-seal,(float)(z-0.012),
                    (float)x+seal,(float)y+seal,(float)(z-0.012),
                    (float)x-seal,(float)y+seal,(float)(z-0.012),
                    255,120,174,(int)(230*intensity));
            // Fine central stripe, like the printed detail on a banknote.
            quad(out,m,(float)(x-seal*0.18),(float)(y-seal*1.5),(float)(z-0.018),
                    (float)(x+seal*0.18),(float)(y-seal*1.5),(float)(z-0.018),
                    (float)(x+seal*0.18),(float)(y+seal*1.5),(float)(z-0.018),
                    (float)(x-seal*0.18),(float)(y+seal*1.5),(float)(z-0.018),
                    255,247,250,(int)(220*intensity));
        }
    }

    /** Stylized sakura silhouettes and falling five-petal blossoms in the world view. */
    private static void drawSakuraGarden(VertexConsumer out, Matrix4f m, double time, double intensity) {
        for (int tree=0; tree<3; tree++) {
            double tx=(tree-1)*6.8 + Math.sin(time*0.12+tree)*0.35;
            double tz=-10.0-(tree%2)*3.2;
            double base=-1.9+(tree%2)*0.25;
            double height=5.8+(tree%2)*0.9;
            float trunkW=0.105f;
            // Tapered trunk and main fork.
            quad(out,m,(float)(tx-trunkW), (float)base, (float)tz,
                    (float)(tx+trunkW), (float)base, (float)tz,
                    (float)(tx+0.045), (float)(base+height), (float)tz,
                    (float)(tx-0.045), (float)(base+height), (float)tz,
                    112,76,88,(int)(225*intensity));
            for(int branch=0;branch<5;branch++){
                double rootY=base+height*(0.38+branch*0.105);
                double dir=branch%2==0?1:-1;
                double reach=1.05+(branch%3)*0.32;
                double endX=tx+dir*reach;
                double endY=rootY+0.75+(branch%2)*0.25;
                quad(out,m,(float)(tx-0.045),(float)rootY,(float)(tz-0.01),
                        (float)(tx+0.045),(float)rootY,(float)(tz-0.01),
                        (float)(endX+0.025),(float)endY,(float)(tz-0.01),
                        (float)(endX-0.025),(float)endY,(float)(tz-0.01),
                        135,91,105,(int)(210*intensity));
            }
            // Large, overlapping blossom canopies, intentionally much leafier.
            for(int cluster=0;cluster<13;cluster++){
                double a=cluster*Math.PI*2/13.0 + tree*0.4;
                double cx=tx+Math.cos(a)*(1.05+(cluster%3)*0.18);
                double cy=base+height*(0.72+(cluster%4)*0.055)+Math.sin(a)*0.82;
                double size=0.52+(cluster%3)*0.12;
                drawBlossomCluster(out,m,cx,cy,tz-0.025,size,time,tree*17+cluster,intensity);
            }
        }
        // Petals float toward the ground in front of the grove.
        for(int i=0;i<34;i++){
            double phase=time*(0.18+(i%6)*0.025)+i*2.17;
            double x=Math.sin(phase*0.7+i)* (2.0+(i%7)*0.72);
            double y=2.8-Math.floorMod((int)(time*3.0+i*19),95)*0.075;
            double z=-5.0-(i%9)*0.9;
            double size=0.045+(i%3)*0.012;
            float sx=(float)(Math.cos(phase)*size), sy=(float)(Math.sin(phase)*size*0.55);
            quad(out,m,(float)x-sx,(float)y-sy,(float)z,(float)x+sx,(float)y+sy,(float)z,
                    (float)x+sy,(float)y+sx,(float)z,(float)x-sy,(float)y-sx,(float)z,
                    255,174,207,(int)(190*intensity));
        }
    }

    private static void drawBlossomCluster(VertexConsumer out, Matrix4f m,double x,double y,double z,
                                             double size,double time,int seed,double intensity) {
        double sway=Math.sin(time*0.55+seed)*0.08;
        double[][] offsets={{0,0},{-0.65,0.18},{0.62,0.12},{-0.28,0.58},{0.35,0.62}};
        for(int k=0;k<offsets.length;k++){
            double cx=x+offsets[k][0]*size+sway, cy=y+offsets[k][1]*size;
            double r=size*(0.48+(k%2)*0.08);
            int alpha=(int)((k%2==0?205:175)*intensity);
            quad(out,m,(float)(cx-r),(float)(cy-r*0.35),(float)z,
                    (float)(cx+r),(float)(cy-r*0.35),(float)z,
                    (float)(cx+r*0.35),(float)(cy+r*0.55),(float)z,
                    (float)(cx-r*0.35),(float)(cy+r*0.55),(float)z,
                    k%3==0?255:246,k%3==0?190:151,k%3==0?218:190,alpha);
            quad(out,m,(float)(cx-r*0.35),(float)(cy-r),(float)z,
                    (float)(cx+r*0.35),(float)(cy-r),(float)z,
                    (float)(cx+r*0.55),(float)(cy+r*0.35),(float)z,
                    (float)(cx-r*0.55),(float)(cy+r*0.35),(float)z,
                    255,205,224,alpha);
            float dot=(float)(r*0.16);
            quad(out,m,(float)cx-dot,(float)cy-dot,(float)(z-0.008),
                    (float)cx+dot,(float)cy-dot,(float)(z-0.008),
                    (float)cx+dot,(float)cy+dot,(float)(z-0.008),
                    (float)cx-dot,(float)cy+dot,(float)(z-0.008),
                    255,247,215,alpha);
        }
    }

    private static void drawSpeedStreaks(VertexConsumer out, Matrix4f m, double phase, double speed, double intensity) {
        for (int i=0;i<8;i++) {
            double a=phase+i*Math.PI/4;
            double inner=0.55, outer=inner+Math.min(0.55,speed*3.0);
            float x0=(float)(Math.cos(a)*inner), z0=(float)(Math.sin(a)*inner);
            float x1=(float)(Math.cos(a)*outer), z1=(float)(Math.sin(a)*outer);
            quad(out,m,x0,0.12f,z0,x0,0.145f,z0,x1,0.145f,z1,x1,0.12f,z1,
                    255,175,210,(int)(130*intensity));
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

    private static final class Track {
        final Deque<Vec3d> positions = new ArrayDeque<>();
        float health;
        boolean wasGrounded;
        int jumpTicks, landTicks, damageTicks;
        Track(PlayerEntity player) { health=player.getHealth(); wasGrounded=player.isOnGround(); }
    }
    private static final class Particle {
        Vec3d position, velocity;
        final int life;
        int age;
        Particle(Vec3d position, Vec3d velocity, int life) { this.position=position; this.velocity=velocity; this.life=life; }
    }
}
