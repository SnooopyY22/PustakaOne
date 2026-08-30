package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Pembayaran;
import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PembayaranDao {

    private final AksesEbookDao aksesEbookDao = new AksesEbookDao();
    private final NotifikasiDao notifikasiDao = new NotifikasiDao();

    /** Siswa mengajukan pembayaran (upload bukti transfer). Status awal selalu 'Pending'. */
    public void ajukan(int idUser, int idEbook, String metode, double jumlah, String buktiPembayaran) {
        if (!"QRIS".equals(metode) && !"Transfer Bank".equals(metode)) {
            throw new IllegalArgumentException("Metode pembayaran hanya QRIS atau Transfer Bank.");
        }

        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah pembayaran harus lebih dari 0.");
        }

        String sql = "INSERT INTO pembayaran (id_user, id_ebook, tanggal, metode_pembayaran, jumlah, status, bukti_pembayaran) " +
                "VALUES (?, ?, NOW(), ?, ?, 'Pending', ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setInt(2, idEbook);
            ps.setString(3, metode);
            ps.setDouble(4, jumlah);
            ps.setString(5, buktiPembayaran);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengajukan pembayaran: " + e.getMessage(), e);
        }
    }

    /** Antrian pembayaran yang belum diverifikasi admin, terlama duluan. */
    public List<Pembayaran> findPending() {
        String sql = "SELECT p.*, u.nama_lengkap, e.judul " +
                "FROM pembayaran p " +
                "JOIN user u ON p.id_user = u.id_user " +
                "JOIN ebook e ON p.id_ebook = e.id_ebook " +
                "WHERE p.status = 'Pending' " +
                "ORDER BY p.tanggal ASC";
        return jalankanQueryList(sql);
    }

    /** Seluruh riwayat pembayaran (semua status), dipakai admin lihat histori lengkap. */
    public List<Pembayaran> findAll() {
        String sql = "SELECT p.*, u.nama_lengkap, e.judul " +
                "FROM pembayaran p " +
                "JOIN user u ON p.id_user = u.id_user " +
                "JOIN ebook e ON p.id_ebook = e.id_ebook " +
                "ORDER BY p.tanggal DESC";
        return jalankanQueryList(sql);
    }

    /**
     * Cek status pembayaran TERAKHIR milik siswa untuk 1 ebook tertentu.
     * Dipakai di halaman detail ebook siswa, supaya kalau masih Pending bisa
     * ditampilkan "menunggu verifikasi", bukan tombol Beli lagi.
     * Return null kalau belum pernah mengajukan pembayaran sama sekali untuk ebook ini.
     */
    public Pembayaran findTerakhirByUserDanEbook(int idUser, int idEbook) {
        String sql = "SELECT p.*, u.nama_lengkap, e.judul " +
                "FROM pembayaran p " +
                "JOIN user u ON p.id_user = u.id_user " +
                "JOIN ebook e ON p.id_ebook = e.id_ebook " +
                "WHERE p.id_user = ? AND p.id_ebook = ? " +
                "ORDER BY p.tanggal DESC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setInt(2, idEbook);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal cek status pembayaran: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * ADMIN menyetujui pembayaran. Transaksi mencakup 2 operasi atomik:
     *   1. Update status pembayaran jadi 'Berhasil' + catat siapa & kapan verifikasi
     *   2. Berikan akses baca ebook ke siswa (insert ke akses_ebook)
     */
    public void approve(int idPembayaran, int idAdmin) {
        String sqlCek = "SELECT pb.id_user, pb.id_ebook, pb.status, e.judul " +
                "FROM pembayaran pb JOIN ebook e ON pb.id_ebook = e.id_ebook " +
                "WHERE pb.id_pembayaran = ? FOR UPDATE";
        String sqlUpdate = "UPDATE pembayaran SET status = 'Berhasil', verified_by = ?, verified_at = NOW() WHERE id_pembayaran = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int idUser, idEbook;
            String judul;
            try (PreparedStatement ps = conn.prepareStatement(sqlCek)) {
                ps.setInt(1, idPembayaran);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("Data pembayaran tidak ditemukan.");
                    }
                    if (!"Pending".equals(rs.getString("status"))) {
                        throw new IllegalStateException("Pembayaran ini sudah diproses sebelumnya.");
                    }
                    idUser = rs.getInt("id_user");
                    idEbook = rs.getInt("id_ebook");
                    judul = rs.getString("judul");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setInt(1, idAdmin);
                ps.setInt(2, idPembayaran);
                ps.executeUpdate();
            }

            aksesEbookDao.berikanAkses(conn, idUser, idEbook);

            conn.commit();

            notifikasiDao.buat(idUser, "pembayaran_berhasil",
                    "Pembayaran e-book '" + judul + "' disetujui. Selamat membaca!");

        } catch (IllegalStateException e) {
            rollbackDiam(conn);
            throw e;
        } catch (SQLException e) {
            rollbackDiam(conn);
            throw new RuntimeException("Gagal approve pembayaran: " + e.getMessage(), e);
        } finally {
            tutupDiam(conn);
        }
    }

    /** ADMIN menolak pembayaran (misal bukti transfer tidak valid/tidak sesuai nominal). */
    public void reject(int idPembayaran, int idAdmin) {
        String sql = "UPDATE pembayaran SET status = 'Gagal', verified_by = ?, verified_at = NOW() " +
                "WHERE id_pembayaran = ? AND status = 'Pending'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idAdmin);
            ps.setInt(2, idPembayaran);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Pembayaran tidak ditemukan atau sudah diproses sebelumnya.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menolak pembayaran: " + e.getMessage(), e);
        }
    }

    private List<Pembayaran> jalankanQueryList(String sql) {
        List<Pembayaran> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data pembayaran: " + e.getMessage(), e);
        }
        return list;
    }

    private Pembayaran mapRow(ResultSet rs) throws SQLException {
        Pembayaran p = new Pembayaran();
        p.setIdPembayaran(rs.getInt("id_pembayaran"));
        p.setIdUser(rs.getInt("id_user"));
        p.setIdEbook(rs.getInt("id_ebook"));
        p.setMetodePembayaran(rs.getString("metode_pembayaran"));
        p.setJumlah(rs.getDouble("jumlah"));
        p.setStatus(rs.getString("status"));
        p.setBuktiPembayaran(rs.getString("bukti_pembayaran"));
        p.setNamaSiswa(rs.getString("nama_lengkap"));
        p.setJudulEbook(rs.getString("judul"));

        Timestamp tanggal = rs.getTimestamp("tanggal");
        if (tanggal != null) p.setTanggal(tanggal.toLocalDateTime());

        Timestamp verifiedAt = rs.getTimestamp("verified_at");
        if (verifiedAt != null) p.setVerifiedAt(verifiedAt.toLocalDateTime());

        return p;
    }

    private void rollbackDiam(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void tutupDiam(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
