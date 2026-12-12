package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Subtle client-side rose mist, drifting motes and thin light ribbons. */
public final class PinkSkyEffects {
    public static boolean enabled = true;
    public static int intensity = 58;
    public static boolean volumetricFog = true, godRays = true, nebulaParticles = true, liquidFog = true, pinkBloom = true;
    public static int quality = 1;
    private PinkSkyEffects() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(PinkSkyEffects::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || intensity <= 0 || client.player == null || client.world == null
                || context.matrixStack() == null || context.consumers() == null || context.camera() == null) return;
        Vec3d camera = context.camera().getPos();
        double time = System.nanoTime() / 1_000_000_000.0;
        float strength = intensity / 100.0f;
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();

        // Sparse, low-alpha horizontal mist ribbons drift around the camera,
        // never forming an opaque screen/world overlay.
        for (int i = 0; i < 5; i++) {
            double phase = time * (0.10 + i * 0.018) + i * 1.7;
            double y = camera.y - 1.8 + i * 0.92 + Math.sin(phase) * 0.22;
            double z = camera.z + Math.sin(phase * 0.7) * 5.0;
            double x = camera.x + Math.cos(phase * 0.55) * 5.0;
            double half = 5.5 + (i % 3) * 1.8;
            int alpha = (int)((5 + i % 3 * 2) * strength);
            quad(out, matrix, x-half-camera.x,y-camera.y,z-0.42-camera.z,
                    x+half-camera.x,y-camera.y,z-0.42-camera.z,
                    x+half-camera.x,y+0.12-camera.y,z+0.42-camera.z,
                    x-half-camera.x,y+0.12-camera.y,z+0.42-camera.z,255,92,166,alpha);
        }


        // 3D rose-mist volume: particles occupy a depth-spanning cloud around
        // the camera instead of a handful of flat screen-facing fog strips.
        if (volumetricFog) {
            int volumeParticles = quality == 0 ? 36 : quality == 1 ? 72 : 120;
            for (int i = 0; i < volumeParticles; i++) {
                double seed = i * 2.399963229728653;
                double orbit = 2.2 + (i % 11) * 0.72;
                double drift = time * (0.035 + (i % 5) * 0.009);
                double px = Math.cos(seed + drift) * orbit;
                double pz = Math.sin(seed * 0.73 + drift * 0.8) * (2.5 + (i % 9) * 0.68);
                double py = -2.4 + (i % 13) * 0.39 + Math.sin(seed + drift * 1.4) * 0.48;
                double size = 0.22 + (i % 4) * 0.075;
                int alpha = (int)((5 + (i % 4) * 2) * strength);
                // Several depth-separated, low-opacity sprites form a soft 3D
                // density field while retaining ordinary world depth testing.
                quad(out,matrix,px-size-camera.x,py-size-camera.y,pz-camera.z,
                        px+size-camera.x,py-size-camera.y,pz-camera.z,
                        px+size-camera.x,py+size-camera.y,pz-camera.z,
                        px-size-camera.x,py+size-camera.y,pz-camera.z,255,104,181,alpha);
                quad(out,matrix,px-camera.x,py-size-camera.y,pz-size-camera.z,
                        px-camera.x,py-size-camera.y,pz+size-camera.z,
                        px-camera.x,py+size-camera.y,pz+size-camera.z,
                        px-camera.x,py+size-camera.y,pz-size-camera.z,255,133,197,alpha / 2);
            }
        }

        // Supplemental drifting ribbons keep the cloud's outer edge gently visible.
        int layers = quality == 0 ? 2 : quality == 1 ? 4 : 7;
        if (volumetricFog) for (int i=0;i<layers;i++) {
            double p=time*0.09+i*1.37, x=Math.cos(p)* (4+i), z=Math.sin(p*0.8)*(5+i), y=-2+i*0.7+Math.sin(p)*0.25, w=6+i*0.5;
            quad(out,matrix,x-w-camera.x,y-camera.y,z-0.6-camera.z,x+w-camera.x,y-camera.y,z-0.6-camera.z,x+w-camera.x,y+0.16-camera.y,z+0.6-camera.z,x-w-camera.x,y+0.16-camera.y,z+0.6-camera.z,255,100,182,(int)(9*strength));
        }
        if (liquidFog) for (int i=0;i<(quality==2?7:quality==1?4:2);i++) {
            double p=time*0.2+i*2.4,x=Math.cos(p)*(3+i*0.7),z=Math.sin(p*0.8)*(4+i*0.6),y=-1+i*0.45+Math.sin(p*1.7)*0.2,w=3+i%3;
            quad(out,matrix,x-w-camera.x,y-camera.y,z-camera.z,x-camera.x,y+0.1-camera.y,z+0.12-camera.z,x+w-camera.x,y+0.04-camera.y,z+0.24-camera.z,x+w*0.7-camera.x,y-0.1-camera.y,z-0.1-camera.z,255,137,202,(int)(15*strength));
        }
        if (godRays) for (int i=0;i<(quality==2?7:quality==1?4:2);i++) {
            double p=time*0.11+i*1.7,x=Math.cos(p)*(4+i*0.6),z=Math.sin(p*0.7)*(5+i*0.5),w=0.13,h=4+i%3;
            quad(out,matrix,x-w-camera.x,camera.y-h-camera.y,z-camera.z,x+w-camera.x,camera.y-h-camera.y,z-camera.z,x+w*0.4-camera.x,camera.y+h-camera.y,z+0.18-camera.z,x-w*0.4-camera.x,camera.y+h-camera.y,z+0.18-camera.z,255,224,242,(int)(9*strength));
        }
        if (pinkBloom) for (int i=0;i<(quality==2?10:quality==1?6:3);i++) {
            double p=time*0.3+i*2.1,x=Math.cos(p)*(3+i%3),z=Math.sin(p)*(3+i%4),y=-0.5+(i%5)*0.55,w=0.03;
            quad(out,matrix,x-w-camera.x,y-w-camera.y,z-camera.z,x+w-camera.x,y-w-camera.y,z-camera.z,x+w-camera.x,y+w-camera.y,z-camera.z,x-w-camera.x,y+w-camera.y,z-camera.z,255,239,250,(int)(48*strength));
        }

        // Floating motes and fine streaks are spatially sparse and remain
        // translucent so silhouettes and nameplates stay readable.
        if (nebulaParticles) for (int i = 0; i < (quality == 2 ? 34 : quality == 1 ? 22 : 10); i++) {
            double phase = time * (0.18 + (i % 5) * 0.035) + i * 2.399;
            double radius = 3.0 + (i % 7) * 1.45;
            double x = camera.x + Math.cos(phase) * radius;
            double z = camera.z + Math.sin(phase * 0.83) * radius;
            double y = camera.y - 1.4 + (i % 9) * 0.42 + Math.sin(phase * 1.4) * 0.32;
            double size = 0.018 + (i % 3) * 0.009;
            int a = (int)((45 + (i % 4) * 13) * strength);
            quad(out,matrix,x-camera.x-size,y-camera.y-size,z-camera.z,
                    x-camera.x+size,y-camera.y-size,z-camera.z,
                    x-camera.x+size,y-camera.y+size,z-camera.z,
                    x-camera.x-size,y-camera.y+size,z-camera.z,255,178,218,a);
            if (i % 5 == 0) {
                double drift = 0.18 + Math.sin(phase) * 0.06;
                quad(out,matrix,x-camera.x-size,y-camera.y,z-camera.z,
                        x-camera.x+size,y-camera.y,z-camera.z,
                        x-camera.x+size,y-camera.y+drift,z-camera.z,
                        x-camera.x-size,y-camera.y+drift,z-camera.z,255,112,184,a/2);
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m,
            double x0,double y0,double z0,double x1,double y1,double z1,
            double x2,double y2,double z2,double x3,double y3,double z3,
            int r,int g,int b,int a) {
        vertex(out,m,x0,y0,z0,r,g,b,a); vertex(out,m,x1,y1,z1,r,g,b,a);
        vertex(out,m,x2,y2,z2,r,g,b,a); vertex(out,m,x3,y3,z3,r,g,b,a);
    }
    private static void vertex(VertexConsumer out,Matrix4f m,double x,double y,double z,int r,int g,int b,int a) {
        out.vertex(m,(float)x,(float)y,(float)z).color(r,g,b,a).normal(0,1,0);
    }
}
