package com.fyp.storage;

public interface FileStorage {
    String saveFile(String projectId, String versionedFileName, byte[] content);
    byte[] readFile(String storedKey);
    boolean deleteFile(String storedKey);
}
