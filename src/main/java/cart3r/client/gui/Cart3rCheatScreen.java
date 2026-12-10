package cart3r.client.gui;

import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.SpinModule;
import cart3r.client.Cart3rClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Cart3rCheatScreen extends Screen {
    private static final int ACCENT = 0xFFFF78A9;
    private static final int TEXT = 0xFFFFF5FA;
    private static final int MUTED = 0xFFB99AA9;
    private static final int PANEL = 0xF20D0A18;
    private static final String[] MODULES = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Trap", "Auto Web", "Auto Totem", "Spin"};
    private static final String[] DESCRIPTIONS = {
        "Attacks players and selected hostile mobs.",
        "Gently adjusts your view toward a nearby target.",
        "Attacks a living target already under your crosshair.",
        "Builds an enclosure around a nearby opponent.",
        "Places cobwebs around a nearby player.",
        "Moves a hotbar totem into your offhand.",
        "Rotates your local player at a configurable speed."
    };
    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach, draggingStrength, draggingSwitchDelay, draggingSpinSpeed;
    private int listeningForBind = -1;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        load();
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    private void load() {
        Path path = configPath();
        if (Files.isRegularFile(path)) {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(path)) {
                p.load(in);
                for (int i = 0; i < enabled.length; i++) enabled[i] = Boolean.parseBoolean(p.getProperty("module." + new String[]{"kill_aura","aim_assist","trigger_bot","auto_trap","auto_web","auto_totem","spin"}[i], "false"));
                AutoTrapModule.blockMode = parseInt(p.getProperty("autotrap.block_mode"), 0, 0, 3);
                AutoTrapModule.wallHeight = parseInt(p.getProperty("autotrap.wall_height"), 2, 1, 3);
                AutoTrapModule.roofEnabled = Boolean.parseBoolean(p.getProperty("autotrap.roof", "true"));
                AutoTrapModule.placementDelay = parseInt(p.getProperty("autotrap.placement_delay"), 3, 1, 8);
                KillAuraModule.setReach(parseFloat(p.getProperty("killaura.reach"), 3, 3, 6));
                KillAuraModule.hostileMobs = Boolean.parseBoolean(p.getProperty("killaura.hostile_mobs", "true"));
                KillAuraModule.throughWalls = Boolean.parseBoolean(p.getProperty("killaura.through_walls", "false"));
                KillAuraModule.targetMode = parseEnum(p.getProperty("killaura.target_mode"), KillAuraModule.TargetMode.SINGLE, KillAuraModule.TargetMode.class);
                KillAuraModule.rotationMode = parseEnum(p.getProperty("killaura.rotation_mode"), KillAuraModule.RotationMode.LEGIT, KillAuraModule.RotationMode.class);
                KillAuraModule.timingMode = parseEnum(p.getProperty("killaura.timing_mode"), KillAuraModule.TimingMode.TICK, KillAuraModule.TimingMode.class);
                KillAuraModule.targetPriority = parseEnum(p.getProperty("killaura.target_priority"), KillAuraModule.TargetPriority.CROSSHAIR, KillAuraModule.TargetPriority.class);
                KillAuraModule.switchDelayTicks = parseInt(p.getProperty("killaura.switch_delay"), 8, 2, 20);
                CombatAssistModule.setAimStrength(parseFloat(p.getProperty("aimassist.strength"), 0.22F, 0.05F, 0.5F));
                SpinModule.setSpeed(parseFloat(p.getProperty("spin.speed"), 720.0F, 30.0F, 1800.0F));
            } catch (IOException e) {
                System.err.println("[CART3R CLIENT] Could not load combat settings: " + e.getMessage());
            }
        }
        applyStates();
    }

    private void applyStates() {
        KillAuraModule.enabled = enabled[0];
        CombatAssistModule.aimAssistEnabled = enabled[1];
        CombatAssistModule.triggerBotEnabled = enabled[2];
        AutoTrapModule.enabled = enabled[3];
        AutoWebModule.enabled = enabled[4];
        AutoTotemModule.enabled = enabled[5];
        SpinModule.enabled = enabled[6];
    }

    private void save() {
        Properties p = new Properties();
        String[] keys = {"kill_aura","aim_assist","trigger_bot","auto_trap","auto_web","auto_totem","spin"};
        for (int i = 0; i < enabled.length; i++) p.setProperty("module." + keys[i], Boolean.toString(enabled[i]));
        p.setProperty("autotrap.block_mode", Integer.toString(AutoTrapModule.blockMode));
        p.setProperty("autotrap.wall_height", Integer.toString(AutoTrapModule.wallHeight));
        p.setProperty("autotrap.roof", Boolean.toString(AutoTrapModule.roofEnabled));
        p.setProperty("autotrap.placement_delay", Integer.toString(AutoTrapModule.placementDelay));
        p.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        p.setProperty("killaura.hostile_mobs", Boolean.toString(KillAuraModule.hostileMobs));
        p.setProperty("killaura.through_walls", Boolean.toString(KillAuraModule.throughWalls));
        p.setProperty("killaura.target_mode", KillAuraModule.targetMode.name());
        p.setProperty("killaura.rotation_mode", KillAuraModule.rotationMode.name());
        p.setProperty("killaura.timing_mode", KillAuraModule.timingMode.name());
        p.setProperty("killaura.target_priority", KillAuraModule.targetPriority.name());
        p.setProperty("killaura.switch_delay", Integer.toString(KillAuraModule.switchDelayTicks));
        p.setProperty("aimassist.strength", Float.toString(CombatAssistModule.aimStrength));
        p.setProperty("spin.speed", Float.toString(SpinModule.speed));
        try {
            Files.createDirectories(configPath().getParent());
            Path temp = configPath().resolveSibling("cart3r-cheat.properties.tmp");
            try (OutputStream out = Files.newOutputStream(temp)) { p.store(out, "CART3R combat settings"); }
            try {
                Files.move(temp, configPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temp, configPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("[CART3R CLIENT] Could not save combat settings: " + e.getMessage());
        }
    }

    private static int parseInt(String s, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(s))); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static float parseFloat(String s, float fallback, float min, float max) {
        try { float v = Float.parseFloat(s); return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback; }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static <E extends Enum<E>> E parseEnum(String s, E fallback, Class<E> type) {
        try { return s == null ? fallback : Enum.valueOf(type, s); }
        catch (IllegalArgumentException ignored) { return fallback; }
    }

    private int panelWidth() { return Math.max(300, Math.min(560, width - 24)); }
    private int panelHeight() { return Math.min(700, height - 24); }
    private int panelLeft() { return (width - panelWidth()) / 2; }
    private int panelTop() { return (height - panelHeight()) / 2; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0xB9000000);
        int l = panelLeft(), t = panelTop(), w = panelWidth(), h = panelHeight();
        ctx.fill(l, t, l+w, t+h, PANEL);
        ctx.fill(l+3, t+2, l+w-3, t+4, ACCENT);
        ctx.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  COMBAT"), l+18, t+15, 0xFFFFC5D9);
        ctx.drawTextWithShadow(textRenderer, Text.literal("ACTIVE MODULES"), l+18, t+43, ACCENT);
        for (int i=0;i<MODULES.length;i++) {
            int x=l+18, y=t+68+i*34;
            if (mouseX>=x-5 && mouseX<=l+w-13 && mouseY>=y-5 && mouseY<=y+30) ctx.fill(x-5,y-5,l+w-13,y+31,0x33FF78A9);
            ctx.fill(x,y,x+14,y+14,enabled[i]?ACCENT:0xFF29242F);
            ctx.drawTextWithShadow(textRenderer,Text.literal(enabled[i]?"✓":"×"),x+2,y+2,TEXT);
            ctx.drawTextWithShadow(textRenderer,Text.literal(MODULES[i]),x+24,y,enabled[i]?TEXT:MUTED);
            ctx.drawTextWithShadow(textRenderer,Text.literal(DESCRIPTIONS[i]),x+24,y+16,MUTED);
            KeyBinding binding = Cart3rClient.getCombatKeyBinding(i);
            String keyName = binding == null ? "?" : binding.getBoundKeyLocalizedText().getString();
            int bindLeft = l + w - 91;
            ctx.fill(bindLeft, y - 3, l + w - 14, y + 17, listeningForBind == i ? 0xFFFF78A9 : 0x663B2A3A);
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal(listeningForBind == i ? "PRESS KEY" : keyName),
                    bindLeft + 38, y + 2, listeningForBind == i ? 0xFF21131B : 0xFFFFD6E5);
            ctx.drawTextWithShadow(textRenderer,Text.literal(enabled[i]?"ON":"OFF"),l+w-125,y+2,enabled[i]?ACCENT:MUTED);
        }

        toggleRow(ctx,l,t+304,"TARGET HOSTILE MOBS",KillAuraModule.hostileMobs);
        toggleRow(ctx,l,t+326,"THROUGH-WALL VISIBILITY FILTER",KillAuraModule.throughWalls);
        ctx.drawTextWithShadow(textRenderer,Text.literal("TARGET: "+KillAuraModule.targetMode.name()+"  ›"),l+18,t+350,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("ROTATION: "+KillAuraModule.rotationMode.name()+"  ›"),l+205,t+350,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("TIMING: "+KillAuraModule.timingMode.name()+"  ›"),l+18,t+374,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("FOCUS: "+KillAuraModule.targetPriority.name()+"  ›"),l+205,t+374,ACCENT);

        int sy=t+400;
        ctx.drawTextWithShadow(textRenderer,Text.literal("SWITCH DELAY"),l+18,sy,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal(KillAuraModule.switchDelayTicks+" ticks"),l+w-78,sy,TEXT);
        drawSlider(ctx,l+170,l+w-32,sy+22,(KillAuraModule.switchDelayTicks-2)/18.0F);

        int ry=t+460;
        ctx.drawTextWithShadow(textRenderer,Text.literal("KILL AURA REACH"),l+18,ry,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal(String.format(java.util.Locale.ROOT,"%.1f blocks",KillAuraModule.reach)),l+w-112,ry,TEXT);
        drawSlider(ctx,l+170,l+w-32,ry+22,(KillAuraModule.reach-3)/3.0F);

        ctx.drawTextWithShadow(textRenderer,Text.literal("TRAP BLOCK: "+AutoTrapModule.getBlockModeName()+"  ›"),l+18,t+506,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("WALL: "+AutoTrapModule.wallHeight+" HIGH  ›"),l+230,t+506,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("ROOF: "+(AutoTrapModule.roofEnabled?"ON":"OFF")+"  ›"),l+18,t+528,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("DELAY: "+AutoTrapModule.placementDelay+" TICKS  ›"),l+230,t+528,ACCENT);
        int ay=t+550;
        ctx.drawTextWithShadow(textRenderer,Text.literal("AIM ASSIST STRENGTH"),l+18,ay,ACCENT);
        ctx.drawTextWithShadow(textRenderer,Text.literal(String.format(java.util.Locale.ROOT,"%.0f%%",CombatAssistModule.aimStrength*200)),l+w-72,ay,TEXT);
        drawSlider(ctx,l+170,l+w-32,ay+22,(CombatAssistModule.aimStrength-0.05F)/0.45F);
        int spinY=t+596;
        ctx.drawTextWithShadow(textRenderer,Text.literal("SPIN SPEED"),l+18,spinY,TEXT);
        ctx.drawTextWithShadow(textRenderer,Text.literal(String.format(java.util.Locale.ROOT,"%.0f°/s",SpinModule.speed)),l+w-86,spinY,ACCENT);
        drawSlider(ctx,l+170,l+w-32,spinY+22,(SpinModule.speed-30.0F)/1770.0F);

        int by=t+h-34;
        ctx.fill(l+18,by-5,l+112,by+17,0xFF392747);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("BACK"),l+65,by+1,TEXT);
        ctx.drawTextWithShadow(textRenderer,Text.literal("Use only where automation is permitted."),l+126,by+1,MUTED);
    }

    private void toggleRow(DrawContext ctx,int left,int y,String label,boolean state) {
        ctx.fill(left+18,y,left+32,y+14,state?ACCENT:0xFF29242F);
        ctx.drawTextWithShadow(textRenderer,Text.literal(state?"✓":"×"),left+20,y+2,TEXT);
        ctx.drawTextWithShadow(textRenderer,Text.literal(label),left+40,y+2,state?TEXT:MUTED);
    }
    private void drawSlider(DrawContext ctx,int x0,int x1,int y,float amount) {
        float a=Math.max(0,Math.min(1,amount)); int knob=x0+Math.round((x1-x0)*a);
        ctx.fill(x0,y,x1,y+4,0xFF302638); ctx.fill(x0,y,knob,y+4,ACCENT);
        ctx.fill(knob-4,y-4,knob+5,y+8,0xFFFFD8E7);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForBind >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                listeningForBind = -1;
                return true;
            }
            KeyBinding binding = Cart3rClient.getCombatKeyBinding(listeningForBind);
            if (binding != null && keyCode != GLFW.GLFW_KEY_UNKNOWN) {
                binding.setBoundKey(InputUtil.fromKeyCode(keyCode, scanCode));
                KeyBinding.updateKeysByCode();
                client.options.write();
            }
            listeningForBind = -1;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx,double my,int button) {
        if(button!=0) return super.mouseClicked(mx,my,button);
        int l=panelLeft(),t=panelTop(),w=panelWidth(),by=t+panelHeight()-34;
        for (int i=0;i<MODULES.length;i++) {
            int y=t+68+i*34;
            if (mx>=l+w-94 && mx<=l+w-10 && my>=y-5 && my<=y+21) {
                listeningForBind = i;
                return true;
            }
        }
        if(mx>=l+18&&mx<=l+112&&my>=by-5&&my<=by+17){client.setScreen(new Cart3rClickScreen());return true;}
        if(my>=t+302&&my<=t+322){KillAuraModule.hostileMobs=!KillAuraModule.hostileMobs;save();return true;}
        if(my>=t+324&&my<=t+344){KillAuraModule.throughWalls=!KillAuraModule.throughWalls;save();return true;}
        if(my>=t+346&&my<=t+368){if(mx<l+190)KillAuraModule.cycleTargetMode();else KillAuraModule.cycleRotationMode();save();return true;}
        if(my>=t+370&&my<=t+392){if(mx<l+195)KillAuraModule.cycleTimingMode();else KillAuraModule.cycleTargetPriority();save();return true;}
        int x0=l+170,x1=l+w-32;
        if(sliderHit(mx,my,x0,x1,t+400)){draggingSwitchDelay=true;updateSwitchDelay(mx,x0,x1);save();return true;}
        if(sliderHit(mx,my,x0,x1,t+460)){draggingReach=true;updateReach(mx,x0,x1);save();return true;}
        if(my>=t+502&&my<=t+524&&mx>=l+16&&mx<l+220){AutoTrapModule.cycleBlockMode();save();return true;}
        if(my>=t+502&&my<=t+524&&mx>=l+220&&mx<=l+w-16){AutoTrapModule.cycleWallHeight();save();return true;}
        if(my>=t+524&&my<=t+546&&mx>=l+16&&mx<l+220){AutoTrapModule.toggleRoof();save();return true;}
        if(my>=t+524&&my<=t+546&&mx>=l+220&&mx<=l+w-16){AutoTrapModule.cyclePlacementDelay();save();return true;}
        if(sliderHit(mx,my,x0,x1,t+550)){draggingStrength=true;updateStrength(mx,x0,x1);save();return true;}
        if(sliderHit(mx,my,x0,x1,t+596)){draggingSpinSpeed=true;updateSpinSpeed(mx,x0,x1);save();return true;}
        for(int i=0;i<MODULES.length;i++){int y=t+68+i*34;if(mx>=l+13&&mx<l+w-100&&my>=y-5&&my<=y+31){enabled[i]=!enabled[i];applyStates();save();return true;}}
        return super.mouseClicked(mx,my,button);
    }
    private boolean sliderHit(double mx,double my,int x0,int x1,int y){return my>=y-7&&my<=y+34&&mx>=x0-8&&mx<=x1+8;}
    private void updateReach(double mx,int x0,int x1){float a=(float)((mx-x0)/(double)(x1-x0));KillAuraModule.setReach(3+Math.max(0,Math.min(1,a))*3);}
    private void updateStrength(double mx,int x0,int x1){float a=(float)((mx-x0)/(double)(x1-x0));CombatAssistModule.setAimStrength(0.05F+Math.max(0,Math.min(1,a))*0.45F);}
    private void updateSwitchDelay(double mx,int x0,int x1){float a=(float)((mx-x0)/(double)(x1-x0));KillAuraModule.switchDelayTicks=2+Math.round(Math.max(0,Math.min(1,a))*18);}
    private void updateSpinSpeed(double mx,int x0,int x1){float a=(float)((mx-x0)/(double)(x1-x0));SpinModule.setSpeed(30.0F+Math.max(0,Math.min(1,a))*1770.0F);}
    @Override
    public boolean mouseDragged(double mx,double my,int button,double dx,double dy){
        if(button==0&&(draggingReach||draggingStrength||draggingSwitchDelay||draggingSpinSpeed)){int l=panelLeft(),x0=l+170,x1=l+panelWidth()-32;if(draggingReach)updateReach(mx,x0,x1);if(draggingStrength)updateStrength(mx,x0,x1);if(draggingSwitchDelay)updateSwitchDelay(mx,x0,x1);if(draggingSpinSpeed)updateSpinSpeed(mx,x0,x1);return true;}
        return super.mouseDragged(mx,my,button,dx,dy);
    }
    @Override
    public boolean mouseReleased(double mx,double my,int button){
        if(button==0&&(draggingReach||draggingStrength||draggingSwitchDelay||draggingSpinSpeed)){draggingReach=false;draggingStrength=false;draggingSwitchDelay=false;draggingSpinSpeed=false;save();return true;}
        return super.mouseReleased(mx,my,button);
    }
    @Override public boolean shouldPause(){return false;}
}
