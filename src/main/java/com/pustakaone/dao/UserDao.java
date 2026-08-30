package com.pustakaone.dao;

import org.springframework.stereotype.Repository;

import com.pustakaone.model.User;
import com.pustakaone.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Repository
public class UserDao {

    /**
     * Cari user berdasarkan username, dipakai khusus saat login.
     * Join ke tabel role supaya AuthServlet langsung tahu ini admin atau siswa.
     * Return null kalau username tidak ditemukan.
     */
    public User findByUsername(String username) {
        String sql = "SELECT u.*, r.nama_role " +
                "FROM user u JOIN role r ON u.id_role = r.id_role " +
                "WHERE u.username = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data user: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Cari user berdasarkan NISN, dipakai saat registrasi siswa
     * (auto-fill dari data yang sudah diupload admin lewat Excel).
     */
    public User findByNisn(String nisn) {
        String sql = "SELECT u.*, r.nama_role " +
                "FROM user u JOIN role r ON u.id_role = r.id_role " +
                "WHERE u.nisn = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nisn);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data user: " + e.getMessage(), e);
        }
        return null;
    }

    /** Cari user berdasarkan id, dipakai untuk halaman profil. Return null kalau tidak ketemu. */
    public User findById(int idUser) {
        String sql = "SELECT u.*, r.nama_role " +
                "FROM user u JOIN role r ON u.id_role = r.id_role " +
                "WHERE u.id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data user: " + e.getMessage(), e);
        }
        return null;
    }

    /** Update no HP dan email dari halaman profil siswa. */
    public boolean updateKontak(int idUser, String noHp, String email) {
        String sql = "UPDATE user SET no_hp = ?, email = ? WHERE id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, noHp);
            ps.setString(2, email);
            ps.setInt(3, idUser);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update kontak: " + e.getMessage(), e);
        }
    }
    /** Ambil semua user (admin + siswa), diurutkan berdasarkan role lalu nama. Dipakai halaman kelola user. */
    public List<User> findAll() {
        String sql = "SELECT u.*, r.nama_role FROM user u JOIN role r ON u.id_role = r.id_role " +
                "ORDER BY u.id_role ASC, u.nama_lengkap ASC";
        List<User> list = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data user: " + e.getMessage(), e);
        }
        return list;
    }

    /**
     * Tambah user baru. Field password di objek user HARUS SUDAH di-hash
     * sebelum dipanggil (servlet yang menentukan hash dari NISN atau input admin).
     */
    public boolean insert(User user) {
        String sql = "INSERT INTO user (id_role, nisn, nama_lengkap, username, password, kelas, jurusan, no_hp, email, wajib_ganti_password) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, user.getIdRole());
            ps.setString(2, user.getNisn());
            ps.setString(3, user.getNamaLengkap());
            ps.setString(4, user.getUsername());
            ps.setString(5, user.getPassword());
            ps.setString(6, user.getKelas());
            ps.setString(7, user.getJurusan());
            ps.setString(8, user.getNoHp());
            ps.setString(9, user.getEmail());
            ps.setBoolean(10, user.isWajibGantiPassword());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menambah user: " + e.getMessage(), e);
        }
    }

    /** Update data user (TIDAK termasuk password -- itu ditangani lewat resetPasswordKeNisn terpisah). */
    public boolean update(User user) {
        String sql = "UPDATE user SET id_role=?, nisn=?, nama_lengkap=?, username=?, kelas=?, jurusan=?, no_hp=?, email=? " +
                "WHERE id_user=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, user.getIdRole());
            ps.setString(2, user.getNisn());
            ps.setString(3, user.getNamaLengkap());
            ps.setString(4, user.getUsername());
            ps.setString(5, user.getKelas());
            ps.setString(6, user.getJurusan());
            ps.setString(7, user.getNoHp());
            ps.setString(8, user.getEmail());
            ps.setInt(9, user.getIdUser());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update user: " + e.getMessage(), e);
        }
    }

    /**
     * Hapus user. Kalau user ini masih punya riwayat peminjaman/pembayaran/dll,
     * MySQL menolak (foreign key constraint) -- servlet menangkap RuntimeException ini.
     */
    public boolean delete(int idUser) {
        String sql = "DELETE FROM user WHERE id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus user: " + e.getMessage(), e);
        }
    }

    /**
     * Reset password siswa balik ke default (= NISN mereka) dan nyalakan lagi
     * flag wajib_ganti_password. Dipakai admin kalau siswa lupa password.
     */
    public boolean resetPasswordKeNisn(int idUser, String passwordHashBaru) {
        String sql = "UPDATE user SET password = ?, wajib_ganti_password = TRUE WHERE id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, passwordHashBaru);
            ps.setInt(2, idUser);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal reset password: " + e.getMessage(), e);
        }
    }

    public boolean updatePassword(int idUser, String hashedPassword) {
        String sql = "UPDATE user SET password = ? WHERE id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, hashedPassword);
            ps.setInt(2, idUser);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update password: " + e.getMessage(), e);
        }
    }

    /**
     * Update password DAN matikan flag wajib_ganti_password sekaligus.
     * Dipanggil khusus di alur "ganti password wajib" saat login pertama kali siswa.
     */
    public boolean updatePasswordDanClearFlag(int idUser, String hashedPassword) {
        String sql = "UPDATE user SET password = ?, wajib_ganti_password = FALSE WHERE id_user = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, hashedPassword);
            ps.setInt(2, idUser);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal update password: " + e.getMessage(), e);
        }
    }

    /** Mapping 1 baris ResultSet -> object User. Dipanggil oleh semua method query di atas. */
    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setIdUser(rs.getInt("id_user"));
        user.setIdRole(rs.getInt("id_role"));
        user.setNisn(rs.getString("nisn"));
        user.setNamaLengkap(rs.getString("nama_lengkap"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setKelas(rs.getString("kelas"));
        user.setJurusan(rs.getString("jurusan"));
        user.setFoto(rs.getString("foto"));
        user.setNoHp(rs.getString("no_hp"));
        user.setEmail(rs.getString("email"));
        user.setNamaRole(rs.getString("nama_role"));
        user.setWajibGantiPassword(rs.getBoolean("wajib_ganti_password"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    }
}
