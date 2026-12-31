package dlmworks.furnitask;

import dlmworks.ui.FurniTrackUI;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new FurniTrackUI().setVisible(true);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "FurniTrack could not start:\n" + e.getMessage(),
                        "FurniTrack",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}