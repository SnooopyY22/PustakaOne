package com.pustakaone.model;

import java.time.LocalDateTime;

public class Pembayaran {
    private int idPembayaran;
    private int idUser;
    private int idEbook;
    private LocalDateTime tanggal;
    private String metodePembayaran; // QRIS, Transfer, E-Wallet, Lainnya
    private double jumlah;
    private String status; // Pending, Berhasil, Gagal
    private String buktiPembayaran;
    private Integer verifiedBy;
    private LocalDateTime verifiedAt;
    private LocalDateTime createdAt;

    // hasil JOIN, dipakai untuk tampilan (tidak disimpan ke tabel pembayaran)
    private String namaSiswa;
    private String judulEbook;

    public Pembayaran() {
    }

    public int getIdPembayaran() {
        return idPembayaran;
    }

    public void setIdPembayaran(int idPembayaran) {
        this.idPembayaran = idPembayaran;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public int getIdEbook() {
        return idEbook;
    }

    public void setIdEbook(int idEbook) {
        this.idEbook = idEbook;
    }

    public LocalDateTime getTanggal() {
        return tanggal;
    }

    public void setTanggal(LocalDateTime tanggal) {
        this.tanggal = tanggal;
    }

    public String getMetodePembayaran() {
        return metodePembayaran;
    }

    public void setMetodePembayaran(String metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    public double getJumlah() {
        return jumlah;
    }

    public void setJumlah(double jumlah) {
        this.jumlah = jumlah;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getBuktiPembayaran() {
        return buktiPembayaran;
    }

    public void setBuktiPembayaran(String buktiPembayaran) {
        this.buktiPembayaran = buktiPembayaran;
    }

    public Integer getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(Integer verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getNamaSiswa() {
        return namaSiswa;
    }

    public void setNamaSiswa(String namaSiswa) {
        this.namaSiswa = namaSiswa;
    }

    public String getJudulEbook() {
        return judulEbook;
    }

    public void setJudulEbook(String judulEbook) {
        this.judulEbook = judulEbook;
    }
}
