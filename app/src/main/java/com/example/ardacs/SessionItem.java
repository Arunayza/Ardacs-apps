package com.example.ardacs;

import java.util.List;

public class SessionItem {
    public int sesiKe;
    public List<HistoryItem> entries; // List of individual catches

    public SessionItem() {}

    public SessionItem(int sesiKe, List<HistoryItem> entries) {
        this.sesiKe = sesiKe;
        this.entries = entries;
    }
}
