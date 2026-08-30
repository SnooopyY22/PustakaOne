package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Notifikasi;
import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class NotifikasiDao {

    /** Buat 1 notifikasi untuk 1 user. Dipanggil dari DAO/Servlet lain sebagai efek samping suatu aksi. */
    public void buat(int idUser, String tipe, String pesan) {
        String sql = "INSERT INTO notifikasi (id_user, tipe, pesan) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setString(2, tipe);
            ps.setString(3, pesan);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Notifikasi gagal dibuat TIDAK boleh menggagalkan aksi utama (misal ACC peminjaman).
            // Cukup diabaikan -- ini fitur pelengkap, bukan inti transaksi.
        }
    }

    /** Buat notifikasi yang sama untuk SEMUA siswa sekaligus (misal saat ada ebook baru). */
    public void buatUntukSemuaSiswa(String tipe, String pesan) {
        String sql = "INSERT INTO notifikasi (id_user, tipe, pesan) " +
                "SELECT id_user, ?, ? FROM user WHERE id_role = 2";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tipe);
            ps.setString(2, pesan);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Sama seperti buat() -- gagal kirim notifikasi bukan alasan gagalkan aksi utama.
        }
    }

    /** Cek dulu apakah notifikasi dengan tipe+pesan yang sama persis sudah pernah dibuat untuk user ini. */
    public boolean sudahAda(int idUser, String tipe, String pesan) {
        String sql = "SELECT COUNT(*) FROM notifikasi WHERE id_user = ? AND tipe = ? AND pesan = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setString(2, tipe);
            ps.setString(3, pesan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            return false;
        }
    }

    /** Semua notifikasi milik 1 siswa, terbaru duluan. */
    public List<Notifikasi> findByUser(int idUser) {
        String sql = "SELECT * FROM notifikasi WHERE id_user = ? ORDER BY created_at DESC LIMIT 50";
        List<Notifikasi> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil notifikasi: " + e.getMessage(), e);
        }
        return list;
    }

    /** Jumlah notifikasi yang belum dibaca -- dipakai untuk badge angka merah, dipanggil berulang lewat polling. */
    public int countUnread(int idUser) {
        String sql = "SELECT COUNT(*) FROM notifikasi WHERE id_user = ? AND is_read = FALSE";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Tandai SEMUA notifikasi milik user ini sebagai sudah dibaca. Dipanggil setelah siswa buka halaman Notifikasi. */
    public void tandaiSemuaDibaca(int idUser) {
        String sql = "UPDATE notifikasi SET is_read = TRUE WHERE id_user = ? AND is_read = FALSE";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.executeUpdate();
        } catch (SQLException e) {
            // diabaikan, tidak kritikal
        }
    }

    /**
     * Cek buku yang lagi dipinjam siswa ini: kalau ada yang jatuh tempo dalam
     * 3 hari ke depan (belum ada notifikasinya) atau sudah lewat jatuh tempo
     * (belum ada notifikasinya), buatkan notifikasi baru.
     * Dipanggil setiap kali siswa buka halaman Notifikasi -- bukan cron job asli,
     * tapi cukup untuk kebutuhan sekolah karena siswa pasti buka aplikasi tiap hari.
     */
    public void cekJatuhTempoDanTerlambat(int idUser) {
        String sql = "SELECT p.id_peminjaman, p.jatuh_tempo, b.judul " +
                "FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku " +
                "WHERE p.id_user = ? AND p.status IN ('Dipinjam', 'Terlambat')";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp jt = rs.getTimestamp("jatuh_tempo");
                    String judul = rs.getString("judul");
                    long sisaHari = java.time.temporal.ChronoUnit.DAYS.between(
                            java.time.LocalDateTime.now(), jt.toLocalDateTime());

                    if (sisaHari < 0) {
                        String pesan = "Buku '" + judul + "' sudah melewati jatuh tempo. Segera kembalikan.";
                        if (!sudahAda(idUser, "terlambat", pesan)) {
                            buat(idUser, "terlambat", pesan);
                        }
                    } else if (sisaHari <= 3) {
                        String pesan = "Buku '" + judul + "' jatuh tempo dalam " + sisaHari + " hari.";
                        if (!sudahAda(idUser, "jatuh_tempo", pesan)) {
                            buat(idUser, "jatuh_tempo", pesan);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            // diabaikan, ini pengecekan pelengkap
        }
    }

    private Notifikasi mapRow(ResultSet rs) throws SQLException {
        Notifikasi n = new Notifikasi();
        n.setIdNotifikasi(rs.getInt("id_notifikasi"));
        n.setIdUser(rs.getInt("id_user"));
        n.setTipe(rs.getString("tipe"));
        n.setPesan(rs.getString("pesan"));
        n.setRead(rs.getBoolean("is_read"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) n.setCreatedAt(createdAt.toLocalDateTime());

        return n;
    }
}
