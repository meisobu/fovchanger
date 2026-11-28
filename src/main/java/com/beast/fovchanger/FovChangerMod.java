package com.beast.fovchanger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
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
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * FovChanger - client-side, Forge 1.8.9.
 *
 * Tudo parte do comportamento EXATO do vanilla. Cada opcao so altera a parte dela:
 *  - FOV base: slider de FOV do proprio Minecraft (76 continua 76).
 *  - Sprint: FOV em graus ao correr (reset = vanilla, base x 1.15).
 *  - Velocidade: forca do efeito de pocao de velocidade/lentidao (100% = vanilla).
 *  - Voo: forca do aumento de FOV ao voar (100% = vanilla).
 *  - Arco: forca do zoom ao puxar o arco (100% = vanilla).
 *  - Transicao: velocidade da animacao do FOV (100% = vanilla; menor = mais lenta;
 *    maior = mais rapida). O zoom do arco nao e alterado.
 *
 * Menu: tecla K. Comando: /fovchanger
 */
@Mod(modid = "fovchangerfast", name = "FovChanger", version = "1.0", clientSideOnly = true)
public class FovChangerMod {

    // Se true, apertar K de novo com o menu aberto fecha o menu.
    private static final boolean K_CLOSES_MENU = false;

    // Valores do vanilla 1.8.9
    private static final float SPRINT_RATIO = 1.3F;   // correr = +30% de velocidade -> FOV x ((1.3 + 1) / 2)
    private static final float FLY_FACTOR = 0.1F;     // voar = FOV x 1.1
    private static final float BOW_FACTOR = 0.15F;    // arco = FOV x (1 - 0.15 * progresso^2)
    private static final float VANILLA_LERP = 0.5F;   // EntityRenderer.updateFovModifierHand
    private static final float HAND_MIN = 0.1F;
    private static final float HAND_MAX = 1.5F;

    // Configuracoes (valores padrao = vanilla)
    public static float sprintFov = 0F;       // 0 = vanilla (auto)
    public static float speedPct = 100F;
    public static float flyPct = 100F;
    public static float bowPct = 100F;
    public static float transitionPct = 100F; // 100 = vanilla

    public static KeyBinding menuKey;
    private static boolean openMenuRequested = false;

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
            // Descarta toques de K feitos com algum menu aberto, para nao reabrir/fechar sozinho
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

    /**
     * Razao entre o FOV com as suas configuracoes e o FOV que o vanilla usaria.
     * Com tudo no padrao retorna exatamente 1 (nada e alterado).
     */
    private float correction(EntityPlayer p) {
        if (isDefault()) return 1F;

        float walk = p.capabilities.getWalkSpeed();
        if (walk == 0F) return 1F;

        float base = mc.gameSettings.fovSetting;
        float ratio = (float) (p.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue() / walk);
        boolean sprinting = p.isSprinting();
        boolean flying = p.capabilities.isFlying;

        // Parte do efeito (pocao de velocidade/lentidao) sem o sprint
        float effect = sprinting ? ratio / SPRINT_RATIO : ratio;

        // Progresso do arco, igual ao vanilla
        float bow = 0F;
        if (usingBow(p)) {
            float f1 = (float) p.getItemInUseDuration() / 20F;
            f1 = f1 > 1F ? 1F : f1 * f1;
            bow = f1 * BOW_FACTOR;
        }

        // FOV do vanilla
        float vanilla =
