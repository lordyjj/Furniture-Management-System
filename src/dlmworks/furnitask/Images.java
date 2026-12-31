package dlmworks.furnitask;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class Images {
    private Images() {}

    // --- Longest side of any stored or displayed photo in pixels ---
    public static final int MAX_SIDE = 800;

    // --- Resizes large images down to MAX_SIDE while keeping aspect ratio ---
    public static BufferedImage shrink(BufferedImage image) {
        if (image == null) return null;
        int longest = Math.max(image.getWidth(), image.getHeight());
        if (longest <= MAX_SIDE && image.getType() == BufferedImage.TYPE_INT_ARGB) return image;
        double scale = Math.min(1.0, (double) MAX_SIDE / longest);
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(image, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return copy;
    }
}