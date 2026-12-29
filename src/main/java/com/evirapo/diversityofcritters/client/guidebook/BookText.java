package com.evirapo.diversityofcritters.client.guidebook;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public final class BookText {

    public static final float SMALL = 0.75F;

    public static void centered(GuiGraphics g, Font font, Component text, float centerX, int y, int color, float scale, int maxWidth) {
        int width = font.width(text);
        int glyphs = Math.max(0, width - 1);
        float s = glyphs * scale > maxWidth ? maxWidth / (float) glyphs : scale;
        g.pose().pushPose();
        g.pose().translate(centerX - glyphs * s / 2.0F, y, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    public static int wrappedCentered(GuiGraphics g, Font font, Component text, int centerX, int y, int width, int color, float scale) {
        List<FormattedCharSequence> lines = font.split(text, (int) (width / scale));
        g.pose().pushPose();
        g.pose().translate(centerX, y, 0);
        g.pose().scale(scale, scale, 1);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            g.drawString(font, line, -font.width(line) / 2, i * 10, color, false);
        }
        g.pose().popPose();
        return Math.round(lines.size() * 10 * scale);
    }

    private BookText() {
    }
}
