package com.diskcleaner.core;

import com.diskcleaner.model.CleanCategory;
import com.diskcleaner.model.ScanItem;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.function.Consumer;

/**
 * Finds large files on the selected drive (>100MB by default).
 */
public class LargeFileFinder {

    private volatile boolean cancelled = false;
    private static final long MIN_FILE_SIZE = 100L * 1024 * 1024; // 100MB

    /**
     * Scans for large files on the specified drive.
     *
     * @param category   the LARGE_FILES category to populate
     * @param onProgress callback with current count of found files
     * @param driveRoot  the drive root to scan (e.g., "C:\\" or "D:\\")
     */
    public void findLargeFiles(CleanCategory category, Consumer<Integer> onProgress, String driveRoot) {
        cancelled = false;
        category.clearItems();

        String drive = driveRoot != null ? driveRoot : "C:\\";
        Path startPath = Paths.get(drive);
        String userHome = System.getProperty("user.home");

        // Skip these directories entirely for performance
        var skipDirs = new java.util.HashSet<String>();
        skipDirs.add("Windows");
        skipDirs.add("Program Files");
        skipDirs.add("Program Files (x86)");
        skipDirs.add("ProgramData");

        // Determine scan roots based on the selected drive
        java.util.List<Path> roots = new java.util.ArrayList<>();
        roots.add(Paths.get(drive));

        // Also scan user home if it's on a different drive (always useful)
        Path userHomePath = Paths.get(userHome);
        if (!userHomePath.getRoot().equals(startPath.getRoot())) {
            roots.add(userHomePath);
        }

        for (Path root : roots) {
            if (cancelled) break;
            if (!Files.exists(root)) continue;

            try {
                Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                        if (cancelled) return FileVisitResult.TERMINATE;

                        // Skip system directories from the root level
                        if (dir.getParent() != null && dir.getParent().equals(root)) {
                            String dirName = dir.getFileName().toString();
                            if (skipDirs.contains(dirName)) {
                                return FileVisitResult.SKIP_SUBTREE;
                            }
                        }

                        // Skip hidden directories
                        try {
                            if (Files.isHidden(dir)) {
                                return FileVisitResult.SKIP_SUBTREE;
                            }
                        } catch (IOException ignored) {}

                        // Skip node_modules and .git everywhere
                        String name = dir.getFileName().toString();
                        if (name.equals("node_modules") || name.equals(".git")) {
                            return FileVisitResult.SKIP_SUBTREE;
                        }

                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        if (cancelled) return FileVisitResult.TERMINATE;
                        try {
                            long size = attrs.size();
                            if (size >= MIN_FILE_SIZE) {
                                ScanItem item = new ScanItem(file, size, false);
                                item.setSelected(false); // Large files not auto-selected for deletion
                                category.addItem(item);
                                if (onProgress != null) {
                                    onProgress.accept((int) category.getFileCount());
                                }
                            }
                        } catch (Exception ignored) {}
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                });
            } catch (Exception ignored) {}
        }

        // Sort by size descending
        category.getItems().sort((a, b) -> Long.compare(b.getSizeBytes(), a.getSizeBytes()));
        category.setScanned(true);
    }

    public void cancel() {
        cancelled = true;
    }
}
