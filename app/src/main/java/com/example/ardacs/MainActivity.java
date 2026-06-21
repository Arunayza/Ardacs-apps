package com.example.ardacs;

import androidx.annotation.NonNull; // <-- Tambahkan ini jika belum ada
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.drawerlayout.widget.DrawerLayout;

import android.os.Bundle;
import android.content.Intent;
import android.os.Build;
import android.util.Log; // <-- Tambahkan ini jika belum ada
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Switch;
import android.content.SharedPreferences;
import android.widget.ImageButton;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
// HAPUS: import androidx.recyclerview.widget.LinearLayoutManager;
// HAPUS: import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import android.app.NotificationChannel;
import android.app.NotificationManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList; // Mungkin tidak perlu lagi
import java.util.Collections; // Mungkin tidak perlu lagi
import java.util.Date;
import java.util.List; // Mungkin tidak perlu lagi
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity"; // Untuk logging

    // UI
    private TextView textStatusPintu, textTikus, textSesi, textTanggal;
    private TextView textBatteryPercent, textBatteryVoltage; // TextView Baterai
    private Chip chipStatus;
    // HAPUS: private RecyclerView recyclerNotif;
    private BottomNavigationView bottomNav;
    private ImageButton btnBuzzer, btnRelay; // <-- [EDIT] Tambahkan btnRelay

    // Drawer
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Switch switchNotif, switchDarkMode;

    // Data
    // HAPUS: private NotifPintuAdapter notifAdapter;
    // HAPUS: private final List<NotifPintuItem> notifList = new ArrayList<>();

    // Firebase
    // HAPUS: private DatabaseReference dbRef, notifRef, historyRef, controlRef;
    private DatabaseReference dbRef, notifRef, controlRef; // Hapus historyRef

    // Prefs
    private SharedPreferences prefs;

    // State
    private boolean isBuzzerOn = false;
    private boolean isRelayOn = false; // <-- [BARU] State untuk Relay
    private boolean isNotifEnabled = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("APP_PREFS", MODE_PRIVATE);

        // Terapkan dark mode
        boolean darkEnabled = prefs.getBoolean("darkmode_enabled", false);
        AppCompatDelegate.setDefaultNightMode(darkEnabled ?
                AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);

        setContentView(R.layout.activity_main);

        // ===== Drawer + Toolbar =====
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(navigationView));
        textTanggal = toolbar.findViewById(R.id.textTanggal);
        chipStatus  = toolbar.findViewById(R.id.chipStatus);
        String tgl = new SimpleDateFormat("EEE, dd MMM yyyy", new Locale("id","ID"))
                .format(new Date());
        if (textTanggal != null) textTanggal.setText(tgl);

        // ===== Ambil switch dari sidebar =====
        // Cek null pointer, karena layout sidebar Anda mungkin berbeda
        if (navigationView != null) {
            switchNotif = navigationView.findViewById(R.id.switchNotif);
            switchDarkMode = navigationView.findViewById(R.id.switchDarkMode);
        } else {
            Log.e(TAG, "NavigationView (navigationView) tidak ditemukan!");
        }


        // ===== Firebase Reference =====
        dbRef       = FirebaseDatabase.getInstance().getReference("status");
        notifRef    = FirebaseDatabase.getInstance().getReference("notifikasi");
        // HAPUS: historyRef  = FirebaseDatabase.getInstance().getReference("history/sesi_1");
        controlRef  = FirebaseDatabase.getInstance().getReference("control");

        // ===== Setup Switch Notifikasi (Firebase) =====
        if (switchNotif != null) {
            setupNotificationSwitch();
        }

        // ===== Listener Switch Dark Mode =====
        if (switchDarkMode != null) {
            switchDarkMode.setChecked(darkEnabled);
            switchDarkMode.setOnCheckedChangeListener((button, isChecked) -> {
                prefs.edit().putBoolean("darkmode_enabled", isChecked).apply();
                AppCompatDelegate.setDefaultNightMode(isChecked ?
                        AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
                // recreate(); // Mungkin hapus recreate jika menyebabkan blink
            });
        }

        // ===== Bottom Navigation =====
        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) return true;
            else if (id == R.id.nav_history) {
                startActivity(new Intent(this, HistoryActivity.class));
                return true;
            } else if (id == R.id.nav_camera) {
                startActivity(new Intent(this, StreamActivity.class));
                return true;
            }
            return false;
        });
        bottomNav.setSelectedItemId(R.id.nav_home);

        // ===== Konten Utama =====
        textStatusPintu = findViewById(R.id.textStatusPintu);
        textTikus       = findViewById(R.id.textTikus);
        textSesi        = findViewById(R.id.textSesi);
        btnBuzzer       = findViewById(R.id.btnBuzzer);
        btnRelay        = findViewById(R.id.btnRelay); // <-- [BARU] Inisialisasi btnRelay
        textBatteryPercent = findViewById(R.id.textBatteryPercent); // Inisialisasi Baterai
        textBatteryVoltage = findViewById(R.id.textBatteryVoltage); // Inisialisasi Baterai

        // HAPUS: Inisialisasi RecyclerView
        // ...

        // ===== Permission notif Android 13+ =====
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 100);
        }

        // ===== Listener Tombol Buzzer =====
        btnBuzzer.setOnClickListener(v -> {
            isBuzzerOn = !isBuzzerOn;
            controlRef.child("buzzer").setValue(isBuzzerOn)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Buzzer: " + (isBuzzerOn ? "ON (Menakuti)" : "OFF"), Toast.LENGTH_SHORT).show();
                        btnBuzzer.setImageResource(isBuzzerOn ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Gagal kirim perintah Buzzer", Toast.LENGTH_SHORT).show();
                        isBuzzerOn = !isBuzzerOn;
                    });
        });

        // ===== [BLOK BARU] Listener Tombol Relay Kamera =====
        btnRelay.setOnClickListener(v -> {
            isRelayOn = !isRelayOn;
            // Kirim perintah ke Firebase path /control/relayKamera
            controlRef.child("relayKamera").setValue(isRelayOn)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Kamera Manual: " + (isRelayOn ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                        // Ganti ikon tombolnya (asumsi Anda punya ic_camera_on dan ic_camera_off)
                        btnRelay.setImageResource(isRelayOn ? R.drawable.ic_camera_off : R.drawable.ic_camera_on);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Gagal kirim perintah Relay", Toast.LENGTH_SHORT).show();
                        // Batalkan perubahan state jika gagal
                        isRelayOn = !isRelayOn;
                    });
        });


        // ===== Status perangkap (Realtime) =====
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot ds) {
                String pintu = ds.child("pintu").getValue(String.class);
                Long tikus   = ds.child("tikusDitangkap").getValue(Long.class);
                Long sesi    = ds.child("sesi").getValue(Long.class);
                Boolean online = ds.child("online").getValue(Boolean.class);
                String voltage = ds.child("batteryVoltage").getValue(String.class); // Baca Baterai
                Long percent   = ds.child("batteryPercent").getValue(Long.class);   // Baca Baterai

                if (textStatusPintu != null) textStatusPintu.setText("Status pintu: " + (pintu != null ? pintu : "-"));
                if (textTikus != null) textTikus.setText("Tikus ke: " + (tikus != null ? tikus : 0));
                if (textSesi != null) textSesi.setText("Sesi: " + (sesi != null ? sesi : 0));
                if (textBatteryPercent != null) textBatteryPercent.setText((percent != null ? percent : "-") + " %"); // Tampilkan Baterai
                if (textBatteryVoltage != null) textBatteryVoltage.setText((voltage != null ? voltage : "-") + " V"); // Tampilkan Baterai

                if (chipStatus != null) {
                    if (online != null && online) {
                        chipStatus.setText("Online");
                        chipStatus.setChipBackgroundColorResource(R.color.online_chip_bg); // Sesuaikan warna jika perlu
                    } else {
                        chipStatus.setText("Offline");
                        chipStatus.setChipBackgroundColorResource(R.color.offline_chip_bg); // Sesuaikan warna jika perlu
                    }
                }
            }
            @Override public void onCancelled(DatabaseError error) {
                if (chipStatus != null) chipStatus.setText("Offline");
            }
        });

        // ===== Notifikasi (Lokal) =====
        notifRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snapshot) {
                if (!isNotifEnabled) {
                    Log.d(TAG, "Notifikasi diterima, tapi di-skip (isNotifEnabled = false)");
                    return;
                }
                if (snapshot.exists()) {
                    String pesan = snapshot.getValue(String.class);
                    if (pesan != null && !pesan.isEmpty()) {
                        String lastNotif = prefs.getString("lastNotif", "");
                        if (!pesan.equals(lastNotif) && !pesan.equals("reset_complete")) {
                            showLocalNotification("Perangkap Tikus", pesan);
                            prefs.edit().putString("lastNotif", pesan).apply();
                        }
                    }
                }
            }
            @Override public void onCancelled(DatabaseError error) {}
        });

        // HAPUS: Listener historyRef
        // ...

        // ===== Inisialisasi state awal buzzer =====
        controlRef.child("buzzer").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                Boolean state = snapshot.getValue(Boolean.class);
                if (state != null) {
                    isBuzzerOn = state;
                    btnBuzzer.setImageResource(isBuzzerOn ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
                }
            }
            @Override public void onCancelled(DatabaseError error) {
                btnBuzzer.setImageResource(R.drawable.ic_volume_up);
            }
        });

        // ===== [BLOK BARU] Inisialisasi state awal relay =====
        controlRef.child("relayKamera").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                Boolean state = snapshot.getValue(Boolean.class);
                if (state != null) {
                    isRelayOn = state;
                    // Sesuaikan ikon berdasarkan state awal
                    btnRelay.setImageResource(isRelayOn ? R.drawable.ic_camera_off : R.drawable.ic_camera_on);
                }
            }
            @Override public void onCancelled(DatabaseError error) {
                // Default-kan mati jika gagal baca
                isRelayOn = false;
                btnRelay.setImageResource(R.drawable.ic_camera_on);
            }
        });
    }

    // ===== Fungsi Sinkronisasi Switch Notifikasi (Tidak berubah) =====
    private final Switch.OnCheckedChangeListener listenerSwitchNotif = (buttonView, isChecked) -> {
        isNotifEnabled = isChecked;
        controlRef.child("notifEnabled").setValue(isChecked)
                .addOnFailureListener(e ->
                        Toast.makeText(MainActivity.this, "Gagal sinkronisasi notif", Toast.LENGTH_SHORT).show()
                );
    };
    private void setupNotificationSwitch() {
        if (switchNotif == null) {
            Log.e(TAG, "switchNotif tidak ditemukan!");
            return;
        }
        controlRef.child("notifEnabled").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isEnabled = snapshot.getValue(Boolean.class);
                isNotifEnabled = (isEnabled == null || isEnabled == true);
                switchNotif.setOnCheckedChangeListener(null);
                switchNotif.setChecked(isNotifEnabled);
                switchNotif.setOnCheckedChangeListener(listenerSwitchNotif);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                isNotifEnabled = true;
                switchNotif.setChecked(true);
                switchNotif.setOnCheckedChangeListener(listenerSwitchNotif);
            }
        });
    }

    // ===== Fungsi Notif Lokal (Tidak berubah) =====
    private void showLocalNotification(String title, String message) {
        String channelId = "perangkap_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(
                    channelId, "Perangkap Tikus Channel", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            channel.enableLights(true);
            manager.createNotificationChannel(channel);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL);
        NotificationManagerCompat.from(this)
                .notify((int) System.currentTimeMillis(), builder.build());
    }
}
