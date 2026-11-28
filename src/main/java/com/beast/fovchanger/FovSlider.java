package com.beast.fovchanger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;

public class FovSlider extends GuiButton {

    public interface Binding {
        float get();

        void set(float v);

        String text(float v);
    }

    private final Binding binding;
    private final float min;
    private final float max;
    private final float step;
    private float pos;
    private boolean dragging;

    public FovSlider(int id, int x, int y, int w, int h, float min, float max, float step, Binding binding) {
        super(id, x, y, w, h, "");
        this.min = min;
        this.max = max;
        this.step = step;
        this.binding = binding;
        refresh();
    }

    public void refresh() {
        float v = binding.get();
        pos = clamp01((v - min) / (max - min));
        displayString = binding.text(v);
    }

    private static float clamp01(float v) {
        return Math.max(0F, Math.min(1F, v));
    }

    private void updateFromMouse(int mouseX) {
        float raw = clamp01((float) (mouseX - (xPosition + 4)) / (float) (width - 8));
        float v = min + Math.round(raw * (max - min) / step) * step;
        v = Math.max(min, Math.min(max, v));
        binding.set(v);
        pos = clamp01((v - min) / (max - min));
        displayString = binding.text(binding.get());
    }

    @Override
    protected int getHoverState(boolean mouseOver) {
        return 0;
    }

    @Override
    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        if (dragging) {
            updateFromMouse(mouseX);
        }
        mc.getTextureManager().bindTexture(buttonTextures);
        GlStateManager.color(1F, 1F, 1F, 1F);
        int handleX = xPosition + (int) (pos * (float) (width - 8));
        drawTexturedModalRect(handleX, yPosition, 0, 66, 4, 20);
        drawTexturedModalRect(handleX + 4, yPosition, 196, 66, 4, 20);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (super.mousePressed(mc, mouseX, mouseY)) {
            updateFromMouse(mouseX);
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }
}
