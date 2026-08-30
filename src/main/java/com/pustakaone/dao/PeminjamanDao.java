package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Peminjaman;
import com.pustakaone.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PeminjamanDao {

    private final NotifikasiDao notifikasiDao = new NotifikasiDao();

    // =========================================================
    // SISWA: ajukan pinjam
    // =========================================================

    /**
     * Siswa mengajukan peminjaman. TIDAK mengurangi stok dan TIDAK mengecek stok
     * di titik ini -- ini murni "permintaan", stok baru berkurang setelah admin ACC
     * (karena admin yang memverifikasi serah terima buku fisik).
     * Boleh ada beberapa siswa mengajukan buku yang sama sekaligus; admin yang
     * menentukan siapa dapat lewat ACC/Tolak berdasarkan stok yang benar-benar ada.
     *
     * @throws IllegalStateException kalau siswa masih punya pengajuan/peminjaman aktif untuk buku yang sama
     */
    public void ajukanPinjam(int idUser, int idBuku) {
        String sqlCekAktif = "SELECT COUNT(*) FROM peminjaman WHERE id_user = ? AND id_buku = ? " +
                "AND status IN ('Pengajuan','Dipinjam','Terlambat','PengajuanKembali')";
        String sqlInsert = "INSERT INTO peminjaman (id_user, id_buku, tanggal_pinjam, jatuh_tempo, status) " +
                "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL 7 DAY), 'Pengajuan')";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlCekAktif)) {
                ps.setInt(1, idUser);
                ps.setInt(2, idBuku);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IllegalStateException("Kamu masih punya pengajuan/peminjaman aktif untuk buku ini.");
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                ps.setInt(1, idUser);
                ps.setInt(2, idBuku);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengajukan peminjaman: " + e.getMessage(), e);
        }
    }

    // =========================================================
    // ADMIN: proses pengajuan pinjam
    // =========================================================

    /**
     * Admin menyetujui pengajuan peminjaman -- titik ini yang BENERAN mengurangi stok,
     * karena artinya buku fisik sudah diserahkan ke siswa. Transaksi mencakup:
     *   1. Cek & kunci stok buku (FOR UPDATE) -- kalau ternyata 0, admin harus Tolak, bukan ACC
     *   2. Update status jadi 'Dipinjam', reset tanggal_pinjam & jatuh_tempo mulai dari sekarang
     *   3. Kurangi stok_tersedia
     */
    public void accPinjam(int idPeminjaman) {
        String sqlCekPengajuan = "SELECT p.id_buku, p.status, p.id_user, b.judul " +
                "FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku " +
                "WHERE p.id_peminjaman = ? FOR UPDATE";
        String sqlCekStok = "SELECT stok_tersedia FROM buku WHERE id_buku = ? FOR UPDATE";
        String sqlUpdatePeminjaman = "UPDATE peminjaman SET status = 'Dipinjam', tanggal_pinjam = NOW(), " +
                "jatuh_tempo = DATE_ADD(NOW(), INTERVAL 7 DAY) WHERE id_peminjaman = ?";
        String sqlKurangiStok = "UPDATE buku SET stok_tersedia = stok_tersedia - 1 WHERE id_buku = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int idBuku;
            int idUser;
            String judul;
            try (PreparedStatement ps = conn.prepareStatement(sqlCekPengajuan)) {
                ps.setInt(1, idPeminjaman);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("Pengajuan tidak ditemukan.");
                    }
                    if (!"Pengajuan".equals(rs.getString("status"))) {
                        throw new IllegalStateException("Pengajuan ini sudah diproses sebelumnya.");
                    }
                    idBuku = rs.getInt("id_buku");
                    idUser = rs.getInt("id_user");
                    judul = rs.getString("judul");
                }
            }

            int stokTersedia;
            try (PreparedStatement ps = conn.prepareStatement(sqlCekStok)) {
                ps.setInt(1, idBuku);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    stokTersedia = rs.getInt("stok_tersedia");
                }
            }

            if (stokTersedia <= 0) {
                throw new IllegalStateException("Stok buku habis, tidak bisa di-ACC. Tolak pengajuan ini atau tunggu stok tersedia.");
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdatePeminjaman)) {
                ps.setInt(1, idPeminjaman);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlKurangiStok)) {
                ps.setInt(1, idBuku);
                ps.executeUpdate();
            }

            conn.commit();

            notifikasiDao.buat(idUser, "pinjaman_berhasil",
                    "Pengajuan peminjaman buku '" + judul + "' disetujui. Selamat membaca!");

        } catch (IllegalStateException e) {
            rollbackDiam(conn);
            throw e;
        } catch (SQLException e) {
            rollbackDiam(conn);
            throw new RuntimeException("Gagal memproses ACC peminjaman: " + e.getMessage(), e);
        } finally {
            tutupDiam(conn);
        }
    }

    /** Admin menolak pengajuan peminjaman. Stok tidak pernah tersentuh, jadi tidak perlu dikembalikan. */
    public void tolakPinjam(int idPeminjaman) {
        String sql = "UPDATE peminjaman SET status = 'Ditolak' WHERE id_peminjaman = ? AND status = 'Pengajuan'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idPeminjaman);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Pengajuan tidak ditemukan atau sudah diproses sebelumnya.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menolak pengajuan: " + e.getMessage(), e);
        }
    }

    // =========================================================
    // QUERY untuk tampilan (siswa & admin)
    // =========================================================

    /** Riwayat lengkap milik 1 siswa (semua status), terbaru duluan. Dipakai halaman Riwayat siswa. */
    public List<Peminjaman> findByUser(int idUser) {
        String sql = "SELECT p.*, b.judul, b.cover, pg.tanggal_kembali, pg.denda " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "LEFT JOIN pengembalian pg ON p.id_peminjaman = pg.id_peminjaman " +
                "WHERE p.id_user = ? " +
                "ORDER BY p.created_at DESC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil riwayat peminjaman: " + e.getMessage(), e);
        }
        return list;
    }

    /** SEMUA riwayat dari SEMUA siswa (admin monitoring), terbaru duluan. */
    public List<Peminjaman> findAllAdmin() {
        String sql = "SELECT p.*, b.judul, b.cover, u.nama_lengkap, pg.tanggal_kembali, pg.denda " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "JOIN user u ON p.id_user = u.id_user " +
                "LEFT JOIN pengembalian pg ON p.id_peminjaman = pg.id_peminjaman " +
                "ORDER BY p.created_at DESC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Peminjaman p = mapRow(rs);
                p.setNamaSiswa(rs.getString("nama_lengkap"));
                list.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data peminjaman: " + e.getMessage(), e);
        }
        return list;
    }

    /** Antrian pengajuan pinjam yang BELUM diproses admin (status = 'Pengajuan'). */
    public List<Peminjaman> findPengajuanAdmin() {
        String sql = "SELECT p.*, b.judul, b.cover, u.nama_lengkap, pg.tanggal_kembali, pg.denda " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "JOIN user u ON p.id_user = u.id_user " +
                "LEFT JOIN pengembalian pg ON p.id_peminjaman = pg.id_peminjaman " +
                "WHERE p.status = 'Pengajuan' " +
                "ORDER BY p.created_at ASC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Peminjaman p = mapRow(rs);
                p.setNamaSiswa(rs.getString("nama_lengkap"));
                list.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data pengajuan: " + e.getMessage(), e);
        }
        return list;
    }

    // =========================================================
    // TAMBAHAN METHOD UNTUK FILTER STATUS (ADMIN)
    // =========================================================

    /**
     * Get peminjaman berdasarkan status tertentu (untuk filter admin)
     */
    public List<Peminjaman> findByStatus(String status) {
        String sql = "SELECT p.*, b.judul, b.cover, u.nama_lengkap, pg.tanggal_kembali, pg.denda " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "JOIN user u ON p.id_user = u.id_user " +
                "LEFT JOIN pengembalian pg ON p.id_peminjaman = pg.id_peminjaman " +
                "WHERE p.status = ? " +
                "ORDER BY p.created_at DESC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Peminjaman p = mapRow(rs);
                    p.setNamaSiswa(rs.getString("nama_lengkap"));
                    list.add(p);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data peminjaman: " + e.getMessage(), e);
        }
        return list;
    }

    // =========================================================
    // HELPER METHODS
    // =========================================================

    private Peminjaman mapRow(ResultSet rs) throws SQLException {
        Peminjaman p = new Peminjaman();
        p.setIdPeminjaman(rs.getInt("id_peminjaman"));
        p.setIdUser(rs.getInt("id_user"));
        p.setIdBuku(rs.getInt("id_buku"));
        p.setStatus(rs.getString("status"));
        p.setCatatan(rs.getString("catatan"));
        p.setJudulBuku(rs.getString("judul"));
        p.setCoverBuku(rs.getString("cover"));

        Timestamp tanggalPinjam = rs.getTimestamp("tanggal_pinjam");
        if (tanggalPinjam != null) p.setTanggalPinjam(tanggalPinjam.toLocalDateTime());

        Timestamp jatuhTempo = rs.getTimestamp("jatuh_tempo");
        if (jatuhTempo != null) p.setJatuhTempo(jatuhTempo.toLocalDateTime());

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) p.setCreatedAt(createdAt.toLocalDateTime());

        Timestamp tanggalKembali = rs.getTimestamp("tanggal_kembali");
        if (tanggalKembali != null) p.setTanggalKembali(tanggalKembali.toLocalDateTime());

        double denda = rs.getDouble("denda");
        if (!rs.wasNull()) p.setDenda(denda);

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