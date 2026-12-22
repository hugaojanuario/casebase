package dev.casebase.knowledge.infra.storage;

public interface StorageService {

    void save(String key, byte[] content, String contentType);

    byte[] read(String key);

    void delete(String key);
}
