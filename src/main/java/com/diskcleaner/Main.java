package com.diskcleaner;

import com.diskcleaner.ui.MainWindow;
import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Entry point for DiskCleanHelper.
 * Sets up the FlatLaf modern theme and launches the main window.
 */
public class Main {

    public static void main(String[] args) {
        // Set system properties for better rendering
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        System.setProperty("flatlaf.useWindowDecorations", "true");
        System.setProperty("flatlaf.menuBarEmbedded", "true");

        // Enable rounded corners on popup menus
        FlatLaf.setGlobalExtraDefaults(java.util.Map.of(
            "@accentColor", "#4A90D9"
        ));

        // Try to use the system light/dark preference
        try {
            // Check if Windows is in dark mode
            boolean isDarkMode = isWindowsDarkMode();
            if (isDarkMode) {
                FlatDarkLaf.setup();
            } else {
                FlatIntelliJLaf.setup();
            }
        } catch (Exception e) {
            // Fallback to IntelliJ light theme
            FlatIntelliJLaf.setup();
        }

        // Launch UI on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            try {
                // Set custom window decorations
                JFrame.setDefaultLookAndFeelDecorated(true);
                JDialog.setDefaultLookAndFeelDecorated(true);

                MainWindow window = new MainWindow();
                window.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                    "启动失败: " + e.getMessage(),
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * Detects if Windows is using dark mode via the registry.
     */
    private static boolean isWindowsDarkMode() {
        try {
            Process process = Runtime.getRuntime().exec(
                new String[]{"reg", "query",
                    "HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme"}
            );
            java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                // Registry DWORD: 0x0 = dark mode, 0x1 = light mode
                if (line.contains("AppsUseLightTheme")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 4 && "0x0".equals(parts[parts.length - 1])) {
                        reader.close();
                        process.waitFor();
                        return true;
                    }
                }
            }
            reader.close();
            process.waitFor();
        } catch (Exception e) {
            // Default to light mode
        }
        return false;
    }
}
