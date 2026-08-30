# PustakaOne JSP -> Vaadin Flow

Project ini adalah hasil migrasi UI/flow dari JSP + Servlet ke Vaadin Flow + Spring Boot.

## Struktur yang dipakai

- `src/main/java/com/pustakaone/model` -> model dari project JSP
- `src/main/java/com/pustakaone/dao` -> DAO JDBC dari project JSP, tetap memakai SQL yang sama
- `src/main/java/com/pustakaone/views/login` -> login
- `src/main/java/com/pustakaone/views/admin` -> seluruh halaman admin
- `src/main/java/com/pustakaone/views/siswa` -> seluruh halaman siswa
- `src/main/java/com/pustakaone/security` -> session dan proteksi route
- `src/main/java/com/pustakaone/service` -> autentikasi dan storage
- `src/main/resources/db.properties` -> koneksi database
- `src/main/resources/application.properties` -> konfigurasi Spring/Vaadin/upload

## Cara memasang ke project `pustakaone-vaadin`

1. Backup project lama.
2. Ekstrak ZIP.
3. Jika memakai folder project hasil ZIP ini, langsung buka folder `PustakaOne-Vaadin-Migrated`.
4. Jika ingin menimpa project Vaadin yang sudah ada:
   - copy seluruh `src/main/java/com/pustakaone` dari ZIP ke:
     `PROJECT_VAADIN/src/main/java/com/pustakaone`
   - copy `src/main/resources/application.properties`
     ke:
     `PROJECT_VAADIN/src/main/resources/application.properties`
   - copy `src/main/resources/db.properties`
     ke:
     `PROJECT_VAADIN/src/main/resources/db.properties`
   - copy `src/main/resources/META-INF/resources/assets`
     ke:
     `PROJECT_VAADIN/src/main/resources/META-INF/resources/assets`
   - **copy folder `uploads/` (PENTING, sering kelewat!)**
     ke:
     `PROJECT_VAADIN/uploads/`
     Folder ini berisi file cover buku/ebook yang sebenarnya dipakai aplikasi
     (dibaca lewat `pustakaone.upload.public-dir=./uploads/public` di
     `application.properties`). Kalau folder ini tidak ikut di-copy, semua
     `<img>` cover akan 404 walaupun kode dan `assets/` sudah benar, karena
     `assets/img/cover` (peninggalan versi JSP) dan `uploads/public/cover`
     (yang benar-benar dibaca aplikasi Vaadin) adalah folder yang BERBEDA.
   - copy `src/main/resources/pustakaone-file-privat`
     jika ingin mempertahankan PDF lama.

## Database

Database yang digunakan:
`pustakaone`

Default:
- host: localhost
- port: 3306
- username: root
- password: kosong

Jika berbeda, edit `src/main/resources/db.properties` dan `application.properties`.

## Upload

File publik:
`./uploads/public`

Subfolder:
- `cover`
- `ebook-cover`
- `bukti-bayar`

PDF ebook:
`./uploads/private`

PDF sengaja tidak dibuat static resource. View `BacaEbookView` melakukan pengecekan `akses_ebook` sebelum memberikan StreamResource.

## Menjalankan

Dari root project:

```text
mvn clean spring-boot:run
```

atau:

```text
mvn clean package
java -jar target/pustakaone-vaadin.jar
```

Buka:

```text
http://localhost:8080/login
```

## Catatan

Migrasi ini tidak lagi menggunakan:
- JSP
- JSTL
- HttpServlet
- web.xml untuk routing aplikasi

Routing dilakukan oleh `@Route` Vaadin.

DAO masih menggunakan JDBC manual agar struktur SQL dan database project JSP tetap dapat dipakai tanpa migrasi JPA/Hibernate.
