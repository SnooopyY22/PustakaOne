package com.pustakaone.model;

import java.time.LocalDateTime;

public class Buku {
    private int idBuku;
    private int idKategori;
    private String isbn;
    private String judul;
    private String penulis;
    private String penerbit;
    // hasil agregasi COUNT dari tabel peminjaman, dipakai khusus dashboard admin "Buku Populer"
    private int jumlahPinjam;
    private Integer tahunTerbit;
    private String rak;
    private int stokTotal;
    private int stokTersedia;
    private String cover;
    private String kondisi;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // hasil JOIN ke tabel kategori, dipakai untuk tampilan list (tidak disimpan ke DB)
    private String namaKategori;

    public Buku() {
    }

    public int getIdBuku() {
        return idBuku;
    }

    public void setIdBuku(int idBuku) {
        this.idBuku = idBuku;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public void setIdKategori(int idKategori) {
        this.idKategori = idKategori;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getPenulis() {
        return penulis;
    }

    public void setPenulis(String penulis) {
        this.penulis = penulis;
    }

    public String getPenerbit() {
        return penerbit;
    }

    public void setPenerbit(String penerbit) {
        this.penerbit = penerbit;
    }

    public Integer getTahunTerbit() {
        return tahunTerbit;
    }

    public void setTahunTerbit(Integer tahunTerbit) {
        this.tahunTerbit = tahunTerbit;
    }

    public String getRak() {
        return rak;
    }

    public void setRak(String rak) {
        this.rak = rak;
    }

    public int getStokTotal() {
        return stokTotal;
    }

    public void setStokTotal(int stokTotal) {
        this.stokTotal = stokTotal;
    }

    public int getStokTersedia() {
        return stokTersedia;
    }

    public void setStokTersedia(int stokTersedia) {
        this.stokTersedia = stokTersedia;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public String getKondisi() {
        return kondisi;
    }

    public void setKondisi(String kondisi) {
        this.kondisi = kondisi;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public int getJumlahPinjam() {
        return jumlahPinjam;
    }

    public void setJumlahPinjam(int jumlahPinjam) {
        this.jumlahPinjam = jumlahPinjam;
    }


    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }
}
