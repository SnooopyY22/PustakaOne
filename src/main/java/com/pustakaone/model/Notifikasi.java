package com.pustakaone.model;

import java.time.LocalDateTime;

public class Notifikasi {
    private int idNotifikasi;
    private int idUser;
    private String tipe; // pinjaman_berhasil, jatuh_tempo, terlambat, wishlist_tersedia, pembayaran_berhasil, ebook_baru
    private String pesan;
    private boolean isRead;
    private LocalDateTime createdAt;

    public Notifikasi() {
    }

    public int getIdNotifikasi() {
        return idNotifikasi;
    }

    public void setIdNotifikasi(int idNotifikasi) {
        this.idNotifikasi = idNotifikasi;
    }

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getTipe() {
        return tipe;
    }

    public void setTipe(String tipe) {
        this.tipe = tipe;
    }

    public String getPesan() {
        return pesan;
    }

    public void setPesan(String pesan) {
        this.pesan = pesan;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
