package com.procureflow.supplier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Stores uploads outside the web root under random names. Downloads always go through authorization. */
@Component
public class DocumentStorage {
    private final Path root;

    public DocumentStorage(@Value("${app.upload-dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    public String save(byte[] content) {
        String name = UUID.randomUUID().toString();
        try {
            Files.createDirectories(root);
            Files.write(root.resolve(name), content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return name;
    }

    public byte[] read(String name) {
        try {
            return Files.readAllBytes(root.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(root.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
