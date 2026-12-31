package dlmworks.ui;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;

/** The FurniTrack logo, embedded as a PNG so no separate image file is needed. */
final class LogoData {
    private static final String PNG = """
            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
            """;

    private LogoData() {}

    /** The logo image, or null if it cannot be decoded (the UI then draws a fallback). */
    static BufferedImage load() {
        try {
            return ImageIO.read(new ByteArrayInputStream(Base64.getMimeDecoder().decode(PNG)));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }
}