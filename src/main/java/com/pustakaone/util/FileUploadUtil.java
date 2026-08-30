package com.pustakaone.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Utility untuk menyimpan file upload ke disk.
 * Versi Vaadin/Spring: tidak lagi pakai jakarta.servlet.http.Part (khusus servlet),
 * tapi InputStream biasa -- cocok dipakai bareng komponen Upload milik Vaadin
 * (MemoryBuffer/receiveUpload memberi InputStream).
 *
 * Tetap ada 2 kategori penyimpanan, sama seperti versi JSP asli:
 *  - PUBLIK (simpanFilePublik): folder di luar classpath yang di-serve sebagai
 *    static resource lewat WebConfig (lihat mapping /uploads/**). Dipakai untuk
 *    cover buku/ebook dan bukti pembayaran.
 *  - PRIVAT (simpanFilePrivat): folder terpisah yang TIDAK dipetakan sebagai
 *    static resource, jadi tidak bisa diakses langsung lewat URL. Dipakai khusus
 *    file PDF ebook -- akses hanya lewat kode Java yang mengecek kepemilikan dulu.
 */
@Component
public class FileUploadUtil {

    private final Path publicDir;
    private final Path privateDir;

    public FileUploadUtil(
            @Value("${pustakaone.upload.public-dir}") String publicDir,
            @Value("${pustakaone.upload.private-dir}") String privateDir) {
        this.publicDir = Paths.get(publicDir).toAbsolutePath().normalize();
        this.privateDir = Paths.get(privateDir).toAbsolutePath().normalize();
    }

    /** Simpan file ke folder publik, di bawah {publicDir}/{subfolder}. Return nama file baru, atau null kalau tidak ada file. */
    public String simpanFilePublik(InputStream input, String namaFileAsli, String subfolder) throws IOException {
        if (input == null || namaFileAsli == null || namaFileAsli.trim().isEmpty()) {
            return null;
        }

        String namaFileBaru = namaFileUnik(namaFileAsli);
        Path folderTujuan = publicDir.resolve(subfolder);
        Files.createDirectories(folderTujuan);

        Path fileTujuan = folderTujuan.resolve(namaFileBaru);
        try (input) {
            Files.copy(input, fileTujuan, StandardCopyOption.REPLACE_EXISTING);
        }

        return namaFileBaru;
    }

    /** Hapus file dari folder publik. */
    public void hapusFilePublik(String namaFile, String subfolder) {
        if (namaFile == null || namaFile.trim().isEmpty()) return;
        try {
            Files.deleteIfExists(publicDir.resolve(subfolder).resolve(namaFile));
        } catch (IOException ignored) {
        }
    }

    /** Simpan file ke folder PRIVAT (di luar mapping static resource, tidak bisa diakses langsung lewat URL). */
    public String simpanFilePrivat(InputStream input, String namaFileAsli) throws IOException {
        if (input == null || namaFileAsli == null || namaFileAsli.trim().isEmpty()) {
            return null;
        }

        String namaFileBaru = namaFileUnik(namaFileAsli);
        Files.createDirectories(privateDir);

        Path fileTujuan = privateDir.resolve(namaFileBaru);
        try (input) {
            Files.copy(input, fileTujuan, StandardCopyOption.REPLACE_EXISTING);
        }

        return namaFileBaru;
    }

    public void hapusFilePrivat(String namaFile) {
        if (namaFile == null || namaFile.trim().isEmpty()) return;
        try {
            Files.deleteIfExists(privateDir.resolve(namaFile));
        } catch (IOException ignored) {
        }
    }

    /** Buka file privat untuk dibaca -- dipakai fitur BacaEbook setelah cek akses berhasil. */
    public InputStream bukaFilePrivat(String namaFile) throws IOException {
        return Files.newInputStream(privateDir.resolve(namaFile));
    }

    /** URL publik untuk ditampilkan di UI (dipetakan lewat WebConfig ke publicDir).
     *  Mengecek dulu apakah filenya benar-benar ada di disk -- kalau tidak ada,
     *  return null supaya UI jatuh ke tampilan fallback (bukan ikon gambar rusak). */
    public String urlPublik(String namaFile, String subfolder) {
        if (namaFile == null || namaFile.trim().isEmpty()) return null;
        Path fileDiDisk = publicDir.resolve(subfolder).resolve(namaFile);
        if (!Files.exists(fileDiDisk)) {
            return null;
        }
        return "/uploads/" + subfolder + "/" + namaFile;
    }

    private String namaFileUnik(String namaAsli) {
        String ekstensi = "";
        int titik = namaAsli.lastIndexOf('.');
        if (titik >= 0) {
            ekstensi = namaAsli.substring(titik);
        }
        return UUID.randomUUID() + ekstensi;
    }
}
