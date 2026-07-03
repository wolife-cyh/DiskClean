package com.diskcleaner.ui;

import com.diskcleaner.core.CleanupManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * A beautiful result dialog shown after cleanup completes.
 */
public class ResultDialog extends JDialog {

    private static final Color SUCCESS_COLOR = new Color(0x27, 0xAE, 0x60);
    private static final Color FAIL_COLOR = new Color(0xE7, 0x4C, 0x3C);
    private static final Color BG_COLOR = Color.WHITE;
    private static final Color TEXT_COLOR = new Color(0x33, 0x33, 0x33);
    private static final Color SECONDARY_COLOR = new Color(0x88, 0x88, 0x88);

    public ResultDialog(Frame owner, CleanupManager.CleanupResult result, String categoryName) {
        super(owner, "清理完成", true);
        initDialog(result, categoryName);
    }

    private void initDialog(CleanupManager.CleanupResult result, String categoryName) {
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_COLOR);
        setResizable(false);

        // Main panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(BG_COLOR);
        mainPanel.setBorder(new EmptyBorder(32, 40, 24, 40));

        // Success icon
        JLabel iconLabel = new JLabel("✅");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Title
        JLabel titleLabel = new JLabel("清理完成！");
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_COLOR);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Category name
        JLabel catLabel = new JLabel(categoryName);
        catLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        catLabel.setForeground(SECONDARY_COLOR);
        catLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Stats panel
        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.Y_AXIS));
        statsPanel.setBackground(BG_COLOR);
        statsPanel.setBorder(new EmptyBorder(20, 0, 10, 0));
        statsPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Files deleted
        JPanel deletedPanel = createStatRow("🗑️", "已删除文件",
            result.deletedCount() + " 个", SUCCESS_COLOR);
        statsPanel.add(deletedPanel);
        statsPanel.add(Box.createVerticalStrut(8));

        // Space freed
        JPanel spacePanel = createStatRow("💾", "释放空间",
            result.getFormattedSize(), SUCCESS_COLOR);
        statsPanel.add(spacePanel);

        // Failures (if any)
        if (result.failedCount() > 0) {
            statsPanel.add(Box.createVerticalStrut(8));
            JPanel failPanel = createStatRow("⚠️", "删除失败",
                result.failedCount() + " 个文件", FAIL_COLOR);
            statsPanel.add(failPanel);

            if (!result.failedFiles().isEmpty()) {
                StringBuilder sb = new StringBuilder("<html><body style='font-size:11px;color:#888'>失败文件:<br/>");
                for (String f : result.failedFiles()) {
                    sb.append("• ").append(escapeHtml(f)).append("<br/>");
                }
                sb.append("</body></html>");
                JLabel failDetail = new JLabel(sb.toString());
                failDetail.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
                failDetail.setForeground(SECONDARY_COLOR);
                failDetail.setAlignmentX(Component.CENTER_ALIGNMENT);
                failDetail.setBorder(new EmptyBorder(4, 0, 0, 0));
                statsPanel.add(failDetail);
            }
        }

        // Close button
        JButton closeButton = new JButton("确 定");
        closeButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        closeButton.setForeground(Color.WHITE);
        closeButton.setBackground(SUCCESS_COLOR);
        closeButton.setBorderPainted(false);
        closeButton.setFocusPainted(false);
        closeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeButton.setPreferredSize(new Dimension(160, 42));
        closeButton.setMaximumSize(new Dimension(160, 42));
        closeButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        closeButton.addActionListener(e -> dispose());

        // Hover effect
        closeButton.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                closeButton.setBackground(new Color(0x1E, 0x8E, 0x4F));
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                closeButton.setBackground(SUCCESS_COLOR);
            }
        });

        // Assemble
        mainPanel.add(iconLabel);
        mainPanel.add(Box.createVerticalStrut(12));
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(4));
        mainPanel.add(catLabel);
        mainPanel.add(statsPanel);
        mainPanel.add(Box.createVerticalStrut(20));
        mainPanel.add(closeButton);

        add(mainPanel, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(getOwner());
        setMinimumSize(new Dimension(420, getHeight()));
    }

    private JPanel createStatRow(String icon, String label, String value, Color valueColor) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        panel.setBackground(BG_COLOR);

        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));

        JLabel labelLbl = new JLabel(label + ":");
        labelLbl.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        labelLbl.setForeground(SECONDARY_COLOR);

        JLabel valueLbl = new JLabel(value);
        valueLbl.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        valueLbl.setForeground(valueColor);

        panel.add(iconLbl);
        panel.add(labelLbl);
        panel.add(valueLbl);
        return panel;
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
