package com.fyp.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class LocalFileStorage implements FileStorage {
    private final Map<String, byte[]> files = new HashMap<>();

    @Override
    public String saveFile(String projectId, String versionedFileName, byte[] content) {
        String key = escapePart(Objects.requireNonNull(projectId)) + "/" +
                escapePart(Objects.requireNonNull(versionedFileName));
        files.put(key, Objects.requireNonNull(content).clone());
        return key;
    }

    @Override
    public byte[] readFile(String storedKey) {
        byte[] content = files.get(storedKey);
        return content == null ? null : content.clone();
    }

    private static String escapePart(String value) {
        return value.replace("%", "%25").replace("/", "%2F").replace("\\", "%5C");
    }

    @Override
    public boolean deleteFile(String storedKey) {
        return files.remove(storedKey) != null;
    }
}
