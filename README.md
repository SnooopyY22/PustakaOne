# PustakaOne - Spring Boot + Vaadin Flow

Hasil konversi fondasi dari project JSP/Servlet asli (`PustakaOne`). Keputusan arsitektur
yang dipakai (sudah disepakati):

- **Akses data**: tetap SQL manual (bukan JPA/Hibernate), dibungkus `JdbcTemplate` milik
  Spring supaya koneksi dikelola otomatis oleh `DataSource` -- SQL & aturan bisnis di DAO
  dipertahankan **sama persis** dengan versi asli.
- **Auth & role**: custom session-based, bukan Spring Security. Disimpan di `VaadinSession`
  lewat `SessionService`, dicek di setiap navigasi lewat `AccessControl` (pengganti
  `AuthFilter` + `RoleFilter`).
- **UI**: Vaadin Flow (Java murni, tanpa JSP/HTML terpisah). 1 View Java = 1 halaman.

## Yang sudah jadi (fondasi + 1 modul contoh utuh)

| Lama (JSP/Servlet)                          | Baru (Spring Boot + Vaadin)                                  |
|----------------------------------------------|----------------------------------------------------------------|
| `web.xml`, `DBConnection`                    | `application.properties` (DataSource auto-configured)         |
| Model POJO (`Buku`, `User`, dst.)            | Sama persis, dipindah apa adanya (tidak perlu berubah)         |
| `UserDao`, `BukuDao`, `KategoriDao` (JDBC)   | Versi `JdbcTemplate`, SQL sama persis (`dao/`)                  |
| `AuthServlet`                                | `AuthService` + `LoginView`                                    |
| `AuthFilter` + `RoleFilter`                  | `AccessControl` (`VaadinServiceInitListener` + `BeforeEnterEvent`) |
| `PasswordUtil` (jBCrypt)                     | Sama persis, tidak berubah                                     |
| `FileUploadUtil` (pakai `Part` servlet)      | Versi `InputStream`, dipakai bareng `Upload` Vaadin             |
| header.jsp / sidebar.jsp per halaman         | `MainLayout` (`AppLayout`, satu kali untuk semua View)          |
| `login.jsp`                                  | `LoginView`                                                     |
| `BukuServlet` + `admin/buku.jsp`             | **`BukuView`** -- contoh modul CRUD lengkap (Grid + Form + upload cover) |
| `AdminDashboardServlet` + `admin/dashboard.jsp` | `AdminDashboardView` (placeholder)                            |
| `DashboardServlet` (siswa) + `siswa/dashboard.jsp` | `SiswaDashboardView` (placeholder)                       |
| `GantiPasswordWajibServlet`                  | `GantiPasswordWajibView` (placeholder, logic form menyusul)      |

## Yang BELUM dikonversi (menyusul di batch berikutnya, ikuti pola `BukuView`)

Modul admin: Ebook, Kategori, User, Peminjaman, Pengembalian, Pembayaran (verifikasi), Laporan, Dashboard (statistik & buku populer).
Modul siswa: CariBuku, Ebook, BacaEbook, PinjamBuku, KembalikanBuku, Wishlist, Riwayat, Profil, Notifikasi, Pembayaran, Dashboard (isi), GantiPasswordWajib (form).

Pola konversinya selalu sama seperti `BukuView`:
1. DAO versi `JdbcTemplate` (copy SQL dari DAO asli, ganti `Connection`/`PreparedStatement` manual jadi `jdbc.query(...)`/`jdbc.update(...)`).
2. View Vaadin dengan `@Route(value = "...", layout = MainLayout.class)`, `implements AdminView` atau `SiswaView`.
3. `Grid` untuk list, `FormLayout`/field Vaadin untuk form, `ConfirmDialog` untuk konfirmasi hapus.
4. Tambahkan `RouterLink` barunya ke `MainLayout`.

## Cara menjalankan

1. Sesuaikan `src/main/resources/application.properties` dengan kredensial MySQL Anda
   (database `pustakaone` yang sudah ada, sama seperti versi JSP -- tidak ada perubahan skema).
2. `mvn spring-boot:run`
3. Buka `http://localhost:8080` -> otomatis ke halaman login.

> Catatan: project ini dibuat di sandbox tanpa akses ke Maven Central, jadi belum bisa
> di-`mvn package` untuk verifikasi build di sini. Jalankan `mvn clean package` di mesin
> Anda untuk build pertama kali -- kalau ada error kompilasi kecil (biasanya cuma import
> yang meleset), kabari saya dan saya perbaiki.

## File upload

- Cover buku/ebook & bukti bayar: `pustakaone.upload.public-dir` (default `./uploads/public`),
  di-serve lewat URL `/uploads/**` (lihat `WebConfig`).
- File PDF ebook: `pustakaone.upload.private-dir` (default `./uploads/private`), TIDAK
  di-serve sebagai static resource -- akses harus lewat kode Java (`FileUploadUtil.bukaFilePrivat`),
  sama seperti aturan folder privat di versi asli.
