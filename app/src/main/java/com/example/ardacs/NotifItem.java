package com.example.ardacs;

public class NotifItem {
    public String jam;
    public String pesan;

    public NotifItem() {} // Default constructor untuk Firebase

    public NotifItem(String jam, String pesan) {
        this.jam = jam;
        this.pesan = pesan;
    }
}
