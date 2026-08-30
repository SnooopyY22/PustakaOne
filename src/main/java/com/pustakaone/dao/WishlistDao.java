package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Buku;
import com.pustakaone.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class WishlistDao {

    public List<Buku> findByUser(int idUser) {
        String sql = "SELECT b.*, k.nama_kategori " +
                "FROM wishlist w " +
                "JOIN buku b ON w.id_buku = b.id_buku " +
                "JOIN kategori k ON b.id_kategori = k.id_kategori " +
                "WHERE w.id_user = ? " +
                "ORDER BY w.created_at DESC";

        List<Buku> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Buku b = new Buku();
                    b.setIdBuku(rs.getInt("id_buku"));
                    b.setJudul(rs.getString("judul"));
                    b.setPenulis(rs.getString("penulis"));
                    b.setCover(rs.getString("cover"));
                    b.setStokTersedia(rs.getInt("stok_tersedia"));
                    b.setNamaKategori(rs.getString("nama_kategori"));
                    list.add(b);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil wishlist: " + e.getMessage(), e);
        }
        return list;
    }

    public void tambah(int idUser, int idBuku) {
        String sql = "INSERT IGNORE INTO wishlist (id_user, id_buku) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setInt(2, idBuku);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal tambah wishlist: " + e.getMessage(), e);
        }
    }

    public void hapus(int idUser, int idBuku) {
        String sql = "DELETE FROM wishlist WHERE id_user = ? AND id_buku = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ps.setInt(2, idBuku);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal hapus wishlist: " + e.getMessage(), e);
        }
    }
}