package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

@Repository
public class AksesEbookDao {

    public boolean hasAccess(int idUser, int idEbook) {
        String sql = "SELECT COUNT(*) FROM akses_ebook WHERE id_user = ? AND id_ebook = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setInt(2, idEbook);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal cek akses ebook: " + e.getMessage(), e);
        }
    }

    /** Kumpulan id_ebook yang sudah dimiliki siswa, dipakai di halaman browse supaya tidak query per-ebook. */
    public Set<Integer> findIdEbookByUser(int idUser) {
        String sql = "SELECT id_ebook FROM akses_ebook WHERE id_user = ?";
        Set<Integer> set = new HashSet<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    set.add(rs.getInt("id_ebook"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data akses ebook: " + e.getMessage(), e);
        }
        return set;
    }

    /**
     * Berikan akses baca. Dipanggil dari DALAM transaksi PembayaranDao.approve(),
     * jadi method ini TIDAK membuka/menutup Connection sendiri -- Connection dan
     * transaksinya "dipinjam" dari pemanggil supaya insert ini ikut atomik dengan
     * update status pembayaran.
     */
    public void berikanAkses(Connection conn, int idUser, int idEbook) throws SQLException {
        String sql = "INSERT IGNORE INTO akses_ebook (id_user, id_ebook, tanggal_akses) VALUES (?, ?, NOW())";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            ps.setInt(2, idEbook);
            ps.executeUpdate();
        }
    }
}
