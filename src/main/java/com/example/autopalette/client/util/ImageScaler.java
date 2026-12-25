package com.example.autopalette.client.util;

import java.awt.image.BufferedImage;

/**
 * Bilinear resize onto a white square canvas in plain Java.
 * Does not use Graphics2D: BufferedImage.createGraphics() starts AWT's display
 * system, which throws InternalError on Xbox (BanditLauncher).
 */
public final class ImageScaler {
    private ImageScaler() {
    }

    /** fitIndex: 0 = Fit, 1 = Fill, 2 = Stretch. */
    public static BufferedImage fit(BufferedImage src, int size, int fitIndex) {
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        int width = size;
        int height = size;
        if (fitIndex != 2) {
            double sx = (double) size / srcW;
            double sy = (double) size / srcH;
            double scale = fitIndex == 0 ? Math.min(sx, sy) : Math.max(sx, sy);
            width = Math.max(1, (int) Math.round(srcW * scale));
            height = Math.max(1, (int) Math.round(srcH * scale));
        }
        int left = (size - width) / 2;
        int top = (size - height) / 2;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int dx = x - left;
                int dy = y - top;
                boolean inside = dx >= 0 && dx < width && dy >= 0 && dy < height;
                out.setRGB(x, y, inside
                        ? sample(src, (dx + 0.5) * srcW / width - 0.5, (dy + 0.5) * srcH / height - 0.5)
                        : 0xFFFFFF);
            }
        }
        return out;
    }

    private static int sample(BufferedImage src, double x, double y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        double fx = x - x0;
        double fy = y - y0;
        int maxX = src.getWidth() - 1;
        int maxY = src.getHeight() - 1;
        double r = 0;
        double g = 0;
        double b = 0;
        for (int j = 0; j < 2; j++) {
            for (int i = 0; i < 2; i++) {
                double weight = (i == 0 ? 1 - fx : fx) * (j == 0 ? 1 - fy : fy);
                int argb = src.getRGB(Math.min(maxX, Math.max(0, x0 + i)), Math.min(maxY, Math.max(0, y0 + j)));
                double a = (argb >>> 24) / 255.0;
                // Blend transparent pixels over white, as the old canvas fill did.
                r += weight * (((argb >> 16) & 0xFF) * a + 255 * (1 - a));
                g += weight * (((argb >> 8) & 0xFF) * a + 255 * (1 - a));
                b += weight * ((argb & 0xFF) * a + 255 * (1 - a));
            }
        }
        return (int) Math.round(r) << 16 | (int) Math.round(g) << 8 | (int) Math.round(b);
    }
}
