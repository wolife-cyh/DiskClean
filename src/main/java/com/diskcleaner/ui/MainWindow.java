package com.diskcleaner.ui;

import com.diskcleaner.core.CleanupManager;
import com.diskcleaner.core.DiskScanner;
import com.diskcleaner.core.LargeFileFinder;
import com.diskcleaner.model.CleanCategory;
import com.diskcleaner.model.CleanCategory.CategoryType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Main application window with a beautiful UI for the disk cleanup tool.
 */
public class MainWindow extends JFrame {

    private final List<CleanCategory> categories;
    private final List<CategoryCard> categoryCards;
    private LargeFilePanel largeFilePanel;

    private final JPanel cardListPanel;
    private final JScrollPane scrollPane;
    private JButton scanButton;
    private JButton cleanButton;
    private JButton selectAllButton;
    private JLabel totalSizeLabel;
    private JLabel diskInfoLabel;
    private JLabel titleLabel;
    private JLabel subtitleLabel;
    private JLabel percentLabel;
    private JProgressBar diskBar;
    private JProgressBar globalProgressBar;
    private JLabel statusLabel;
    private JPanel largeFileSection;
    private JComboBox<String> driveSelector;
    private JPanel headerPanel;

    private final DiskScanner scanner;
    private final CleanupManager cleanupManager;
    private final LargeFileFinder largeFileFinder;
    private final ExecutorService executor;

    private boolean isScanning = false;
    private boolean isCleaning = false;
    private String selectedDrive = "C:\\";

    // Colors
    private static final Color BG_COLOR = new Color(0xF5, 0xF6, 0xFA);
    private static final Color HEADER_BG = new Color(0x2C, 0x3E, 0x50);
    private static final Color HEADER_FG = Color.WHITE;
    private static final Color BUTTON_SCAN = new Color(0x34, 0x98, 0xDB);
    private static final Color BUTTON_SCAN_HOVER = new Color(0x29, 0x80, 0xB9);
    private static final Color BUTTON_CLEAN = new Color(0x27, 0xAE, 0x60);
    private static final Color BUTTON_CLEAN_HOVER = new Color(0x1E, 0x8E, 0x4F);
    private static final Color BUTTON_CANCEL = new Color(0xE7, 0x4C, 0x3C);
    private static final Color BUTTON_CANCEL_HOVER = new Color(0xC0, 0x39, 0x2B);
    private static final Color CARD_BG = Color.WHITE;

    public MainWindow() {
        categories = new ArrayList<>();
        categoryCards = new ArrayList<>();
        scanner = new DiskScanner();
        cleanupManager = new CleanupManager();
        largeFileFinder = new LargeFileFinder();
        executor = Executors.newFixedThreadPool(4);

        // Initialize categories (excluding large files - handled separately)
        rebuildCategories();

        // ---- Window Setup ----
        setTitle("磁盘清理助手 - " + selectedDrive.replace("\\", "") + "盘");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(720, 680));
        setPreferredSize(new Dimension(780, 800));

        // Main container
        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(BG_COLOR);

        // ===== HEADER =====
        JPanel headerPanel = createHeader();
        mainContainer.add(headerPanel, BorderLayout.NORTH);

        // ===== CENTER: Card List =====
        cardListPanel = new JPanel();
        cardListPanel.setLayout(new BoxLayout(cardListPanel, BoxLayout.Y_AXIS));
        cardListPanel.setBackground(BG_COLOR);
        cardListPanel.setBorder(new EmptyBorder(12, 16, 8, 16));

        // ===== Large File Section =====
        largeFileSection = new JPanel(new BorderLayout());
        largeFileSection.setBackground(BG_COLOR);
        largeFileSection.setBorder(new EmptyBorder(4, 16, 8, 16));
        largeFileSection.setVisible(false);

        // Build cards and large file section
        rebuildCardList();

        // Put cards and large file section in a wrapper for scroll
        JPanel centerWrapper = new JPanel();
        centerWrapper.setLayout(new BoxLayout(centerWrapper, BoxLayout.Y_AXIS));
        centerWrapper.setBackground(BG_COLOR);
        centerWrapper.add(cardListPanel);
        centerWrapper.add(largeFileSection);

        scrollPane = new JScrollPane(centerWrapper);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(BG_COLOR);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        mainContainer.add(scrollPane, BorderLayout.CENTER);

        // Setup large file panel
        largeFilePanel = new LargeFilePanel();

        // ===== BOTTOM: Action Bar + Status =====
        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(BG_COLOR);

        JPanel bottomPanel = createBottomBar();
        southPanel.add(bottomPanel, BorderLayout.CENTER);

        // Status bar
        statusLabel = new JLabel("就绪");
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(0x88, 0x88, 0x88));
        statusLabel.setBorder(new EmptyBorder(4, 20, 4, 20));
        southPanel.add(statusLabel, BorderLayout.SOUTH);

        mainContainer.add(southPanel, BorderLayout.SOUTH);

        getContentPane().add(mainContainer);
        pack();
        setLocationRelativeTo(null);
    }

    // ===== HEADER =====
    private JPanel createHeader() {
        headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(HEADER_BG);
        headerPanel.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Title + Subtitle
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        titleLabel = new JLabel("🧹 磁盘清理助手");
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 24));
        titleLabel.setForeground(HEADER_FG);

        String driveLetter = selectedDrive.replace("\\", "");
        String sysDrv = System.getenv("SystemDrive");
        String sysDriveLetter = (sysDrv != null ? sysDrv : "C:").replace(":", "");
        String subtitleText = driveLetter.equalsIgnoreCase(sysDriveLetter)
            ? driveLetter + "盘 (系统盘) · 智能扫描 · 安全清理"
            : driveLetter + "盘 · 系统类目仍清理" + sysDriveLetter + "盘 · 安全清理";
        subtitleLabel = new JLabel(subtitleText);
        subtitleLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        subtitleLabel.setForeground(new Color(0xBD, 0xC3, 0xC7));

        // Drive Selector
        JPanel drivePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        drivePanel.setOpaque(false);
        JLabel driveIconLabel = new JLabel("💿");
        driveIconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        driveIconLabel.setForeground(HEADER_FG);
        drivePanel.add(driveIconLabel);

        driveSelector = new JComboBox<>();
        driveSelector.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
        driveSelector.setBackground(new Color(0x3D, 0x50, 0x60));
        driveSelector.setForeground(HEADER_FG);
        driveSelector.setFocusable(false);
        // Style the dropdown
        driveSelector.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
                label.setBorder(new EmptyBorder(4, 8, 4, 8));
                if (isSelected) {
                    label.setBackground(BUTTON_SCAN);
                    label.setForeground(Color.WHITE);
                } else {
                    label.setBackground(new Color(0x3D, 0x50, 0x60));
                    label.setForeground(Color.WHITE);
                }
                return label;
            }
        });

        // Populate drives
        populateDriveList();
        driveSelector.addActionListener(e -> {
            if (driveSelector.getSelectedItem() != null) {
                String newDrive = (String) driveSelector.getSelectedItem();
                if (!newDrive.equals(selectedDrive)) {
                    onDriveChanged(newDrive);
                }
            }
        });
        drivePanel.add(driveSelector);

        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(drivePanel);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(subtitleLabel);

        // Disk Info
        JPanel diskInfoPanel = new JPanel();
        diskInfoPanel.setLayout(new BoxLayout(diskInfoPanel, BoxLayout.Y_AXIS));
        diskInfoPanel.setOpaque(false);
        diskInfoPanel.setBorder(new EmptyBorder(0, 16, 0, 0));

        diskInfoLabel = new JLabel();
        diskInfoLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        diskInfoLabel.setForeground(new Color(0xBD, 0xC3, 0xC7));

        // Usage bar
        diskBar = new JProgressBar(0, 100);
        diskBar.setStringPainted(false);
        diskBar.setPreferredSize(new Dimension(180, 6));
        diskBar.setMaximumSize(new Dimension(180, 6));

        percentLabel = new JLabel();
        percentLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        percentLabel.setForeground(new Color(0x99, 0xAA, 0xB5));

        diskInfoPanel.add(diskInfoLabel);
        diskInfoPanel.add(Box.createVerticalStrut(6));
        diskInfoPanel.add(diskBar);
        diskInfoPanel.add(Box.createVerticalStrut(2));
        diskInfoPanel.add(percentLabel);

        headerPanel.add(titlePanel, BorderLayout.WEST);
        headerPanel.add(diskInfoPanel, BorderLayout.EAST);

        // Update disk info for initial drive
        updateDiskInfo();

        return headerPanel;
    }

    /**
     * Populates the drive selector with available drives.
     */
    private void populateDriveList() {
        driveSelector.removeAllItems();
        File[] roots = File.listRoots();
        for (File root : roots) {
            String path = root.getPath(); // e.g., "C:\"
            driveSelector.addItem(path);
            if (path.equals(selectedDrive)) {
                driveSelector.setSelectedItem(path);
            }
        }
    }

    /**
     * Called when the user selects a different drive.
     */
    private void onDriveChanged(String newDrive) {
        if (isScanning || isCleaning) {
            // Restore previous selection if busy
            driveSelector.setSelectedItem(selectedDrive);
            JOptionPane.showMessageDialog(this,
                "正在扫描或清理中，请等待完成后再切换磁盘。",
                "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        selectedDrive = newDrive;
        String driveLetter = selectedDrive.replace("\\", "");

        // Update window title
        setTitle("磁盘清理助手 - " + driveLetter + "盘");

        // Update subtitle
        String sysDrv = System.getenv("SystemDrive");
        String sysDriveLetter = (sysDrv != null ? sysDrv : "C:").replace(":", "");
        if (driveLetter.equalsIgnoreCase(sysDriveLetter)) {
            subtitleLabel.setText(driveLetter + "盘 (系统盘) · 智能扫描 · 安全清理");
        } else {
            subtitleLabel.setText(driveLetter + "盘 · 系统类目仍清理" + sysDriveLetter + "盘 · 安全清理");
        }

        // Update disk info display
        updateDiskInfo();

        // Rebuild all categories with the new drive
        rebuildCategories();

        // Rebuild card list
        rebuildCardList();

        // Reset large file section
        largeFilePanel.clear();
        largeFileSection.setVisible(false);
        largeFileSection.remove(largeFilePanel);

        // Reset buttons and status
        cleanButton.setEnabled(false);
        selectAllButton.setText("全 选");
        totalSizeLabel.setText("可清理: --");
        statusLabel.setText("就绪 — 已切换到 " + driveLetter + " 盘");

        // Refresh UI
        revalidate();
        repaint();
    }

    /**
     * Rebuilds the category list for the currently selected drive.
     */
    private void rebuildCategories() {
        categories.clear();
        for (CategoryType type : CategoryType.values()) {
            if (type != CategoryType.LARGE_FILES) {
                categories.add(new CleanCategory(type, selectedDrive));
            }
        }
        // Add large files as last category
        CleanCategory largeFilesCategory = new CleanCategory(CategoryType.LARGE_FILES, selectedDrive);
        categories.add(largeFilesCategory);
    }

    /**
     * Rebuilds the card list panel with new category cards.
     */
    private void rebuildCardList() {
        cardListPanel.removeAll();
        categoryCards.clear();

        for (CleanCategory category : categories) {
            CategoryCard card = new CategoryCard(category);
            categoryCards.add(card);

            if (category.getType() == CategoryType.LARGE_FILES) {
                // Large files card is part of the large file section, not the card list
                continue;
            }

            // Wrap card in a panel for spacing
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setBackground(BG_COLOR);
            wrapper.setBorder(new EmptyBorder(0, 0, 8, 0));
            wrapper.add(card, BorderLayout.CENTER);
            cardListPanel.add(wrapper);
        }

        // Rebuild large file section header
        rebuildLargeFileSection();

        cardListPanel.revalidate();
        cardListPanel.repaint();
    }

    /**
     * Rebuilds the large file section with the new categories.
     */
    private void rebuildLargeFileSection() {
        largeFileSection.removeAll();

        CategoryCard largeCard = null;
        for (CategoryCard card : categoryCards) {
            if (card.getCategory().getType() == CategoryType.LARGE_FILES) {
                largeCard = card;
                break;
            }
        }

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG_COLOR);
        wrapper.setBorder(new EmptyBorder(0, 0, 8, 0));
        if (largeCard != null) {
            wrapper.add(largeCard, BorderLayout.NORTH);
        }

        largeFileSection.add(wrapper, BorderLayout.NORTH);
        largeFileSection.revalidate();
        largeFileSection.repaint();
    }

    /**
     * Updates the disk info display for the currently selected drive.
     */
    private void updateDiskInfo() {
        File drive = new File(selectedDrive);
        long totalSpace = drive.getTotalSpace();
        long freeSpace = drive.getFreeSpace();
        long usedSpace = totalSpace - freeSpace;

        String driveLetter = selectedDrive.replace("\\", "");
        diskInfoLabel.setText(String.format("%s盘: 已用 %s / 总计 %s",
            driveLetter,
            CleanCategory.formatBytes(usedSpace),
            CleanCategory.formatBytes(totalSpace)));

        double usagePercent = totalSpace > 0 ? (double) usedSpace / totalSpace * 100 : 0;
        diskBar.setValue((int) usagePercent);
        if (usagePercent > 90) {
            diskBar.setForeground(BUTTON_CANCEL);
        } else if (usagePercent > 70) {
            diskBar.setForeground(new Color(0xF3, 0x9C, 0x12));
        } else {
            diskBar.setForeground(BUTTON_CLEAN);
        }

        percentLabel.setText(String.format("%.1f%% 已使用", usagePercent));
    }

    // ===== BOTTOM BAR =====
    private JPanel createBottomBar() {
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(BG_COLOR);
        bottomBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xE0, 0xE0, 0xE0)),
            new EmptyBorder(14, 20, 14, 20)
        ));

        // Left: Select All + Total
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftPanel.setOpaque(false);

        selectAllButton = createSmallButton("全 选", BUTTON_SCAN);
        selectAllButton.addActionListener(e -> toggleSelectAll());
        leftPanel.add(selectAllButton);

        totalSizeLabel = new JLabel("可清理: --");
        totalSizeLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        totalSizeLabel.setForeground(new Color(0xE6, 0x7E, 0x22));
        leftPanel.add(totalSizeLabel);

        // Right: Scan + Clean
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightPanel.setOpaque(false);

        scanButton = createActionButton("🔍  扫描垃圾文件", BUTTON_SCAN, BUTTON_SCAN_HOVER);
        scanButton.addActionListener(e -> startScan());

        cleanButton = createActionButton("🧹  一键清理", BUTTON_CLEAN, BUTTON_CLEAN_HOVER);
        cleanButton.setEnabled(false);
        cleanButton.addActionListener(e -> startCleanup());

        rightPanel.add(scanButton);
        rightPanel.add(cleanButton);

        // Progress bar
        globalProgressBar = new JProgressBar();
        globalProgressBar.setStringPainted(false);
        globalProgressBar.setPreferredSize(new Dimension(200, 16));
        globalProgressBar.setVisible(false);

        bottomBar.add(leftPanel, BorderLayout.WEST);
        bottomBar.add(globalProgressBar, BorderLayout.CENTER);
        bottomBar.add(rightPanel, BorderLayout.EAST);

        return bottomBar;
    }

    // ===== BUTTON FACTORIES =====
    private JButton createActionButton(String text, Color bg, Color hoverBg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(bg);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(160, 42));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) button.setBackground(hoverBg);
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) button.setBackground(bg);
            }
        });

        return button;
    }

    private JButton createSmallButton(String text, Color bg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        button.setForeground(new Color(0x55, 0x55, 0x55));
        button.setBackground(Color.WHITE);
        button.setBorder(BorderFactory.createLineBorder(new Color(0xD0, 0xD0, 0xD0), 1));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(70, 30));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(new Color(0xF0, 0xF4, 0xFF));
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(Color.WHITE);
            }
        });

        return button;
    }

    // ===== SELECT ALL =====
    private void toggleSelectAll() {
        boolean allSelected = categories.stream()
            .filter(c -> c.getType() != CategoryType.LARGE_FILES)
            .allMatch(CleanCategory::isSelected);

        boolean newState = !allSelected;
        for (CleanCategory category : categories) {
            if (category.getType() == CategoryType.LARGE_FILES) continue;
            category.setSelected(newState);
            for (var item : category.getItems()) {
                item.setSelected(newState);
            }
        }
        for (CategoryCard card : categoryCards) {
            if (card.getCategory().getType() != CategoryType.LARGE_FILES) {
                card.getCheckBox().setSelected(newState);
            }
        }
        selectAllButton.setText(newState ? "取消全选" : "全 选");
        updateTotalSize();
    }

    // ===== SCAN =====
    private void startScan() {
        if (isScanning) {
            // Cancel scan
            scanner.cancel();
            largeFileFinder.cancel();
            scanButton.setText("🔍  扫描垃圾文件");
            scanButton.setBackground(BUTTON_SCAN);
            scanButton.setEnabled(true);
            statusLabel.setText("扫描已取消");
            isScanning = false;
            return;
        }

        isScanning = true;
        scanButton.setText("⏹  取消扫描");
        scanButton.setBackground(BUTTON_CANCEL);
        cleanButton.setEnabled(false);
        statusLabel.setText("正在扫描...");
        globalProgressBar.setVisible(true);
        globalProgressBar.setIndeterminate(true);

        // Clear previous large file results
        largeFilePanel.clear();
        largeFileSection.setVisible(false);
        largeFileSection.remove(largeFilePanel);

        executor.submit(() -> {
            try {
                // Scan regular categories in parallel
                List<CleanCategory> regularCats = categories.stream()
                    .filter(c -> c.getType() != CategoryType.LARGE_FILES)
                    .toList();

                int total = regularCats.size();
                var completed = new java.util.concurrent.atomic.AtomicInteger(0);

                // Submit all scans in parallel
                var futures = new ArrayList<java.util.concurrent.Future<?>>();
                for (CleanCategory category : regularCats) {
                    futures.add(executor.submit(() -> {
                        if (scanner.isCancelled()) return;

                        CategoryCard card = categoryCards.stream()
                            .filter(c -> c.getCategory() == category)
                            .findFirst().orElse(null);

                        if (card != null) {
                            SwingUtilities.invokeLater(card::showScanning);
                        }

                        scanner.scanCategory(category, count -> {
                            if (card != null) {
                                SwingUtilities.invokeLater(() -> {
                                    card.updateScanProgress(count);
                                    statusLabel.setText("正在扫描: " + category.getDisplayName()
                                        + " (" + count + " 个文件)");
                                });
                            }
                        });

                        if (card != null) {
                            SwingUtilities.invokeLater(card::updateAfterScan);
                        }

                        int done = completed.incrementAndGet();
                        SwingUtilities.invokeLater(() ->
                            statusLabel.setText("扫描进度: " + done + "/" + total + " 项"));
                    }));
                }

                // Wait for all scans to complete
                for (var f : futures) {
                    try { f.get(); } catch (Exception ignored) {}
                }

                // Scan large files
                if (!scanner.isCancelled()) {
                    CleanCategory largeCat = categories.stream()
                        .filter(c -> c.getType() == CategoryType.LARGE_FILES)
                        .findFirst().orElse(null);

                    if (largeCat != null) {
                        CategoryCard largeCard = categoryCards.stream()
                            .filter(c -> c.getCategory() == largeCat)
                            .findFirst().orElse(null);

                        if (largeCard != null) {
                            largeCard.showScanning();
                        }

                        largeFileFinder.findLargeFiles(largeCat, count -> {
                            if (largeCard != null) {
                                largeCard.updateScanProgress(count);
                            }
                        }, selectedDrive);

                        if (largeCard != null) {
                            largeCard.updateAfterScan();
                        }

                        // Show large file results
                        if (!largeCat.getItems().isEmpty()) {
                            SwingUtilities.invokeLater(() -> {
                                largeFilePanel.populateFromCategory(largeCat);
                                largeFileSection.add(largeFilePanel, BorderLayout.CENTER);
                                largeFileSection.setVisible(true);
                                largeFileSection.revalidate();
                                largeFileSection.repaint();
                            });
                        }
                    }
                }

            } catch (Exception e) {
                SwingUtilities.invokeLater(() ->
                    statusLabel.setText("扫描出错: " + e.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    scanButton.setText("🔍  扫描垃圾文件");
                    scanButton.setBackground(BUTTON_SCAN);
                    scanButton.setEnabled(true);
                    cleanButton.setEnabled(true);
                    globalProgressBar.setIndeterminate(false);
                    globalProgressBar.setVisible(false);
                    if (!scanner.isCancelled()) {
                        statusLabel.setText("扫描完成");
                    }
                    updateTotalSize();
                    isScanning = false;
                });
            }
        });
    }

    // ===== CLEANUP =====
    private void startCleanup() {
        if (isCleaning) {
            cleanupManager.cancel();
            cleanButton.setText("🧹  一键清理");
            cleanButton.setBackground(BUTTON_CLEAN);
            cleanButton.setEnabled(true);
            statusLabel.setText("清理已取消");
            isCleaning = false;
            return;
        }

        // Sync large file selections
        if (largeFilePanel.hasData()) {
            CleanCategory largeCat = categories.stream()
                .filter(c -> c.getType() == CategoryType.LARGE_FILES)
                .findFirst().orElse(null);
            if (largeCat != null) {
                largeFilePanel.syncSelections(largeCat);
            }
        }

        // Count selected items
        long totalSelected = categories.stream()
            .filter(CleanCategory::isSelected)
            .flatMap(c -> c.getItems().stream())
            .filter(item -> item.isSelected())
            .count();

        if (totalSelected == 0) {
            JOptionPane.showMessageDialog(this,
                "没有选中任何要清理的项目。\n请先扫描并勾选要清理的类别。",
                "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "确定要清理 " + totalSelected + " 个文件吗？\n此操作不可撤销！",
            "确认清理", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.OK_OPTION) return;

        isCleaning = true;
        cleanButton.setText("⏹  取消清理");
        cleanButton.setBackground(BUTTON_CANCEL);
        scanButton.setEnabled(false);
        statusLabel.setText("正在清理...");
        globalProgressBar.setVisible(true);
        globalProgressBar.setIndeterminate(false);
        globalProgressBar.setValue(0);

        executor.submit(() -> {
            try {
                List<CleanCategory> selectedCats = categories.stream()
                    .filter(CleanCategory::isSelected)
                    .filter(c -> !c.getItems().isEmpty())
                    .toList();

                int totalItems = selectedCats.stream()
                    .mapToInt(c -> (int) c.getItems().stream().filter(item -> item.isSelected()).count())
                    .sum();

                var processedItems = new java.util.concurrent.atomic.AtomicInteger(0);
                long totalDeletedBytes = 0;
                int totalDeletedFiles = 0;
                int totalFailed = 0;

                for (CleanCategory category : selectedCats) {
                    if (cleanupManager.isCancelled()) break;

                    final var bytesHolder = new long[1]; // Mutable holder for progress
                    CleanupManager.CleanupResult result = cleanupManager.cleanCategory(category, progress -> {
                        int current = processedItems.addAndGet(1);
                        int pct = totalItems > 0 ? (int) ((double) current / totalItems * 100) : 0;
                        bytesHolder[0] = progress.deletedBytes();
                        SwingUtilities.invokeLater(() -> {
                            globalProgressBar.setValue(Math.min(pct, 100));
                            statusLabel.setText("清理中: " + current + "/" + totalItems +
                                " (" + CleanCategory.formatBytes(bytesHolder[0]) + ")");
                        });
                    });

                    totalDeletedBytes += result.deletedBytes();
                    totalDeletedFiles += result.deletedCount();
                    totalFailed += result.failedCount();

                    // Update card
                    CategoryCard card = categoryCards.stream()
                        .filter(c -> c.getCategory() == category)
                        .findFirst().orElse(null);
                    if (card != null) {
                        card.updateAfterScan();
                    }
                }

                // Show result
                final long finalBytes = totalDeletedBytes;
                final int finalFiles = totalDeletedFiles;
                final int finalFailed = totalFailed;

                SwingUtilities.invokeLater(() -> {
                    // Create a synthetic result for display
                    CleanupManager.CleanupResult summaryResult = new CleanupManager.CleanupResult(
                        finalFiles, finalBytes, finalFailed, new ArrayList<>()
                    );
                    ResultDialog dialog = new ResultDialog(MainWindow.this, summaryResult, "所有选中类别");
                    dialog.setVisible(true);

                    updateTotalSize();
                    // Hide large file section if cleaned
                    if (largeFilePanel.hasData()) {
                        largeFilePanel.clear();
                    }
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() ->
                    statusLabel.setText("清理出错: " + e.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    cleanButton.setText("🧹  一键清理");
                    cleanButton.setBackground(BUTTON_CLEAN);
                    cleanButton.setEnabled(true);
                    scanButton.setEnabled(true);
                    globalProgressBar.setVisible(false);
                    if (statusLabel.getText().startsWith("清理中")) {
                        statusLabel.setText("清理完成");
                    }
                    isCleaning = false;
                });
            }
        });
    }

    // ===== HELPERS =====
    private void updateTotalSize() {
        long total = 0;
        for (CleanCategory category : categories) {
            if (category.isSelected() && category.isScanned()) {
                for (var item : category.getItems()) {
                    if (item.isSelected()) {
                        total += item.getSizeBytes();
                    }
                }
            }
        }
        totalSizeLabel.setText("可清理: " + CleanCategory.formatBytes(total));
    }
}
