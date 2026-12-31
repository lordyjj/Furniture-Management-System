package dlmworks.ui;

import java.awt.Color;
import java.awt.Font;

final class Theme {
    // --- Main background and surface colors ---
    static final Color BG = new Color(246, 242, 236);        // Warm off-white app background
    static final Color CARD = Color.WHITE;                   // Clean white card surface
    static final Color HEADER_BG = new Color(255, 252, 248); // Highlighted header strip
    static final Color INK = new Color(36, 28, 24);          // Primary dark text
    static final Color MUTED = new Color(115, 102, 94);      // Secondary/helper text
    static final Color EDGE = new Color(224, 212, 200);      // Subtle card & input borders
    static final Color PHOTO_BG = new Color(239, 228, 214);  // Placeholder behind photos

    // --- Brand accent and status colors ---
    static final Color RED = new Color(138, 49, 37);         // Primary FurniTrack brand red
    static final Color SOFT_RED = new Color(252, 232, 228);  // Light red highlight tint
    static final Color GREEN = new Color(32, 104, 68);       // Success / paid / stock color
    static final Color SOFT_GREEN = new Color(226, 244, 234);
    static final Color AMBER = new Color(160, 98, 12);       // Warning / pending color
    static final Color SOFT_AMBER = new Color(253, 242, 216);
    static final Color BLUE = new Color(28, 90, 148);        // Info / in-progress color
    static final Color SOFT_BLUE = new Color(224, 238, 250);
    static final Color PURPLE = new Color(108, 62, 140);     // Special status tint
    static final Color SOFT_PURPLE = new Color(238, 229, 246);

    // --- Corner radius used across rounded buttons, inputs, and cards ---
    static final int CORNER_RADIUS = 10;

    private Theme() {}

    // --- Font getters ---
    static Font sans(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static Font serif(int style, int size) {
        return new Font(Font.SERIF, style, size);
    }
}