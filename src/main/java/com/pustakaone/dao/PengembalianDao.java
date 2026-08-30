package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Peminjaman;
import com.pustakaone.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PengembalianDao {

    private final NotifikasiDao notifikasiDao = new NotifikasiDao();

    // =========================================================
    // SISWA: ajukan pengembalian
    // =========================================================

    public void ajukanKembalikan(int idPeminjaman, int idUser) {
        String sqlCek = "SELECT id_user FROM peminjaman WHERE id_peminjaman = ? AND status IN ('Dipinjam', 'Terlambat')";
        String sqlUpdate = "UPDATE peminjaman SET status = 'PengajuanKembali' WHERE id_peminjaman = ? AND id_user = ?";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlCek)) {
                ps.setInt(1, idPeminjaman);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("Peminjaman tidak ditemukan atau sudah tidak aktif.");
                    }
                    int pemilik = rs.getInt("id_user");
                    if (pemilik != idUser) {
                        throw new IllegalStateException("Anda tidak memiliki akses ke peminjaman ini.");
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setInt(1, idPeminjaman);
                ps.setInt(2, idUser);
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    throw new IllegalStateException("Pengajuan pengembalian gagal. Pastikan status peminjaman aktif.");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengajukan pengembalian: " + e.getMessage(), e);
        }
    }

    // =========================================================
    // ADMIN: proses pengajuan kembali
    // =========================================================

    public void accKembalikan(int idPeminjaman) {
        String sqlCek = "SELECT p.id_buku, p.id_user, p.jatuh_tempo, b.judul " +
                "FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku " +
                "WHERE p.id_peminjaman = ? AND p.status = 'PengajuanKembali' FOR UPDATE";

        String sqlUpdate = "UPDATE peminjaman SET status = 'Dikembalikan' WHERE id_peminjaman = ?";
        String sqlInsertKembali = "INSERT INTO pengembalian (id_peminjaman, tanggal_kembali, denda) VALUES (?, NOW(), ?)";
        String sqlTambahStok = "UPDATE buku SET stok_tersedia = stok_tersedia + 1 WHERE id_buku = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int idBuku;
            int idUser;
            LocalDateTime jatuhTempo;
            String judul;

            try (PreparedStatement ps = conn.prepareStatement(sqlCek)) {
                ps.setInt(1, idPeminjaman);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("Pengajuan pengembalian tidak ditemukan.");
                    }
                    idBuku = rs.getInt("id_buku");
                    idUser = rs.getInt("id_user");
                    jatuhTempo = rs.getTimestamp("jatuh_tempo").toLocalDateTime();
                    judul = rs.getString("judul");
                }
            }

            long hariTerlambat = ChronoUnit.DAYS.between(jatuhTempo, LocalDateTime.now());
            double denda = hariTerlambat > 0 ? hariTerlambat * 2000 : 0;

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setInt(1, idPeminjaman);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlInsertKembali)) {
                ps.setInt(1, idPeminjaman);
                ps.setDouble(2, denda);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlTambahStok)) {
                ps.setInt(1, idBuku);
                ps.executeUpdate();
            }

            conn.commit();

            if (denda > 0) {
                notifikasiDao.buat(idUser, "pengembalian_denda",
                        "Pengembalian buku '" + judul + "' selesai. Denda: Rp " + String.format("%.0f", denda));
            } else {
                notifikasiDao.buat(idUser, "pengembalian_berhasil",
                        "Pengembalian buku '" + judul + "' selesai. Terima kasih!");
            }

        } catch (IllegalStateException e) {
            rollbackDiam(conn);
            throw e;
        } catch (SQLException e) {
            rollbackDiam(conn);
            throw new RuntimeException("Gagal memproses pengembalian: " + e.getMessage(), e);
        } finally {
            tutupDiam(conn);
        }
    }

    public void tolakKembalikan(int idPeminjaman) {
        String sql = "UPDATE peminjaman SET status = 'Dipinjam' " +
                "WHERE id_peminjaman = ? AND status = 'PengajuanKembali'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idPeminjaman);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Pengajuan pengembalian tidak ditemukan atau sudah diproses.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menolak pengembalian: " + e.getMessage(), e);
        }
    }

    public List<Peminjaman> findMenungguKonfirmasi() {
        String sql = "SELECT p.*, b.judul, b.cover, u.nama_lengkap " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "JOIN user u ON p.id_user = u.id_user " +
                "WHERE p.status = 'PengajuanKembali' " +
                "ORDER BY p.created_at ASC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Peminjaman p = new Peminjaman();
                p.setIdPeminjaman(rs.getInt("id_peminjaman"));
                p.setIdUser(rs.getInt("id_user"));
                p.setIdBuku(rs.getInt("id_buku"));
                p.setStatus(rs.getString("status"));
                p.setJudulBuku(rs.getString("judul"));
                p.setCoverBuku(rs.getString("cover"));
                p.setNamaSiswa(rs.getString("nama_lengkap"));

                Timestamp tanggalPinjam = rs.getTimestamp("tanggal_pinjam");
                if (tanggalPinjam != null) p.setTanggalPinjam(tanggalPinjam.toLocalDateTime());

                Timestamp jatuhTempo = rs.getTimestamp("jatuh_tempo");
                if (jatuhTempo != null) p.setJatuhTempo(jatuhTempo.toLocalDateTime());

                list.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data pengajuan kembali: " + e.getMessage(), e);
        }
        return list;
    }

    // FIX (BARU): method ini sebelumnya tidak ada sama sekali, padahal pengembalian.jsp
    // butuh data "listSelesai" untuk tabel Riwayat Pengembalian.
    /** Semua peminjaman yang sudah selesai dikembalikan (status = 'Dikembalikan'), terbaru duluan. */
    public List<Peminjaman> findSelesai() {
        String sql = "SELECT p.*, b.judul, b.cover, u.nama_lengkap, pg.tanggal_kembali, pg.denda " +
                "FROM peminjaman p " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "JOIN user u ON p.id_user = u.id_user " +
                "LEFT JOIN pengembalian pg ON p.id_peminjaman = pg.id_peminjaman " +
                "WHERE p.status = 'Dikembalikan' " +
                "ORDER BY pg.tanggal_kembali DESC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Peminjaman p = new Peminjaman();
                p.setIdPeminjaman(rs.getInt("id_peminjaman"));
                p.setIdUser(rs.getInt("id_user"));
                p.setIdBuku(rs.getInt("id_buku"));
                p.setStatus(rs.getString("status"));
                p.setJudulBuku(rs.getString("judul"));
                p.setCoverBuku(rs.getString("cover"));
                p.setNamaSiswa(rs.getString("nama_lengkap"));

                Timestamp tanggalPinjam = rs.getTimestamp("tanggal_pinjam");
                if (tanggalPinjam != null) p.setTanggalPinjam(tanggalPinjam.toLocalDateTime());

                Timestamp tanggalKembali = rs.getTimestamp("tanggal_kembali");
                if (tanggalKembali != null) p.setTanggalKembali(tanggalKembali.toLocalDateTime());

                double denda = rs.getDouble("denda");
                if (!rs.wasNull()) p.setDenda(denda);

                list.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil riwayat pengembalian: " + e.getMessage(), e);
        }
        return list;
    }

    // =========================================================
    // HELPER METHODS
    // =========================================================

    private void rollbackDiam(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }

    private void tutupDiam(Connection conn) {
        if (conn != null) {
            try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
        }
    }
}
