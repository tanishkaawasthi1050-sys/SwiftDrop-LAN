import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        try {
            // Makes the app look like a normal Windows program
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // If this fails, Java's default look is used - app still works
        }

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();

            // App icon: shown in the window corner and on the taskbar
            java.net.URL iconUrl = Main.class.getResource("/logo.png");
            if (iconUrl != null) {
                window.setIconImage(new ImageIcon(iconUrl).getImage());
            }

            window.setVisible(true);
        });
    }
}
