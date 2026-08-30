package com.pustakaone.security;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Menyajikan folder upload publik (cover buku/ebook, bukti bayar) lewat URL /uploads/**
 * supaya bisa langsung ditampilkan di <img> pada View.
 *
 * KENAPA PAKAI SERVLET SENDIRI (bukan WebMvcConfigurer.addResourceHandlers)?
 * Servlet Vaadin (SpringServlet) di-mapping ke pola "/*" -- pola wildcard ini
 * akan "mencaplok" SEMUA request, termasuk /uploads/**, SEBELUM sempat masuk
 * ke pipeline Spring MVC biasa (DispatcherServlet + WebMvcConfigurer). Jadi
 * konfigurasi resource handler lewat WebMvcConfigurer tidak pernah kepanggil
 * -- itulah kenapa foto selalu 404 walau path & file-nya sudah benar.
 *
 * Solusinya: daftarkan servlet terpisah yang secara EKSPLISIT diberi mapping
 * lebih spesifik ("/uploads/*"). Menurut aturan Servlet spec, mapping yang
 * lebih spesifik/panjang SELALU menang dibanding wildcard umum "/*", jadi
 * request ke /uploads/... otomatis ditangani servlet ini duluan, tidak akan
 * pernah sampai ke servlet Vaadin.
 */
@Configuration
public class WebConfig {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);

    @Bean
    public ServletRegistrationBean<HttpServlet> uploadsServletRegistration(
            @Value("${pustakaone.upload.public-dir}") String publicDir) {

        Path resolved = Paths.get(publicDir).toAbsolutePath().normalize();

        log.info("=== [PustakaOne] Folder upload publik yang benar-benar dibaca aplikasi: {}", resolved);
        log.info("=== [PustakaOne] Isi folder cover/: {}", listSubfolder(resolved, "cover"));
        log.info("=== [PustakaOne] Isi folder ebook-cover/: {}", listSubfolder(resolved, "ebook-cover"));

        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
                String pathInfo = req.getPathInfo(); // contoh: "/cover/xxx.jpeg"
                if (pathInfo == null || pathInfo.isBlank() || pathInfo.contains("..")) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                Path target = resolved.resolve(pathInfo.substring(1)).normalize();
                if (!target.startsWith(resolved) || !Files.isRegularFile(target)) {
                    log.warn("=== [PustakaOne] File cover tidak ditemukan di disk: {}", target);
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                String contentType = Files.probeContentType(target);
                resp.setContentType(contentType != null ? contentType : "application/octet-stream");
                resp.setContentLengthLong(Files.size(target));
                Files.copy(target, resp.getOutputStream());
                resp.getOutputStream().flush();
            }
        };

        ServletRegistrationBean<HttpServlet> registration = new ServletRegistrationBean<>(servlet, "/uploads/*");
        registration.setName("pustakaoneUploadsServlet");
        registration.setLoadOnStartup(1);
        return registration;
    }

    private String listSubfolder(Path base, String subfolder) {
        Path dir = base.resolve(subfolder);
        File[] files = dir.toFile().listFiles();
        if (files == null) return "(folder " + dir + " tidak ditemukan / kosong)";
        StringBuilder sb = new StringBuilder();
        for (File f : files) sb.append(f.getName()).append(", ");
        return sb.length() == 0 ? "(kosong)" : sb.toString();
    }
}
