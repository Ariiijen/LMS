import javax.swing.*;

public class Dashboard {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
            Database.init();
            new LoginWindow();
        });
    }
}
