package com.evirapo.diversityofcritters.client.guidebook;

import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

final class PageSnapshot implements AutoCloseable {

    @Nullable private TextureTarget target;

    void capture(GuiGraphics g, Runnable drawing) {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        g.flush();
        if (this.target == null) {
            this.target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        } else if (this.target.width != w || this.target.height != h) {
            this.target.resize(w, h, Minecraft.ON_OSX);
        }
        this.target.setFilterMode(GL11.GL_LINEAR);
        this.target.clear(Minecraft.ON_OSX);
        this.target.bindWrite(true);
        drawing.run();
        g.flush();
        mc.getMainRenderTarget().bindWrite(true);
    }

    int textureId() {
        return this.target == null ? 0 : this.target.getColorTextureId();
    }

    float u(float guiX) {
        return (float) (guiX * Minecraft.getInstance().getWindow().getGuiScale() / this.target.width);
    }

    float v(float guiY) {
        return 1.0F - (float) (guiY * Minecraft.getInstance().getWindow().getGuiScale() / this.target.height);
    }

    @Override
    public void close() {
        if (this.target != null) {
            this.target.destroyBuffers();
            this.target = null;
        }
    }
}
