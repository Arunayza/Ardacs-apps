package com.example.ardacs;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout; // Mungkin tidak terpakai lagi, tapi tidak apa-apa
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone; // Pastikan ini ada

public class HistoryActivity extends AppCompatActivity {

    private static final String TAG = "HistoryActivity";

    private RecyclerView recyclerSessions;
    private SessionAdapter sessionAdapter;
    private List<SessionItem> sessionList = new ArrayList<>();

    // UI Deletion
    // PERBAIKAN: Hapus referensi tombol yang tidak perlu
    private TextView textHapusAll;
    // private LinearLayout layoutDeletionButtons; // Tidak perlu lagi jika textHapusAll adalah tombol utama

    private TextView textTanggal;
    private Chip chipStatus;

    // Firebase
    private DatabaseReference dbRefHistory, dbRefControl, dbRefStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Firebase Reference
        dbRefHistory = FirebaseDatabase.getInstance().getReference("history");
        dbRefControl = FirebaseDatabase.getInstance().getReference("control");
        dbRefStatus = FirebaseDatabase.getInstance().getReference("status");


        // ===== Header toolbar =====
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        toolbar.setNavigationOnClickListener(v -> finish());

        textTanggal = toolbar.findViewById(R.id.textTanggal);
        chipStatus = toolbar.findViewById(R.id.chipStatus);

        String today = new SimpleDateFormat("EEE, dd MMM yyyy", new Locale("id", "ID"))
                .format(new Date());
        if (textTanggal != null) textTanggal.setText(today);

        syncOnlineStatus();

        // ===== RecyclerView sessions =====
        recyclerSessions = findViewById(R.id.recyclerSessions);
        sessionAdapter = new SessionAdapter(sessionList);
        recyclerSessions.setLayoutManager(new LinearLayoutManager(this));
        recyclerSessions.setAdapter(sessionAdapter);

        // ===== Tombol Penghapusan =====
        // PERBAIKAN: Hanya cari ID untuk textHapusAll
        textHapusAll = findViewById(R.id.textHapusAll);

        // Panggil fungsi untuk mengatur listener tombol
        setupDeletionButtons();

        // ===== Bottom Navigation =====
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavHistory);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return true;
            } else if (id == R.id.nav_history) {
                return true;
            } else if (id == R.id.nav_camera) {
                startActivity(new Intent(this, StreamActivity.class));
                return true;
            }
            return false;
        });
        bottomNav.setSelectedItemId(R.id.nav_history);

        loadSessionsFromFirebase();
    }

    // Fungsi helper untuk mengambil Long (anti-crash)
    private long getLongFromSnapshot(DataSnapshot snapshot, String childName, long defaultVal) {
        Object value = snapshot.child(childName).getValue();
        if (value == null) return defaultVal;
        if (value instanceof Long) return (Long) value;
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return defaultVal;
            }
        }
        return defaultVal;
    }


    private void loadSessionsFromFirebase() {
        dbRefHistory.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                sessionList.clear();

                for (DataSnapshot sesiSnap : snapshot.getChildren()) {
                    List<HistoryItem> entries = new ArrayList<>();
                    String sesiKey = sesiSnap.getKey();
                    int sesiNomorAsli = 0;
                    try {
                        sesiNomorAsli = Integer.parseInt(sesiKey.replaceAll("[^0-9]", ""));
                    } catch (NumberFormatException e) {
                        Log.e(TAG, "Format key sesi tidak valid: " + sesiKey);
                        continue;
                    }

                    for (DataSnapshot child : sesiSnap.getChildren()) {
                        long waktuLong = getLongFromSnapshot(child, "waktu", 0L);
                        long tikusKeLong = getLongFromSnapshot(child, "tikus_ke", 0L);
                        String status = child.child("status_pintu").getValue(String.class);

                        if (waktuLong == 0L) continue;
                        if (status == null) status = "Tikus Tertangkap";
                        entries.add(new HistoryItem(status, waktuLong, (int) tikusKeLong));
                    }

                    // 1. Urutkan terbaru ke terlama
                    Collections.sort(entries, (o1, o2) -> Long.compare(o2.waktu, o1.waktu));
                    // 2. Ambil 5 teratas
                    List<HistoryItem> topEntries = entries.size() > 5 ? new ArrayList<>(entries.subList(0, 5)) : new ArrayList<>(entries);
                    // 3. Balik urutannya (terlama ke terbaru)
                    Collections.reverse(topEntries);

                    sessionList.add(new SessionItem(sesiNomorAsli, topEntries));
                }

                // Urutkan Sesi (Sesi 1, 2, 3...)
                Collections.sort(sessionList, (o1, o2) -> Integer.compare(o1.sesiKe, o2.sesiKe));

                if (sessionAdapter != null) {
                    sessionAdapter.notifyDataSetChanged();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Gagal memuat sesi: " + error.getMessage());
            }
        });
    }

    private void syncOnlineStatus() {
        dbRefStatus.child("online").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isOnline = snapshot.getValue(Boolean.class);
                setOnline(isOnline != null && isOnline);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                setOnline(false);
            }
        });
    }

    // ===== Logika Hapus History =====

    private void setupDeletionButtons() {
        // PERBAIKAN: Hapus semua listener tombol lain

        // 2. Logika Hapus SEMUA (Mengirim perintah ke Firmware DAN Hapus di App)
        textHapusAll.setOnClickListener(v -> {

            // 1. Kirim perintah "ALL" ke node 'control'
            // Ini sinyal agar ALAT/FIRMWARE me-reset counter SESI jadi 1
            dbRefControl.child("deleteHistoryCommand").setValue("ALL")
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(HistoryActivity.this, "Perintah reset sesi terkirim!", Toast.LENGTH_SHORT).show();

                        // 2. Hapus node 'history' dari sisi APLIKASI
                        dbRefHistory.removeValue()
                                .addOnSuccessListener(aVoid2 -> {
                                    Toast.makeText(HistoryActivity.this, "History berhasil dihapus!", Toast.LENGTH_SHORT).show();
                                    // Kosongkan list di aplikasi
                                    sessionList.clear();
                                    if (sessionAdapter != null) {
                                        sessionAdapter.notifyDataSetChanged();
                                    }
                                })
                                .addOnFailureListener(e -> Toast.makeText(HistoryActivity.this, "Gagal menghapus history di app.", Toast.LENGTH_SHORT).show());
                    })
                    .addOnFailureListener(e -> Toast.makeText(HistoryActivity.this, "Gagal mengirim perintah reset ke alat.", Toast.LENGTH_SHORT).show());
        });
    }

    // PERBAIKAN: HAPUS FUNGSI deleteHistoryTimed()
    // private void deleteHistoryTimed(long timestampBoundary, String label) { ... }
    // (Fungsi ini sudah tidak dipanggil lagi, jadi hapus saja)


    // ===== Helper set status online/offline =====
    private void setOnline(boolean isOnline) {
        if (chipStatus == null) return;
        if (isOnline) {
            chipStatus.setText("Online");
            chipStatus.setChipIconResource(R.drawable.bg_bulat);
        } else {
            chipStatus.setText("Offline");
            chipStatus.setChipIconResource(R.drawable.ic_dot_offline);
        }
    }
}