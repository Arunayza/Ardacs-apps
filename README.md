# Ardacs (Arduino Mouse Trap Client)

Ardacs adalah aplikasi Android Client berbasis IoT yang dirancang untuk memantau dan mengontrol Perangkap Tikus Pintar secara real-time. Aplikasi ini berkomunikasi secara nirkabel dengan mikrokontroler (seperti ESP8266 dan ESP32-CAM) menggunakan Firebase Realtime Database.

---

## 🚀 Fitur Utama

- 📊 **Monitoring Real-time:** Memantau status pintu perangkap (Terbuka/Tertutup), jumlah tikus yang tertangkap, serta sesi penangkapan aktif.
- 🟢 **Indikator Konektivitas:** Menampilkan status alat secara real-time (Online/Offline).
- 🔋 **Status Baterai:** Memantau kapasitas baterai (`%` persentase) dan tegangan (`V` voltage) penyuplai daya perangkap untuk mencegah mati alat mendadak.
- 🔊 **Kontrol Buzzer:** Menyalakan atau mematikan buzzer jarak jauh melalui aplikasi untuk menakut-nakuti atau mengusir tikus.
- 🔌 **Kontrol Relay Kamera:** Menyalakan/mematikan modul relay kamera secara manual untuk efisiensi energi.
- 📹 **Live Streaming ESP32-CAM:**
  - Menampilkan live streaming video dengan format MJPEG dari modul ESP32-CAM secara langsung di dalam aplikasi.
  - **Ambil Foto (Capture):** Mengambil gambar cuplikan secara instan dari kamera dan menyimpannya langsung ke galeri ponsel (`Pictures/ESP32CAM`).
- 📜 **Riwayat Sesi (History):**
  - Menyimpan dan menyusun log riwayat penangkapan tikus berdasarkan sesi.
  - **Hapus Riwayat (Reset):** Menghapus riwayat pada aplikasi sekaligus mengirimkan sinyal reset ke mikrokontroler agar memulai sesi counter baru dari awal (Sesi 1).
- 🌙 **Mode Gelap (Dark Mode) & Notifikasi:** Pengaturan preferensi notifikasi lokal dan tampilan tema gelap melalui Sidebar Navigation Drawer.

---

## 🛠️ Teknologi & Library

Aplikasi ini dibangun menggunakan:
* **Java** (Android SDK) sebagai bahasa pemrograman utama.
* **Firebase Realtime Database** untuk sinkronisasi data instan dua arah.
* **Niqdev MJPEG Library** (`com.github.niqdev:mjpeg-view-okhttp`) untuk merender stream video dari ESP32-CAM.
* **OkHttp3** untuk menangani HTTP request saat melakukan aksi capture gambar.
* **Material Design Component** untuk tampilan antarmuka yang modern dan responsif.

---

## 🗄️ Skema Firebase Realtime Database

Untuk menyelaraskan dengan mikrokontroler (ESP8266/ESP32), berikut adalah skema path Firebase yang digunakan oleh aplikasi:

### 1. Node `status/` (Read-only bagi Aplikasi)
* `status/pintu` (String): Menunjukkan kondisi pintu perangkap (misal: `"Terbuka"`, `"Tertutup"`).
* `status/tikusDitangkap` (Number): Jumlah total tikus yang terjebak pada sesi aktif.
* `status/sesi` (Number): Angka urutan sesi saat ini.
* `status/online` (Boolean): Status keaktifan perangkat (`true` = online, `false` = offline).
* `status/batteryVoltage` (String): Tegangan baterai dalam Volt (contoh: `"4.12"`).
* `status/batteryPercent` (Number): Persentase baterai tersisa (contoh: `92`).
* `status/camBaseUrl` (String): URL IP Local/Public ESP32-CAM (contoh: `"http://192.168.1.88"` atau dengan port).

### 2. Node `control/` (Read/Write bagi Aplikasi & Mikrokontroler)
* `control/buzzer` (Boolean): Menyalakan buzzer (`true` = ON, `false` = OFF).
* `control/relayKamera` (Boolean): Menyalakan power relay kamera (`true` = ON, `false` = OFF).
* `control/notifEnabled` (Boolean): Sinkronisasi toggle notifikasi di sidebar.
* `control/deleteHistoryCommand` (String): Mengirim perintah reset history (mengirim nilai `"ALL"`).

### 3. Node `notifikasi/` (Read-only bagi Aplikasi)
* `notifikasi` (String): Pesan notifikasi terbaru dari alat untuk memicu push notification lokal di Android.

### 4. Node `history/` (Read/Write)
* Struktur data riwayat disusun per sesi:
  ```json
  "history": {
    "sesi_1": {
      "log_id_1": {
        "status_pintu": "Tikus Tertangkap",
        "tikus_ke": 1,
        "waktu": 1782087600000
      }
    }
  }
  ```

---

## ⚙️ Persiapan & Instalasi

1. Clone repositori ini ke komputer lokal Anda:
   ```bash
   git clone https://github.com/Arunayza/Ardacs-apps.git
   ```
2. Buka proyek ini menggunakan **Android Studio**.
3. Pastikan file `google-services.json` Anda sudah diletakkan di dalam direktori `app/` untuk mengaktifkan integrasi Firebase.
4. Hubungkan perangkat Android atau gunakan emulator, lalu jalankan proyek (`Run app`).
