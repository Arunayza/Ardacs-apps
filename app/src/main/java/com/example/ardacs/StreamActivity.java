package com.example.ardacs;

import static android.content.Context.MODE_PRIVATE;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.github.niqdev.mjpeg.DisplayMode;
import com.github.niqdev.mjpeg.Mjpeg;
import com.github.niqdev.mjpeg.MjpegInputStream;
import com.github.niqdev.mjpeg.MjpegSurfaceView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class StreamActivity extends AppCompatActivity {

    // ====== Dinamis: BASE_URL disimpan di SharedPreferences & update dari Firebase ======
    private static final String PREFS = "app";
    private static final String KEY_BASE_URL = "base_url";
    private static final String DEFAULT_BASE = "http://192.168.1.88"; // fallback awal

    private String baseUrl;   // ex: http://192.168.xx.yy
    private String streamUrl; // baseUrl + /stream
    private String capUrl;    // baseUrl + /capture

    private MjpegSurfaceView mjpegView;

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build();

    private boolean isFlashOn = false;

    // ====== Firebase path ======
    private static final String FB_BASEURL_PATH = "status/camBaseUrl";
    private static final String FB_FLASH_CTRL   = "control/camFlash";  // bool
    private static final String FB_FLASH_STAT   = "status/camFlash";   // "ON"/"OFF" (optional listen)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stream);

        // Toolbar
        Toolbar tb = findViewById(R.id.toolbarStream);
        setSupportActionBar(tb);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        tb.setNavigationOnClickListener(v -> onBackPressed());

        // Views
        mjpegView = findViewById(R.id.mjpegView);
        mjpegView.setRotation(180f); // putar 180° sesuai kebutuhan

        ImageButton btnCapture = findViewById(R.id.btnCapture);


        // 1) Init BASE_URL dari prefs (biar langsung bisa coba)
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        baseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE);
        rebuildUrls();

        // 2) Start stream dengan URL saat ini
        startStream();

        // 3) Fetch sekali dari Firebase → simpan & refresh kalau berubah
        DatabaseReference urlRef = FirebaseDatabase.getInstance().getReference(FB_BASEURL_PATH);
        urlRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                String v = snap.getValue(String.class);
                if (v == null || v.isEmpty()) return;
                if (!v.startsWith("http")) v = "http://" + v;
                if (!v.equals(baseUrl)) {
                    baseUrl = v;
                    prefs.edit().putString(KEY_BASE_URL, baseUrl).apply();
                    rebuildUrls();
                    restartStream();
                    Toast.makeText(StreamActivity.this, "Auto-set: " + baseUrl, Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        // (opsional) sinkron status flash → ubah ikon / state
        DatabaseReference statRef = FirebaseDatabase.getInstance().getReference(FB_FLASH_STAT);
        statRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                String s = snap.getValue(String.class);
                boolean now = "ON".equalsIgnoreCase(s);
                isFlashOn = now; // jaga sinkron UI kalau diubah dari tempat lain
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // Capture
        btnCapture.setOnClickListener(v -> captureAndSave());

    }

    private void rebuildUrls() {
        streamUrl = baseUrl + "/stream";
        capUrl    = baseUrl + "/capture";
    }

    private void startStream() {
        Mjpeg.newInstance()
                .open(streamUrl, 5)
                .subscribe(inputStream -> runOnUiThread(() -> {
                            mjpegView.setSource((MjpegInputStream) inputStream);
                            mjpegView.setDisplayMode(DisplayMode.BEST_FIT);
                            mjpegView.showFps(false);
                        }),
                        throwable -> runOnUiThread(() ->
                                Toast.makeText(this, "Stream error: " + throwable.getMessage(), Toast.LENGTH_LONG).show()
                        ));
    }

    private void restartStream() { startStream(); }

    // ==== Ambil 1 frame dari ESP32-CAM, simpan ke Galeri ====
    private void captureAndSave() {
        Request req = new Request.Builder().url(capUrl).build();
        http.newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, java.io.IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(StreamActivity.this, "Gagal ambil foto: " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
            @Override public void onResponse(Call call, Response resp) {
                try {
                    if (!resp.isSuccessful() || resp.body() == null) {
                        runOnUiThread(() ->
                                Toast.makeText(StreamActivity.this, "Capture gagal", Toast.LENGTH_SHORT).show()
                        );
                        return;
                    }
                    byte[] bytes = resp.body().bytes();
                    saveJpegToGallery(bytes);
                } catch (Exception ex) {
                    runOnUiThread(() ->
                            Toast.makeText(StreamActivity.this, "Err: " + ex.getMessage(), Toast.LENGTH_LONG).show()
                    );
                } finally {
                    resp.close();
                }
            }
        });
    }

    private void saveJpegToGallery(byte[] data) {
        String fileName = "esp32cam_" + System.currentTimeMillis() + ".jpg";
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ESP32CAM");
            }
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Gagal membuat file", Toast.LENGTH_SHORT).show()
                );
                return;
            }
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(data);
                    os.flush();
                }
            }
            runOnUiThread(() ->
                    Toast.makeText(this, "Foto tersimpan: " + fileName, Toast.LENGTH_LONG).show()
            );
        } catch (Exception e) {
            runOnUiThread(() ->
                    Toast.makeText(this, "Simpan gagal: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
        }
    }
}
