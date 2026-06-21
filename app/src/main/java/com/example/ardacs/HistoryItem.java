package com.example.ardacs;

public class HistoryItem {
    // Perubahan: Menggunakan long untuk Timestamp (waktu)
    public String judul;
    public long waktu;
    public int tikusKe;

    public HistoryItem() {}

    public HistoryItem(String judul, long waktu, int tikusKe) {
        this.judul = judul;
        this.waktu = waktu;
        this.tikusKe = tikusKe;
    }
}
