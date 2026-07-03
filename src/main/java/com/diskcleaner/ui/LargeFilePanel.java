package com.diskcleaner.ui;

import com.diskcleaner.model.CleanCategory;
import com.diskcleaner.model.ScanItem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Panel that displays large file scan results in a table format.
 */
public class LargeFilePanel extends JPanel {

    private final JTable fileTable;
    private final DefaultTableModel tableModel;
    private final JLabel summaryLabel;

    private static final Color TABLE_HEADER_BG = new Color(0xF5, 0xF5, 0xF5);
    private static final Color TABLE_HEADER_FG = new Color(0x55, 0x55, 0x55);

    public LargeFilePanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 16, 10, 16));
        setBackground(Color.WHITE);

        // Summary label
        summaryLabel = new JLabel("大文件扫描结果 (>100MB) - 请谨慎选择删除");
        summaryLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        summaryLabel.setForeground(new Color(0x33, 0x33, 0x33));
        summaryLabel.setBorder(new EmptyBorder(4, 0, 8, 0));
        add(summaryLabel, BorderLayout.NORTH);

        // Table model
        String[] columns = {"", "文件名", "路径", "大小"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0; // Only checkbox column is editable
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : String.class;
            }
        };

        fileTable = new JTable(tableModel);
        fileTable.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        fileTable.setRowHeight(36);
        fileTable.setShowGrid(false);
        fileTable.setIntercellSpacing(new Dimension(0, 2));
        fileTable.setSelectionBackground(new Color(0xE8, 0xF0, 0xFE));
        fileTable.setAutoCreateRowSorter(true);

        // Style table header
        JTableHeader header = fileTable.getTableHeader();
        header.setFont(new Font("Microsoft YaHei", Font.BOLD, 12));
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TABLE_HEADER_FG);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE0, 0xE0, 0xE0)));

        // Column widths
        fileTable.getColumnModel().getColumn(0).setMaxWidth(40);
        fileTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        fileTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        fileTable.getColumnModel().getColumn(2).setPreferredWidth(320);
        fileTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        fileTable.getColumnModel().getColumn(3).setMaxWidth(110);

        // Size column renderer (right-aligned, orange color)
        DefaultTableCellRenderer sizeRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                          boolean isSelected, boolean hasFocus,
                                                          int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (!isSelected) {
                    setForeground(new Color(0xE6, 0x7E, 0x22));
                }
                setFont(new Font("Microsoft YaHei", Font.BOLD, 12));
                return c;
            }
        };
        fileTable.getColumnModel().getColumn(3).setCellRenderer(sizeRenderer);

        JScrollPane scrollPane = new JScrollPane(fileTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(0xE8, 0xE8, 0xE8), 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);

        // Warning label at bottom
        JLabel warningLabel = new JLabel("⚠️ 删除大文件前请确认不是系统或应用程序所需文件");
        warningLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        warningLabel.setForeground(new Color(0xCC, 0x66, 0x00));
        warningLabel.setBorder(new EmptyBorder(6, 0, 0, 0));
        add(warningLabel, BorderLayout.SOUTH);
    }

    /**
     * Populates the table with large file scan results.
     */
    public void populateFromCategory(CleanCategory category) {
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            int count = 0;
            for (ScanItem item : category.getItems()) {
                if (count >= 200) break; // Limit to 200 entries for performance
                tableModel.addRow(new Object[]{
                    item.isSelected(),
                    item.getFileName(),
                    item.getPath().getParent() != null ? item.getPath().getParent().toString() : "",
                    CleanCategory.formatBytes(item.getSizeBytes())
                });
                count++;
            }
            summaryLabel.setText("大文件扫描结果 (>100MB) — 共发现 " +
                Math.min(category.getItems().size(), 200) + " 个文件，" +
                "总计 " + category.getFormattedSize());
        });
    }

    /**
     * Syncs the checkbox selections back to the category items.
     */
    public void syncSelections(CleanCategory category) {
        var items = category.getItems();
        for (int i = 0; i < tableModel.getRowCount() && i < items.size(); i++) {
            Boolean selected = (Boolean) tableModel.getValueAt(i, 0);
            items.get(i).setSelected(selected != null && selected);
        }
    }

    public void clear() {
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            summaryLabel.setText("大文件扫描结果 (>100MB) - 请谨慎选择删除");
        });
    }

    public boolean hasData() {
        return tableModel.getRowCount() > 0;
    }
}
