package com.diskcleaner.model;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a cleanup category (e.g., Temp files, Recycle Bin, etc.)
 */
public class CleanCategory {

    public enum CategoryType {
        RECYCLE_BIN("回收站", "🗑️", "清空各盘回收站中的文件"),
        WINDOWS_TEMP("Windows 临时文件", "📁", "系统盘 Windows\\Temp 目录下的临时文件"),
        USER_TEMP("用户临时文件", "👤", "%TEMP% 目录下的临时文件（系统盘）"),
        BROWSER_CACHE("浏览器缓存", "🌐", "Chrome / Edge / Firefox 浏览器缓存（系统盘）"),
        WINDOWS_UPDATE("Windows 更新缓存", "🔄", "系统盘 Windows\\SoftwareDistribution\\Download"),
        PREFETCH("预读取文件", "⚡", "系统盘 Windows\\Prefetch 目录"),
        WINDOWS_LOGS("Windows 日志文件", "📋", "系统盘 Windows\\Logs 和 System32\\LogFiles"),
        THUMBNAIL_CACHE("缩略图缓存", "🖼️", "资源管理器缩略图缓存（系统盘）"),
        D3D_CACHE("DirectX 着色器缓存", "📦", "Direct3D 着色器缓存文件（系统盘）"),
        LARGE_FILES("大文件扫描", "🔍", "扫描并列出当前盘的大文件 (>100MB)");

        private final String displayName;
        private final String icon;
        private final String description;

        CategoryType(String displayName, String icon, String description) {
            this.displayName = displayName;
            this.icon = icon;
            this.description = description;
        }

        public String getDisplayName() { return displayName; }
        public String getIcon() { return icon; }
        public String getDescription() { return description; }
    }

    private final CategoryType type;
    private final String driveRoot;
    private long totalSizeBytes;
    private long fileCount;
    private boolean selected;
    private boolean scanned;
    private final List<ScanItem> items;
    private final List<String> scanPaths;

    /**
     * Creates a CleanCategory targeting the specified drive root (e.g., "C:\\").
     */
    public CleanCategory(CategoryType type, String driveRoot) {
        this.type = type;
        this.driveRoot = driveRoot != null ? driveRoot : "C:\\";
        this.totalSizeBytes = 0;
        this.fileCount = 0;
        this.selected = (type != CategoryType.LARGE_FILES);
        this.scanned = false;
        this.items = new ArrayList<>();
        this.scanPaths = resolveScanPaths(type);
    }

    /**
     * Backward-compatible constructor defaulting to C: drive.
     */
    public CleanCategory(CategoryType type) {
        this(type, "C:\\");
    }

    /**
     * Resolves the actual file system paths for this category.
     *
     * Key design:
     * - Windows system categories (Temp, Update, Prefetch, Logs) always target
     *   the system drive (where Windows is installed), because they only exist there.
     * - User profile categories use environment variables which naturally resolve
     *   to the system drive.
     * - RECYCLE_BIN and LARGE_FILES are per-drive and follow the user's selection.
     */
    private List<String> resolveScanPaths(CategoryType type) {
        List<String> paths = new ArrayList<>();
        String userHome = System.getProperty("user.home");
        String localAppData = System.getenv("LOCALAPPDATA");
        // Detect the system drive (e.g., "C:"), add trailing backslash
        String sysDrive = System.getenv("SystemDrive");
        String systemDrive = (sysDrive != null ? sysDrive : "C:") + "\\";

        switch (type) {
            case RECYCLE_BIN:
                // Recycle bin follows the selected drive
                paths.add(driveRoot + "$Recycle.Bin");
                // Also add other drives' recycle bins for completeness
                for (File root : File.listRoots()) {
                    String p = root.getPath() + "$Recycle.Bin";
                    if (!paths.contains(p)) {
                        paths.add(p);
                    }
                }
                break;
            case WINDOWS_TEMP:
                // Windows folder always lives on the system drive
                paths.add(systemDrive + "Windows\\Temp");
                break;
            case USER_TEMP:
                String tmp = System.getProperty("java.io.tmpdir");
                paths.add(tmp != null ? tmp : systemDrive + "Users\\" + System.getProperty("user.name") + "\\AppData\\Local\\Temp");
                // Also scan the selected drive's Temp folder if it differs from the system temp
                if (!driveRoot.equalsIgnoreCase(systemDrive)) {
                    paths.add(driveRoot + "Temp");
                }
                break;
            case BROWSER_CACHE:
                if (localAppData != null) {
                    paths.add(localAppData + "\\Google\\Chrome\\User Data\\Default\\Cache\\Cache_Data");
                    paths.add(localAppData + "\\Microsoft\\Edge\\User Data\\Default\\Cache\\Cache_Data");
                    paths.add(localAppData + "\\Mozilla\\Firefox\\Profiles");
                }
                break;
            case WINDOWS_UPDATE:
                // Windows Update cache is only on the system drive
                paths.add(systemDrive + "Windows\\SoftwareDistribution\\Download");
                break;
            case PREFETCH:
                // Prefetch is only on the system drive
                paths.add(systemDrive + "Windows\\Prefetch");
                break;
            case WINDOWS_LOGS:
                // Windows logs are only on the system drive
                paths.add(systemDrive + "Windows\\Logs");
                paths.add(systemDrive + "Windows\\System32\\LogFiles");
                break;
            case THUMBNAIL_CACHE:
                if (localAppData != null) {
                    paths.add(localAppData + "\\Microsoft\\Windows\\Explorer\\thumbcache_*.db");
                }
                break;
            case D3D_CACHE:
                if (localAppData != null) {
                    paths.add(localAppData + "\\D3DSCache");
                }
                // Also check NVIDIA cache
                if (localAppData != null) {
                    paths.add(localAppData + "\\NVIDIA\\DXCache");
                }
                break;
            case LARGE_FILES:
                // Large files scan is handled separately by LargeFileFinder
                break;
        }
        return paths;
    }

    // Getters and setters
    public CategoryType getType() { return type; }
    public String getDriveRoot() { return driveRoot; }
    public String getDisplayName() { return type.getDisplayName(); }
    public String getIcon() { return type.getIcon(); }
    public String getDescription() { return type.getDescription(); }
    public long getTotalSizeBytes() { return totalSizeBytes; }
    public void setTotalSizeBytes(long totalSizeBytes) { this.totalSizeBytes = totalSizeBytes; }
    public long getFileCount() { return fileCount; }
    public void setFileCount(long fileCount) { this.fileCount = fileCount; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
    public boolean isScanned() { return scanned; }
    public void setScanned(boolean scanned) { this.scanned = scanned; }
    public List<ScanItem> getItems() { return items; }
    public List<String> getScanPaths() { return scanPaths; }

    public void addItem(ScanItem item) {
        items.add(item);
        totalSizeBytes += item.getSizeBytes();
        fileCount++;
    }

    public void clearItems() {
        items.clear();
        totalSizeBytes = 0;
        fileCount = 0;
        scanned = false;
    }

    /**
     * Returns a human-readable size string.
     */
    public String getFormattedSize() {
        return formatBytes(totalSizeBytes);
    }

    /**
     * Utility method to format byte sizes into human-readable form.
     */
    public static String formatBytes(long bytes) {
        if (bytes == 0) return "0 B";
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = 0;
        double size = bytes;
        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }
        if (unitIndex == 0) {
            return bytes + " B";
        }
        return String.format("%.2f %s", size, units[unitIndex]);
    }
}
