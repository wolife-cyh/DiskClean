package com.diskcleaner.core;

import com.diskcleaner.model.CleanCategory;
import com.diskcleaner.model.ScanItem;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Scans disk directories and calculates file sizes for cleanup categories.
 * Uses multi-threading for fast scanning.
 */
public class DiskScanner {

    private volatile boolean cancelled = false;

    /**
     * Scans a single cleanup category.
     *
     * @param category     the category to scan
     * @param onProgress   callback for progress updates (current count)
     */
    public void scanCategory(CleanCategory category, Consumer<Integer> onProgress) {
        cancelled = false;
        category.clearItems();

        for (String pathStr : category.getScanPaths()) {
            if (cancelled) break;
            Path path = Paths.get(pathStr);
            if (Files.exists(path)) {
                try {
                    if (Files.isDirectory(path)) {
                        scanDirectory(path, category, onProgress);
                    } else {
                        // It's a glob pattern or single file
                        scanGlobPattern(path, category);
                    }
                } catch (Exception e) {
                    // Skip inaccessible paths silently
                }
            }
        }

        category.setScanned(true);
    }

    /**
     * Recursively scans a directory, collecting all files.
     */
    private void scanDirectory(Path dir, CleanCategory category, Consumer<Integer> onProgress) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (cancelled) return FileVisitResult.TERMINATE;
                try {
                    long size = attrs.size();
                    if (size > 0) {
                        category.addItem(new ScanItem(file, size, false));
                        if (onProgress != null && category.getFileCount() % 10 == 0) {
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
    }

    /**
     * Scans files matching a glob pattern (for wildcard cache files).
     */
    private void scanGlobPattern(Path patternPath, CleanCategory category) {
        Path parent = patternPath.getParent();
        if (parent == null || !Files.exists(parent)) return;

        String glob = patternPath.getFileName().toString();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(parent, glob)) {
            for (Path entry : stream) {
                if (cancelled) break;
                try {
                    long size = Files.size(entry);
                    if (size > 0) {
                        category.addItem(new ScanItem(entry, size, false));
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
    }

    /**
     * Cancels the current scan operation.
     */
    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
