package com.diskcleaner.core;

import com.diskcleaner.model.CleanCategory;
import com.diskcleaner.model.ScanItem;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Manages the cleanup (deletion) of scanned files.
 */
public class CleanupManager {

    private volatile boolean cancelled = false;

    /**
     * Performs cleanup for a single category by deleting all selected items.
     *
     * @param category   the category to clean
     * @param onProgress callback with (deleted count, deleted bytes, current file name)
     * @return a CleanupResult with summary statistics
     */
    public CleanupResult cleanCategory(CleanCategory category,
                                        Consumer<CleanupProgress> onProgress) {
        cancelled = false;
        long deletedBytes = 0;
        int deletedCount = 0;
        int failedCount = 0;
        List<String> failedFiles = new ArrayList<>();

        List<ScanItem> items = new ArrayList<>(category.getItems());

        for (int i = 0; i < items.size(); i++) {
            if (cancelled) break;

            ScanItem item = items.get(i);
            if (!item.isSelected()) continue;

            boolean success = deleteFileOrDir(item.getPath());
            if (success) {
                deletedBytes += item.getSizeBytes();
                deletedCount++;
            } else {
                failedCount++;
                if (failedFiles.size() < 10) {
                    failedFiles.add(item.getFileName());
                }
            }

            if (onProgress != null) {
                onProgress.accept(new CleanupProgress(
                    deletedCount, deletedBytes, item.getFileName(), i + 1, items.size()
                ));
            }
        }

        if (deletedCount > 0 || failedCount == 0) {
            category.clearItems();
        }

        return new CleanupResult(deletedCount, deletedBytes, failedCount, failedFiles);
    }

    /**
     * Deletes a file or directory recursively.
     */
    private boolean deleteFileOrDir(Path path) {
        try {
            if (Files.isDirectory(path)) {
                Files.walkFileTree(path, new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        Files.delete(file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                        Files.delete(dir);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                });
            } else {
                Files.delete(path);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * Progress information during cleanup.
     */
    public record CleanupProgress(int deletedCount, long deletedBytes,
                                   String currentFile, int current, int total) {}

    /**
     * Result of a cleanup operation.
     */
    public record CleanupResult(int deletedCount, long deletedBytes,
                                 int failedCount, List<String> failedFiles) {
        public String getFormattedSize() {
            return CleanCategory.formatBytes(deletedBytes);
        }
    }
}
