package com.pustakaone.model;

import java.time.LocalDateTime;

public class Peminjaman {
    private int idPeminjaman;
    private int idUser;
    private int idBuku;
    private LocalDateTime tanggalPinjam;
    private LocalDateTime jatuhTempo;
    private String status; // Dipinjam, Dikembalikan, Terlambat
    private String catatan;
    private LocalDateTime createdAt;

    // hasil JOIN ke buku, dipakai untuk tampilan riwayat (tidak disimpan ke tabel peminjaman)
    private String judulBuku;
    private String coverBuku;

    // hasil JOIN ke user, dipakai khusus tampilan admin (monitoring semua siswa)
    private String namaSiswa;

    // hasil LEFT JOIN ke pengembalian (null kalau belum dikembalikan)
    private LocalDateTime tanggalKembali;
    private Double denda;

    // dihitung di servlet, bukan dari database -- selisih hari ke jatuh tempo
    private Long sisaHari;

    public Peminjaman() {
    }

    public int getIdPeminjaman() {
        return idPeminjaman;
    }

    public void setIdPeminjaman(int idPeminjaman) {
        this.idPeminjaman = idPeminjaman;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public int getIdBuku() {
        return idBuku;
    }

    public void setIdBuku(int idBuku) {
        this.idBuku = idBuku;
    }

    public LocalDateTime getTanggalPinjam() {
        return tanggalPinjam;
    }

    public void setTanggalPinjam(LocalDateTime tanggalPinjam) {
        this.tanggalPinjam = tanggalPinjam;
    }

    public LocalDateTime getJatuhTempo() {
        return jatuhTempo;
    }

    public void setJatuhTempo(LocalDateTime jatuhTempo) {
        this.jatuhTempo = jatuhTempo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getJudulBuku() {
        return judulBuku;
    }

    public void setJudulBuku(String judulBuku) {
        this.judulBuku = judulBuku;
    }

    public String getCoverBuku() {
        return coverBuku;
    }

    public void setCoverBuku(String coverBuku) {
        this.coverBuku = coverBuku;
    }

    public LocalDateTime getTanggalKembali() {
        return tanggalKembali;
    }

    public void setTanggalKembali(LocalDateTime tanggalKembali) {
        this.tanggalKembali = tanggalKembali;
    }

    public Double getDenda() {
        return denda;
    }

    public void setDenda(Double denda) {
        this.denda = denda;
    }

    public Long getSisaHari() {
        return sisaHari;
    }

    public void setSisaHari(Long sisaHari) {
        this.sisaHari = sisaHari;
    }

    public String getNamaSiswa() {
        return namaSiswa;
    }

    public void setNamaSiswa(String namaSiswa) {
        this.namaSiswa = namaSiswa;
    }
}
