package com.evirapo.diversityofcritters.client.guidebook;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public abstract class BookPage {

    public abstract ResourceLocation background();

    public void init(GuidebookScreen screen, int left, int top) {
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick, int left, int top) {
    }

    public void renderOverlay(GuiGraphics g, int mouseX, int mouseY, float partialTick, int left, int top) {
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return false;
    }

    public void tick() {
    }
}
