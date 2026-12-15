package com.fyp.service;

public class VersionManager {
    public int nextVersion(int currentVersion) {
        return Math.max(0, currentVersion) + 1;
    }

    public String originalName(String versionedFileName, int version) {
        int dotIndex = versionedFileName.lastIndexOf('.');
        int extensionStart = dotIndex > 0 ? dotIndex : versionedFileName.length();
        String stem = versionedFileName.substring(0, extensionStart);
        String suffix = "_v" + version;
        if (!stem.endsWith(suffix)) return versionedFileName;
        return stem.substring(0, stem.length() - suffix.length())
                + versionedFileName.substring(extensionStart);
    }

    public String buildVersionedFileName(String originalFileName, int version) {
        String sanitized = (originalFileName == null || originalFileName.isBlank())
                ? "deliverable.pdf"
                : originalFileName.trim();
        int dotIndex = sanitized.lastIndexOf('.');
        if (dotIndex > 0) {
            String base = sanitized.substring(0, dotIndex);
            String ext = sanitized.substring(dotIndex);
            return base + "_v" + version + ext;
        }
        return sanitized + "_v" + version;
    }
}
