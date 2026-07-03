package com.diskcleaner.ui;

import com.diskcleaner.model.CleanCategory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * A stylish card component displaying a single cleanup category.
 * Shows icon, name, description, size, and a selection checkbox.
 */
public class CategoryCard extends JPanel {

    private final CleanCategory category;
    private final JCheckBox checkBox;
    private final JLabel sizeLabel;
    private final JLabel statusLabel;
    private final JLabel fileCountLabel;
    private final JProgressBar progressBar;
    private final CardLayout statusCardLayout;
    private final JPanel statusPanel;

    private boolean hovered = false;

    private static final Color CARD_BG = new Color(0xFA, 0xFA, 0xFA);
    private static final Color CARD_BORDER = new Color(0xE0, 0xE0, 0xE0);
    private static final Color CARD_HOVER_BG = new Color(0xF0, 0xF4, 0xFF);
    private static final Color TEXT_PRIMARY = new Color(0x33, 0x33, 0x33);
    private static final Color TEXT_SECONDARY = new Color(0x88, 0x88, 0x88);
    private static final Color ACCENT_COLOR = new Color(0x4A, 0x90, 0xD9);
    private static final Color SIZE_COLOR = new Color(0xE6, 0x7E, 0x22);

    public CategoryCard(CleanCategory category) {
        this.category = category;

        setLayout(new BorderLayout(12, 8));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CARD_BORDER, 1, true),
            new EmptyBorder(14, 16, 14, 16)
        ));
        setBackground(CARD_BG);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Enable hover detection
        enableEvents(java.awt.AWTEvent.MOUSE_EVENT_MASK);

        // ===== Left: Icon =====
        JLabel iconLabel = new JLabel(category.getIcon());
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        iconLabel.setBorder(new EmptyBorder(0, 0, 0, 4));

        // ===== Center: Name + Description + Status =====
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);

        JLabel nameLabel = new JLabel(category.getDisplayName());
        nameLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
        nameLabel.setForeground(TEXT_PRIMARY);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descLabel = new JLabel("<html><body style='width:300px'>" + category.getDescription() + "</body></html>");
        descLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        descLabel.setForeground(TEXT_SECONDARY);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Status area (shows either file count or "未扫描")
        statusCardLayout = new CardLayout();
        statusPanel = new JPanel(statusCardLayout);
        statusPanel.setOpaque(false);
        statusPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Unscanned state
        statusLabel = new JLabel("等待扫描...");
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_SECONDARY);
        statusPanel.add(statusLabel, "unscanned");

        // Scanned state
        JPanel scannedPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        scannedPanel.setOpaque(false);
        fileCountLabel = new JLabel();
        fileCountLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        fileCountLabel.setForeground(TEXT_SECONDARY);
        scannedPanel.add(fileCountLabel);
        statusPanel.add(scannedPanel, "scanned");

        // Scanning state
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(250, 4));
        progressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        progressBar.putClientProperty("JProgressBar.arc", 4);
        statusPanel.add(progressBar, "scanning");

        centerPanel.add(nameLabel);
        centerPanel.add(Box.createVerticalStrut(4));
        centerPanel.add(descLabel);
        centerPanel.add(Box.createVerticalStrut(6));
        centerPanel.add(statusPanel);

        // ===== Right: Size + Checkbox =====
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setOpaque(false);

        sizeLabel = new JLabel("--");
        sizeLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        sizeLabel.setForeground(SIZE_COLOR);
        sizeLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        sizeLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        checkBox = new JCheckBox();
        checkBox.setSelected(category.isSelected());
        checkBox.setOpaque(false);
        checkBox.setAlignmentX(Component.RIGHT_ALIGNMENT);
        checkBox.addActionListener(e -> {
            category.setSelected(checkBox.isSelected());
            // Also toggle all items within the category
            for (var item : category.getItems()) {
                item.setSelected(checkBox.isSelected());
            }
        });

        rightPanel.add(sizeLabel);
        rightPanel.add(Box.createVerticalStrut(8));
        rightPanel.add(checkBox);

        // ===== Assemble =====
        add(iconLabel, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);

        // If this is a large files category, setup is different
        if (category.getType() == CleanCategory.CategoryType.LARGE_FILES) {
            checkBox.setSelected(false);
            category.setSelected(false);
        }
    }

    /**
     * Updates the card after scanning completes.
     */
    public void updateAfterScan() {
        SwingUtilities.invokeLater(() -> {
            sizeLabel.setText(category.getFormattedSize());
            fileCountLabel.setText(category.getFileCount() + " 个文件");
            statusCardLayout.show(statusPanel, "scanned");

            // Re-validate layout
            revalidate();
            repaint();
        });
    }

    /**
     * Shows the scanning progress indicator.
     */
    public void showScanning() {
        SwingUtilities.invokeLater(() -> {
            statusCardLayout.show(statusPanel, "scanning");
        });
    }

    /**
     * Updates progress during scan.
     */
    public void updateScanProgress(int fileCount) {
        SwingUtilities.invokeLater(() -> {
            fileCountLabel.setText("已发现 " + fileCount + " 个文件...");
        });
    }

    public CleanCategory getCategory() {
        return category;
    }

    public JCheckBox getCheckBox() {
        return checkBox;
    }

    @Override
    protected void processMouseEvent(java.awt.event.MouseEvent e) {
        if (e.getID() == java.awt.event.MouseEvent.MOUSE_ENTERED) {
            hovered = true;
            repaint();
        } else if (e.getID() == java.awt.event.MouseEvent.MOUSE_EXITED) {
            hovered = false;
            repaint();
        }
        super.processMouseEvent(e);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background
        g2.setColor(hovered ? CARD_HOVER_BG : CARD_BG);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

        g2.dispose();
    }
}
