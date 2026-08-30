package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Kategori;
import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class KategoriDao {

    /** Ambil semua kategori, diurutkan A-Z, dipakai untuk halaman list dan dropdown di form Buku nanti. */
    public List<Kategori> findAll() {
        String sql = "SELECT * FROM kategori ORDER BY nama_kategori ASC";
        List<Kategori> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data kategori: " + e.getMessage(), e);
        }
        return list;
    }

    /** Cari 1 kategori berdasarkan id, dipakai saat buka form edit. Return null kalau tidak ketemu. */
    public Kategori findById(int id) {
        String sql = "SELECT * FROM kategori WHERE id_kategori = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data kategori: " + e.getMessage(), e);
        }
        return null;
    }

    /** Tambah kategori baru. Return true kalau berhasil. */
    public boolean insert(Kategori kategori) {
        String sql = "INSERT INTO kategori (nama_kategori, deskripsi) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kategori.getNamaKategori());
            ps.setString(2, kategori.getDeskripsi());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menambah kategori: " + e.getMessage(), e);
        }
    }

    /** Update kategori yang sudah ada berdasarkan idKategori. */
    public boolean update(Kategori kategori) {
        String sql = "UPDATE kategori SET nama_kategori = ?, deskripsi = ? WHERE id_kategori = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kategori.getNamaKategori());
            ps.setString(2, kategori.getDeskripsi());
            ps.setInt(3, kategori.getIdKategori());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update kategori: " + e.getMessage(), e);
        }
    }

    /**
     * Hapus kategori berdasarkan id.
     * Catatan: kalau kategori ini masih dipakai di tabel buku, MySQL akan menolak
     * penghapusan karena foreign key constraint -- servlet perlu menangkap error ini
     * dan kasih pesan yang jelas ke user, bukan cuma 500 mentah.
     */
    public boolean delete(int id) {
        String sql = "DELETE FROM kategori WHERE id_kategori = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus kategori: " + e.getMessage(), e);
        }
    }

    private Kategori mapRow(ResultSet rs) throws SQLException {
        Kategori kategori = new Kategori();
        kategori.setIdKategori(rs.getInt("id_kategori"));
        kategori.setNamaKategori(rs.getString("nama_kategori"));
        kategori.setDeskripsi(rs.getString("deskripsi"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            kategori.setCreatedAt(createdAt.toLocalDateTime());
        }
        return kategori;
    }
}
