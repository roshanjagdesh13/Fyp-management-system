package com.fyp.storage;

import java.util.HashMap;
import java.util.Map;

public class LocalFileStorage implements FileStorage {
    private final Map<String, byte[]> files = new HashMap<>();

    @Override
    public String saveFile(String projectId, String versionedFileName, byte[] content) {
        String key = projectId + "/" + versionedFileName;
        files.put(key, content);
        return key;
    }

    @Override
    public byte[] readFile(String storedKey) {
        return files.get(storedKey);
    }

    @Override
    public boolean deleteFile(String storedKey) {
        return files.remove(storedKey) != null;
    }
}
