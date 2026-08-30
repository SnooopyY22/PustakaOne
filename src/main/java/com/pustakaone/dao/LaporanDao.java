package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class    LaporanDao {

    /** Angka-angka ringkas untuk kartu statistik di halaman laporan. */
    public Map<String, Object> ambilStatistik() {
        Map<String, Object> stat = new LinkedHashMap<>();

        stat.put("totalBuku", hitung("SELECT COUNT(*) FROM buku"));
        stat.put("totalKategori", hitung("SELECT COUNT(*) FROM kategori"));
        stat.put("totalSiswa", hitung("SELECT COUNT(*) FROM user WHERE id_role = 2"));
        stat.put("totalPeminjamanAktif", hitung("SELECT COUNT(*) FROM peminjaman WHERE status IN ('Dipinjam','Terlambat')"));
        stat.put("totalTerlambat", hitung("SELECT COUNT(*) FROM peminjaman WHERE status IN ('Dipinjam','Terlambat') AND jatuh_tempo < NOW()"));
        stat.put("totalDendaTerkumpul", hitungDouble("SELECT COALESCE(SUM(denda), 0) FROM pengembalian"));

        return stat;
    }

    /** 5 buku yang paling sering dipinjam sepanjang waktu. */
    public List<Map<String, Object>> topBukuDipinjam() {
        String sql = "SELECT b.judul, COUNT(p.id_peminjaman) AS jumlah_pinjam " +
                "FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku " +
                "GROUP BY b.id_buku, b.judul " +
                "ORDER BY jumlah_pinjam DESC " +
                "LIMIT 5";

        List<Map<String, Object>> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("judul", rs.getString("judul"));
                row.put("jumlahPinjam", rs.getInt("jumlah_pinjam"));
                list.add(row);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data buku terpopuler: " + e.getMessage(), e);
        }
        return list;
    }

    private int hitung(String sql) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghitung statistik: " + e.getMessage(), e);
        }
    }

    private double hitungDouble(String sql) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getDouble(1);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghitung statistik: " + e.getMessage(), e);
        }
    }
}
