package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.Buku;
import com.pustakaone.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class BukuDao {

    /** Ambil semua buku, JOIN ke kategori supaya nama_kategori langsung ikut tanpa query terpisah. */
    public List<Buku> findAll() {
        String sql = "SELECT b.*, k.nama_kategori " +
                "FROM buku b JOIN kategori k ON b.id_kategori = k.id_kategori " +
                "ORDER BY b.judul ASC";
        List<Buku> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data buku: " + e.getMessage(), e);
        }
        return list;
    }

    /** Cari 1 buku berdasarkan id, dipakai untuk form edit dan halaman detail siswa nanti. */
    public Buku findById(int id) {
        String sql = "SELECT b.*, k.nama_kategori " +
                "FROM buku b JOIN kategori k ON b.id_kategori = k.id_kategori " +
                "WHERE b.id_buku = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data buku: " + e.getMessage(), e);
        }
        return null;
    }

    /** Tambah buku baru. stok_tersedia diset sama dengan stok_total saat pertama dibuat. */
    public boolean insert(Buku buku) {
        String sql = "INSERT INTO buku " +
                "(id_kategori, isbn, judul, penulis, penerbit, tahun_terbit, rak, stok_total, stok_tersedia, cover, kondisi) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, buku.getIdKategori());
            ps.setString(2, buku.getIsbn());
            ps.setString(3, buku.getJudul());
            ps.setString(4, buku.getPenulis());
            ps.setString(5, buku.getPenerbit());
            setNullableInt(ps, 6, buku.getTahunTerbit());
            ps.setString(7, buku.getRak());
            ps.setInt(8, buku.getStokTotal());
            ps.setInt(9, buku.getStokTotal()); // stok_tersedia = stok_total saat baru dibuat
            ps.setString(10, buku.getCover());
            ps.setString(11, buku.getKondisi());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menambah buku: " + e.getMessage(), e);
        }
    }

    /**
     * Update buku. Kalau selisih stok_total berubah, stok_tersedia disesuaikan
     * proporsional supaya jumlah yang "sedang dipinjam" tetap konsisten.
     * Cover HANYA diupdate kalau ada file baru (dikirim dari servlet, bisa null = tidak berubah).
     */
    public boolean update(Buku buku, boolean coverBerubah) {
        // BUGFIX: versi lama hanya meng-update stok_total dan TIDAK PERNAH menyentuh
        // stok_tersedia, padahal dokumentasi method ini menjanjikan penyesuaian
        // proporsional. Akibatnya kalau admin menambah stok_total, stok_tersedia tidak
        // ikut naik (buku jadi "terkunci" walau stoknya sudah ditambah), dan kalau
        // stok_total dikurangi, stok_tersedia bisa jadi lebih besar dari stok_total
        // (data tidak konsisten, siswa bisa pinjam buku yang sudah tidak ada).
        // Fix: stok_tersedia disesuaikan dengan SELISIH stok_total lama vs baru
        // (dihitung di DB dari nilai stok_total SEBELUM update ini, jadi aman walau
        // ada baris lain yang sedang mengubah stok_tersedia lewat transaksi pinjam/
        // kembali), lalu di-clamp supaya tidak pernah negatif.
        String kolomStok = "stok_tersedia = GREATEST(0, stok_tersedia + (? - stok_total)), stok_total=?";
        String sql;
        if (coverBerubah) {
            sql = "UPDATE buku SET id_kategori=?, isbn=?, judul=?, penulis=?, penerbit=?, " +
                    "tahun_terbit=?, rak=?, " + kolomStok + ", cover=?, kondisi=? WHERE id_buku=?";
        } else {
            sql = "UPDATE buku SET id_kategori=?, isbn=?, judul=?, penulis=?, penerbit=?, " +
                    "tahun_terbit=?, rak=?, " + kolomStok + ", kondisi=? WHERE id_buku=?";
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setInt(i++, buku.getIdKategori());
            ps.setString(i++, buku.getIsbn());
            ps.setString(i++, buku.getJudul());
            ps.setString(i++, buku.getPenulis());
            ps.setString(i++, buku.getPenerbit());
            setNullableInt(ps, i++, buku.getTahunTerbit());
            ps.setString(i++, buku.getRak());
            ps.setInt(i++, buku.getStokTotal()); // dipakai utk hitung selisih (stok_tersedia = ...)
            ps.setInt(i++, buku.getStokTotal()); // dipakai utk stok_total = ...

            if (coverBerubah) {
                ps.setString(i++, buku.getCover());
            }
            ps.setString(i++, buku.getKondisi());
            ps.setInt(i, buku.getIdBuku());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update buku: " + e.getMessage(), e);
        }
    }

    /**
     * Hapus buku. Kalau buku ini masih ada riwayat peminjaman, MySQL menolak
     * (foreign key constraint) -- servlet menangkap RuntimeException ini.
     */
    public boolean delete(int id) {
        String sql = "DELETE FROM buku WHERE id_buku = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus buku: " + e.getMessage(), e);
        }
    }

    /**
     * Cari buku untuk ditampilkan ke siswa. Hanya buku kondisi 'Aktif' yang muncul
     * (buku Rusak/Hilang disembunyikan dari pencarian siswa, walau tetap ada di data admin).
     * keyword dan idKategori boleh null/kosong untuk tidak memfilter bagian itu.
     */
    public List<Buku> searchForSiswa(String keyword, Integer idKategori) {
        StringBuilder sql = new StringBuilder(
                "SELECT b.*, k.nama_kategori " +
                "FROM buku b JOIN kategori k ON b.id_kategori = k.id_kategori " +
                "WHERE b.kondisi = 'Aktif' "
        );

        boolean adaKeyword = keyword != null && !keyword.trim().isEmpty();
        if (adaKeyword) {
            sql.append("AND (b.judul LIKE ? OR b.penulis LIKE ?) ");
        }
        if (idKategori != null) {
            sql.append("AND b.id_kategori = ? ");
        }
        sql.append("ORDER BY b.judul ASC");

        List<Buku> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int i = 1;
            if (adaKeyword) {
                String like = "%" + keyword.trim() + "%";
                ps.setString(i++, like);
                ps.setString(i++, like);
            }
            if (idKategori != null) {
                ps.setInt(i, idKategori);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mencari buku: " + e.getMessage(), e);
        }
        return list;
    }

    /** Top N buku paling banyak dipinjam (hitung dari SEMUA baris peminjaman, semua status). Dipakai dashboard admin. */
    public List<Buku> findTopBorrowed(int limit) {
        String sql = "SELECT b.*, k.nama_kategori, COUNT(p.id_peminjaman) AS jumlah_pinjam " +
                "FROM buku b " +
                "JOIN kategori k ON b.id_kategori = k.id_kategori " +
                "LEFT JOIN peminjaman p ON p.id_buku = b.id_buku " +
                "GROUP BY b.id_buku " +
                "ORDER BY jumlah_pinjam DESC " +
                "LIMIT ?";

        List<Buku> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Buku b = mapRow(rs);
                    b.setJumlahPinjam(rs.getInt("jumlah_pinjam"));
                    list.add(b);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil buku populer: " + e.getMessage(), e);
        }
        return list;
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private Buku mapRow(ResultSet rs) throws SQLException {
        Buku buku = new Buku();
        buku.setIdBuku(rs.getInt("id_buku"));
        buku.setIdKategori(rs.getInt("id_kategori"));
        buku.setIsbn(rs.getString("isbn"));
        buku.setJudul(rs.getString("judul"));
        buku.setPenulis(rs.getString("penulis"));
        buku.setPenerbit(rs.getString("penerbit"));

        int tahun = rs.getInt("tahun_terbit");
        buku.setTahunTerbit(rs.wasNull() ? null : tahun);

        buku.setRak(rs.getString("rak"));
        buku.setStokTotal(rs.getInt("stok_total"));
        buku.setStokTersedia(rs.getInt("stok_tersedia"));
        buku.setCover(rs.getString("cover"));
        buku.setKondisi(rs.getString("kondisi"));
        buku.setNamaKategori(rs.getString("nama_kategori"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            buku.setCreatedAt(createdAt.toLocalDateTime());
        }
        return buku;
    }
}
