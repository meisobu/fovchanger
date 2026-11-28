package com.beast.fovchanger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Locale;
import java.util.Properties;

/**
 * FovChanger - client-side, Forge 1.8.9.
 *
 * Tudo parte do comportamento EXATO do vanilla (100% = vanilla):
 *  - FOV base: slider de FOV do proprio Minecraft.
 *  - Sprint, Efeito de Velocidade, FOV ao Voar, Zoom do Arco.
 *  - Velocidade da Transicao: velocidade da animacao do FOV.
 *
 * Menu: tecla K. Comando: /fovchanger
 */
@Mod(modid = "fovchangerfast", name = "FovChanger", version = "1.0", clientSideOnly = true)
public class FovChangerMod {

    // Se true, apertar K de novo com o menu aberto fecha o menu.
    public static final boolean K_CLOSES_MENU = false;

    // Valores do vanilla 1.8.9
    public static final float SPRINT_RATIO = 1.3F;
    private static final float FLY_FACTOR = 0.1F;
    private static final float BOW_FACTOR = 0.15F;
    private static final float VANILLA_LERP = 0.5F;
    private static final float HAND_MIN = 0.1F;
    private static final float HAND_MAX = 1.5F;

    // Configuracoes (padrao = vanilla)
    public static float sprintFov = 0F;       // 0 = vanilla (auto)
    public static float speedPct = 100F;
    public static float flyPct = 100F;
    public static float bowPct = 100F;
    public static float transitionPct = 100F;

    public static KeyBinding menuKey;
    public static boolean openMenuRequested = false;

    // Copia do valor que o vanilla mantem em EntityRenderer.fovModifierHand
    private float handMod = 1F;

    private final Minecraft mc = Minecraft.getMinecraft();

    @EventHandler
    public void init(FMLInitializationEvent event) {
        loadSettings();
        MinecraftForge.EVENT_BUS.register(this);
        ClientCommandHandler.instance.registerCommand(new FovCommand());

        menuKey = new KeyBinding("key.fovchanger.menu", Keyboard.KEY_K, "key.categories.misc");
        ClientRegistry.registerKeyBinding(menuKey);
    }

    // ==================== MENU (TECLA K) ====================
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        if (mc.currentScreen != null) {
            // Descarta toques de K feitos com algum menu aberto
            while (menuKey.isPressed()) {
                // vazio
            }
            return;
        }

        if (mc.thePlayer == null) return;

        boolean open = false;
        while (menuKey.isPressed()) {
            open = true;
        }
        if (open || openMenuRequested) {
            openMenuRequested = false;
            mc.displayGuiScreen(new FovMenu());
        }
    }

    // ==================== FOV ====================
    private static boolean isDefault() {
        return sprintFov <= 0F && speedPct == 100F && flyPct == 100F && bowPct == 100F;
    }

    private static boolean usingBow(EntityPlayer p) {
        return p.isUsingItem() && p.getItemInUse() != null && p.getItemInUse().getItem() == Items.bow;
    }

    /** Razao entre o FOV com as configuracoes e o do vanilla. Tudo no padrao = 1. */
    private float correction(EntityPlayer p) {
        if (isDefault()) return 1F;

        float walk = p.capabilities.getWalkSpeed();
        if (walk == 0F) return 1F;

        float base = mc.gameSettings.fovSetting;
        float ratio = (float) (p.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue() / walk);
        boolean sprinting = p.isSprinting();
        boolean flying = p.capabilities.isFlying;

        // Efeito de pocao (velocidade/lentidao) sem o sprint
        float effect = sprinting ? ratio / SPRINT_RATIO : ratio;

        // Progresso do arco, igual ao vanilla
        float bow = 0F;
        if (usingBow(p)) {
            float f1 = (float) p.getItemInUseDuration() / 20F;
            f1 = f1 > 1F ? 1F : f1 * f1;
            bow = f1 * BOW_FACTOR;
        }

        // FOV do vanilla
        float vanilla = (flying ? 1F + FLY_FACTOR : 1F) * ((ratio + 1F) / 2F) * (1F - bow);

        // FOV com as configuracoes
        float sprintRatio = SPRINT_RATIO;
        if (sprintFov > 0F && base > 0F) {
            sprintRatio = 2F * (sprintFov / base) - 1F;
        }
        float customEffect = 1F + (effect - 1F) * (speedPct / 100F);
        float customRatio = customEffect * (sprinting ? sprintRatio : 1F);
        float custom = (flying ? 1F + FLY_FACTOR * (flyPct / 100F) : 1F)
                * ((customRatio + 1F) / 2F)
                * (1F - bow * (bowPct / 100F));

        if (vanilla <= 0F || Float.isNaN(vanilla) || Float.isNaN(custom)
                || Float.isInfinite(vanilla) || Float.isInfinite(custom)) {
            return 1F;
        }
        return custom / vanilla;
    }

    // Disparado 1x por tick. O vanilla depois faz: valor += (alvo - valor) * 0.5.
    // Para mudar a velocidade da transicao, enviamos um alvo ajustado.
    @SubscribeEvent
    public void onFov(FOVUpdateEvent event) {
        if (event.entity != mc.thePlayer) return;

        float target = event.newfov * correction(event.entity);
        if (Float.isNaN(target) || Float.isInfinite(target)) return;

        float speed = transitionPct / 100F;
        float sent;

        if (speed == 1F || usingBow(event.entity)) {
            sent = target;
        } else {
            sent = handMod + speed * (target - handMod);
            sent = Math.max(0F, Math.min(4F, sent));
        }

        // Espelha a interpolacao do vanilla para saber o valor atual
        handMod += (sent - handMod) * VANILLA_LERP;
        if (handMod > HAND_MAX) handMod = HAND_MAX;
        if (handMod < HAND_MIN) handMod = HAND_MIN;

        event.newfov = sent;
    }

    // ==================== CONFIG ====================
    private static File cfgFile;

    private static void loadSettings() {
        try {
            File dir = new File(Minecraft.getMinecraft().mcDataDir, "config");
            if (!dir.exists()) dir.mkdirs();
            cfgFile = new File(dir, "fovchanger.properties");
            if (!cfgFile.exists()) {
                saveSettings();
                return;
            }
            Properties p = new Properties();
            try (FileReader r = new FileReader(cfgFile)) {
                p.load(r);
            }
            sprintFov = clampSprint(Float.parseFloat(p.getProperty("sprintFov", "0")));
            speedPct = clampPct(Float.parseFloat(p.getProperty("speedPct", "100")));
            flyPct = clampPct(Float.parseFloat(p.getProperty("flyPct", "100")));
            bowPct = clampPct(Float.parseFloat(p.getProperty("bowPct", "100")));
            transitionPct = clampTransition(Float.parseFloat(p.getProperty("transitionPct", "100")));
        } catch (Exception e) {
            System.err.println("[FovChanger] Load failed: " + e.getMessage());
        }
    }

    public static void saveSettings() {
        if (cfgFile == null) return;
        try (FileWriter w = new FileWriter(cfgFile)) {
            Properties p = new Properties();
            p.setProperty("sprintFov", String.valueOf(sprintFov));
            p.setProperty("speedPct", String.valueOf(speedPct));
            p.setProperty("flyPct", String.valueOf(flyPct));
            p.setProperty("bowPct", String.valueOf(bowPct));
            p.setProperty("transitionPct", String.valueOf(transitionPct));
            p.store(w, "FovChanger Config");
        } catch (Exception e) {
            System.err.println("[FovChanger] Save failed: " + e.getMessage());
        }
    }

    // ==================== HELPERS ====================
    public static float clampSprint(float v) {
        if (v <= 0F) return 0F;
        return Math.max(30F, Math.min(140F, v));
    }

    public static float clampPct(float v) {
        return Math.max(0F, Math.min(200F, v));
    }

    public static float clampTransition(float v) {
        return Math.max(10F, Math.min(200F, v));
    }

    public static String fmt(float v) {
        return String.format(Locale.US, "%.1f", v);
    }

    public static float vanillaSprintFov() {
        return Minecraft.getMinecraft().gameSettings.fovSetting * ((SPRINT_RATIO + 1F) / 2F);
    }
}
