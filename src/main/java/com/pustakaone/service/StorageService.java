package com.pustakaone.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.UUID;

@Service
public class StorageService {
    private final Path publicDir;
    private final Path privateDir;

    public StorageService(
            @Value("${pustakaone.upload.public-dir:./uploads/public}") String publicDir,
            @Value("${pustakaone.upload.private-dir:./uploads/private}") String privateDir) {
        this.publicDir = Paths.get(publicDir).toAbsolutePath().normalize();
        this.privateDir = Paths.get(privateDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.publicDir);
            Files.createDirectories(this.privateDir);
        } catch (IOException e) {
            throw new IllegalStateException("Folder upload tidak dapat dibuat.", e);
        }
    }

    public String savePublic(MultipartFile file, String subdir) {
        return save(file, publicDir.resolve(subdir), subdir);
    }

    public String savePrivate(MultipartFile file) {
        return save(file, privateDir, "");
    }

    private String save(MultipartFile file, Path directory, String ignored) {
        if (file == null || file.isEmpty()) return null;
        try {
            Files.createDirectories(directory);
            String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            String ext = "";
            int dot = original.lastIndexOf('.');
            if (dot >= 0) ext = original.substring(dot).toLowerCase();
            if (ext.length() > 10) throw new IllegalArgumentException("Ekstensi file tidak valid.");
            String name = UUID.randomUUID() + ext;
            Path target = directory.resolve(name).normalize();
            if (!target.startsWith(directory.toAbsolutePath().normalize())) {
                throw new SecurityException("Path file tidak valid.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return name;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan file.", e);
        }
    }

    public byte[] readPublic(String subdir, String name) {
        return read(publicDir.resolve(subdir), name);
    }

    public byte[] readPrivate(String name) {
        return read(privateDir, name);
    }

    private byte[] read(Path directory, String name) {
        if (name == null || name.isBlank()) return null;
        try {
            Path path = directory.resolve(name).normalize();
            if (!path.startsWith(directory.toAbsolutePath().normalize()) || !Files.exists(path)) return null;
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca file.", e);
        }
    }

    public void deletePublic(String subdir, String name) {
        delete(publicDir.resolve(subdir), name);
    }

    public void deletePrivate(String name) {
        delete(privateDir, name);
    }

    private void delete(Path directory, String name) {
        if (name == null || name.isBlank()) return;
        try {
            Path path = directory.resolve(name).normalize();
            if (path.startsWith(directory.toAbsolutePath().normalize())) Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }
}
