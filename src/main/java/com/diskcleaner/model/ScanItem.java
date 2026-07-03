package com.diskcleaner.model;

import java.io.File;
import java.nio.file.Path;

/**
 * Represents a single file or directory found during scanning.
 */
public class ScanItem {
    private final Path path;
    private final long sizeBytes;
    private final boolean isDirectory;
    private boolean selected;

    public ScanItem(Path path, long sizeBytes, boolean isDirectory) {
        this.path = path;
        this.sizeBytes = sizeBytes;
        this.isDirectory = isDirectory;
        this.selected = true;
    }

    public Path getPath() {
        return path;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public boolean isDirectory() {
        return isDirectory;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public String getFileName() {
        return path.getFileName().toString();
    }

    @Override
    public String toString() {
        return path.toString();
    }
}
