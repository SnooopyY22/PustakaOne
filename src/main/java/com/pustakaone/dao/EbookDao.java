package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Ebook;
import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class EbookDao {

    /** Ambil semua ebook (semua status), dipakai halaman admin. */
    public List<Ebook> findAll() {
        String sql = "SELECT * FROM ebook ORDER BY judul ASC";
        List<Ebook> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data ebook: " + e.getMessage(), e);
        }
        return list;
    }

    /** Ambil ebook status Aktif saja, dipakai halaman siswa (browse). */
    public List<Ebook> findAllAktif() {
        String sql = "SELECT * FROM ebook WHERE status = 'Aktif' ORDER BY judul ASC";
        List<Ebook> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data ebook: " + e.getMessage(), e);
        }
        return list;
    }

    public Ebook findById(int id) {
        String sql = "SELECT * FROM ebook WHERE id_ebook = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data ebook: " + e.getMessage(), e);
        }
        return null;
    }

    public boolean insert(Ebook ebook) {
        String sql = "INSERT INTO ebook (judul, penulis, deskripsi, harga, cover, file_pdf, jumlah_halaman, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ebook.getJudul());
            ps.setString(2, ebook.getPenulis());
            ps.setString(3, ebook.getDeskripsi());
            ps.setDouble(4, ebook.getHarga());
            ps.setString(5, ebook.getCover());
            ps.setString(6, ebook.getFilePdf());
            setNullableInt(ps, 7, ebook.getJumlahHalaman());
            ps.setString(8, ebook.getStatus());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menambah ebook: " + e.getMessage(), e);
        }
    }

    /**
     * Update ebook. coverBerubah dan pdfBerubah menentukan apakah kolom itu ikut
     * di-update atau dipertahankan (mengikuti pola yang sama dengan BukuDao.update).
     */
    public boolean update(Ebook ebook, boolean coverBerubah, boolean pdfBerubah) {
        StringBuilder sql = new StringBuilder(
                "UPDATE ebook SET judul=?, penulis=?, deskripsi=?, harga=?, jumlah_halaman=?, status=?"
        );
        if (coverBerubah) sql.append(", cover=?");
        if (pdfBerubah) sql.append(", file_pdf=?");
        sql.append(" WHERE id_ebook=?");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int i = 1;
            ps.setString(i++, ebook.getJudul());
            ps.setString(i++, ebook.getPenulis());
            ps.setString(i++, ebook.getDeskripsi());
            ps.setDouble(i++, ebook.getHarga());
            setNullableInt(ps, i++, ebook.getJumlahHalaman());
            ps.setString(i++, ebook.getStatus());

            if (coverBerubah) ps.setString(i++, ebook.getCover());
            if (pdfBerubah) ps.setString(i++, ebook.getFilePdf());
            ps.setInt(i, ebook.getIdEbook());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update ebook: " + e.getMessage(), e);
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM ebook WHERE id_ebook = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus ebook: " + e.getMessage(), e);
        }
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private Ebook mapRow(ResultSet rs) throws SQLException {
        Ebook e = new Ebook();
        e.setIdEbook(rs.getInt("id_ebook"));
        e.setJudul(rs.getString("judul"));
        e.setPenulis(rs.getString("penulis"));
        e.setDeskripsi(rs.getString("deskripsi"));
        e.setHarga(rs.getDouble("harga"));
        e.setCover(rs.getString("cover"));
        e.setFilePdf(rs.getString("file_pdf"));

        int halaman = rs.getInt("jumlah_halaman");
        e.setJumlahHalaman(rs.wasNull() ? null : halaman);

        e.setStatus(rs.getString("status"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) e.setCreatedAt(createdAt.toLocalDateTime());

        return e;
    }
}
