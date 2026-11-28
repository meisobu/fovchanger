package com.beast.fovchanger;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

import static com.beast.fovchanger.FovChangerMod.*;

public class FovMenu extends GuiScreen {

    private static final int ID_DONE = 0;
    private static final int ID_RESET_ALL = 21;
    private static final int ID_RESET_SPRINT = 11;
    private static final int ID_RESET_SPEED = 12;
    private static final int ID_RESET_FLY = 13;
    private static final int ID_RESET_BOW = 14;
    private static final int ID_RESET_TRANSITION = 15;

    private FovSlider sprintSlider;
    private FovSlider speedSlider;
    private FovSlider flySlider;
    private FovSlider bowSlider;
    private FovSlider transitionSlider;

    private static String pct(String label, float v) {
        return label + ": " + (int) v + "%" + (v == 100F ? " (vanilla)" : "");
    }

    @Override
    public void initGui() {
        buttonList.clear();

        int cx = width / 2;
        int y = height / 6;
        int sx = cx - 130;    // inicio dos sliders
        int sw = 220;         // largura dos sliders
        int rx = sx + sw + 4; // botoes Reset

        sprintSlider = new FovSlider(1, sx, y, sw, 20, 30F, 140F, 0.5F, new FovSlider.Binding() {
            public float get() {
                return sprintFov > 0F ? sprintFov : vanillaSprintFov();
            }

            public void set(float v) {
                sprintFov = v;
            }

            public String text(float v) {
                return "FOV de Sprint: " + fmt(v) + (sprintFov > 0F ? "" : " (vanilla)");
            }
        });
        speedSlider = new FovSlider(2, sx, y + 24, sw, 20, 0F, 200F, 5F, new FovSlider.Binding() {
            public float get() {
                return speedPct;
            }

            public void set(float v) {
                speedPct = v;
            }

            public String text(float v) {
                return pct("Efeito de Velocidade", v);
            }
        });
        flySlider = new FovSlider(3, sx, y + 48, sw, 20, 0F, 200F, 5F, new FovSlider.Binding() {
            public float get() {
                return flyPct;
            }

            public void set(float v) {
                flyPct = v;
            }

            public String text(float v) {
                return pct("FOV ao Voar", v);
            }
        });
        bowSlider = new FovSlider(4, sx, y + 72, sw, 20, 0F, 200F, 5F, new FovSlider.Binding() {
            public float get() {
                return bowPct;
            }

            public void set(float v) {
                bowPct = v;
            }

            public String text(float v) {
                return pct("Zoom do Arco", v);
            }
        });
        transitionSlider = new FovSlider(5, sx, y + 96, sw, 20, 10F, 200F, 5F, new FovSlider.Binding() {
            public float get() {
                return transitionPct;
            }

            public void set(float v) {
                transitionPct = v;
            }

            public String text(float v) {
                return pct("Velocidade da Transicao", v);
            }
        });

        buttonList.add(sprintSlider);
        buttonList.add(speedSlider);
        buttonList.add(flySlider);
        buttonList.add(bowSlider);
        buttonList.add(transitionSlider);

        buttonList.add(new GuiButton(ID_RESET_SPRINT, rx, y, 36, 20, "Reset"));
        buttonList.add(new GuiButton(ID_RESET_SPEED, rx, y + 24, 36, 20, "Reset"));
        buttonList.add(new GuiButton(ID_RESET_FLY, rx, y + 48, 36, 20, "Reset"));
        buttonList.add(new GuiButton(ID_RESET_BOW, rx, y + 72, 36, 20, "Reset"));
        buttonList.add(new GuiButton(ID_RESET_TRANSITION, rx, y + 96, 36, 20, "Reset"));

        buttonList.add(new GuiButton(ID_RESET_ALL, sx, y + 124, sw + 40, 20, "Resetar tudo"));
        buttonList.add(new GuiButton(ID_DONE, sx, y + 148, sw + 40, 20, "Pronto"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case ID_RESET_SPRINT:
                sprintFov = 0F;
                sprintSlider.refresh();
                break;
            case ID_RESET_SPEED:
                speedPct = 100F;
                speedSlider.refresh();
                break;
            case ID_RESET_FLY:
                flyPct = 100F;
                flySlider.refresh();
                break;
            case ID_RESET_BOW:
                bowPct = 100F;
                bowSlider.refresh();
                break;
            case ID_RESET_TRANSITION:
                transitionPct = 100F;
                transitionSlider.refresh();
                break;
            case ID_RESET_ALL:
                sprintFov = 0F;
                speedPct = 100F;
                flyPct = 100F;
                bowPct = 100F;
                transitionPct = 100F;
                sprintSlider.refresh();
                speedSlider.refresh();
                flySlider.refresh();
                bowSlider.refresh();
                transitionSlider.refresh();
                break;
            case ID_DONE:
                mc.displayGuiScreen(null);
                break;
            default:
                break;
        }
        saveSettings();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (K_CLOSES_MENU && menuKey != null && keyCode == menuKey.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        saveSettings();
    }

    @Override
    public void onGuiClosed() {
        saveSettings();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "FovChanger", width / 2, height / 6 - 20, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRendererObj, "100% = igual ao Minecraft", width / 2, height / 6 + 176, 0xAAAAAA);
    }
}
